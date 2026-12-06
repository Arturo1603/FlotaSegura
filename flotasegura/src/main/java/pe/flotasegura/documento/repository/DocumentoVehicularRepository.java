package pe.flotasegura.documento.repository;

import pe.flotasegura.documento.model.DocumentoVehicular;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentoVehicularRepository extends JpaRepository<DocumentoVehicular, Long> {

    List<DocumentoVehicular> findByVehiculoId(Long vehiculoId);
}
