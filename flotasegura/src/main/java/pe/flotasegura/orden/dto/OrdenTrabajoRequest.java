package pe.flotasegura.orden.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OrdenTrabajoRequest(
        @Schema(description = "Identificador del vehículo.", example = "1")
        @NotNull
        Long vehiculoId,

        @Schema(description = "Identificador de la programación de mantenimiento; puede ser nulo.", example = "1")
        Long programacionId,

        @Schema(description = "Identificador del reporte de falla; puede ser nulo.", example = "1")
        Long reporteId,

        @Schema(description = "Identificador del mecánico asignado.", example = "1")
        @NotNull
        Long mecanicoId,

        @Schema(description = "Código único de la orden; si se omite se genera automáticamente.", example = "OT-2026-0001")
        @Size(max = 15)
        String codigo,

        @Schema(description = "Tipo de orden.", example = "PREVENTIVO")
        @NotBlank @Size(max = 12)
        String tipo,

        @Schema(description = "Estado de la orden; por defecto ABIERTA.", example = "ABIERTA")
        @Size(max = 15)
        String estado,

        @Schema(description = "Kilometraje de ingreso.", example = "15000")
        Integer kmIngreso,

        @Schema(description = "Costo de mano de obra.", example = "120.00")
        @PositiveOrZero @Digits(integer = 8, fraction = 2)
        BigDecimal costoManoObra
) {
}
