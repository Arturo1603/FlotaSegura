package pe.flotasegura.falla.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReporteFallaRequest(
        @Schema(description = "Identificador del vehículo con la falla.", example = "1")
        @NotNull
        Long vehiculoId,

        @Schema(description = "Identificador del conductor que reporta.", example = "1")
        @NotNull
        Long conductorId,

        @Schema(description = "Descripción de la falla.", example = "Ruido en el motor al acelerar.")
        @NotBlank @Size(min = 10, max = 500)
        String descripcion,

        @Schema(description = "Severidad de la falla.", example = "ALTA")
        @NotBlank @Size(max = 10)
        String severidad,

        @Schema(description = "URL de una foto de la falla.", example = "https://storage.flotasegura.com/falla.jpg")
        @Size(max = 255)
        String fotoUrl,

        @Schema(description = "Estado del reporte; por defecto ABIERTO.", example = "ABIERTO")
        @Size(max = 20)
        String estado
) {
}
