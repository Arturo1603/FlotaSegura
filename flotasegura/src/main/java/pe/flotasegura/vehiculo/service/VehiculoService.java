package pe.flotasegura.vehiculo.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.mantenimiento.service.EstadoMantenimientoService;
import pe.flotasegura.mantenimiento.service.ReglasMantenimiento;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.dto.LecturaKilometrajeRequest;
import pe.flotasegura.vehiculo.dto.VehiculoRequest;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.LecturaKilometrajeRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.time.Clock;

@Service
public class VehiculoService {

    private static final Logger log = LoggerFactory.getLogger(VehiculoService.class);

    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final LecturaKilometrajeRepository lecturaKilometrajeRepository;
    private final PlanMantenimientoRepository planMantenimientoRepository;
    private final ProgramacionMantenimientoRepository programacionMantenimientoRepository;
    private final EstadoMantenimientoService estadoMantenimientoService;
    private final Clock clock;

    @Autowired
    public VehiculoService(
            VehiculoRepository vehiculoRepository,
            UsuarioRepository usuarioRepository,
            LecturaKilometrajeRepository lecturaKilometrajeRepository,
            PlanMantenimientoRepository planMantenimientoRepository,
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            EstadoMantenimientoService estadoMantenimientoService) {

        this(
                vehiculoRepository,
                usuarioRepository,
                lecturaKilometrajeRepository,
                planMantenimientoRepository,
                programacionMantenimientoRepository,
                estadoMantenimientoService,
                Clock.systemDefaultZone()
        );
    }

    public VehiculoService(
            VehiculoRepository vehiculoRepository,
            UsuarioRepository usuarioRepository,
            LecturaKilometrajeRepository lecturaKilometrajeRepository,
            PlanMantenimientoRepository planMantenimientoRepository,
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            EstadoMantenimientoService estadoMantenimientoService,
            Clock clock) {

        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.lecturaKilometrajeRepository = lecturaKilometrajeRepository;
        this.planMantenimientoRepository = planMantenimientoRepository;
        this.programacionMantenimientoRepository = programacionMantenimientoRepository;
        this.estadoMantenimientoService = estadoMantenimientoService;
        this.clock = clock;
    }

    @Transactional
    public Vehiculo registrar(VehiculoRequest request) {
        if (vehiculoRepository.existsByPlacaIgnoreCase(request.placa())) {
            throw new ReglaNegocioException("Ya existe un vehículo con la placa indicada.");
        }
        Usuario conductor = resolverConductor(request.conductorId());
        String estado = "ACTIVO";
        Vehiculo vehiculo = new Vehiculo(
                conductor,
                request.placa(),
                request.marca(),
                request.modelo(),
                request.anio(),
                request.tipo(),
                request.kmActual(),
                estado
        );
        Vehiculo guardado = vehiculoRepository.save(vehiculo);
        asignarPlanesActivos(guardado);
        return guardado;
    }

