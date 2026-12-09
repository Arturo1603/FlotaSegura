package pe.flotasegura.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Recuperación de contraseña (HU03): genera un token de un solo uso válido por 30 minutos,
 * envía el enlace por correo y permite restablecer la contraseña con ese token.
 * Si no hay servidor SMTP configurado, el enlace se escribe en el log (modo desarrollo).
 */
@Service
public class RecuperacionPasswordService {

    static final Duration VIGENCIA = Duration.ofMinutes(30);
    private static final Logger LOG = LoggerFactory.getLogger(RecuperacionPasswordService.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String frontendUrl;
    private final Clock clock;
    private final Map<String, Solicitud> solicitudes = new ConcurrentHashMap<>();

    @Autowired
    public RecuperacionPasswordService(UsuarioRepository usuarioRepository,
                                       PasswordEncoder passwordEncoder,
                                       ObjectProvider<JavaMailSender> mailSender,
                                       @Value("${flotasegura.frontend.url:http://localhost:4200}") String frontendUrl) {
        this(usuarioRepository, passwordEncoder, mailSender, frontendUrl, Clock.systemUTC());
    }

    RecuperacionPasswordService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                                ObjectProvider<JavaMailSender> mailSender, String frontendUrl, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.clock = clock;
    }

    /**
     * Si el correo pertenece a un usuario activo, genera el token y envía el enlace.
     * No revela si el correo existe: el controlador siempre responde el mismo mensaje.
     *
     * @return el token generado, o null si el correo no corresponde a un usuario activo
     */
    @Transactional(readOnly = true)
    public String solicitar(String email) {
        return usuarioRepository.findByEmail(email)
                .filter(usuario -> Boolean.TRUE.equals(usuario.getActivo()))
                .map(usuario -> {
                    String token = UUID.randomUUID().toString();
                    solicitudes.put(token, new Solicitud(usuario.getId(), clock.instant().plus(VIGENCIA)));
                    enviarCorreo(usuario.getEmail(), frontendUrl + "/recuperar?token=" + token);
                    return token;
                })
                .orElse(null);
    }

    @Transactional
    public void restablecer(String token, String passwordNueva) {
        Solicitud solicitud = token == null ? null : solicitudes.remove(token);
        if (solicitud == null || !clock.instant().isBefore(solicitud.expira())) {
            throw new ReglaNegocioException("El enlace de recuperación no es válido o ha expirado.");
        }
        Usuario usuario = usuarioRepository.findById(solicitud.usuarioId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + solicitud.usuarioId() + "."));
        usuario.setPasswordHash(passwordEncoder.encode(passwordNueva));
        usuarioRepository.save(usuario);
    }

    private void enviarCorreo(String destino, String enlace) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            LOG.info("SMTP no configurado. Enlace de recuperación para {}: {}", destino, enlace);
            return;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(destino);
        mensaje.setSubject("FlotaSegura - Recuperación de contraseña");
        mensaje.setText("Para restablecer tu contraseña ingresa al siguiente enlace (válido por 30 minutos):\n"
                + enlace + "\n\nSi no solicitaste el cambio, ignora este correo.");
        try {
            sender.send(mensaje);
            LOG.info("Correo de recuperación enviado a {}", destino);
        } catch (MailException ex) {
            LOG.warn("No se pudo enviar el correo de recuperación a {}: {}", destino, ex.getMessage());
        }
    }

    private record Solicitud(Long usuarioId, Instant expira) {
    }
}
