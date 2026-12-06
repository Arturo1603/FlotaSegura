package pe.flotasegura.usuario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @Schema(description = "Identificador del rol asignado.", example = "1")
        @NotNull
        Long rolId,

        @Schema(description = "Nombres del usuario.", example = "Juan Carlos")
        @NotBlank @Size(max = 80)
        String nombres,

        @Schema(description = "Apellidos del usuario.", example = "Pérez Gómez")
        @NotBlank @Size(max = 80)
        String apellidos,

        @Schema(description = "Correo electrónico único del usuario.", example = "juan.perez@flotasegura.com")
        @NotBlank @Email @Size(max = 120)
        String email,

        @Schema(description = "Contraseña del usuario.", example = "Secreta123")
        @NotBlank @Size(max = 255)
        String password,

        @Schema(description = "Número de licencia de conducir.", example = "Q12345678")
        @Size(max = 20)
        String nroLicencia,

        @Schema(description = "Indica si el usuario está activo; por defecto true.", example = "true")
        Boolean activo
) {
}
