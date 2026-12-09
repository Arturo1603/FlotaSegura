package pe.flotasegura.documento.repository;

import pe.flotasegura.documento.model.DocumentoVehicular;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

public interface DocumentoVehicularRepository extends JpaRepository<DocumentoVehicular, Long> {

    List<DocumentoVehicular> findByVehiculoId(Long vehiculoId);

    Optional<DocumentoVehicular> findByIdAndVehiculoId(Long id, Long vehiculoId);

    List<DocumentoVehicular> findByFechaVencimientoLessThanEqual(LocalDate fecha);
}
