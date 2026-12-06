package pe.flotasegura.falla.repository;

import pe.flotasegura.falla.model.ReporteFalla;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReporteFallaRepository extends JpaRepository<ReporteFalla, Long> {

    List<ReporteFalla> findByEstado(String estado);

    List<ReporteFalla> findByVehiculoId(Long vehiculoId);

    long countByEstado(String estado);
}
