package pe.flotasegura.auth.service;

import pe.flotasegura.auth.dto.CambioPasswordRequest;
import pe.flotasegura.auth.dto.LoginRequest;
import pe.flotasegura.auth.dto.LoginResponse;
import pe.flotasegura.auth.dto.MensajeResponse;
import pe.flotasegura.auth.dto.PerfilRequest;
import pe.flotasegura.auth.dto.RecuperarPasswordRequest;
import pe.flotasegura.common.exception.CredencialesInvalidasException;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.usuario.dto.UsuarioResponse;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

@Service
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final long EXPIRES_IN = 3600L;
    private static final String MENSAJE_RECUPERACION =
            "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.";
    private static final String HEADER_JSON = "{\"alg\":\"none\",\"typ\":\"JWT\"}";

    private final UsuarioRepository usuarioRepository;

    public AuthService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.email())
                .filter(candidato -> Boolean.TRUE.equals(candidato.getActivo()))
                .orElseThrow(() -> new CredencialesInvalidasException("Credenciales incorrectas."));
        String token = generarToken(usuario);
        return new LoginResponse(token, TOKEN_TYPE, EXPIRES_IN, LoginResponse.UsuarioSesion.from(usuario));
    }

    @Transactional(readOnly = true)
    public MensajeResponse recuperar(RecuperarPasswordRequest request) {
        return new MensajeResponse(MENSAJE_RECUPERACION);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPerfil(Long usuarioId) {
        return UsuarioResponse.from(buscarUsuario(usuarioId));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(PerfilRequest request) {
        Usuario usuario = buscarUsuario(request.usuarioId());
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), request.usuarioId())) {
            throw new ReglaNegocioException("Ya existe un usuario con el correo indicado.");
        }
        usuario.setNombres(request.nombres());
        usuario.setApellidos(request.apellidos());
        usuario.setEmail(request.email());
        usuario.setNroLicencia(request.nroLicencia());
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public MensajeResponse cambiarPassword(CambioPasswordRequest request) {
        Usuario usuario = buscarUsuario(request.usuarioId());
        // TODO security phase: verify current password and hash
        usuario.setPasswordHash(request.passwordNueva());
        usuarioRepository.save(usuario);
        return new MensajeResponse("Contraseña actualizada correctamente.");
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + usuarioId + "."));
    }

    private String generarToken(Usuario usuario) {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        long expiracion = Instant.now().getEpochSecond() + EXPIRES_IN;
        String payloadJson = String.format(
                "{\"sub\":\"%d\",\"email\":\"%s\",\"rol\":\"%s\",\"exp\":%d}",
                usuario.getId(),
                usuario.getEmail(),
                usuario.getRol().getNombre(),
                expiracion
        );
        String header = encoder.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".mock-signature";
    }
}
