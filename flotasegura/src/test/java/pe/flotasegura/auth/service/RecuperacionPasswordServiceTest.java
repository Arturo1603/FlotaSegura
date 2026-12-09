package pe.flotasegura.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecuperacionPasswordServiceTest {

    private static final String EMAIL = "rosa@flotasegura.pe";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ObjectProvider<JavaMailSender> mailProvider;

    @Mock
    private JavaMailSender mailSender;

    private RelojMovil reloj;
    private RecuperacionPasswordService servicio;

    private static final class RelojMovil extends Clock {
        private Instant ahora = Instant.parse("2026-12-07T10:00:00Z");

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    @BeforeEach
    void setUp() {
        reloj = new RelojMovil();
        servicio = new RecuperacionPasswordService(usuarioRepository, passwordEncoder, mailProvider,
                "http://localhost:4200", reloj);
    }

    private Usuario usuario(boolean activo) {
        return new Usuario(new Rol("Conductor", "Conductores"), "Rosa", "Vargas", EMAIL,
                "hash-viejo", null, activo, LocalDateTime.now());
    }

    @Test
    void solicitarEnviaUnCorreoConElEnlace() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(mailProvider.getIfAvailable()).thenReturn(mailSender);

        String token = servicio.solicitar(EMAIL);

        assertNotNull(token);
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void solicitarSinSmtpNoFalla() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(mailProvider.getIfAvailable()).thenReturn(null);

        assertNotNull(servicio.solicitar(EMAIL));
    }

    @Test
    void solicitarToleraErroresDelServidorDeCorreo() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(mailProvider.getIfAvailable()).thenReturn(mailSender);
        doThrow(new MailSendException("SMTP caído")).when(mailSender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> servicio.solicitar(EMAIL));
    }

    @Test
    void solicitarNoHaceNadaSiElCorreoNoExisteOEstaInactivo() {
        when(usuarioRepository.findByEmail("nadie@x.pe")).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(false)));

        assertNull(servicio.solicitar("nadie@x.pe"));
        assertNull(servicio.solicitar(EMAIL));
        verify(mailProvider, never()).getIfAvailable();
    }

    @Test
    void restablecerCambiaLaContrasenaUnaSolaVez() {
        Usuario usuario = usuario(true);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findById(any())).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode("NuevaClave2026")).thenReturn("hash-nuevo");
        String token = servicio.solicitar(EMAIL);

        servicio.restablecer(token, "NuevaClave2026");

        assertEquals("hash-nuevo", usuario.getPasswordHash());
        verify(usuarioRepository).save(usuario);
        assertThrows(ReglaNegocioException.class, () -> servicio.restablecer(token, "OtraClave2026"));
    }

    @Test
    void restablecerRechazaTokenExpirado() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        String token = servicio.solicitar(EMAIL);
        reloj.avanzar(Duration.ofMinutes(30));

        assertThrows(ReglaNegocioException.class, () -> servicio.restablecer(token, "NuevaClave2026"));
    }

    @Test
    void restablecerRechazaTokenDesconocidoONulo() {
        assertThrows(ReglaNegocioException.class, () -> servicio.restablecer("no-existe", "NuevaClave2026"));
        assertThrows(ReglaNegocioException.class, () -> servicio.restablecer(null, "NuevaClave2026"));
    }

    @Test
    void restablecerLanza404SiElUsuarioFueEliminado() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(usuarioRepository.findById(any())).thenReturn(Optional.empty());
        String token = servicio.solicitar(EMAIL);

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.restablecer(token, "NuevaClave2026"));
    }
}
