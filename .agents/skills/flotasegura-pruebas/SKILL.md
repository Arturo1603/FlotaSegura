---
name: flotasegura-pruebas
description: Estándar de pruebas y calidad de FlotaSegura (JUnit 5 + Mockito, Vitest + TestBed, JaCoCo, SonarQube, Postman) con la meta de 95 % de cobertura. Úsala cada vez que escribas o modifiques código.
---

# Pruebas y calidad en FlotaSegura

## Metas (requisito del curso)

| Métrica | Meta | Herramienta |
|---|---|---|
| Cobertura de líneas en el backend | ≥ 95 % | JaCoCo: `mvn clean verify` → `target/site/jacoco/index.html` |
| Cobertura de líneas en el frontend | ≥ 95 % | Vitest: `npm run test:coverage` → `coverage/flotasegura-frontend/index.html` |
| Casos de prueba aprobados | 100 % en la rama principal | JUnit, Vitest |
| Calidad | Quality Gate aprobado, 0 bugs, 0 vulnerabilidades | SonarQube |
| Pruebas funcionales | ≥ 95 % aprobadas, ≥ 70 % automatizadas | Postman / Newman |

**No se baja la cobertura.** Si agregas código, agregas sus pruebas en el mismo commit.

## Backend: JUnit 5 + Mockito

### Servicios (lógica de negocio)
- `@ExtendWith(MockitoExtension.class)` con `@Mock` para cada dependencia y `@InjectMocks` para el servicio. Si el servicio usa `Clock`, constrúyelo a mano con el constructor de pruebas y `Clock.fixed(...)`.
- Mockito trabaja en modo estricto: **un stub que no se usa hace fallar la prueba.** Simula solo lo que el caso necesita.
- Cada método tiene pruebas del **caso feliz** y de **cada regla o error**, verificando el mensaje:
  ```java
  ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> servicio.registrarKilometraje(1L, req));
  assertTrue(ex.getMessage().contains("no puede ser menor"));
  verify(lecturaRepository, never()).save(any());
  ```
- Usa `verify(...)` para los efectos secundarios: alertas, recálculos o cambios de estado del vehículo.

### Reglas puras
Usa `@ParameterizedTest` + `@CsvSource` con **los valores límite** (por ejemplo, 999, 1000 y 1001 km, o 14, 15 y 16 días). Ver `ReglasMantenimientoTest`.

### Controllers
- `MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler())`.
- Prueba el status HTTP y el JSON (`jsonPath("$.mensaje")`) del éxito, de la validación (400) y de cada excepción (404, 422, 423).

### Seguridad
- Prueba `JwtService` (token válido, firma alterada, expirado y mal formado), `JwtAuthenticationFilter` con `MockHttpServletRequest`, y los 401 y 403 de rutas restringidas.

### Nombres
Usa nombres descriptivos en español: `registrarKilometrajeRechazaUnValorMenorAlUltimo`, `cambiarEstadoRechazaTransicionInvalida`.

## Frontend: Vitest + Angular TestBed

- Las pruebas van junto a los componentes (`*.spec.ts`). Las utilidades comunes están en `src/app/testing/test-helpers.ts`:
  - `providersBase()`: HttpClient de prueba y router.
  - `iniciarSesion(rol, id)`: deja una sesión guardada.
  - `responder(http, { '/ruta': datos })` y `fallar(http, status)`: responden todas las peticiones pendientes.
- Con `HttpTestingController` verifica **la URL, el método y el cuerpo** que envía el componente, no solo que "no falle".
- Renderiza **los cuatro estados** de cada pantalla (cargando, vacío, datos y error) con `fixture.detectChanges()` y comprueba el texto visible.
- Prueba los formularios inválidos (debe aparecer `.field-error` y no salir ninguna petición) y válidos (el cuerpo enviado debe ser el correcto).
- Simula los errores del backend (400, 401, 422, 423, 500 y 0) y verifica el mensaje que ve el usuario.
- Usa `vi.spyOn(Router.prototype | router, 'navigate')` para la navegación y `vi.spyOn(console, 'error')` para silenciar los errores esperados.
- Si quieres reutilizar `TestBed` dentro de una misma prueba, llama antes a `TestBed.resetTestingModule()`.

## Escenarios funcionales (Postman / Newman)

La colección `docs/postman/FlotaSegura.postman_collection.json` cubre los flujos de punta a punta: login, 401 sin token, 403 por rol, kilometraje que retrocede (422), falla ALTA que genera la OT, transición inválida (422), cierre de la OT y generación de alertas. Para ejecutarla:

```bash
npx newman run docs/postman/FlotaSegura.postman_collection.json
```

## SonarQube

```bash
docker run -d --name sonarqube -p 9000:9000 sonarqube:community
# backend (después de mvn clean verify)
mvn sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>
# frontend (después de npm run test:coverage)
npx @sonar/scan -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>
```

## Checklist antes de un commit

- [ ] `mvn clean verify` pasa y JaCoCo está en 95 % o más.
- [ ] `npm run test:coverage` pasa y la cobertura está en 95 % o más.
- [ ] Cada regla nueva tiene su prueba de error con el mensaje.
- [ ] Ninguna prueba depende del orden de ejecución, de la hora real ni de una base de datos real.
- [ ] No hay `@Disabled`, `it.skip` ni pruebas vacías para "pasar" la cobertura.
