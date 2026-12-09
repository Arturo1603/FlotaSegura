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

### 3. Frontend (puerto 4200)

```bash
cd flotasegura-frontend
npm ci
npm start
```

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
