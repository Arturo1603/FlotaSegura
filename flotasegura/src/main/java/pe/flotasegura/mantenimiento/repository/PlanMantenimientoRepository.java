package pe.flotasegura.mantenimiento.repository;

import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanMantenimientoRepository extends JpaRepository<PlanMantenimiento, Long> {
}
