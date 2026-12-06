package pe.flotasegura.mantenimiento.dto;

import pe.flotasegura.mantenimiento.model.PlanMantenimiento;

public record PlanMantenimientoResponse(
        Long id,
        String nombre,
        String tipoVehiculo,
        Integer intervaloKm,
        Integer intervaloDias,
        Integer toleranciaKm,
        Boolean activo
) {

    public static PlanMantenimientoResponse from(PlanMantenimiento plan) {
        return new PlanMantenimientoResponse(
                plan.getId(),
                plan.getNombre(),
                plan.getTipoVehiculo(),
                plan.getIntervaloKm(),
                plan.getIntervaloDias(),
                plan.getToleranciaKm(),
                plan.getActivo()
        );
    }
}
