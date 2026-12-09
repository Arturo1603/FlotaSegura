---
name: flotasegura-arquitectura
description: Arquitectura y convenciones de código de FlotaSegura (Spring Boot + Angular). Úsala antes de crear o modificar cualquier clase, componente, endpoint, DTO o tabla del proyecto.
---

# Arquitectura de FlotaSegura

## Visión general

Arquitectura **cliente-servidor desacoplada y en capas**:

```
Angular (SPA, :4200) ──HTTPS + JWT──▶ API REST Spring Boot (:8080) ──JPA──▶ PostgreSQL
                                          └──▶ SMTP (correos)   └──▶ @Scheduled (alertas diarias)
```

En desarrollo, el frontend llama a `/api/...` y `proxy.conf.json` reenvía la petición a `http://localhost:8080`.

## Backend

### Paquetes: por módulo y luego por capa

```
pe.flotasegura
├── <modulo>/                 auth, usuario, rol, vehiculo, documento, mantenimiento,
│   ├── controller/           falla, orden, repuesto, alerta, dashboard
│   ├── service/
│   ├── repository/
│   ├── model/                entidades JPA
│   └── dto/                  records XxxRequest / XxxResponse
├── security/                 JwtService, JwtAuthenticationFilter, SecurityConfig, IntentosLoginService
├── common/
│   ├── dto/ErrorResponse
│   └── exception/            excepciones de negocio + GlobalExceptionHandler
└── config/                   CORS, OpenAPI, scheduling
```

Un módulo nuevo replica esta estructura. **No crees paquetes por tipo en la raíz** (por ejemplo, `pe.flotasegura.services`).

### Responsabilidad de cada capa

| Capa | Hace | No hace |
|---|---|---|
| `@RestController` | Recibe la petición, valida con `@Valid`, llama al servicio y convierte la entidad en `XxxResponse.from(entidad)` | Lógica de negocio, acceso a repositorios, try/catch |
| `@Service` | Reglas de negocio, transacciones (`@Transactional`) y orquesta repositorios y otros servicios | Conocer HTTP (`ResponseEntity`, `HttpStatus`) |
| `@Repository` (Spring Data) | Consultas derivadas (`findBy…`, `existsBy…`) o `@Query` | Lógica |
| `model` | Entidades JPA con getters y setters, y un constructor con los campos de negocio | Validaciones de negocio complejas |
| `dto` | `record` inmutables. Los `Request` llevan validaciones de Jakarta (`@NotBlank`, `@Size`, `@Pattern`); los `Response` tienen un `static from(Entidad)` | Exponer entidades JPA o campos sensibles (`passwordHash`) |

### Convenciones de código

- **Inyección por constructor** con campos `private final`. Nada de `@Autowired` en campos. Si una clase tiene dos constructores (uno de ellos para pruebas, con `Clock`), marca el de producción con `@Autowired`.
- **Sin Lombok.** Escribe los getters y setters explícitos, igual que el resto del proyecto.
- **Transacciones:** `@Transactional` en los métodos que escriben y `@Transactional(readOnly = true)` en las consultas.
- **Tiempo testeable:** si una regla depende de la fecha o la hora, inyecta un `java.time.Clock` (ver `EstadoMantenimientoService` o `IntentosLoginService`). No llames a `LocalDate.now()` sin un reloj en la lógica nueva.
- **Reglas puras:** la lógica de decisión sin base de datos va en clases `final` con métodos estáticos (ver `mantenimiento/service/ReglasMantenimiento`), para probarla con JUnit sin mocks.
- **Estados como texto en MAYÚSCULAS** (`ACTIVO`, `EN_PROCESO`…). Usa las constantes existentes en lugar de repetir los textos.
- **Documenta cada endpoint** con `@Operation(summary, description)` de springdoc.

### API REST

- Prefijo `/api/v1/`, recursos en **plural y en español**: `/vehiculos`, `/ordenes`, `/repuestos`.
- Subrecursos: `/vehiculos/{id}/kilometraje`, `/vehiculos/{id}/documentos`, `/ordenes/{id}/repuestos`.
- Verbos: `GET` para consultar, `POST` para crear, `PUT` para reemplazar, `PATCH` para cambios parciales o de estado (`/ordenes/{id}/estado`, `/alertas/{id}/atender`) y `DELETE` para eliminar.
- Filtros por query param: `GET /ordenes?estado=ABIERTA&mecanicoId=3`.

### Manejo de errores (único y centralizado)

