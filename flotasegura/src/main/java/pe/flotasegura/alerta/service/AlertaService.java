package pe.flotasegura.alerta.service;

import pe.flotasegura.alerta.dto.AlertaRequest;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlertaService {

    private final AlertaRepository alertaRepository;
    private final VehiculoRepository vehiculoRepository;

    public AlertaService(AlertaRepository alertaRepository, VehiculoRepository vehiculoRepository) {
        this.alertaRepository = alertaRepository;
        this.vehiculoRepository = vehiculoRepository;
    }

    @Transactional
    public Alerta registrar(AlertaRequest request) {
        Vehiculo vehiculo = vehiculoRepository.findById(request.vehiculoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + request.vehiculoId() + "."));
        Alerta alerta = new Alerta(
                vehiculo,
                request.tipo(),
                request.nivel(),
                request.mensaje(),
                LocalDateTime.now(),
                Boolean.FALSE
        );
        return alertaRepository.save(alerta);
    }

    @Transactional(readOnly = true)
    public List<Alerta> listar(Boolean atendida) {
        if (atendida == null) {
            return alertaRepository.findAll();
        }
        return alertaRepository.findByAtendida(atendida);
    }

    @Transactional(readOnly = true)
    public Alerta buscarPorId(Long id) {
        return alertaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una alerta con el ID " + id + "."));
    }

    @Transactional
    public Alerta atender(Long id) {
        Alerta alerta = buscarPorId(id);
        alerta.setAtendida(Boolean.TRUE);
        return alertaRepository.save(alerta);
    }
}
