package pe.flotasegura.mantenimiento.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;

import java.util.List;

public interface PlanMantenimientoRepository extends JpaRepository<PlanMantenimiento, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Query("""
            SELECT p FROM PlanMantenimiento p
            WHERE p.activo = true
              AND (p.tipoVehiculo IS NULL OR p.tipoVehiculo = '' OR UPPER(p.tipoVehiculo) = UPPER(:tipo))
            """)
    List<PlanMantenimiento> findActivosParaTipoVehiculo(@Param("tipo") String tipo);
}
