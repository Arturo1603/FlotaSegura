package pe.flotasegura.mantenimiento.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProgramacionMantenimientoRequest(
        @Schema(description = "Identificador del vehículo.", example = "1")
        @NotNull
        Long vehiculoId,

        @Schema(description = "Identificador del plan de mantenimiento.", example = "1")
        @NotNull
        Long planId,

        @Schema(description = "Último kilometraje registrado.", example = "15000")
        Integer ultimoKm,

        @Schema(description = "Fecha del último mantenimiento.", example = "2024-06-01")
        LocalDate ultimaFecha,

        @Schema(description = "Próximo kilometraje; si es nulo se calcula con el intervalo del plan.", example = "20000")
        Integer proximoKm,

        @Schema(description = "Próxima fecha; si es nula se calcula con el intervalo del plan.", example = "2024-12-01")
        LocalDate proximaFecha,

        @Schema(description = "Estado de la programación; por defecto PENDIENTE.", example = "PENDIENTE")
        @Size(max = 20)
        String estado
) {
}
