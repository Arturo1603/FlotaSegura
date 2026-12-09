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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.flotasegura.auth.dto.RestablecerPasswordRequest;
import pe.flotasegura.security.IntentosLoginService;
import pe.flotasegura.security.JwtService;

@Service
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final String MENSAJE_RECUPERACION =
            "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final IntentosLoginService intentosLoginService;
    private final RecuperacionPasswordService recuperacionPasswordService;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       IntentosLoginService intentosLoginService,
                       RecuperacionPasswordService recuperacionPasswordService) {
        this.recuperacionPasswordService = recuperacionPasswordService;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.intentosLoginService = intentosLoginService;
    }

    /**
     * HU01: valida correo y contraseña (BCrypt), controla los intentos fallidos y emite un JWT firmado.
     * El mensaje de error es el mismo si falla el correo o la contraseña (no revela cuál dato falló).
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        intentosLoginService.verificarBloqueo(request.email());
        Usuario usuario = usuarioRepository.findByEmail(request.email())
                .filter(candidato -> Boolean.TRUE.equals(candidato.getActivo()))
                .orElse(null);
        if (usuario == null || usuario.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            intentosLoginService.registrarFallo(request.email());
            throw new CredencialesInvalidasException("Credenciales incorrectas.");
        }
        intentosLoginService.registrarExito(request.email());
        String token = jwtService.generarToken(usuario.getId(), usuario.getEmail(), usuario.getRol().getNombre());
        return new LoginResponse(token, TOKEN_TYPE, jwtService.getExpiracionSegundos(),
                LoginResponse.UsuarioSesion.from(usuario));
    }

    /** HU03: siempre responde el mismo mensaje para no revelar qué correos existen. */
    @Transactional(readOnly = true)
    public MensajeResponse recuperar(RecuperarPasswordRequest request) {
        recuperacionPasswordService.solicitar(request.email());
        return new MensajeResponse(MENSAJE_RECUPERACION);
    }

    @Transactional
    public MensajeResponse restablecer(RestablecerPasswordRequest request) {
        recuperacionPasswordService.restablecer(request.token(), request.passwordNueva());
        return new MensajeResponse("Contraseña restablecida correctamente. Ya puedes iniciar sesión.");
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
        if (usuario.getPasswordHash() == null
                || !passwordEncoder.matches(request.passwordActual(), usuario.getPasswordHash())) {
            throw new ReglaNegocioException("La contraseña actual es incorrecta.");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.passwordNueva()));
        usuarioRepository.save(usuario);
        return new MensajeResponse("Contraseña actualizada correctamente.");
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + usuarioId + "."));
    }
}