Lanza **excepciones de negocio**; `GlobalExceptionHandler` las convierte en JSON `ErrorResponse { fechaHora, estado, error, mensaje }`:

| Excepción | HTTP | Cuándo |
|---|---|---|
| `MethodArgumentNotValidException` (automática) | 400 | Falla `@Valid` |
| `CredencialesInvalidasException` | 401 | Login incorrecto |
| (Spring Security) | 401 / 403 | Sin token, o rol sin permiso |
| `RecursoNoEncontradoException` | 404 | ID inexistente |
| `ReglaNegocioException` | 422 | Se viola una regla de negocio |
| `CuentaBloqueadaException` | 423 | Demasiados intentos de login |
| `Exception` | 500 | Error inesperado, con mensaje genérico |

Los mensajes son en español, claros para el usuario final y sin datos internos (ni stack traces ni SQL).

### Base de datos

- Nombres en `snake_case`. PK `id_<tabla>` de tipo `BIGINT GENERATED ALWAYS AS IDENTITY`. FK `id_<tabla_referida>`.
- Cualquier cambio se hace en `flota_schema.sql`, en `flota_seed.sql` (si aplica) y en la entidad, en el mismo commit.
- Tablas actuales: `rol`, `usuario`, `vehiculo`, `lectura_kilometraje`, `documento_vehicular`, `plan_mantenimiento`, `programacion_mantenimiento`, `reporte_falla`, `orden_trabajo`, `historial_estado_orden`, `repuesto`, `movimiento_inventario`, `detalle_orden_repuesto` y `alerta`.

## Frontend (Angular 22)

### Estructura

```
src/app/
├── core/        api.service (ÚNICO punto de acceso HTTP), auth.service, guards, interceptor, models.ts, format.ts
├── layout/      shell con menú lateral filtrado por rol
├── pages/       pantallas de gestión (una carpeta por pantalla)
├── vehiculos/ orden/ repuesto/ conductore/ mecanico/   pantallas por módulo
└── testing/     utilidades para las pruebas (no van a producción)
```

### Convenciones

- **Componentes standalone** con `inject()` en lugar de inyección por constructor, y estado con **signals** (`signal`, `computed`). Nada de `NgModule`.
- **Control de flujo moderno:** `@if`, `@for (… ; track …)`, `@switch`. Nada de `*ngIf` ni `*ngFor`.
- **Formularios reactivos** con `FormBuilder.nonNullable` y validadores que reflejan los del backend.
- **Un `computed()` no detecta cambios en un formulario**, porque el formulario no es una señal. Para derivar estado de un campo, usa `toSignal(control.valueChanges, { initialValue })`. Este error ya ocurrió en `nueva-orden`.
- **Toda llamada HTTP pasa por `ApiService`** (agrega `/api/v1`). No inyectes `HttpClient` en los componentes.
- Los modelos (interfaces) van en `core/models.ts` y deben coincidir con los `XxxResponse` del backend.
- Los formatos de moneda (S/), fecha y km van en `core/format.ts`. Reutilízalos en lugar de duplicarlos.
- **Estados de pantalla:** cada listado maneja *cargando* (skeleton), *vacío*, *con datos* y *error*. Los errores muestran `err.error?.mensaje` del backend cuando existe.
- **Estilos globales** en `styles.css`: `.card`, `.btn .btn-primary/.btn-secondary`, `.table`, `.badge-green/-amber/-red/-blue`, `.alert-error`, `.alert-ok`, `.field-error`, `.input`, `.label`. No inventes estilos inline nuevos si ya existe una clase.
- **Rutas:** carga diferida (`loadComponent`) y protección con `authGuard` y `roleGuard`, con `data: { title, roles }`.

## Checklist para agregar una funcionalidad completa

1. Si cambian los datos, actualiza el script SQL y la entidad.
2. Crea los DTO `Request` (con validaciones) y `Response` (con `from`).
3. Agrega el método del repositorio, si hace falta.
4. Escribe el servicio con las reglas, lanzando excepciones de negocio.
5. Expón el endpoint en el controller con `@Operation`.
6. Si es una ruta nueva o restringida, actualiza `SecurityConfig` (ver la skill de seguridad).
7. Agrega el modelo en `models.ts`, el método en `ApiService` y el componente con sus cuatro estados.
8. Si es una pantalla nueva, agrégala en `app.routes.ts` y en el menú de `layout.component.ts` con sus roles.
9. Escribe las pruebas del backend y del frontend (ver la skill de pruebas).
