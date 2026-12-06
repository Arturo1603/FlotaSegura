package pe.flotasegura.mantenimiento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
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
        Boolean activo = request.activo() == null ? Boolean.TRUE : request.activo();
        PlanMantenimiento plan = new PlanMantenimiento(
                request.nombre(),
                request.tipoVehiculo(),
                request.intervaloKm(),
                request.intervaloDias(),
                request.toleranciaKm(),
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
        plan.setNombre(request.nombre());
        plan.setTipoVehiculo(request.tipoVehiculo());
        plan.setIntervaloKm(request.intervaloKm());
        plan.setIntervaloDias(request.intervaloDias());
        plan.setToleranciaKm(request.toleranciaKm());
        if (request.activo() != null) {
            plan.setActivo(request.activo());
        }
        return planMantenimientoRepository.save(plan);
    }

    @Transactional
    public void eliminar(Long id) {
        PlanMantenimiento plan = buscarPorId(id);
        planMantenimientoRepository.delete(plan);
    }
}
