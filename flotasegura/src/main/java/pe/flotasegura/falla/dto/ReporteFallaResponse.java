package pe.flotasegura.falla.dto;

import pe.flotasegura.falla.model.ReporteFalla;

import java.time.LocalDateTime;

public record ReporteFallaResponse(
        Long id,
        Long vehiculoId,
        String vehiculoPlaca,
        Long conductorId,
        String conductorNombre,
        String descripcion,
        String severidad,
        String fotoUrl,
        LocalDateTime fechaReporte,
        String estado
) {

    public static ReporteFallaResponse from(ReporteFalla reporte) {
        return new ReporteFallaResponse(
                reporte.getId(),
                reporte.getVehiculo().getId(),
                reporte.getVehiculo().getPlaca(),
                reporte.getConductor().getId(),
                reporte.getConductor().getNombres(),
                reporte.getDescripcion(),
                reporte.getSeveridad(),
                reporte.getFotoUrl(),
                reporte.getFechaReporte(),
                reporte.getEstado()
        );
    }
}
