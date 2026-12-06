package pe.flotasegura.documento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.repository.DocumentoVehicularRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DocumentoVehicularService {

    private final DocumentoVehicularRepository documentoVehicularRepository;
    private final VehiculoRepository vehiculoRepository;

    public DocumentoVehicularService(DocumentoVehicularRepository documentoVehicularRepository,
                                     VehiculoRepository vehiculoRepository) {
        this.documentoVehicularRepository = documentoVehicularRepository;
        this.vehiculoRepository = vehiculoRepository;
    }

    @Transactional(readOnly = true)
    public List<DocumentoVehicular> listarPorVehiculo(Long vehiculoId) {
        buscarVehiculo(vehiculoId);
        return documentoVehicularRepository.findByVehiculoId(vehiculoId);
    }

    @Transactional
    public DocumentoVehicular registrar(Long vehiculoId, DocumentoVehicularRequest request) {
        Vehiculo vehiculo = buscarVehiculo(vehiculoId);
        DocumentoVehicular documento = new DocumentoVehicular(
                vehiculo,
                request.tipo(),
                request.numero(),
                request.fechaEmision(),
                request.fechaVencimiento(),
                request.archivoUrl()
        );
        return documentoVehicularRepository.save(documento);
    }

    private Vehiculo buscarVehiculo(Long vehiculoId) {
        return vehiculoRepository.findById(vehiculoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + vehiculoId + "."));
    }
}
