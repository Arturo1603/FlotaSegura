package pe.flotasegura.orden.repository;

import pe.flotasegura.orden.model.OrdenTrabajo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    boolean existsByCodigo(String codigo);

    long countByCodigoStartingWith(String prefijo);

    List<OrdenTrabajo> findByVehiculoId(Long vehiculoId);

    long countByEstado(String estado);
}
