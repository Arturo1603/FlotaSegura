package pe.flotasegura.mantenimiento.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record PlanMantenimientoRequest(
        @Schema(description = "Nombre del plan de mantenimiento.", example = "Cambio de aceite")
        @NotBlank @Size(max = 80)
        String nombre,

        @Schema(description = "Tipo de vehículo al que aplica el plan.", example = "CAMIONETA")
        @Size(max = 20)
        String tipoVehiculo,

        @Schema(description = "Intervalo en kilómetros entre mantenimientos.", example = "5000")
        @PositiveOrZero
        Integer intervaloKm,

        @Schema(description = "Intervalo en días entre mantenimientos.", example = "180")
        @PositiveOrZero
        Integer intervaloDias,

        @Schema(description = "Tolerancia en kilómetros.", example = "500")
        @PositiveOrZero
        Integer toleranciaKm,

        @Schema(description = "Indica si el plan está activo; por defecto true.", example = "true")
        Boolean activo
) {
}
