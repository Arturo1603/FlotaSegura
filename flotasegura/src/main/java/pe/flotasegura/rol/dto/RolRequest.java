package pe.flotasegura.rol.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RolRequest(
        @Schema(description = "Nombre único del rol.", example = "ADMINISTRADOR")
        @NotBlank @Size(max = 30)
        String nombre,

        @Schema(description = "Descripción del rol.", example = "Administra todos los módulos del sistema.")
        @Size(max = 150)
        String descripcion
) {
}
