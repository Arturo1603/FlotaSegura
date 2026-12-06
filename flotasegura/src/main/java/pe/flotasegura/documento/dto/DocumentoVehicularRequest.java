package pe.flotasegura.documento.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DocumentoVehicularRequest(
        @Schema(description = "Tipo de documento.", example = "SOAT")
        @NotBlank @Size(max = 30)
        String tipo,

        @Schema(description = "Número del documento.", example = "12345678")
        @Size(max = 40)
        String numero,

        @Schema(description = "Fecha de emisión.", example = "2024-01-15")
        LocalDate fechaEmision,

        @Schema(description = "Fecha de vencimiento.", example = "2025-01-15")
        LocalDate fechaVencimiento,

        @Schema(description = "URL del archivo adjunto.", example = "https://storage.flotasegura.com/soat-123.pdf")
        @Size(max = 255)
        String archivoUrl
) {
}
