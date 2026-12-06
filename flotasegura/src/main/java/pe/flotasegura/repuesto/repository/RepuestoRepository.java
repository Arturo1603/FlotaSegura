package pe.flotasegura.repuesto.repository;

import pe.flotasegura.repuesto.model.Repuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @Query("select count(r) from Repuesto r where r.stockActual < r.stockMinimo")
    long countBajoStock();
}
