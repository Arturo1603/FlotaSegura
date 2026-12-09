package pe.flotasegura.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        @Schema(description = "Vehículos registrados.", example = "6")
        long totalVehiculos,
        @Schema(description = "Órdenes abiertas en el periodo que aún no se cierran ni anulan.", example = "2")
        long ordenesAbiertas,
        @Schema(description = "Alertas generadas en el periodo que siguen sin atender.", example = "3")
        long alertasPendientes,
        @Schema(description = "Fallas reportadas en el periodo que siguen abiertas.", example = "1")
        long fallasAbiertas,
        @Schema(description = "Repuestos con stock por debajo del mínimo.", example = "2")
        long repuestosBajoStock,
        @Schema(description = "Inicio del periodo analizado.", example = "2026-12-01")
        LocalDate desde,
        @Schema(description = "Fin del periodo analizado.", example = "2026-12-08")
        LocalDate hasta,
        @Schema(description = "% del tiempo del periodo en que la flota estuvo fuera del taller; null sin datos.",
                example = "92.5")
        Double disponibilidadFlota,
        @Schema(description = "% de preventivos cumplidos en el periodo (órdenes preventivas cerradas frente a "
                + "programaciones vencidas); null si no hubo preventivos por cumplir.", example = "75.0")
        Double cumplimientoPreventivo,
        @Schema(description = "Costo de las órdenes cerradas en el periodo (S/).", example = "1268.50")
        BigDecimal costoMantenimiento,
        @Schema(description = "Días promedio entre la apertura y el cierre de las órdenes del periodo.", example = "1.5")
        double tiempoPromedioTallerDias,
        @Schema(description = "Órdenes preventivas abiertas en el periodo.", example = "4")
        long ordenesPreventivas,
        @Schema(description = "Órdenes correctivas abiertas en el periodo.", example = "2")
        long ordenesCorrectivas,
        @Schema(description = "Vehículos con mayor costo de mantenimiento por km recorrido en el periodo (máximo 5).")
        List<CostoPorKmVehiculo> topCostoPorKm
) {

    public record CostoPorKmVehiculo(
            @Schema(example = "T3C-215") String placa,
            @Schema(description = "Costo de las órdenes cerradas en el periodo (S/).", example = "980.00")
            BigDecimal costoTotal,
            @Schema(description = "Km recorridos en el periodo.", example = "1200")
            long kmRecorridos,
            @Schema(description = "Costo por km (S/).", example = "0.82")
            BigDecimal costoPorKm,
            @Schema(example = "2") long ordenes
    ) {
    }
}
