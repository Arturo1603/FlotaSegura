# AGENTS.md: FlotaSegura

Instrucciones para cualquier agente de IA (Claude, Codex, Cursor, Copilot, DeepSeek u otro) y para las personas del equipo que trabajen en este repositorio. **Léelo completo antes de modificar código.**

## 1. Qué es el proyecto

FlotaSegura es un sistema web para gestionar el mantenimiento preventivo y correctivo de flotas vehiculares de pymes peruanas. Es el trabajo final del curso IS303 Open Source Software (UPC, EPE) y se desarrolla con Scrum.

| Capa | Tecnología | Carpeta |
|---|---|---|
| Backend | Java 17, Spring Boot 4.1, Spring Data JPA, Spring Security, Maven | `flotasegura/` |
| Base de datos | PostgreSQL. Esquema en `db/flota_schema.sql` y datos en `db/flota_seed.sql` (`ddl-auto=none`) | `flotasegura/src/main/resources/db/` |
| Frontend | Angular 22 (componentes standalone, signals), TypeScript, Vitest | `flotasegura-frontend/` |
| Documentación de la API | springdoc-openapi (Swagger) | `http://localhost:8080/swagger-ui.html` |

## 2. Skills del proyecto (léelas según la tarea)

Las skills están en `.agents/skills/`. Cada una es una carpeta con un `SKILL.md` en el formato abierto de Agent Skills. **Antes de trabajar, lee la que corresponda a la tarea.** Si la tarea toca varias áreas, léelas todas.

| Skill | Léela cuando… |
|---|---|
| [`flotasegura-arquitectura`](.agents/skills/flotasegura-arquitectura/SKILL.md) | crees o modifiques cualquier clase, componente, endpoint o tabla |
| [`flotasegura-negocio`](.agents/skills/flotasegura-negocio/SKILL.md) | toques vehículos, kilometraje, mantenimiento, alertas, fallas, órdenes, repuestos o documentos |
| [`flotasegura-seguridad`](.agents/skills/flotasegura-seguridad/SKILL.md) | toques login, usuarios, roles, contraseñas, tokens, rutas protegidas o datos personales |
| [`flotasegura-patrones`](.agents/skills/flotasegura-patrones/SKILL.md) | diseñes una funcionalidad nueva o refactorices |
| [`flotasegura-pruebas`](.agents/skills/flotasegura-pruebas/SKILL.md) | escribas o cambies código (todo cambio lleva pruebas) |

> **Claude Code:** para que las detecte como skills nativas, copia o enlaza `.agents/skills/*` en `.claude/skills/`. Otros agentes: basta con leer el `SKILL.md` indicado.

## 3. Comandos

```bash
# Backend (requiere PostgreSQL con la BD flota_mantenimiento creada)
cd flotasegura
psql -U postgres -d flota_mantenimiento -f src/main/resources/db/flota_schema.sql
psql -U postgres -d flota_mantenimiento -f src/main/resources/db/flota_seed.sql
mvn spring-boot:run              # levanta la API en :8080
mvn clean verify                 # compila, corre las pruebas y genera target/site/jacoco/index.html

# Frontend
cd flotasegura-frontend
npm ci
npm start                        # :4200, con proxy de /api hacia :8080
npm run build
npm run test:coverage            # Vitest + cobertura (meta: 95 %)
```

Usuarios de prueba: los del seed, todos con la contraseña `FlotaSegura2026`. Por ejemplo, `rosa.vargas@flotasegura.pe` (Administrador) o `carlos.rojas@flotasegura.pe` (Conductor).

## 4. Reglas obligatorias

1. **No rompas lo que funciona.** Antes de terminar, el backend debe compilar, `mvn clean verify` debe pasar, y `npm run build` y `npm run test:coverage` también.
2. **Todo cambio lleva pruebas.** La cobertura de líneas debe ser de 95 % o más en el backend y en el frontend. No bajes la cobertura ni borres pruebas para que algo pase.
3. **Respeta las capas.** Controller → Service → Repository. Ver la skill de arquitectura.
4. **Las reglas de negocio viven en el backend.** El frontend solo las refleja para la experiencia de usuario. Ver la skill de negocio.
5. **Nada de secretos en el código.** Las claves van en variables de entorno, con valor por defecto solo para desarrollo. No subas `.env`, `target/`, `node_modules/` ni `dist/`.
6. **Un cambio, un propósito.** No mezcles refactorizaciones con funcionalidades nuevas en el mismo commit.
7. **El esquema de la base de datos cambia solo por script.** Si agregas o modificas una columna, actualiza `flota_schema.sql`, `flota_seed.sql` (si aplica) y la entidad JPA en el mismo commit.
8. **Idioma:** el código de dominio (clases, métodos, variables), los mensajes de error y los textos de la interfaz van en **español** y con tildes en lo que ve el usuario. Los términos técnicos del framework se mantienen en inglés (`Controller`, `Service`, `Repository`, `Request`, `Response`).
9. **No inventes:** si un requisito no está en las skills ni en el informe, pregunta o déjalo como `TODO(HUxx): …` explicando la duda.

## 5. Commits y ramas

- Formato [Conventional Commits](https://www.conventionalcommits.org/): `tipo(ámbito): descripción`. Por ejemplo:
  - `feat(orden): validar transiciones de estado (HU12)`
  - `fix(vehiculo): rechazar kilometraje menor al último`
  - `test(alerta): cubrir documentos por vencer`
- Tipos: `feat`, `fix`, `test`, `refactor`, `docs`, `chore`, `style`.
- Cita la HU cuando aplique. Cada integrante sube los commits de su módulo (lo exige el curso).
- Rama principal: `master`. Para cambios grandes, usa una rama `feat/<modulo>-<descripcion>` y un pull request revisado por otro integrante.

## 6. Módulos y responsables

| Módulo | HU | Responsable |
|---|---|---|
| auth, usuario, rol, security, dashboard | HU01–HU03, HU16 | Arturo Chaparro |
| vehiculo, documento, repuesto (inventario), alerta | HU04–HU07, HU14 | Yvette Flores |
| mantenimiento (planes, programaciones, reglas) | HU08–HU10 | Genaro Martinez |
| falla, orden (incluye el consumo de repuestos) | HU11–HU13, HU15 | Jonathan Oblitas |

## 7. Definición de terminado

Una tarea está terminada solo si cumple todo esto:
- [ ] Cumple los criterios de aceptación de su HU (ver la skill de negocio).
- [ ] Compila sin advertencias nuevas y pasa todas las pruebas.
- [ ] Tiene pruebas del caso feliz **y** de cada error o regla (400, 401, 403, 404, 422, 423).
- [ ] La cobertura sigue en 95 % o más.
- [ ] Swagger documenta el endpoint con `@Operation`, si es nuevo.
- [ ] El commit sigue el formato de la sección 5.
