package pe.flotasegura.orden.dto;

import pe.flotasegura.orden.model.OrdenTrabajo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrdenTrabajoResponse(
        Long id,
        Long vehiculoId,
        String vehiculoPlaca,
        Long programacionId,
        Long reporteId,
        Long mecanicoId,
        String mecanicoNombre,
        String codigo,
        String tipo,
        String estado,
        Integer kmIngreso,
        BigDecimal costoManoObra,
        BigDecimal costoTotal,
        LocalDateTime fechaApertura,
        LocalDateTime fechaCierre
) {

    public static OrdenTrabajoResponse from(OrdenTrabajo orden) {
        return new OrdenTrabajoResponse(
                orden.getId(),
                orden.getVehiculo().getId(),
                orden.getVehiculo().getPlaca(),
                orden.getProgramacion() == null ? null : orden.getProgramacion().getId(),
                orden.getReporte() == null ? null : orden.getReporte().getId(),
                orden.getMecanico().getId(),
                orden.getMecanico().getNombres(),
                orden.getCodigo(),
                orden.getTipo(),
                orden.getEstado(),
                orden.getKmIngreso(),
                orden.getCostoManoObra(),
                orden.getCostoTotal(),
                orden.getFechaApertura(),
                orden.getFechaCierre()
        );
    }
}
