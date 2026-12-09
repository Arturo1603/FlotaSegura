package pe.flotasegura.repuesto.dto;

import pe.flotasegura.repuesto.model.Repuesto;

import java.math.BigDecimal;

public record RepuestoResponse(
        Long id,
        String codigo,
        String nombre,
        String unidadMedida,
        Integer stockActual,
        Integer stockMinimo,
        BigDecimal costoUnitario,
        boolean stockBajo
) {

    public static RepuestoResponse from(Repuesto repuesto) {
        return new RepuestoResponse(
                repuesto.getId(),
                repuesto.getCodigo(),
                repuesto.getNombre(),
                repuesto.getUnidadMedida(),
                repuesto.getStockActual(),
                repuesto.getStockMinimo(),
                repuesto.getCostoUnitario(),
                repuesto.getStockActual() < repuesto.getStockMinimo()
        );
    }
}