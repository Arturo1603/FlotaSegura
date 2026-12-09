package pe.flotasegura.alerta.service;

import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.repository.DocumentoVehicularRepository;
import pe.flotasegura.mantenimiento.service.EstadoMantenimientoService;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertaSchedulerTest {

    @Mock
    private DocumentoVehicularRepository documentoRepository;

    @Mock
    private EstadoMantenimientoService estadoMantenimientoService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ObjectProvider<JavaMailSender> mailSender;

    @Mock
    private JavaMailSender sender;

    private AlertaScheduler scheduler;
    private Vehiculo vehiculo;

    private final LocalDate hoy = LocalDate.of(2026, 12, 9);

    @BeforeEach
    void setUp() {
        scheduler = new AlertaScheduler(
                documentoRepository,
                estadoMantenimientoService,
                usuarioRepository,
                mailSender,
                "alertas@flotasegura.pe",
                Clock.fixed(
                        Instant.parse("2026-12-09T10:00:00Z"),
                        ZoneOffset.UTC)
        );

        vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO");

        ReflectionTestUtils.setField(vehiculo, "id", 1L);
    }

    private void documento(LocalDate fecha) {
        DocumentoVehicular documento = new DocumentoVehicular(
                vehiculo, "SOAT", "123",
                hoy.minusYears(1), fecha, null);

        ReflectionTestUtils.setField(documento, "id", 7L);

        when(documentoRepository
                .findByFechaVencimientoLessThanEqual(hoy.plusDays(30)))
                .thenReturn(List.of(documento));
    }

    private Alerta alerta(String tipo, String nivel) {
        return new Alerta(
                vehiculo, tipo, nivel, "Documento SOAT",
                LocalDateTime.of(2026, 12, 9, 10, 0), false);
    }

    private void simularVencido() {
        documento(hoy.minusDays(1));

        when(estadoMantenimientoService.generarAlerta(
                eq(vehiculo), eq("DOCUMENTO_VENCIDO"),
                eq("ALTA"), anyString()))
                .thenReturn(alerta("DOCUMENTO_VENCIDO", "ALTA"));
    }

    private Usuario jefeActivo() {
        Usuario jefe = mock(Usuario.class);

        when(jefe.getActivo()).thenReturn(true);
        when(jefe.getEmail()).thenReturn("jefe@prueba.pe");

        return jefe;
    }

    @Test
    void generaAlertaMediaCuandoFaltan30Dias() {
        documento(hoy.plusDays(30));

        when(estadoMantenimientoService.generarAlerta(
                eq(vehiculo), eq("DOCUMENTO_POR_VENCER"),
                eq("MEDIA"), anyString()))
                .thenReturn(alerta("DOCUMENTO_POR_VENCER", "MEDIA"));

        assertEquals(1, scheduler.generar());

        verifyNoInteractions(mailSender);
    }

    @Test
    void noGeneraAlertaCuandoFaltan31Dias() {
        documento(hoy.plusDays(31));

        assertEquals(0, scheduler.generar());

        verifyNoInteractions(estadoMantenimientoService, mailSender);
    }

    @Test
    void generaAlertaAltaYEnviaCorreo() {
        simularVencido();

        when(mailSender.getIfAvailable()).thenReturn(sender);

        Usuario jefe = jefeActivo();

        when(usuarioRepository
                .findByRolNombreIgnoreCase("Jefe de Flota"))
                .thenReturn(List.of(jefe));

        assertEquals(1, scheduler.generar());

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(sender).send(captor.capture());

        assertEquals("FlotaSegura - Documento vencido",
                captor.getValue().getSubject());

        assertArrayEquals(
                new String[]{"jefe@prueba.pe"},
                captor.getValue().getTo());
    }

    @Test
    void noEnviaCorreoSiLaAlertaYaExiste() {
        documento(hoy.minusDays(1));

        when(estadoMantenimientoService.generarAlerta(
                eq(vehiculo), eq("DOCUMENTO_VENCIDO"),
                eq("ALTA"), anyString()))
                .thenReturn(null);

        assertEquals(0, scheduler.generar());

        verifyNoInteractions(mailSender);
    }

    @Test
    void generaAlertaAunqueSmtpNoEsteConfigurado() {
        simularVencido();

        when(mailSender.getIfAvailable()).thenReturn(null);

        assertEquals(1, scheduler.generar());

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void conservaAlertaSiFallaElEnvioDelCorreo() {
        simularVencido();

        when(mailSender.getIfAvailable()).thenReturn(sender);

        Usuario jefe = jefeActivo();

        when(usuarioRepository
                .findByRolNombreIgnoreCase("Jefe de Flota"))
                .thenReturn(List.of(jefe));

        doThrow(new MailSendException("Error SMTP"))
                .when(sender).send(any(SimpleMailMessage.class));

        assertEquals(1, scheduler.generar());
    }

    @Test
    void noEnviaCorreoAJefesInactivos() {
        simularVencido();

        Usuario jefe = mock(Usuario.class);
        when(jefe.getActivo()).thenReturn(false);

        when(mailSender.getIfAvailable()).thenReturn(sender);

        when(usuarioRepository
                .findByRolNombreIgnoreCase("Jefe de Flota"))
                .thenReturn(List.of(jefe));

        assertEquals(1, scheduler.generar());

        verifyNoInteractions(sender);
    }

    @Test
    void ejecutaLaRevisionDiaria() {
        when(documentoRepository
                .findByFechaVencimientoLessThanEqual(hoy.plusDays(30)))
                .thenReturn(List.of());

        scheduler.ejecutarDiariamente();

        verify(documentoRepository)
                .findByFechaVencimientoLessThanEqual(hoy.plusDays(30));
    }
}