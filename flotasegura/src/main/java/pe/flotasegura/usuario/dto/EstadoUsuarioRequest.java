package pe.flotasegura.usuario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** HU02: activar o desactivar un usuario. */
public record EstadoUsuarioRequest(
        @Schema(description = "true para activar, false para desactivar.", example = "false")
        @NotNull
        Boolean activo
) {
}
