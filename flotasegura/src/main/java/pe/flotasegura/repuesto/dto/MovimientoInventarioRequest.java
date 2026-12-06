package pe.flotasegura.repuesto.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MovimientoInventarioRequest(
        @Schema(description = "Identificador del usuario que registra el movimiento.", example = "1")
        @NotNull
        Long usuarioId,

        @Schema(description = "Tipo de movimiento: ENTRADA o SALIDA.", example = "ENTRADA")
        @NotBlank @Size(max = 10)
        String tipo,

        @Schema(description = "Cantidad movida; debe ser mayor que cero.", example = "10")
        @NotNull @Positive
        Integer cantidad,

        @Schema(description = "Motivo del movimiento.", example = "Compra de stock")
        @Size(max = 150)
        String motivo
) {
}