    private void asignarPlanesActivos(Vehiculo vehiculo) {
        List<PlanMantenimiento> planes = planMantenimientoRepository.findActivosParaTipoVehiculo(vehiculo.getTipo());
        LocalDate hoy = LocalDate.now(clock);
        for (PlanMantenimiento plan : planes) {
            Integer ultimoKm = vehiculo.getKmActual();
            Integer proximoKm = (ultimoKm != null && plan.getIntervaloKm() != null)
                    ? ultimoKm + plan.getIntervaloKm()
                    : null;
            LocalDate proximaFecha = (plan.getIntervaloDias() != null)
                    ? hoy.plusDays(plan.getIntervaloDias())
                    : null;
            ProgramacionMantenimiento programacion = new ProgramacionMantenimiento(
                    vehiculo,
                    plan,
                    ultimoKm,
                    hoy,
                    proximoKm,
                    proximaFecha,
                    "PENDIENTE"
            );
            programacionMantenimientoRepository.save(programacion);
        }
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listar() {
        return vehiculoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listar(String tipo, String estado) {
        boolean filtrarTipo = tipo != null && !tipo.isBlank();
        boolean filtrarEstado = estado != null && !estado.isBlank();

        if (filtrarTipo && filtrarEstado) {
            return vehiculoRepository
                    .findByTipoIgnoreCaseAndEstadoIgnoreCase(tipo, estado);
        }

        if (filtrarTipo) {
            return vehiculoRepository.findByTipoIgnoreCase(tipo);
        }

        if (filtrarEstado) {
            return vehiculoRepository.findByEstadoIgnoreCase(estado);
        }

        return listar();
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarConductores() {
        return usuarioRepository.findByRolNombreIgnoreCase("Conductor");
    }

    @Transactional(readOnly = true)
    public Vehiculo buscarPorId(Long id) {
        return vehiculoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + id + "."));
    }

    @Transactional
    public Vehiculo actualizar(Long id, VehiculoRequest request) {
        Vehiculo vehiculo = buscarPorId(id);
        if (vehiculoRepository.existsByPlacaIgnoreCaseAndIdNot(request.placa(), id)) {
            throw new ReglaNegocioException("Ya existe un vehículo con la placa indicada.");
        }
        Long conductorActualId = vehiculo.getConductor() != null ? vehiculo.getConductor().getId() : null;
        if (ReglasMantenimiento.VEHICULO_BLOQUEADO.equals(vehiculo.getEstado())
                && request.conductorId() != null
                && !Objects.equals(request.conductorId(), conductorActualId)) {
            throw new ReglaNegocioException(
                    "El vehículo " + vehiculo.getPlaca()
                            + " está bloqueado por mantenimiento vencido y no puede asignarse a ruta.");
        }
        Usuario conductor = resolverConductor(request.conductorId());
        vehiculo.setConductor(conductor);
        vehiculo.setPlaca(request.placa());
        vehiculo.setMarca(request.marca());
        vehiculo.setModelo(request.modelo());
        vehiculo.setAnio(request.anio());
        vehiculo.setTipo(request.tipo());
        Vehiculo guardado = vehiculoRepository.save(vehiculo);
        estadoMantenimientoService.recalcularVehiculo(guardado);
        return guardado;
    }

    @Transactional
    public Vehiculo asignarRuta(Long vehiculoId, Long conductorId) {
        Vehiculo vehiculo = buscarPorId(vehiculoId);
        validarVehiculoOperativoParaRuta(vehiculo);
        Usuario conductor = resolverConductor(conductorId);
        vehiculo.setConductor(conductor);
        Vehiculo guardado = vehiculoRepository.save(vehiculo);
        log.info("AUDITORIA HU10: Vehículo {} asignado a ruta con conductor ID {}.",
                guardado.getPlaca(), conductorId);
        return guardado;
    }

    @Transactional
    public Vehiculo registrarSalida(Long vehiculoId) {
        Vehiculo vehiculo = buscarPorId(vehiculoId);
        validarVehiculoOperativoParaRuta(vehiculo);
        log.info("AUDITORIA HU10: Salida operativa autorizada para vehículo {}.", vehiculo.getPlaca());
        return vehiculo;
    }

    private void validarVehiculoOperativoParaRuta(Vehiculo vehiculo) {
        if (ReglasMantenimiento.VEHICULO_BLOQUEADO.equals(vehiculo.getEstado())) {
            throw new ReglaNegocioException(
                    "El vehículo " + vehiculo.getPlaca()
                            + " está bloqueado por mantenimiento vencido y no puede operar en ruta.");
        }
        if (!ReglasMantenimiento.puedeOperarEnRuta(vehiculo.getEstado())) {
            throw new ReglaNegocioException(
                    "El vehículo " + vehiculo.getPlaca()
                            + " no está disponible para operar en ruta (estado: " + vehiculo.getEstado() + ").");
        }
    }

    @Transactional
    public void eliminar(Long id) {
        Vehiculo vehiculo = buscarPorId(id);
        vehiculoRepository.delete(vehiculo);
    }

    @Transactional
    public LecturaKilometraje registrarKilometraje(
            Long vehiculoId,
            Long usuarioId,
            String rol,
            LecturaKilometrajeRequest request) {

        Vehiculo vehiculo = buscarPorId(vehiculoId);

        validarConductorAsignado(vehiculo, usuarioId, rol);

        if (request.kilometraje() < vehiculo.getKmActual()) {
            throw new ReglaNegocioException(
                    "El kilometraje no puede ser menor al último registrado."
            );
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + usuarioId + "."));

        LecturaKilometraje lectura = new LecturaKilometraje(
                vehiculo,
                usuario,
                request.kilometraje(),
                LocalDateTime.now(clock)
        );

        LecturaKilometraje guardada =
                lecturaKilometrajeRepository.save(lectura);

        vehiculo.setKmActual(request.kilometraje());
        vehiculoRepository.save(vehiculo);

        estadoMantenimientoService.recalcularVehiculo(vehiculo);

        return guardada;
    }

    @Transactional(readOnly = true)
    public List<LecturaKilometraje> listarKilometrajes(
            Long vehiculoId,
            Long usuarioId,
            String rol) {

        Vehiculo vehiculo = buscarPorId(vehiculoId);

        validarConductorAsignado(vehiculo, usuarioId, rol);

        return lecturaKilometrajeRepository
                .findByVehiculoIdOrderByFechaLecturaDesc(vehiculoId);
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listarMisVehiculos(Long conductorId) {
        return vehiculoRepository.findByConductorId(conductorId);
    }

    private void validarConductorAsignado(
            Vehiculo vehiculo,
            Long usuarioId,
            String rol) {

        if ("Conductor".equals(rol)
                && (vehiculo.getConductor() == null
                || !Objects.equals(
                vehiculo.getConductor().getId(), usuarioId))) {

            throw new AccessDeniedException(
                    "El vehículo no está asignado al conductor."
            );
        }
    }

    private Usuario resolverConductor(Long conductorId) {
        if (conductorId == null) {
            return null;
        }
        Usuario conductor = usuarioRepository.findById(conductorId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + conductorId + "."));

        if (!"Conductor".equalsIgnoreCase(conductor.getRol().getNombre())) {
            throw new ReglaNegocioException(
                    "El usuario seleccionado no tiene el rol de conductor.");
        }

        return conductor;
    }
}
