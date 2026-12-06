package pe.flotasegura.alerta.dto;

import pe.flotasegura.alerta.model.Alerta;

import java.time.LocalDateTime;

public record AlertaResponse(
        Long id,
        Long vehiculoId,
        String vehiculoPlaca,
        String tipo,
        String nivel,
        String mensaje,
        LocalDateTime fechaGeneracion,
        Boolean atendida
) {

    public static AlertaResponse from(Alerta alerta) {
        return new AlertaResponse(
                alerta.getId(),
                alerta.getVehiculo().getId(),
                alerta.getVehiculo().getPlaca(),
                alerta.getTipo(),
                alerta.getNivel(),
                alerta.getMensaje(),
                alerta.getFechaGeneracion(),
                alerta.getAtendida()
        );
    }
}
