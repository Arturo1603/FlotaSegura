package pe.flotasegura.mantenimiento.dto;

import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;

import java.time.LocalDate;

public record ProgramacionMantenimientoResponse(
        Long id,
        Long vehiculoId,
        String vehiculoPlaca,
        Long planId,
        String planNombre,
        Integer ultimoKm,
        LocalDate ultimaFecha,
        Integer proximoKm,
        LocalDate proximaFecha,
        String estado
) {

    public static ProgramacionMantenimientoResponse from(ProgramacionMantenimiento programacion) {
        return new ProgramacionMantenimientoResponse(
                programacion.getId(),
                programacion.getVehiculo().getId(),
                programacion.getVehiculo().getPlaca(),
                programacion.getPlan().getId(),
                programacion.getPlan().getNombre(),
                programacion.getUltimoKm(),
                programacion.getUltimaFecha(),
                programacion.getProximoKm(),
                programacion.getProximaFecha(),
                programacion.getEstado()
        );
    }
}
