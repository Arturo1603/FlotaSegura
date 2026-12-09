package pe.flotasegura.alerta.repository;

import pe.flotasegura.alerta.model.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    List<Alerta> findByAtendida(Boolean atendida);

    long countByAtendidaFalse();

    boolean existsByVehiculoIdAndTipoAndAtendidaFalse(
            Long vehiculoId, String tipo);

    Optional<Alerta> findFirstByVehiculoIdAndTipoInAndMensajeAndAtendidaFalse(
            Long vehiculoId, List<String> tipos, String mensaje);
}