package pe.flotasegura.falla.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.falla.dto.ReporteFallaRequest;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReporteFallaService {

    private final ReporteFallaRepository reporteFallaRepository;
    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;

    public ReporteFallaService(ReporteFallaRepository reporteFallaRepository,
                               VehiculoRepository vehiculoRepository,
                               UsuarioRepository usuarioRepository) {
        this.reporteFallaRepository = reporteFallaRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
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
        return reporteFallaRepository.save(reporte);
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
}
