package pe.flotasegura.repuesto.repository;

import pe.flotasegura.repuesto.model.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    List<MovimientoInventario> findByRepuestoIdOrderByFechaDesc(Long repuestoId);
}
