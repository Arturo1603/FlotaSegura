package pe.flotasegura.orden.repository;

import pe.flotasegura.orden.model.DetalleOrdenRepuesto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetalleOrdenRepuestoRepository extends JpaRepository<DetalleOrdenRepuesto, Long> {

    List<DetalleOrdenRepuesto> findByOrdenId(Long ordenId);
}
