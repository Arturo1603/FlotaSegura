package pe.flotasegura.documento.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public record DocumentoVehicularRequest(
        @Schema(description = "Tipo de documento.", example = "SOAT")
        @NotBlank @Size(max = 30)
        String tipo,

        @Schema(description = "Número del documento.", example = "12345678")
        @NotBlank @Size(max = 40)
        String numero,

        @Schema(description = "Fecha de emisión.", example = "2026-01-15")
        @NotNull
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate fechaEmision,

        @Schema(description = "Fecha de vencimiento.", example = "2027-01-15")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate fechaVencimiento,

        @Schema(description = "Archivo PDF, JPG o PNG de máximo 5 MB.",
                type = "string", format = "binary")
        @NotNull
        MultipartFile archivo
) {
}