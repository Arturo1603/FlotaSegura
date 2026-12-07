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

2. Configura las credenciales de conexión en un archivo local **no versionado**.
   Copia `application-local.properties.example` (en la raíz del módulo
   `flotasegura/`) a `application-local.properties` y ajusta tus valores:

   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/flota_mantenimiento
   spring.datasource.username=TU_USUARIO
   spring.datasource.password=TU_PASSWORD
   ```

   `src/main/resources/application.properties` importa ese archivo de forma
   opcional (`spring.config.import=optional:file:./application-local.properties`),
   por lo que las credenciales no se versionan. Ejecuta la aplicación desde la
   carpeta `flotasegura/` para que se resuelva la ruta.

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
