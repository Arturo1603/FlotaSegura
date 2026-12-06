package pe.flotasegura.repuesto.dto;

import pe.flotasegura.repuesto.model.MovimientoInventario;

import java.time.LocalDateTime;

public record MovimientoInventarioResponse(
        Long id,
        Long repuestoId,
        String repuestoNombre,
        Long usuarioId,
        String usuarioNombre,
        String tipo,
        Integer cantidad,
        String motivo,
        LocalDateTime fecha,
        Integer saldo
) {

    public static MovimientoInventarioResponse from(MovimientoInventario movimiento) {
        return from(movimiento, null);
    }

    public static MovimientoInventarioResponse from(MovimientoInventario movimiento, Integer saldo) {
        return new MovimientoInventarioResponse(
                movimiento.getId(),
                movimiento.getRepuesto().getId(),
                movimiento.getRepuesto().getNombre(),
                movimiento.getUsuario().getId(),
                movimiento.getUsuario().getNombres(),
                movimiento.getTipo(),
                movimiento.getCantidad(),
                movimiento.getMotivo(),
                movimiento.getFecha(),
                saldo
        );
    }
}
