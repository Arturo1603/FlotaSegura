package pe.flotasegura.vehiculo.dto;

import pe.flotasegura.vehiculo.model.Vehiculo;

public record VehiculoResponse(
        Long id,
        String placa,
        String marca,
        String modelo,
        Integer anio,
        String tipo,
        Integer kmActual,
        String estado,
        Long conductorId,
        String conductorNombre
) {

    public static VehiculoResponse from(Vehiculo vehiculo) {
        Long conductorId = null;
        String conductorNombre = null;
        if (vehiculo.getConductor() != null) {
            conductorId = vehiculo.getConductor().getId();
            conductorNombre = vehiculo.getConductor().getNombres();
        }
        return new VehiculoResponse(
                vehiculo.getId(),
                vehiculo.getPlaca(),
                vehiculo.getMarca(),
                vehiculo.getModelo(),
                vehiculo.getAnio(),
                vehiculo.getTipo(),
                vehiculo.getKmActual(),
                vehiculo.getEstado(),
                conductorId,
                conductorNombre
        );
    }
}
