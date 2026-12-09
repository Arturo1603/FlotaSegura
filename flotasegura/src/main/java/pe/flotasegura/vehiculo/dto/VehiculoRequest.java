package pe.flotasegura.vehiculo.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.Year;

public record VehiculoRequest(
        @Schema(description = "Identificador del conductor asignado; puede ser nulo.", example = "1")
        Long conductorId,

        @Schema(description = "Placa única del vehículo.", example = "ABC-123")
        @NotBlank @Size(max = 10)
        String placa,

        @Schema(description = "Marca del vehículo.", example = "Toyota")
        @NotBlank @Size(max = 40)
        String marca,

        @Schema(description = "Modelo del vehículo.", example = "Hilux")
        @NotBlank @Size(max = 40)
        String modelo,

        @Schema(description = "Año de fabricación.", example = "2020")
        Integer anio,

        @Schema(description = "Tipo de vehículo.", example = "CAMIONETA")
        @NotBlank @Size(max = 20)
        String tipo,

        @Schema(description = "Kilometraje actual; no puede ser negativo.", example = "15000")
        @NotNull @PositiveOrZero
        Integer kmActual,

        @Schema(description = "Estado del vehículo; por defecto ACTIVO.", example = "ACTIVO")
        @Size(max = 20)
        String estado
) {
        @JsonIgnore
        @AssertTrue(message = "El año de fabricación no puede ser mayor al año actual.")
        public boolean isAnioValido() {
                return anio == null || anio <= Year.now().getValue();
        }
}
