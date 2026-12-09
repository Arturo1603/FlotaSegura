package pe.flotasegura.vehiculo.repository;

import pe.flotasegura.vehiculo.model.Vehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    boolean existsByPlacaIgnoreCase(String placa);

    boolean existsByPlacaIgnoreCaseAndIdNot(String placa, Long id);

    List<Vehiculo> findByTipoIgnoreCase(String tipo);

    List<Vehiculo> findByEstadoIgnoreCase(String estado);

    List<Vehiculo> findByTipoIgnoreCaseAndEstadoIgnoreCase(
            String tipo, String estado);

    List<Vehiculo> findByConductorId(Long conductorId);
}
