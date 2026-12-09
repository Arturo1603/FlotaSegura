package pe.flotasegura.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        @Schema(description = "Vehículos registrados.", example = "6")
        long totalVehiculos,
        @Schema(description = "Órdenes de trabajo en estado ABIERTA.", example = "2")
        long ordenesAbiertas,
        @Schema(description = "Alertas sin atender.", example = "3")
        long alertasPendientes,
        @Schema(description = "Reportes de falla abiertos.", example = "1")
        long fallasAbiertas,
        @Schema(description = "Repuestos con stock por debajo del mínimo.", example = "2")
        long repuestosBajoStock,
        @Schema(description = "Inicio del periodo analizado.", example = "2026-12-01")
        LocalDate desde,
        @Schema(description = "Fin del periodo analizado.", example = "2026-12-08")
        LocalDate hasta,
        @Schema(description = "% de vehículos operativos (ACTIVO) sobre la flota no inactiva.", example = "80.0")
        double disponibilidadFlota,
        @Schema(description = "% de programaciones de mantenimiento no vencidas.", example = "75.0")
        double cumplimientoPreventivo,
        @Schema(description = "Costo de las órdenes cerradas en el periodo (S/).", example = "1268.50")
        BigDecimal costoMantenimiento,
        @Schema(description = "Días promedio entre la apertura y el cierre de las órdenes del periodo.", example = "1.5")
        double tiempoPromedioTallerDias,
        @Schema(description = "Órdenes preventivas abiertas en el periodo.", example = "4")
        long ordenesPreventivas,
        @Schema(description = "Órdenes correctivas abiertas en el periodo.", example = "2")
        long ordenesCorrectivas,
        @Schema(description = "Vehículos con mayor costo de mantenimiento en el periodo (máximo 5).")
        List<CostoVehiculo> topCostoVehiculos
) {

    public record CostoVehiculo(
            @Schema(example = "T3C-215") String placa,
            @Schema(example = "980.00") BigDecimal costoTotal,
            @Schema(example = "2") long ordenes
    ) {
    }
}
