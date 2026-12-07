# FlotaSegura - Backend

Backend del sistema FlotaSegura para la gestión de mantenimiento de flotas
vehiculares. Proyecto Spring Boot 4.1.2 (Java 17, Maven) con persistencia en
PostgreSQL.

## Módulos implementados

En esta primera fase están disponibles los módulos de **roles** y **usuarios**:

- Entidades JPA `Rol` y `Usuario` (relación muchos a uno).
- Repositorios Spring Data JPA.
- Servicios con CRUD y reglas de negocio.
- API REST documentada con Swagger / OpenAPI.

## Requisitos

- JDK 17
- Maven
- PostgreSQL en ejecución

## Configuración de PostgreSQL

1. Crea la base de datos y las tablas ejecutando el script:

   ```bash
   psql -U postgres -f src/main/resources/db/flota_schema.sql
   ```

   El script crea las tablas en la base de datos `flota_mantenimiento`.
   Si aún no existe, créala primero con:

   ```sql
   CREATE DATABASE flota_mantenimiento;
   ```

2. Credenciales de conexión. El proyecto trae **valores por defecto para
   desarrollo local** (`localhost:5432/flota_mantenimiento`, usuario y clave
   `postgres`), así que si tu PostgreSQL local usa esos valores no necesitas
   configurar nada más.

   Si tus credenciales son distintas, tienes dos opciones sin versionar secretos:
   - Variables de entorno: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
     `SPRING_DATASOURCE_PASSWORD`.
   - O copiar `application-local.properties.example` a
     `application-local.properties` (ignorado por Git) y ajustar tus valores.
     Ese archivo se importa de forma opcional y tiene prioridad.

## Cómo ejecutarlo

1. Importa el proyecto como proyecto Maven.
2. Ejecuta la clase `pe.flotasegura.FlotaSeguraApplication`.
3. Documentación interactiva: http://localhost:8080/swagger-ui.html

## Endpoints disponibles

### Roles - `/api/v1/roles`

| Método | Ruta              | Descripción                       |
|--------|-------------------|-----------------------------------|
| GET    | `/api/v1/roles`           | Lista todos los roles.       |
| GET    | `/api/v1/roles/{id}`      | Consulta un rol por ID.      |
| POST   | `/api/v1/roles`           | Crea un rol.                 |
| PUT    | `/api/v1/roles/{id}`      | Actualiza un rol.            |
| DELETE | `/api/v1/roles/{id}`      | Elimina un rol sin usuarios. |

### Usuarios - `/api/v1/usuarios`

| Método | Ruta                       | Descripción                                  |
|--------|----------------------------|----------------------------------------------|
| GET    | `/api/v1/usuarios`         | Lista usuarios (filtro opcional `?rolId=`).  |
| GET    | `/api/v1/usuarios/{id}`    | Consulta un usuario por ID.                  |
| POST   | `/api/v1/usuarios`         | Crea un usuario.                             |
| PUT    | `/api/v1/usuarios/{id}`    | Actualiza un usuario.                        |
| DELETE | `/api/v1/usuarios/{id}`    | Elimina un usuario.                          |

## Pruebas

```bash
mvn clean test
```

Las pruebas usan JUnit 5 y Mockito y no requieren una base de datos real.
