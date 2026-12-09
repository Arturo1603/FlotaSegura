package pe.flotasegura.usuario.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.rol.repository.RolRepository;
import pe.flotasegura.usuario.dto.UsuarioRequest;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                          PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @Transactional
    public Usuario registrar(UsuarioRequest request) {
        Rol rol = buscarRol(request.rolId());
        if (request.password() == null || request.password().isBlank()) {
            throw new ReglaNegocioException("La contraseña es obligatoria para registrar un usuario.");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo electrónico indicado.");
        }
        LocalDateTime fechaCreacion = LocalDateTime.now();
        Boolean activo = request.activo() == null ? Boolean.TRUE : request.activo();
        Usuario usuario = new Usuario(
                rol,
                request.nombres(),
                request.apellidos(),
                request.email(),
                passwordEncoder.encode(request.password()),
                request.nroLicencia(),
                activo,
                fechaCreacion
        );
        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarPorRol(Long rolId) {
        buscarRol(rolId);
        return usuarioRepository.findByRolId(rolId);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + id + "."));
    }

    @Transactional
    public Usuario actualizar(Long id, UsuarioRequest request) {
        Usuario usuario = buscarPorId(id);
        Rol rol = buscarRol(request.rolId());
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo electrónico indicado.");
        }
        usuario.setRol(rol);
        usuario.setNombres(request.nombres());
        usuario.setApellidos(request.apellidos());
        usuario.setEmail(request.email());
        // HU02: al editar, la contraseña solo cambia si se envía una nueva.
        if (request.password() != null && !request.password().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        usuario.setNroLicencia(request.nroLicencia());
        if (request.activo() != null) {
            usuario.setActivo(request.activo());
        }
        return usuarioRepository.save(usuario);
    }

    /**
     * HU02: activa o desactiva un usuario. Un usuario inactivo no puede iniciar sesión.
     * El administrador no puede desactivar su propia cuenta para no quedarse sin acceso.
     */
    @Transactional
    public Usuario cambiarEstado(Long id, boolean activo, Long usuarioActualId) {
        Usuario usuario = buscarPorId(id);
        if (!activo && id.equals(usuarioActualId)) {
            throw new ReglaNegocioException("No puedes desactivar tu propia cuenta.");
        }
        usuario.setActivo(activo);
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void eliminar(Long id) {
        Usuario usuario = buscarPorId(id);
        usuarioRepository.delete(usuario);
    }

    private Rol buscarRol(Long rolId) {
        return rolRepository.findById(rolId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un rol con el ID " + rolId + "."));
    }
}
