package pe.flotasegura.vehiculo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record AsignarRutaRequest(
        @Schema(description = "Identificador del conductor asignado a la ruta.", example = "5")
        @NotNull
        Long conductorId
) {
}
