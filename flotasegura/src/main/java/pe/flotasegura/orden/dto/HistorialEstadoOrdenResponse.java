package pe.flotasegura.orden.dto;

import pe.flotasegura.orden.model.HistorialEstadoOrden;

import java.time.LocalDateTime;

public record HistorialEstadoOrdenResponse(
        Long id,
        Long ordenId,
        Long usuarioId,
        String usuarioNombre,
        String estadoAnterior,
        String estadoNuevo,
        String comentario,
        LocalDateTime fecha
) {

    public static HistorialEstadoOrdenResponse from(HistorialEstadoOrden historial) {
        return new HistorialEstadoOrdenResponse(
                historial.getId(),
                historial.getOrden().getId(),
                historial.getUsuario().getId(),
                historial.getUsuario().getNombres(),
                historial.getEstadoAnterior(),
                historial.getEstadoNuevo(),
                historial.getComentario(),
                historial.getFecha()
        );
    }
}
