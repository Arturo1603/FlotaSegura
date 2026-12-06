package pe.flotasegura.orden.dto;

import pe.flotasegura.orden.model.DetalleOrdenRepuesto;

import java.math.BigDecimal;

public record DetalleOrdenRepuestoResponse(
        Long id,
        Long ordenId,
        Long repuestoId,
        String repuestoNombre,
        Integer cantidad,
        BigDecimal costoUnitario,
        BigDecimal subtotal
) {

    public static DetalleOrdenRepuestoResponse from(DetalleOrdenRepuesto detalle) {
        return new DetalleOrdenRepuestoResponse(
                detalle.getId(),
                detalle.getOrden().getId(),
                detalle.getRepuesto().getId(),
                detalle.getRepuesto().getNombre(),
                detalle.getCantidad(),
                detalle.getCostoUnitario(),
                detalle.getSubtotal()
        );
    }
}
