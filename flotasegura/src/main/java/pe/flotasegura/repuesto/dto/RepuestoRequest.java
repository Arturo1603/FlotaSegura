package pe.flotasegura.repuesto.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RepuestoRequest(
        @Schema(description = "Código único del repuesto.", example = "FIL-001")
        @NotBlank @Size(max = 20)
        String codigo,

        @Schema(description = "Nombre del repuesto.", example = "Filtro de aceite")
        @NotBlank @Size(max = 100)
        String nombre,

        @Schema(description = "Unidad de medida.", example = "UND")
        @Size(max = 10)
        String unidadMedida,

        @Schema(description = "Stock actual; no puede ser negativo.", example = "20")
        @NotNull @PositiveOrZero
        Integer stockActual,

        @Schema(description = "Stock mínimo; no puede ser negativo.", example = "5")
        @NotNull @PositiveOrZero
        Integer stockMinimo,

        @Schema(description = "Costo unitario.", example = "35.50")
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2)
        BigDecimal costoUnitario
) {
}
