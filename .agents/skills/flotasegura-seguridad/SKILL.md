---
name: flotasegura-seguridad
description: Estándar de seguridad de FlotaSegura (JWT, BCrypt, roles, rutas públicas, contraseñas, datos personales y errores). Úsala antes de tocar autenticación, usuarios, roles, endpoints nuevos, el interceptor o los guards del frontend.
---

# Seguridad en FlotaSegura

> La seguridad se diseña desde el inicio, no se deja para el final. Todo endpoint nuevo nace protegido.

## Modelo

- **API sin estado (stateless)** protegida con **Spring Security** y **JWT HS256**.
- `JwtService` firma y valida el token con HMAC-SHA256 (`javax.crypto`, sin librerías extra). El token contiene `sub` (ID del usuario), `email`, `rol` y `exp`.
- `JwtAuthenticationFilter` lee `Authorization: Bearer <token>`, lo valida y registra el usuario con su **rol como autoridad** (por ejemplo, `"Jefe de Flota"`).
- `SecurityConfig` define las rutas públicas, los permisos por rol, CORS y las respuestas JSON de 401 y 403.

## Reglas obligatorias

### Contraseñas
- Siempre se guardan con `PasswordEncoder` (BCrypt): `passwordEncoder.encode(...)` al crear o cambiar, y `passwordEncoder.matches(...)` al verificar. **Nunca** se guardan, comparan ni registran en texto plano.
- Política: 8 caracteres o más, al menos una letra y un dígito, con `@Pattern("^(?=.*[A-Za-z])(?=.*\\d).+$")`. Se valida en el backend y se refleja en el frontend.
- Para cambiar la contraseña hay que verificar la actual.
- `passwordHash` **nunca** aparece en un `Response`, en un log ni en un mensaje de error.

### Login (HU01)
- Mensaje único `"Credenciales incorrectas."` para correo inexistente, usuario inactivo o contraseña incorrecta. Así no se revela qué correos existen.
- `IntentosLoginService`: 3 fallos seguidos bloquean la cuenta 15 minutos (HTTP 423). Un login exitoso reinicia el contador.
- El token dura `flotasegura.jwt.expiracion-segundos` (3600 s).

### Clave JWT
- Se lee de `flotasegura.jwt.secret`, que en producción toma el valor de la variable de entorno `FLOTASEGURA_JWT_SECRET`. Debe tener 32 caracteres o más.
- **Nunca** subas claves reales, credenciales SMTP ni contraseñas de base de datos. Los valores por defecto de `application.properties` son solo para desarrollo local.

### Rutas y permisos
| Ruta | Acceso |
|---|---|
| `POST /api/v1/auth/login`, `/auth/recuperar`, `/auth/restablecer` | Pública |
| `/swagger-ui/**`, `/v3/api-docs/**` | Pública |
| `POST`, `PUT` o `DELETE` en `/api/v1/usuarios/**` y `/api/v1/roles/**` | Solo `Administrador` |
| Todo lo demás | Cualquier usuario autenticado |

**Cuando crees un endpoint:**
1. Por defecto queda protegido, así que no lo agregues a `permitAll` salvo que de verdad sea público.
2. Si solo ciertos roles deben usarlo, agrega un `requestMatchers(...).hasAnyAuthority("Administrador", "Jefe de Flota")` en `SecurityConfig`, **antes** de `anyRequest()`.
3. Agrega la regla equivalente en el frontend: `data: { roles: [...] }` en la ruta y el ítem del menú en `layout.component.ts`. **El frontend solo oculta opciones: quien protege de verdad es el backend.**
4. Prueba los casos 401 (sin token) y 403 (rol sin permiso).

### Recuperación de contraseña (HU03)
- Usa un token UUID de **un solo uso**, que vence en 30 minutos.
- La respuesta siempre es la misma, exista o no el correo.
- Sin SMTP configurado, el enlace solo se escribe en el log (modo desarrollo). En producción hay que configurar `spring.mail.*`.

### Errores
- Las respuestas siguen el formato `ErrorResponse`. Los errores 500 muestran un mensaje genérico: nada de stack traces, SQL ni nombres de clases.
- 401: sin token o token inválido. 403: autenticado pero sin permiso. 423: cuenta bloqueada.

### Frontend
- El token se guarda en `localStorage` (clave `flotasegura.session`) mediante `AuthService`. No lo leas directamente en otros lugares.
- `authInterceptor` agrega el `Bearer` y, ante un 401 fuera del login, cierra la sesión.
- Nunca construyas HTML con datos del usuario (`innerHTML`). Usa la interpolación de Angular, que ya escapa el contenido.
- No muestres en consola datos personales ni tokens.

### Datos personales
- Los correos, licencias y nombres de conductores son datos personales (Ley N.° 29733). Muestra solo lo necesario, por rol.
- En la demo y en el informe, usa los datos ficticios del seed.

## Deuda técnica conocida (resolver antes de producción)

1. `PUT /api/v1/auth/perfil` y `PUT /api/v1/auth/password` reciben el `usuarioId` en el cuerpo. Deberían tomarlo del token (`JwtClaims` en `SecurityContextHolder`) para que nadie pueda modificar a otro usuario.
2. Los intentos fallidos y los tokens de recuperación se guardan en memoria: se pierden al reiniciar y no sirven con varias instancias del backend.
3. Falta HTTPS en el despliegue y una política de CORS para el dominio real.

## Checklist de revisión de seguridad

- [ ] ¿El endpoint nuevo exige autenticación y el rol correcto?
- [ ] ¿Hay pruebas de 401 y 403?
- [ ] ¿Alguna contraseña o hash sale en una respuesta, un log o un mensaje de error?
- [ ] ¿Se valida la entrada con `@Valid` y validaciones de Jakarta?
- [ ] ¿Hay secretos en el código o en el commit?
- [ ] ¿Los mensajes de error revelan información interna?
