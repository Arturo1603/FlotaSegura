package pe.flotasegura.mantenimiento.repository;

import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProgramacionMantenimientoRepository extends JpaRepository<ProgramacionMantenimiento, Long> {

    List<ProgramacionMantenimiento> findByVehiculoId(Long vehiculoId);
}
