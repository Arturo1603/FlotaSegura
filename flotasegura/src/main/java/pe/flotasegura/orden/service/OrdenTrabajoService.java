package pe.flotasegura.orden.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.mantenimiento.service.EstadoMantenimientoService;
import pe.flotasegura.mantenimiento.service.ReglasMantenimiento;
import pe.flotasegura.orden.dto.CambioEstadoRequest;
import pe.flotasegura.orden.dto.ConsumoRepuestoRequest;
import pe.flotasegura.orden.dto.OrdenTrabajoRequest;
import pe.flotasegura.orden.model.DetalleOrdenRepuesto;
import pe.flotasegura.orden.model.HistorialEstadoOrden;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.repository.DetalleOrdenRepuestoRepository;
import pe.flotasegura.orden.repository.HistorialEstadoOrdenRepository;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.model.MovimientoInventario;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.repository.MovimientoInventarioRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class OrdenTrabajoService {

    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final HistorialEstadoOrdenRepository historialEstadoOrdenRepository;
    private final DetalleOrdenRepuestoRepository detalleOrdenRepuestoRepository;
    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProgramacionMantenimientoRepository programacionMantenimientoRepository;
    private final ReporteFallaRepository reporteFallaRepository;
    private final RepuestoRepository repuestoRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final EstadoMantenimientoService estadoMantenimientoService;

    public OrdenTrabajoService(OrdenTrabajoRepository ordenTrabajoRepository,
                               HistorialEstadoOrdenRepository historialEstadoOrdenRepository,
                               DetalleOrdenRepuestoRepository detalleOrdenRepuestoRepository,
                               VehiculoRepository vehiculoRepository,
                               UsuarioRepository usuarioRepository,
                               ProgramacionMantenimientoRepository programacionMantenimientoRepository,
                               ReporteFallaRepository reporteFallaRepository,
                               RepuestoRepository repuestoRepository,
                               MovimientoInventarioRepository movimientoInventarioRepository,
                               EstadoMantenimientoService estadoMantenimientoService) {
        this.ordenTrabajoRepository = ordenTrabajoRepository;
        this.historialEstadoOrdenRepository = historialEstadoOrdenRepository;
        this.detalleOrdenRepuestoRepository = detalleOrdenRepuestoRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.programacionMantenimientoRepository = programacionMantenimientoRepository;
        this.reporteFallaRepository = reporteFallaRepository;
        this.repuestoRepository = repuestoRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
        this.estadoMantenimientoService = estadoMantenimientoService;
    }

    @Transactional
    public OrdenTrabajo registrar(OrdenTrabajoRequest request) {
        Vehiculo vehiculo = buscarVehiculo(request.vehiculoId());
        Usuario mecanico = buscarUsuario(request.mecanicoId());
        String tipo = normalizarTipo(request.tipo());
        ProgramacionMantenimiento programacion = request.programacionId() == null
                ? null
                : buscarProgramacion(request.programacionId());
        ReporteFalla reporte = request.reporteId() == null
                ? null
                : buscarReporte(request.reporteId());

        if ("PREVENTIVA".equals(tipo) && programacion == null) {
            throw new ReglaNegocioException("Una orden preventiva requiere una programación.");
        }
        if ("CORRECTIVA".equals(tipo) && reporte == null) {
            throw new ReglaNegocioException("Una orden correctiva requiere un reporte de falla.");
        }
        if (programacion != null && !Objects.equals(programacion.getVehiculo().getId(), vehiculo.getId())) {
            throw new ReglaNegocioException("La programación no corresponde al vehículo de la orden.");
        }
        if (reporte != null && !Objects.equals(reporte.getVehiculo().getId(), vehiculo.getId())) {
            throw new ReglaNegocioException("El reporte de falla no corresponde al vehículo de la orden.");
        }

        String codigo = request.codigo();
        if (codigo == null || codigo.isBlank()) {
            codigo = generarCodigo();
        } else if (ordenTrabajoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ReglaNegocioException("Ya existe una orden de trabajo con el código indicado.");
        }

        String estado = (request.estado() == null || request.estado().isBlank())
                ? "ABIERTA"
                : request.estado();
        BigDecimal costoManoObra = request.costoManoObra() == null
                ? BigDecimal.ZERO
                : request.costoManoObra();
        LocalDateTime ahora = LocalDateTime.now();
        OrdenTrabajo orden = new OrdenTrabajo(
                vehiculo,
                programacion,
                reporte,
                mecanico,
                codigo,
                tipo,
                estado,
                request.kmIngreso(),
                costoManoObra,
                costoManoObra,
                ahora,
                null
        );
        OrdenTrabajo guardada = ordenTrabajoRepository.save(orden);
        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                guardada,
                mecanico,
                null,
                guardada.getEstado(),
                null,
                ahora
        );
        historialEstadoOrdenRepository.save(historial);
        return guardada;
    }

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> listar(String estado, Long mecanicoId, Long vehiculoId) {
        return ordenTrabajoRepository.findAll().stream()
                .filter(orden -> estado == null || estado.isBlank()
                        || orden.getEstado().equalsIgnoreCase(estado))
                .filter(orden -> mecanicoId == null
                        || mecanicoId.equals(orden.getMecanico().getId()))
                .filter(orden -> vehiculoId == null
                        || vehiculoId.equals(orden.getVehiculo().getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrdenTrabajo buscarPorId(Long id) {
        return ordenTrabajoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una orden de trabajo con el ID " + id + "."));
    }

    @Transactional
    public OrdenTrabajo cambiarEstado(Long id, CambioEstadoRequest request) {
        OrdenTrabajo orden = buscarPorId(id);
        if (!ReglasMantenimiento.transicionValida(orden.getEstado(), request.estado())) {
            throw new ReglaNegocioException(
                    "Transición de estado no permitida: " + orden.getEstado() + " -> " + request.estado() + ".");
        }
        Usuario usuario = buscarUsuario(request.usuarioId());
        LocalDateTime ahora = LocalDateTime.now();
        HistorialEstadoOrden historial = new HistorialEstadoOrden(
                orden,
                usuario,
                orden.getEstado(),
                request.estado(),
                request.comentario(),
                ahora
        );
        orden.setEstado(request.estado());
        Vehiculo vehiculo = orden.getVehiculo();
        if ("EN_PROCESO".equalsIgnoreCase(request.estado())) {
            vehiculo.setEstado(ReglasMantenimiento.VEHICULO_EN_TALLER);
            vehiculoRepository.save(vehiculo);
        } else if ("CERRADA".equalsIgnoreCase(request.estado())) {
            orden.setFechaCierre(ahora);
            if ("PREVENTIVA".equalsIgnoreCase(orden.getTipo()) && orden.getProgramacion() != null) {
                ProgramacionMantenimiento programacion = orden.getProgramacion();
                Integer kmBase = orden.getKmIngreso() != null
                        ? orden.getKmIngreso()
                        : vehiculo.getKmActual();
                LocalDate hoy = ahora.toLocalDate();
                programacion.setUltimoKm(kmBase);
                programacion.setUltimaFecha(hoy);
                if (programacion.getPlan() != null) {
                    programacion.setProximoKm(ReglasMantenimiento.calcularProximoKm(
                            kmBase, programacion.getPlan().getIntervaloKm()));
                    programacion.setProximaFecha(ReglasMantenimiento.calcularProximaFecha(
                            hoy, programacion.getPlan().getIntervaloDias()));
                }
                programacionMantenimientoRepository.save(programacion);
            }
            if (ReglasMantenimiento.VEHICULO_EN_TALLER.equals(vehiculo.getEstado())) {
                vehiculo.setEstado(ReglasMantenimiento.VEHICULO_ACTIVO);
                vehiculoRepository.save(vehiculo);
            }
        }
        ordenTrabajoRepository.save(orden);
        historialEstadoOrdenRepository.save(historial);
        if ("CERRADA".equalsIgnoreCase(request.estado())) {
            estadoMantenimientoService.recalcularVehiculo(vehiculo);
        }
        return orden;
    }

    @Transactional
    public DetalleOrdenRepuesto agregarRepuesto(Long id, ConsumoRepuestoRequest request) {
        OrdenTrabajo orden = buscarPorId(id);
        if ("CERRADA".equalsIgnoreCase(orden.getEstado()) || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
            throw new ReglaNegocioException("No se pueden consumir repuestos en una orden cerrada o anulada.");
        }
        Repuesto repuesto = repuestoRepository.findById(request.repuestoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un repuesto con el ID " + request.repuestoId() + "."));
        if (repuesto.getStockActual() < request.cantidad()) {
            throw new ReglaNegocioException("El stock actual del repuesto es insuficiente.");
        }
        BigDecimal costoUnitario = repuesto.getCostoUnitario();
        BigDecimal subtotal = BigDecimal.valueOf(request.cantidad()).multiply(costoUnitario);
        DetalleOrdenRepuesto detalle = new DetalleOrdenRepuesto(
                orden,
                repuesto,
                request.cantidad(),
                costoUnitario,
                subtotal
        );
        repuesto.setStockActual(repuesto.getStockActual() - request.cantidad());
        MovimientoInventario movimiento = new MovimientoInventario(
                repuesto,
                orden.getMecanico(),
                "SALIDA",
                request.cantidad(),
                "Consumo en orden " + orden.getCodigo(),
                LocalDateTime.now()
        );
        BigDecimal total = orden.getCostoManoObra();
        for (DetalleOrdenRepuesto existente : detalleOrdenRepuestoRepository.findByOrdenId(id)) {
            total = total.add(existente.getSubtotal());
        }
        total = total.add(subtotal);
        orden.setCostoTotal(total);
        detalleOrdenRepuestoRepository.save(detalle);
        repuestoRepository.save(repuesto);
        movimientoInventarioRepository.save(movimiento);
        ordenTrabajoRepository.save(orden);
        return detalle;
    }

    @Transactional(readOnly = true)
    public List<HistorialEstadoOrden> listarHistorial(Long ordenId) {
        buscarPorId(ordenId);
        return historialEstadoOrdenRepository.findByOrdenIdOrderByFechaAsc(ordenId);
    }

    @Transactional(readOnly = true)
    public List<DetalleOrdenRepuesto> listarDetalles(Long ordenId) {
        buscarPorId(ordenId);
        return detalleOrdenRepuestoRepository.findByOrdenId(ordenId);
    }

    private String normalizarTipo(String tipo) {
        if (tipo != null) {
            String normalizado = tipo.trim().toUpperCase(Locale.ROOT);
            if ("PREVENTIVO".equals(normalizado) || "PREVENTIVA".equals(normalizado)) {
                return "PREVENTIVA";
            }
            if ("CORRECTIVO".equals(normalizado) || "CORRECTIVA".equals(normalizado)) {
                return "CORRECTIVA";
            }
        }
        throw new ReglaNegocioException("Tipo de orden inválido. Use PREVENTIVA o CORRECTIVA.");
    }

    private String generarCodigo() {
        String prefijo = "OT-" + LocalDate.now().getYear() + "-";
        long secuencia = ordenTrabajoRepository.countByCodigoStartingWith(prefijo) + 1;
        String candidato = prefijo + String.format("%04d", secuencia);
        while (ordenTrabajoRepository.existsByCodigo(candidato)) {
            secuencia++;
            candidato = prefijo + String.format("%04d", secuencia);
        }
        return candidato;
    }

    private Vehiculo buscarVehiculo(Long vehiculoId) {
        return vehiculoRepository.findById(vehiculoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + vehiculoId + "."));
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + usuarioId + "."));
    }

    private ProgramacionMantenimiento buscarProgramacion(Long programacionId) {
        return programacionMantenimientoRepository.findById(programacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una programación de mantenimiento con el ID " + programacionId + "."));
    }

    private ReporteFalla buscarReporte(Long reporteId) {
        return reporteFallaRepository.findById(reporteId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un reporte de falla con el ID " + reporteId + "."));
    }
}
