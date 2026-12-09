package pe.flotasegura.falla.service;

import pe.flotasegura.alerta.dto.AlertaRequest;
import pe.flotasegura.alerta.service.AlertaService;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.falla.dto.ReporteFallaRequest;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.orden.dto.OrdenTrabajoRequest;
import pe.flotasegura.orden.service.OrdenTrabajoService;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class ReporteFallaService {

    private static final int LONGITUD_MAXIMA_MENSAJE = 255;

    private final ReporteFallaRepository reporteFallaRepository;
    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlertaService alertaService;
    private final OrdenTrabajoService ordenTrabajoService;

    public ReporteFallaService(ReporteFallaRepository reporteFallaRepository,
                               VehiculoRepository vehiculoRepository,
                               UsuarioRepository usuarioRepository,
                               AlertaService alertaService,
                               OrdenTrabajoService ordenTrabajoService) {
        this.reporteFallaRepository = reporteFallaRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.alertaService = alertaService;
        this.ordenTrabajoService = ordenTrabajoService;
    }

    @Transactional
    public ReporteFalla registrar(ReporteFallaRequest request) {
        Vehiculo vehiculo = vehiculoRepository.findById(request.vehiculoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + request.vehiculoId() + "."));
        Usuario conductor = usuarioRepository.findById(request.conductorId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + request.conductorId() + "."));
        String estado = (request.estado() == null || request.estado().isBlank())
                ? "ABIERTO"
                : request.estado();
        ReporteFalla reporte = new ReporteFalla(
                vehiculo,
                conductor,
                request.descripcion(),
                request.severidad(),
                request.fotoUrl(),
                LocalDateTime.now(),
                estado
        );
        ReporteFalla guardado = reporteFallaRepository.save(reporte);
        if ("ALTA".equalsIgnoreCase(guardado.getSeveridad())) {
            String mensaje = "Falla ALTA en " + vehiculo.getPlaca() + ": " + guardado.getDescripcion();
            if (mensaje.length() > LONGITUD_MAXIMA_MENSAJE) {
                mensaje = mensaje.substring(0, LONGITUD_MAXIMA_MENSAJE);
            }
            alertaService.registrar(new AlertaRequest(vehiculo.getId(), "FALLA", "ALTA", mensaje));
            Usuario mecanico = buscarPrimerMecanicoActivo();
            if (mecanico != null) {
                ordenTrabajoService.registrar(new OrdenTrabajoRequest(
                        vehiculo.getId(), null, guardado.getId(), mecanico.getId(),
                        null, "CORRECTIVA", "ABIERTA", vehiculo.getKmActual(), null));
                guardado.setEstado("OT_CREADA");
                guardado = reporteFallaRepository.save(guardado);
            }
        }
        return guardado;
    }

    @Transactional(readOnly = true)
    public List<ReporteFalla> listar(String estado, Long conductorId, Long vehiculoId) {
        return reporteFallaRepository.findAll().stream()
                .filter(reporte -> estado == null || estado.isBlank()
                        || reporte.getEstado().equalsIgnoreCase(estado))
                .filter(reporte -> conductorId == null
                        || conductorId.equals(reporte.getConductor().getId()))
                .filter(reporte -> vehiculoId == null
                        || vehiculoId.equals(reporte.getVehiculo().getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ReporteFalla buscarPorId(Long id) {
        return reporteFallaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un reporte de falla con el ID " + id + "."));
    }

    private Usuario buscarPrimerMecanicoActivo() {
        return usuarioRepository.findAll().stream()
                .filter(usuario -> Boolean.TRUE.equals(usuario.getActivo()))
                .filter(usuario -> usuario.getRol() != null
                        && "Mecánico".equalsIgnoreCase(usuario.getRol().getNombre()))
                .min(Comparator.comparing(Usuario::getId))
                .orElse(null);
    }
}
