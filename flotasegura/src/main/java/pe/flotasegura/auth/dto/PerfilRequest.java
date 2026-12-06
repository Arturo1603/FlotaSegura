package pe.flotasegura.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PerfilRequest(
        @Schema(description = "Identificador del usuario.", example = "1")
        @NotNull
        Long usuarioId,

        @Schema(description = "Nombres del usuario.", example = "Rosa Elena")
        @NotBlank @Size(max = 80)
        String nombres,

        @Schema(description = "Apellidos del usuario.", example = "Vargas Cárdenas")
        @NotBlank @Size(max = 80)
        String apellidos,

        @Schema(description = "Correo electrónico del usuario.", example = "rosa.vargas@flotasegura.pe")
        @NotBlank @Email @Size(max = 120)
        String email,

        @Schema(description = "Número de licencia de conducir.", example = "Q-45879213")
        @Size(max = 20)
        String nroLicencia
) {
}
