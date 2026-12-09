package pe.flotasegura.vehiculo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record LecturaKilometrajeRequest(
        @Schema(description = "Kilometraje leído; no puede ser negativo.", example = "85000")
        @NotNull @PositiveOrZero
        Integer kilometraje
) {
}
