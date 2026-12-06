package pe.flotasegura.dashboard.dto;

public record DashboardResponse(
        long totalVehiculos,
        long ordenesAbiertas,
        long alertasPendientes,
        long fallasAbiertas,
        long repuestosBajoStock
) {
}
