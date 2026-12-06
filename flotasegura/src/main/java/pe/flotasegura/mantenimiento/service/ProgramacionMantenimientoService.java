package pe.flotasegura.mantenimiento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.mantenimiento.dto.ProgramacionMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ProgramacionMantenimientoService {

    private final ProgramacionMantenimientoRepository programacionMantenimientoRepository;
    private final VehiculoRepository vehiculoRepository;
    private final PlanMantenimientoRepository planMantenimientoRepository;

    public ProgramacionMantenimientoService(
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            VehiculoRepository vehiculoRepository,
            PlanMantenimientoRepository planMantenimientoRepository) {
        this.programacionMantenimientoRepository = programacionMantenimientoRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.planMantenimientoRepository = planMantenimientoRepository;
    }

    @Transactional
    public ProgramacionMantenimiento registrar(ProgramacionMantenimientoRequest request) {
        Vehiculo vehiculo = buscarVehiculo(request.vehiculoId());
        PlanMantenimiento plan = buscarPlan(request.planId());
        String estado = (request.estado() == null || request.estado().isBlank())
                ? "PENDIENTE"
                : request.estado();
        Integer proximoKm = calcularProximoKm(request.ultimoKm(), plan, request.proximoKm());
        LocalDate proximaFecha = calcularProximaFecha(request.ultimaFecha(), plan, request.proximaFecha());
        ProgramacionMantenimiento programacion = new ProgramacionMantenimiento(
                vehiculo,
                plan,
                request.ultimoKm(),
                request.ultimaFecha(),
                proximoKm,
                proximaFecha,
                estado
        );
        return programacionMantenimientoRepository.save(programacion);
    }

    @Transactional(readOnly = true)
    public List<ProgramacionMantenimiento> listar() {
        return programacionMantenimientoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ProgramacionMantenimiento> listarPorVehiculo(Long vehiculoId) {
        buscarVehiculo(vehiculoId);
        return programacionMantenimientoRepository.findByVehiculoId(vehiculoId);
    }

    @Transactional(readOnly = true)
    public ProgramacionMantenimiento buscarPorId(Long id) {
        return programacionMantenimientoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una programación de mantenimiento con el ID " + id + "."));
    }

    @Transactional
    public ProgramacionMantenimiento actualizar(Long id, ProgramacionMantenimientoRequest request) {
        ProgramacionMantenimiento programacion = buscarPorId(id);
        Vehiculo vehiculo = buscarVehiculo(request.vehiculoId());
        PlanMantenimiento plan = buscarPlan(request.planId());
        programacion.setVehiculo(vehiculo);
        programacion.setPlan(plan);
        programacion.setUltimoKm(request.ultimoKm());
        programacion.setUltimaFecha(request.ultimaFecha());
        programacion.setProximoKm(calcularProximoKm(request.ultimoKm(), plan, request.proximoKm()));
        programacion.setProximaFecha(calcularProximaFecha(request.ultimaFecha(), plan, request.proximaFecha()));
        if (request.estado() != null && !request.estado().isBlank()) {
            programacion.setEstado(request.estado());
        }
        return programacionMantenimientoRepository.save(programacion);
    }

    private Integer calcularProximoKm(Integer ultimoKm, PlanMantenimiento plan, Integer proximoKm) {
        if (proximoKm == null && ultimoKm != null && plan.getIntervaloKm() != null) {
            return ultimoKm + plan.getIntervaloKm();
        }
        return proximoKm;
    }

    private LocalDate calcularProximaFecha(LocalDate ultimaFecha, PlanMantenimiento plan, LocalDate proximaFecha) {
        if (proximaFecha == null && ultimaFecha != null && plan.getIntervaloDias() != null) {
            return ultimaFecha.plusDays(plan.getIntervaloDias());
        }
        return proximaFecha;
    }

    private Vehiculo buscarVehiculo(Long vehiculoId) {
        return vehiculoRepository.findById(vehiculoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + vehiculoId + "."));
    }

    private PlanMantenimiento buscarPlan(Long planId) {
        return planMantenimientoRepository.findById(planId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un plan de mantenimiento con el ID " + planId + "."));
    }
}
