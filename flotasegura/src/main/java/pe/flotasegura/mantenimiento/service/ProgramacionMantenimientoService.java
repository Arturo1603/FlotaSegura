package pe.flotasegura.mantenimiento.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.mantenimiento.dto.ProgramacionMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class ProgramacionMantenimientoService {

    private final ProgramacionMantenimientoRepository programacionMantenimientoRepository;
    private final VehiculoRepository vehiculoRepository;
    private final PlanMantenimientoRepository planMantenimientoRepository;
    private final EstadoMantenimientoService estadoMantenimientoService;
    private final Clock clock;

    @Autowired
    public ProgramacionMantenimientoService(
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            VehiculoRepository vehiculoRepository,
            PlanMantenimientoRepository planMantenimientoRepository,
            EstadoMantenimientoService estadoMantenimientoService) {
        this(programacionMantenimientoRepository, vehiculoRepository, planMantenimientoRepository,
                estadoMantenimientoService, Clock.systemDefaultZone());
    }

    public ProgramacionMantenimientoService(
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            VehiculoRepository vehiculoRepository,
            PlanMantenimientoRepository planMantenimientoRepository,
            EstadoMantenimientoService estadoMantenimientoService,
            Clock clock) {
        this.programacionMantenimientoRepository = programacionMantenimientoRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.planMantenimientoRepository = planMantenimientoRepository;
        this.estadoMantenimientoService = estadoMantenimientoService;
        this.clock = clock;
    }

    @Transactional
    public ProgramacionMantenimiento registrar(ProgramacionMantenimientoRequest request) {
        Vehiculo vehiculo = buscarVehiculo(request.vehiculoId());
        PlanMantenimiento plan = buscarPlan(request.planId());
        Integer proximoKm = calcularProximoKm(request.ultimoKm(), plan, request.proximoKm());
        LocalDate proximaFecha = calcularProximaFecha(request.ultimaFecha(), plan, request.proximaFecha());
        String estado = ReglasMantenimiento.clasificar(
                vehiculo.getKmActual(), proximoKm, proximaFecha, LocalDate.now(clock));
        ProgramacionMantenimiento programacion = new ProgramacionMantenimiento(
                vehiculo,
                plan,
                request.ultimoKm(),
                request.ultimaFecha(),
                proximoKm,
                proximaFecha,
                estado
        );
        ProgramacionMantenimiento guardada = programacionMantenimientoRepository.save(programacion);
        estadoMantenimientoService.recalcularVehiculo(vehiculo);
        return guardada;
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
        Integer proximoKm = calcularProximoKm(request.ultimoKm(), plan, request.proximoKm());
        LocalDate proximaFecha = calcularProximaFecha(request.ultimaFecha(), plan, request.proximaFecha());
        String estado = ReglasMantenimiento.clasificar(
                vehiculo.getKmActual(), proximoKm, proximaFecha, LocalDate.now(clock));

        programacion.setVehiculo(vehiculo);
        programacion.setPlan(plan);
        programacion.setUltimoKm(request.ultimoKm());
        programacion.setUltimaFecha(request.ultimaFecha());
        programacion.setProximoKm(proximoKm);
        programacion.setProximaFecha(proximaFecha);
        programacion.setEstado(estado);
        ProgramacionMantenimiento guardada = programacionMantenimientoRepository.save(programacion);
        estadoMantenimientoService.recalcularVehiculo(vehiculo);
        return guardada;
    }

    private Integer calcularProximoKm(Integer ultimoKm, PlanMantenimiento plan, Integer proximoKm) {
        if (proximoKm != null) {
            return proximoKm;
        }
        return ReglasMantenimiento.calcularProximoKm(ultimoKm, plan.getIntervaloKm());
    }

    private LocalDate calcularProximaFecha(LocalDate ultimaFecha, PlanMantenimiento plan, LocalDate proximaFecha) {
        if (proximaFecha != null) {
            return proximaFecha;
        }
        return ReglasMantenimiento.calcularProximaFecha(ultimaFecha, plan.getIntervaloDias());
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
