package pe.flotasegura.alerta.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AlertaRequest(
        @Schema(description = "Identificador del vehículo asociado.", example = "1")
        @NotNull
        Long vehiculoId,

        @Schema(description = "Tipo de alerta.", example = "MANTENIMIENTO")
        @NotBlank @Size(max = 30)
        String tipo,

        @Schema(description = "Nivel de alerta.", example = "ALTA")
        @NotBlank @Size(max = 10)
        String nivel,

        @Schema(description = "Mensaje de la alerta.", example = "El vehículo requiere mantenimiento.")
        @NotBlank @Size(max = 255)
        String mensaje
) {
}
