# FlotaSegura

Sistema web para gestionar el mantenimiento preventivo y correctivo de flotas vehiculares de pymes peruanas.
Trabajo final del curso IS303 Open Source Software (UPC, EPE).

| Capa | Tecnología | Carpeta |
|---|---|---|
| Backend | Java 17, Spring Boot 4.1, Spring Security (JWT), Spring Data JPA, Maven | `flotasegura/` |
| Base de datos | PostgreSQL | `flotasegura/src/main/resources/db/` |
| Frontend | Angular 22, TypeScript, Chart.js, Vitest | `flotasegura-frontend/` |

## Cómo levantar el proyecto

### 1. Base de datos

```bash
createdb -U postgres flota_mantenimiento
cd flotasegura
psql -U postgres -d flota_mantenimiento -f src/main/resources/db/flota_schema.sql
psql -U postgres -d flota_mantenimiento -f src/main/resources/db/flota_seed.sql
```

### 2. Backend (puerto 8080)

```bash
cd flotasegura
mvn spring-boot:run
mvn clean verify     # pruebas + reporte de cobertura en target/site/jacoco/index.html
```

Documentación de la API: http://localhost:8080/swagger-ui.html

Variables de entorno opcionales:

| Variable | Uso | Valor por defecto |
|---|---|---|
| `FLOTASEGURA_JWT_SECRET` | Clave para firmar los JWT | Clave de desarrollo (cámbiala en producción) |
| `FLOTASEGURA_FRONTEND_URL` | Dirección del frontend que va en el enlace de recuperación | `http://localhost:4200` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Servidor SMTP para enviar correos (recuperación de contraseña y alertas) | Sin configurar: no se envían correos |

### 3. Frontend (puerto 4200)

```bash
cd flotasegura-frontend
npm ci
npm start
```

### Probar el envío de correos (HU03 y HU07)

Sin servidor SMTP el sistema no envía correos: el enlace de recuperación aparece en la consola del backend
(`SMTP no configurado. Enlace de recuperación para …`). Para recibir correos reales con Gmail:

1. En la cuenta de Gmail que enviará los correos, activa la **verificación en dos pasos**.
2. Entra a https://myaccount.google.com/apppasswords, crea una contraseña de aplicación (por ejemplo, "FlotaSegura")
   y copia los 16 caracteres. No uses tu contraseña normal de Gmail.
3. Antes de levantar el backend, define las variables de entorno.
   - Git Bash:
     ```bash
     export SPRING_MAIL_HOST=smtp.gmail.com
     export SPRING_MAIL_PORT=587
     export SPRING_MAIL_USERNAME=tu.cuenta@gmail.com
     export SPRING_MAIL_PASSWORD=abcdefghijklmnop   # la contraseña de aplicación, sin espacios
     mvn spring-boot:run
     ```
   - IntelliJ: *Run → Edit Configurations → FlotaSeguraApplication → Environment variables*, y pega
     `SPRING_MAIL_HOST=smtp.gmail.com;SPRING_MAIL_PORT=587;SPRING_MAIL_USERNAME=tu.cuenta@gmail.com;SPRING_MAIL_PASSWORD=abcdefghijklmnop`
4. Los correos de los usuarios de prueba (`@flotasegura.pe`) no existen. Entra como Administrador, ve a **Usuarios**
   y edita un usuario para ponerle un correo tuyo real (o crea uno nuevo).
5. Cierra sesión, entra a **¿Olvidaste tu contraseña?** y escribe ese correo. En la consola debe salir
   `Correo de recuperación enviado a …` y el correo llega en unos segundos (revisa también Spam).
6. Abre el enlace del correo, escribe la nueva contraseña (8+ caracteres con letras y números) e inicia sesión con ella.
   El enlace vence a los 30 minutos y solo sirve una vez.

> No subas tu contraseña de aplicación al repositorio. Si se filtra, bórrala en la misma página de Google.

## Usuarios de prueba

Los crea `flota_seed.sql`. **Todos usan la contraseña `FlotaSegura2026`.**

| Rol | Correo |
|---|---|
| Administrador | rosa.vargas@flotasegura.pe |
| Jefe de Flota | miguel.quispe@flotasegura.pe |
| Mecánico | luis.huaman@flotasegura.pe |
| Mecánico | jorge.mendoza@flotasegura.pe |
| Conductor | carlos.rojas@flotasegura.pe |
| Conductor | ana.gutierrez@flotasegura.pe |
| Conductor | pedro.ccahuana@flotasegura.pe |
| Conductor | maria.torres@flotasegura.pe |

> Las contraseñas se guardan cifradas con BCrypt. Tras 3 intentos fallidos la cuenta se bloquea 15 minutos.
> Para desbloquearla antes, reinicia el backend (el contador está en memoria).
> Estas credenciales son solo para desarrollo y pruebas.

## Equipo

| Integrante | Historias de usuario |
|---|---|
| Arturo Chaparro | HU01, HU02, HU03, HU16 |
| Yvette Flores | HU04, HU05, HU06, HU07, HU14 |
| Genaro Martinez | HU08, HU09, HU10 |
| Jonathan Oblitas | HU11, HU12, HU13, HU15 |

Las guías para contribuir (y para agentes de IA) están en [AGENTS.md](AGENTS.md).
