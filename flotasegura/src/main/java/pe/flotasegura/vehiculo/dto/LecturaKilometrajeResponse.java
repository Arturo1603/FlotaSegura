package pe.flotasegura.vehiculo.dto;

import pe.flotasegura.vehiculo.model.LecturaKilometraje;

import java.time.LocalDateTime;

public record LecturaKilometrajeResponse(
        Long id,
        Long vehiculoId,
        Long usuarioId,
        Integer kilometraje,
        LocalDateTime fechaLectura
) {

    public static LecturaKilometrajeResponse from(LecturaKilometraje lectura) {
        return new LecturaKilometrajeResponse(
                lectura.getId(),
                lectura.getVehiculo().getId(),
                lectura.getUsuario().getId(),
                lectura.getKilometraje(),
                lectura.getFechaLectura()
        );
    }
}
