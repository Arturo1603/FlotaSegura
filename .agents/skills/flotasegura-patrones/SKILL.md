---
name: flotasegura-patrones
description: Patrones de diseño usados en FlotaSegura y cuándo aplicarlos (capas, DTO, Repository, máquina de estados, Strategy, Observer, inyección de dependencias, reglas puras). Úsala al diseñar una funcionalidad nueva o refactorizar código del backend o del frontend.
---

# Patrones de diseño en FlotaSegura

Usa estos patrones en lugar de inventar nuevos. Si uno no encaja, justifícalo en el pull request.

## Patrones en uso

| Patrón | Dónde | Para qué |
|---|---|---|
| **Arquitectura en capas** | `controller → service → repository` | Separar HTTP, negocio y datos, para probar cada capa por separado |
| **DTO** | `dto/XxxRequest`, `dto/XxxResponse` (records) | No exponer entidades JPA ni datos sensibles, y validar la entrada |
| **Static Factory** | `XxxResponse.from(entidad)` | Centralizar la conversión de entidad a DTO |
| **Repository** | Interfaces de Spring Data (`VehiculoRepository`…) | Acceso a datos sin SQL manual |
| **Inyección de dependencias** | Constructores con campos `final` (backend) e `inject()` (Angular) | Bajo acoplamiento y dependencias fáciles de simular en pruebas |
| **Máquina de estados** | `ReglasMantenimiento.TRANSICIONES` (OT) | Transiciones válidas declaradas en un solo lugar |
| **Reglas puras / Functional Core** | `ReglasMantenimiento` (métodos estáticos sin estado) | Decisiones de negocio probables sin mocks |
| **Fachada de servicio** | `EstadoMantenimientoService` | Un solo punto para recalcular el estado, el bloqueo y las alertas de un vehículo |
| **Chain of Responsibility** | Filtros de Spring Security (`JwtAuthenticationFilter`) | Procesar la autenticación antes del controller |
| **Interceptor** | `authInterceptor` (Angular) | Agregar el token y manejar el 401 en todas las peticiones |
| **Guard** | `authGuard`, `guestGuard`, `roleGuard` | Proteger rutas del frontend por sesión y rol |
| **Observer** | Signals de Angular y `@Scheduled` | Reaccionar a cambios de estado y al paso del tiempo |
| **Manejador centralizado de errores** | `@RestControllerAdvice GlobalExceptionHandler` | Un solo formato de error para toda la API |

## Cuándo aplicar cada uno (guía rápida)

**"Necesito un endpoint nuevo"** → Capas + DTO + `from()` + excepción de negocio. Ver la skill de arquitectura.

**"Una entidad cambia de estado"** → Máquina de estados:
1. Declara las transiciones en un `Map<String, Set<String>>` dentro de `ReglasMantenimiento`, o en una clase similar del módulo.
2. Valídalas en el servicio antes de cambiar el estado, y si no se permite, lanza `ReglaNegocioException`.
3. Registra el cambio en una tabla de historial si es auditable (como `historial_estado_orden`).
4. Replica la tabla en el frontend solo para mostrar los botones permitidos.

**"Hay que decidir algo según reglas (umbrales, fechas, cálculos)"** → Regla pura:
```java
public static String clasificar(Integer kmActual, Integer proximoKm, LocalDate proximaFecha, LocalDate hoy) { ... }
```
Sin repositorios, sin `now()` interno (recibe `hoy`) y con una prueba parametrizada de casos límite.

**"Varias formas de hacer lo mismo" (por ejemplo, distintas formas de notificar)** → **Strategy**:
```java
public interface Notificador { void enviar(String destino, String mensaje); }
@Component class CorreoNotificador implements Notificador { ... }
@Component class LogNotificador implements Notificador { ... }   // respaldo en desarrollo
```
Inyecta `List<Notificador>` u `ObjectProvider<Notificador>`. Evita los `if (tipo == ...)` encadenados.

**"Algo debe pasar después de otra cosa"** (por ejemplo, al registrar km hay que recalcular el mantenimiento) → por ahora, **llamada explícita** al servicio fachada (`estadoMantenimientoService.recalcularVehiculo(vehiculo)`). Si los efectos crecen, migra a eventos de Spring (`ApplicationEventPublisher` + `@EventListener`), que es el patrón Observer.

**"Depende de la fecha u hora"** → inyecta un `Clock`, con un constructor de producción `@Autowired` y otro para pruebas.

**"Hay que reutilizar lógica en varias pantallas Angular"** → un servicio en `core/` con `providedIn: 'root'`, o una función pura en `core/format.ts`. No copies código entre componentes.

## Principios (SOLID aplicado)

- **S:** un servicio por módulo. Si un servicio pasa de unas 300 líneas o mezcla responsabilidades, extrae una fachada o una clase de reglas.
- **O:** extiende con nuevas implementaciones (Strategy) o nuevas entradas en la tabla de transiciones, no con más `if` en métodos existentes.
- **L e I:** interfaces pequeñas y específicas (`Notificador`), no interfaces "de todo".
- **D:** depende de abstracciones inyectadas (repositorios, `PasswordEncoder`, `Clock`, `ObjectProvider<JavaMailSender>`), nunca hagas `new` de servicios.

## Antipatrones prohibidos

- Lógica de negocio en controllers o en componentes Angular. El frontend solo refleja las reglas.
- Devolver entidades JPA desde un controller.
- Atrapar `Exception` en un servicio para ocultar errores. Deja que `GlobalExceptionHandler` responda.
- Duplicar textos de estados o umbrales. Usa constantes.
- Llamar `HttpClient` directamente en componentes. Usa `ApiService`.
- `computed()` sobre valores de formularios reactivos. Usa `toSignal(valueChanges)`.
- Lógica nueva que llame a `LocalDate.now()` o `LocalDateTime.now()` sin un `Clock` inyectado.
- Clases "Util" o "Helper" genéricas sin dominio claro.
