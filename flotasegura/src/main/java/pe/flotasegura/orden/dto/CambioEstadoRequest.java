package pe.flotasegura.orden.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CambioEstadoRequest(
        @Schema(description = "Nuevo estado de la orden.", example = "CERRADA")
        @NotBlank @Size(max = 15)
        String estado,

        @Schema(description = "Identificador del usuario que realiza el cambio.", example = "1")
        @NotNull
        Long usuarioId,

        @Schema(description = "Comentario del cambio de estado.", example = "Trabajo finalizado.")
        @Size(max = 255)
        String comentario
) {
}
