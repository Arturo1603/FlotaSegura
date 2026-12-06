package pe.flotasegura.orden.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ConsumoRepuestoRequest(
        @Schema(description = "Identificador del repuesto consumido.", example = "1")
        @NotNull
        Long repuestoId,

        @Schema(description = "Cantidad consumida; debe ser mayor que cero.", example = "2")
        @NotNull @Positive
        Integer cantidad
) {
}
