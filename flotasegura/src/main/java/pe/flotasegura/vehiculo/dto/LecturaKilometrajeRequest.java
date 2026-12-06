package pe.flotasegura.vehiculo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record LecturaKilometrajeRequest(
        @Schema(description = "Identificador del usuario que registra la lectura.", example = "1")
        @NotNull
        Long usuarioId,

        @Schema(description = "Kilometraje leído; no puede ser negativo.", example = "15250")
        @NotNull @PositiveOrZero
        Integer kilometraje
) {
}
