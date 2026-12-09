---
name: flotasegura-negocio
description: Reglas de negocio, estados, umbrales e historias de usuario (HU01–HU16) de FlotaSegura. Úsala antes de tocar vehículos, kilometraje, mantenimiento, alertas, documentos, fallas, órdenes de trabajo o repuestos.
---

# Reglas de negocio de FlotaSegura

## Problema que resuelve

Las pymes con flotas de 15 a 80 vehículos controlan el mantenimiento en Excel o de memoria. Por eso los servicios se pasan de fecha, los vehículos se malogran en ruta, el SOAT y la revisión técnica (CITV) vencen y terminan en multas (S/ 2 750 por CITV vencido), y nadie sabe cuánto cuesta mantener cada unidad. **Objetivo:** que el mantenimiento se calcule, se alerte y se controle solo, sin depender de que alguien se acuerde.

## Actores y permisos

| Rol (texto exacto, con tilde) | Qué hace |
|---|---|
| `Administrador` | Todo. Es el único que crea, edita o elimina usuarios y roles |
| `Jefe de Flota` | Vehículos, documentos, planes, programaciones, órdenes, repuestos, alertas y dashboard |
| `Mecánico` | Sus órdenes de trabajo, el consumo de repuestos y las alertas |
| `Conductor` | Registrar el kilometraje de su vehículo, reportar fallas y ver sus reportes |

## Estados (usa exactamente estos valores)

| Entidad | Estados | Transiciones |
|---|---|---|
| Vehículo | `ACTIVO`, `EN_TALLER`, `BLOQUEADO`, `INACTIVO` | Una OT en `EN_PROCESO` lo pasa a `EN_TALLER`. Al cerrar la OT vuelve a `ACTIVO`. Si supera la tolerancia de km pasa a `BLOQUEADO`, y vuelve a `ACTIVO` cuando deja de superarla |
| Programación de mantenimiento | `PENDIENTE` (al día), `PROXIMO`, `VENCIDO` | **La calcula el backend**, nunca el usuario |
| Orden de trabajo (OT) | `ABIERTA`, `EN_PROCESO`, `CERRADA`, `ANULADA` | `ABIERTA → EN_PROCESO → CERRADA` y `ABIERTA → ANULADA`. `CERRADA` y `ANULADA` son finales |
| Reporte de falla | `ABIERTO`, `ATENDIDO` | Pasa a `ATENDIDO` cuando se cierra su OT |
| Severidad de falla | `ALTA`, `MEDIA`, `BAJA` | Cualquier otro valor da 422 |
| Tipo de OT | `PREVENTIVA`, `CORRECTIVA` | El backend también acepta `PREVENTIVO` y `CORRECTIVO` |
| Alerta: nivel | `ALTA`, `MEDIA` | |
| Alerta: tipo | `MANTENIMIENTO_PROXIMO`, `MANTENIMIENTO_VENCIDO`, `VEHICULO_BLOQUEADO`, `DOCUMENTO_POR_VENCER`, `DOCUMENTO_VENCIDO`, `FALLA_SEVERIDAD_ALTA` | |

La fuente única de las transiciones es `ReglasMantenimiento.transicionValida`. El frontend tiene una copia en `TRANSICIONES_ORDEN`, y **si cambias una, cambia la otra**.

## Reglas por historia de usuario

