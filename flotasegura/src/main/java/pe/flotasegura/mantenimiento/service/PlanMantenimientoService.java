package pe.flotasegura.mantenimiento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.mantenimiento.dto.PlanMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlanMantenimientoService {

    private final PlanMantenimientoRepository planMantenimientoRepository;

    public PlanMantenimientoService(PlanMantenimientoRepository planMantenimientoRepository) {
        this.planMantenimientoRepository = planMantenimientoRepository;
    }

    @Transactional
    public PlanMantenimiento registrar(PlanMantenimientoRequest request) {
        String nombre = request.nombre().trim();
        validarIntervalos(request.intervaloKm(), request.intervaloDias());
        if (planMantenimientoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe un plan de mantenimiento con el nombre indicado.");
        }
        Boolean activo = request.activo() == null ? Boolean.TRUE : request.activo();
        Integer tolerancia = request.toleranciaKm() == null ? 0 : request.toleranciaKm();
        String tipoVehiculo = normalizarTipo(request.tipoVehiculo());
        PlanMantenimiento plan = new PlanMantenimiento(
                nombre,
                tipoVehiculo,
                request.intervaloKm(),
                request.intervaloDias(),
                tolerancia,
                activo
        );
        return planMantenimientoRepository.save(plan);
    }

    @Transactional(readOnly = true)
    public List<PlanMantenimiento> listar() {
        return planMantenimientoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PlanMantenimiento buscarPorId(Long id) {
        return planMantenimientoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un plan de mantenimiento con el ID " + id + "."));
    }

    @Transactional
    public PlanMantenimiento actualizar(Long id, PlanMantenimientoRequest request) {
        PlanMantenimiento plan = buscarPorId(id);
        String nombre = request.nombre().trim();
        validarIntervalos(request.intervaloKm(), request.intervaloDias());
        if (planMantenimientoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ReglaNegocioException("Ya existe un plan de mantenimiento con el nombre indicado.");
        }
        plan.setNombre(nombre);
        plan.setTipoVehiculo(normalizarTipo(request.tipoVehiculo()));
        plan.setIntervaloKm(request.intervaloKm());
        plan.setIntervaloDias(request.intervaloDias());
        plan.setToleranciaKm(request.toleranciaKm() == null ? 0 : request.toleranciaKm());
        if (request.activo() != null) {
            plan.setActivo(request.activo());
        }
        return planMantenimientoRepository.save(plan);
    }

    @Transactional
    public PlanMantenimiento cambiarEstado(Long id, boolean activo) {
        PlanMantenimiento plan = buscarPorId(id);
        plan.setActivo(activo);
        return planMantenimientoRepository.save(plan);
    }

    @Transactional
    public void eliminar(Long id) {
        PlanMantenimiento plan = buscarPorId(id);
        planMantenimientoRepository.delete(plan);
    }

    private void validarIntervalos(Integer intervaloKm, Integer intervaloDias) {
        if ((intervaloKm != null && intervaloKm <= 0) || (intervaloDias != null && intervaloDias <= 0)) {
            throw new ReglaNegocioException("Los intervalos de kilómetros y días deben ser mayores a cero.");
        }
        boolean tieneKm = intervaloKm != null && intervaloKm > 0;
        boolean tieneDias = intervaloDias != null && intervaloDias > 0;
        if (!tieneKm && !tieneDias) {
            throw new ReglaNegocioException("Debe especificar al menos un intervalo mayor a cero (kilómetros o días).");
        }
    }

    private String normalizarTipo(String tipoVehiculo) {
        if (tipoVehiculo == null || tipoVehiculo.isBlank()) {
            return null;
        }
        return tipoVehiculo.trim();
    }
}
