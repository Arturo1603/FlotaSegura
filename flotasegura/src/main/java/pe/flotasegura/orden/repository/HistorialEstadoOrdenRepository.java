package pe.flotasegura.orden.repository;

import pe.flotasegura.orden.model.HistorialEstadoOrden;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialEstadoOrdenRepository extends JpaRepository<HistorialEstadoOrden, Long> {

    List<HistorialEstadoOrden> findByOrdenIdOrderByFechaAsc(Long ordenId);
}
