package pe.flotasegura.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CambioPasswordRequest(
        @Schema(description = "Identificador del usuario.", example = "1")
        @NotNull
        Long usuarioId,

        @Schema(description = "Contraseña actual del usuario.", example = "FlotaSegura2026")
        @NotBlank
        String passwordActual,

        @Schema(description = "Nueva contraseña; mínimo 8 caracteres, al menos una letra y un dígito.", example = "NuevaClave2026")
        @NotBlank @Size(min = 8, max = 255)
        @Pattern(
                regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                message = "La nueva contraseña debe contener al menos una letra y un dígito."
        )
        String passwordNueva
) {
}
