package pe.flotasegura.documento.dto;

import pe.flotasegura.documento.model.DocumentoVehicular;

import java.time.LocalDate;

public record DocumentoVehicularResponse(
        Long id,
        Long vehiculoId,
        String tipo,
        String numero,
        LocalDate fechaEmision,
        LocalDate fechaVencimiento,
        String archivoUrl
) {

    public static DocumentoVehicularResponse from(DocumentoVehicular documento) {
        return new DocumentoVehicularResponse(
                documento.getId(),
                documento.getVehiculo().getId(),
                documento.getTipo(),
                documento.getNumero(),
                documento.getFechaEmision(),
                documento.getFechaVencimiento(),
                documento.getArchivoUrl()
        );
    }
}