| HU | Regla (la hace cumplir el backend) | Error |
|---|---|---|
| HU01 | Login con correo y contraseña BCrypt. Mismo mensaje si falla el correo o la contraseña. Después de 3 fallos seguidos, la cuenta se bloquea 15 minutos | 401 / 423 |
| HU02 | Correo único. Un usuario inactivo no puede iniciar sesión. Solo el Administrador gestiona usuarios y roles | 422 / 403 |
| HU03 | Enlace de recuperación con un token de un solo uso, válido 30 minutos. La respuesta es la misma exista o no el correo. La nueva contraseña tiene 8 caracteres o más, con letras y números | 422 / 400 |
| HU04 | Placa única. El año no puede ser futuro y el km no puede ser negativo | 422 / 400 |
| HU05 | **El kilometraje no puede retroceder.** Al registrarlo, se recalcula el mantenimiento del vehículo (HU09 y HU10) | 422 |
| HU06 | La fecha de vencimiento debe ser posterior a la de emisión | 422 |
| HU07 | Tarea diaria (`flotasegura.alertas.cron`, 6:00 a. m.): un documento que vence en **30 días o menos** genera una alerta MEDIA, y uno vencido, una ALTA. **Sin duplicados:** no se crea una alerta si ya existe otra igual sin atender. `POST /api/v1/alertas/generar` la ejecuta en el momento | |
| HU08 | Un plan tiene `intervaloKm` y/o `intervaloDias`, y `toleranciaKm` | 400 |
| HU09 | `proximoKm = ultimoKm + intervaloKm` y `proximaFecha = ultimaFecha + intervaloDias`. **Manda lo que ocurra primero.** Si faltan **1 000 km o menos**, o **15 días o menos**, está `PROXIMO`. Si llegó o pasó el km, o pasó la fecha, está `VENCIDO` | |
| HU10 | Si `kmActual > proximoKm + toleranciaKm`, el vehículo queda `BLOQUEADO`, salvo que esté `EN_TALLER` | |
| HU11 | La descripción tiene 10 caracteres o más. Una falla **ALTA** genera una alerta y una **OT correctiva ABIERTA automática**, asignada al primer mecánico activo. Si no hay mecánicos, solo se genera la alerta | 400 / 422 |
| HU12 | Solo se permiten las transiciones de la tabla de estados. Cada cambio queda en `historial_estado_orden` (usuario, fecha, estado anterior y nuevo, y comentario). Al **cerrar** una OT preventiva, su programación se reinicia: `ultimoKm` = km de ingreso y `ultimaFecha` = hoy | 422 |
| HU13 | El historial por vehículo muestra las OT con su costo | |
| HU14 | Una salida mayor al stock se rechaza. Cada entrada o salida queda en `movimiento_inventario` (kardex) | 422 |
| HU15 | Consumir un repuesto en una OT descuenta el stock, registra la salida y recalcula `costoTotal = manoObra + Σ subtotales`. No se puede hacer en una OT `CERRADA` o `ANULADA` | 422 |
| HU16 | Dashboard con vehículos, OT abiertas, alertas pendientes, fallas abiertas y repuestos bajo stock | |

## Dónde está cada regla

- **Lógica pura y umbrales:** `mantenimiento/service/ReglasMantenimiento.java` (`UMBRAL_KM_PROXIMO = 1000`, `UMBRAL_DIAS_PROXIMO = 15`, `UMBRAL_DIAS_DOCUMENTO = 30`).
- **Recalcular el estado, el bloqueo y las alertas:** `EstadoMantenimientoService.recalcularVehiculo(vehiculo)`. **Llámalo siempre que cambie el km, una programación o se cierre una OT.**
- **Crear alertas:** solo con `EstadoMantenimientoService.generarAlerta(...)`, que evita duplicados y recorta el mensaje a 255 caracteres.
- **Tarea diaria:** `alerta/service/AlertaScheduler`.

## Cómo agregar o cambiar una regla

1. Si es una decisión pura (umbral, cálculo o transición), agrégala a `ReglasMantenimiento`, con su prueba parametrizada de casos límite.
2. Llámala desde el servicio del módulo y lanza `ReglaNegocioException` con un mensaje en español para el usuario.
3. Si genera un aviso, usa `generarAlerta` con un `tipo` de la tabla. Si agregas un tipo nuevo, documéntalo aquí (máximo 30 caracteres).
4. Refleja la validación en el formulario Angular solo para la experiencia de usuario. El backend sigue siendo la autoridad.
5. Actualiza esta skill si cambia un umbral, un estado o una transición.

## Fuera de alcance (no lo implementes sin acordarlo)

GPS en tiempo real, telemetría, varias empresas en un mismo sistema, facturación electrónica y app móvil nativa.
