package pe.flotasegura.vehiculo.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.dto.LecturaKilometrajeRequest;
import pe.flotasegura.vehiculo.dto.VehiculoRequest;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.LecturaKilometrajeRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final LecturaKilometrajeRepository lecturaKilometrajeRepository;

    public VehiculoService(VehiculoRepository vehiculoRepository,
                           UsuarioRepository usuarioRepository,
                           LecturaKilometrajeRepository lecturaKilometrajeRepository) {
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.lecturaKilometrajeRepository = lecturaKilometrajeRepository;
    }

    @Transactional
    public Vehiculo registrar(VehiculoRequest request) {
        if (vehiculoRepository.existsByPlacaIgnoreCase(request.placa())) {
            throw new ReglaNegocioException("Ya existe un vehículo con la placa indicada.");
        }
        Usuario conductor = resolverConductor(request.conductorId());
        String estado = (request.estado() == null || request.estado().isBlank())
                ? "ACTIVO"
                : request.estado();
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
        return vehiculoRepository.save(vehiculo);
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listar() {
        return vehiculoRepository.findAll();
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
        Usuario conductor = resolverConductor(request.conductorId());
        vehiculo.setConductor(conductor);
        vehiculo.setPlaca(request.placa());
        vehiculo.setMarca(request.marca());
        vehiculo.setModelo(request.modelo());
        vehiculo.setAnio(request.anio());
        vehiculo.setTipo(request.tipo());
        vehiculo.setKmActual(request.kmActual());
        if (request.estado() != null && !request.estado().isBlank()) {
            vehiculo.setEstado(request.estado());
        }
        return vehiculoRepository.save(vehiculo);
    }

    @Transactional
    public void eliminar(Long id) {
        Vehiculo vehiculo = buscarPorId(id);
        vehiculoRepository.delete(vehiculo);
    }

    @Transactional
    public LecturaKilometraje registrarKilometraje(Long vehiculoId, LecturaKilometrajeRequest request) {
        Vehiculo vehiculo = buscarPorId(vehiculoId);
        Usuario usuario = usuarioRepository.findById(request.usuarioId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + request.usuarioId() + "."));
        LecturaKilometraje lectura = new LecturaKilometraje(
                vehiculo,
                usuario,
                request.kilometraje(),
                LocalDateTime.now()
        );
        LecturaKilometraje guardada = lecturaKilometrajeRepository.save(lectura);
        vehiculo.setKmActual(request.kilometraje());
        vehiculoRepository.save(vehiculo);
        return guardada;
    }

    @Transactional(readOnly = true)
    public List<LecturaKilometraje> listarKilometrajes(Long vehiculoId) {
        buscarPorId(vehiculoId);
        return lecturaKilometrajeRepository.findByVehiculoIdOrderByFechaLecturaDesc(vehiculoId);
    }

    private Usuario resolverConductor(Long conductorId) {
        if (conductorId == null) {
            return null;
        }
        return usuarioRepository.findById(conductorId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + conductorId + "."));
    }
}
