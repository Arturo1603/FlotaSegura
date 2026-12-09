package pe.flotasegura.alerta.service;

import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.repository.DocumentoVehicularRepository;
import pe.flotasegura.mantenimiento.service.EstadoMantenimientoService;
import pe.flotasegura.mantenimiento.service.ReglasMantenimiento;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class AlertaScheduler {

    private static final Logger LOG =
            LoggerFactory.getLogger(AlertaScheduler.class);

    private final DocumentoVehicularRepository documentoRepository;
    private final EstadoMantenimientoService estadoMantenimientoService;
    private final UsuarioRepository usuarioRepository;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remitente;
    private final Clock clock;

    @Autowired
    public AlertaScheduler(
            DocumentoVehicularRepository documentoRepository,
            EstadoMantenimientoService estadoMantenimientoService,
            UsuarioRepository usuarioRepository,
            ObjectProvider<JavaMailSender> mailSender,
            @Value("${spring.mail.username:alertas@flotasegura.pe}")
            String remitente) {

        this(documentoRepository, estadoMantenimientoService,
                usuarioRepository, mailSender, remitente,
                Clock.system(ZoneId.of("America/Lima")));
    }

    public AlertaScheduler(
            DocumentoVehicularRepository documentoRepository,
            EstadoMantenimientoService estadoMantenimientoService,
            UsuarioRepository usuarioRepository,
            ObjectProvider<JavaMailSender> mailSender,
            String remitente,
            Clock clock) {

        this.documentoRepository = documentoRepository;
        this.estadoMantenimientoService = estadoMantenimientoService;
        this.usuarioRepository = usuarioRepository;
        this.mailSender = mailSender;
        this.remitente = remitente;
        this.clock = clock;
    }

    @Scheduled(
            cron = "${flotasegura.alertas.cron:0 0 6 * * *}",
            zone = "America/Lima")
    public void ejecutarDiariamente() {
        generar();
    }

    public synchronized int generar() {
        LocalDate hoy = LocalDate.now(clock);
        int cantidad = 0;

        var documentos = documentoRepository
                .findByFechaVencimientoLessThanEqual(
                        hoy.plusDays(
                                ReglasMantenimiento.UMBRAL_DIAS_DOCUMENTO));

        for (DocumentoVehicular documento : documentos) {
            String estado = ReglasMantenimiento.clasificarDocumento(
                    documento.getFechaVencimiento(), hoy);

            if (ReglasMantenimiento.ESTADO_PENDIENTE.equals(estado)) {
                continue;
            }

            boolean vencido =
                    ReglasMantenimiento.ESTADO_VENCIDO.equals(estado);

            String tipo = vencido
                    ? "DOCUMENTO_VENCIDO"
                    : "DOCUMENTO_POR_VENCER";

            String nivel = vencido ? "ALTA" : "MEDIA";

            String mensaje = "Documento #" + documento.getId()
                    + ": " + documento.getTipo()
                    + " - " + documento.getNumero()
                    + ". Vehículo " + documento.getVehiculo().getPlaca()
                    + ". Fecha de vencimiento: "
                    + documento.getFechaVencimiento() + ".";

            Alerta alerta = estadoMantenimientoService.generarAlerta(
                    documento.getVehiculo(), tipo, nivel, mensaje);

            if (alerta != null) {
                cantidad++;

                if (vencido) {
                    enviarCorreo(alerta);
                }
            }
        }

        return cantidad;
    }

    private void enviarCorreo(Alerta alerta) {
        JavaMailSender sender = mailSender.getIfAvailable();

        if (sender == null) {
            LOG.info("SMTP no configurado. Alerta de documento vencido: {}",
                    alerta.getMensaje());
            return;
        }

        for (Usuario jefe : usuarioRepository
                .findByRolNombreIgnoreCase("Jefe de Flota")) {

            if (!Boolean.TRUE.equals(jefe.getActivo())) {
                continue;
            }

            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(jefe.getEmail());
            mensaje.setSubject("FlotaSegura - Documento vencido");
            mensaje.setText(alerta.getMensaje());

            try {
                sender.send(mensaje);
            } catch (MailException ex) {
                LOG.warn("No se pudo enviar la alerta por correo: {}",
                        ex.getMessage());
            }
        }
    }
}