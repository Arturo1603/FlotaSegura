package pe.flotasegura.vehiculo.repository;

import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LecturaKilometrajeRepository extends JpaRepository<LecturaKilometraje, Long> {

    List<LecturaKilometraje> findByVehiculoIdOrderByFechaLecturaDesc(Long vehiculoId);
}
