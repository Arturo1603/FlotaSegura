package pe.flotasegura.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RestablecerPasswordRequest(
        @Schema(description = "Token recibido en el enlace de recuperación.")
        @NotBlank
        String token,
        @Schema(description = "Nueva contraseña; mínimo 8 caracteres, al menos una letra y un dígito.", example = "NuevaClave2026")
        @NotBlank @Size(min = 8, max = 255)
        @Pattern(
                regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                message = "La nueva contraseña debe contener al menos una letra y un dígito."
        )
        String passwordNueva
) {
}
