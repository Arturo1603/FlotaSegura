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
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.dto.UsuarioResponse;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.auth.dto.RestablecerPasswordRequest;
import pe.flotasegura.security.IntentosLoginService;
import pe.flotasegura.security.JwtService;
import pe.flotasegura.common.exception.CuentaBloqueadaException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "rosa.vargas@flotasegura.pe";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private IntentosLoginService intentosLoginService;

    @Mock
    private RecuperacionPasswordService recuperacionPasswordService;

    @InjectMocks
    private AuthService authService;

    private Usuario usuario(boolean activo) {
        Rol rol = new Rol("ADMINISTRADOR", "Administrador del sistema");
        return new Usuario(rol, "Rosa", "Vargas", EMAIL,
                "hash", "Q12345678", activo, LocalDateTime.now());
    }

    @Test
    void loginDevuelveTokenYUsuarioCuandoElUsuarioEstaActivo() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(passwordEncoder.matches("FlotaSegura2026", "hash")).thenReturn(true);
        when(jwtService.generarToken(any(), anyString(), anyString())).thenReturn("cabecera.datos.firma");
        when(jwtService.getExpiracionSegundos()).thenReturn(3600L);

        LoginResponse respuesta = authService.login(new LoginRequest(EMAIL, "FlotaSegura2026"));
        verify(intentosLoginService).registrarExito(EMAIL);

        assertNotNull(respuesta.token());
        assertEquals(3, respuesta.token().split("\\.").length);
        assertEquals("Bearer", respuesta.tokenType());
        assertEquals(3600L, respuesta.expiresIn());
        assertNotNull(respuesta.usuario());
        assertEquals("Rosa", respuesta.usuario().nombres());
        assertEquals("Vargas", respuesta.usuario().apellidos());
        assertEquals(EMAIL, respuesta.usuario().email());
        assertEquals("ADMINISTRADOR", respuesta.usuario().rol());
        assertEquals("Q12345678", respuesta.usuario().nroLicencia());
    }

    @Test
    void loginLanzaExcepcionCuandoElEmailNoExiste() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest(EMAIL, "FlotaSegura2026")));
        verify(intentosLoginService).registrarFallo(EMAIL);
    }

    @Test
    void loginLanzaExcepcionCuandoLaContrasenaEsIncorrecta() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);

        CredencialesInvalidasException ex = assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest(EMAIL, "incorrecta")));

        assertEquals("Credenciales incorrectas.", ex.getMessage());
        verify(intentosLoginService).registrarFallo(EMAIL);
        verify(jwtService, never()).generarToken(any(), anyString(), anyString());
    }

    @Test
    void restablecerDelegaEnElServicioDeRecuperacion() {
        MensajeResponse respuesta = authService.restablecer(
                new RestablecerPasswordRequest("token-123", "NuevaClave2026"));

        verify(recuperacionPasswordService).restablecer("token-123", "NuevaClave2026");
        assertTrue(respuesta.mensaje().startsWith("Contraseña restablecida"));
    }

    @Test
    void loginRechazaCuentaBloqueadaSinConsultarLaBaseDeDatos() {
        doThrow(new CuentaBloqueadaException("bloqueada")).when(intentosLoginService).verificarBloqueo(EMAIL);

        assertThrows(CuentaBloqueadaException.class,
                () -> authService.login(new LoginRequest(EMAIL, "FlotaSegura2026")));
        verify(usuarioRepository, never()).findByEmail(anyString());
    }

    @Test
    void loginLanzaExcepcionCuandoElUsuarioEstaInactivo() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(false)));

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest(EMAIL, "FlotaSegura2026")));
    }

    @Test
    void recuperarDevuelveSiempreElMensajeGenerico() {
        String mensaje = "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.";

        MensajeResponse respuesta = authService.recuperar(new RecuperarPasswordRequest(EMAIL));

        assertNotNull(respuesta.mensaje());
        assertEquals(mensaje, respuesta.mensaje());
        assertTrue(respuesta.mensaje().startsWith("Si el correo está registrado"));
    }

    @Test
    void obtenerPerfilDevuelveElUsuario() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario(true)));

        UsuarioResponse respuesta = authService.obtenerPerfil(1L);

        assertEquals(EMAIL, respuesta.email());
        assertEquals("Rosa", respuesta.nombres());
    }

    @Test
    void obtenerPerfilLanza404CuandoNoExiste() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> authService.obtenerPerfil(99L));
    }

    @Test
    void actualizarPerfilActualizaSoloLosCamposPermitidos() {
        Usuario usuario = usuario(true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("nuevo@flotasegura.pe", 1L))
                .thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        PerfilRequest request = new PerfilRequest(1L, "Rosa Elena", "Vargas",
                "nuevo@flotasegura.pe", "Q-99887766");

        UsuarioResponse respuesta = authService.actualizarPerfil(request);

        assertEquals("Rosa Elena", respuesta.nombres());
        assertEquals("nuevo@flotasegura.pe", respuesta.email());
        assertEquals("Q-99887766", respuesta.nroLicencia());
        assertEquals("ADMINISTRADOR", respuesta.rolNombre());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void actualizarPerfilRechazaEmailDeOtroUsuario() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario(true)));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("ocupado@flotasegura.pe", 1L))
                .thenReturn(true);

        PerfilRequest request = new PerfilRequest(1L, "Rosa", "Vargas",
                "ocupado@flotasegura.pe", null);

        assertThrows(ReglaNegocioException.class, () -> authService.actualizarPerfil(request));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void cambiarPasswordVerificaLaActualYGuardaElNuevoHash() {
        Usuario usuario = usuario(true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("ClaveActual1", "hash")).thenReturn(true);
        when(passwordEncoder.encode("NuevaClave2026")).thenReturn("hash-nuevo");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        MensajeResponse respuesta = authService.cambiarPassword(
                new CambioPasswordRequest(1L, "ClaveActual1", "NuevaClave2026"));

        assertEquals("hash-nuevo", usuario.getPasswordHash());
        assertEquals("Contraseña actualizada correctamente.", respuesta.mensaje());
    }

    @Test
    void cambiarPasswordRechazaContrasenaActualIncorrecta() {
        Usuario usuario = usuario(true);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("equivocada", "hash")).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> authService.cambiarPassword(
                new CambioPasswordRequest(1L, "equivocada", "NuevaClave2026")));

        assertEquals("La contraseña actual es incorrecta.", ex.getMessage());
        assertEquals("hash", usuario.getPasswordHash());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void cambiarPasswordLanza404CuandoNoExiste() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> authService.cambiarPassword(
                new CambioPasswordRequest(99L, "actual", "NuevaClave2026")));
    }
}
