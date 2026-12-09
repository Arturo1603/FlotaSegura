package pe.flotasegura.mantenimiento.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstadoMantenimientoServiceTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ProgramacionMantenimientoRepository programacionMantenimientoRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private AlertaRepository alertaRepository;

    private EstadoMantenimientoService service;
    private Vehiculo vehiculo;
    private PlanMantenimiento plan;

    @BeforeEach
    void setUp() {
        service = new EstadoMantenimientoService(
                programacionMantenimientoRepository,
                vehiculoRepository,
                alertaRepository,
                FIXED_CLOCK
        );
        vehiculo = new Vehiculo(null, "V1A-723", "Toyota", "Hilux", 2022,
                "CAMIONETA", 19000, "ACTIVO");
        ReflectionTestUtils.setField(vehiculo, "id", 1L);
        plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 10000, 180, 500, true);
    }

    @Test
    void recalcularVehiculoMarcaProximoYGeneraAlertaMedia() {
        ProgramacionMantenimiento prog = new ProgramacionMantenimiento(
                vehiculo, plan, 10000, LocalDate.of(2026, 1, 1),
                20000, LocalDate.of(2026, 7, 1), "PENDIENTE");
        when(programacionMantenimientoRepository.findByVehiculoId(1L)).thenReturn(List.of(prog));
        when(alertaRepository.existsByVehiculoIdAndTipoAndAtendidaFalse(1L, "MANTENIMIENTO_PROXIMO"))
                .thenReturn(false);

        service.recalcularVehiculo(vehiculo);

        assertEquals("PROXIMO", prog.getEstado());
        verify(programacionMantenimientoRepository).save(prog);
        ArgumentCaptor<Alerta> alertaCaptor = ArgumentCaptor.forClass(Alerta.class);
        verify(alertaRepository).save(alertaCaptor.capture());
        assertEquals("MANTENIMIENTO_PROXIMO", alertaCaptor.getValue().getTipo());
        assertEquals("MEDIA", alertaCaptor.getValue().getNivel());
    }

    @Test
    void recalcularVehiculoMarcaVencidoYNoDuplicaAlertaPendiente() {
        vehiculo.setKmActual(20000);
        ProgramacionMantenimiento prog = new ProgramacionMantenimiento(
                vehiculo, plan, 10000, LocalDate.of(2026, 1, 1),
                20000, LocalDate.of(2026, 7, 1), "PROXIMO");
        when(programacionMantenimientoRepository.findByVehiculoId(1L)).thenReturn(List.of(prog));
        when(alertaRepository.existsByVehiculoIdAndTipoAndAtendidaFalse(1L, "MANTENIMIENTO_VENCIDO"))
                .thenReturn(true);

        service.recalcularVehiculo(vehiculo);

        assertEquals("VENCIDO", prog.getEstado());
        verify(alertaRepository, never()).save(any());
    }

    @Test
    void recalcularVehiculoBloqueaCuandoSuperaToleranciaYGeneraAlerta() {
        vehiculo.setKmActual(20600);
        ProgramacionMantenimiento prog = new ProgramacionMantenimiento(
                vehiculo, plan, 10000, LocalDate.of(2026, 1, 1),
                20000, LocalDate.of(2026, 7, 1), "VENCIDO");
        when(programacionMantenimientoRepository.findByVehiculoId(1L)).thenReturn(List.of(prog));
        when(alertaRepository.existsByVehiculoIdAndTipoAndAtendidaFalse(1L, "MANTENIMIENTO_VENCIDO"))
                .thenReturn(true);
        when(alertaRepository.existsByVehiculoIdAndTipoAndAtendidaFalse(1L, "VEHICULO_BLOQUEADO"))
                .thenReturn(false);

        service.recalcularVehiculo(vehiculo);

        assertEquals("BLOQUEADO", vehiculo.getEstado());
        verify(vehiculoRepository).save(vehiculo);
        verify(alertaRepository).save(any(Alerta.class));
    }

    @Test
    void recalcularVehiculoNoBloqueaSiEstaEnTaller() {
        vehiculo.setEstado("EN_TALLER");
        vehiculo.setKmActual(21000);
        ProgramacionMantenimiento prog = new ProgramacionMantenimiento(
                vehiculo, plan, 10000, LocalDate.of(2026, 1, 1),
                20000, LocalDate.of(2026, 7, 1), "VENCIDO");
        when(programacionMantenimientoRepository.findByVehiculoId(1L)).thenReturn(List.of(prog));
        when(alertaRepository.existsByVehiculoIdAndTipoAndAtendidaFalse(1L, "MANTENIMIENTO_VENCIDO"))
                .thenReturn(true);

        service.recalcularVehiculo(vehiculo);

        assertEquals("EN_TALLER", vehiculo.getEstado());
        verify(vehiculoRepository, never()).save(vehiculo);
    }

    @Test
    void recalcularVehiculoDesbloqueaCuandoDejaDeSuperarTolerancia() {
        vehiculo.setEstado("BLOQUEADO");
        vehiculo.setKmActual(20500);
        ProgramacionMantenimiento prog = new ProgramacionMantenimiento(
                vehiculo, plan, 20500, LocalDate.of(2026, 6, 1),
                30500, LocalDate.of(2026, 12, 1), "PENDIENTE");
        when(programacionMantenimientoRepository.findByVehiculoId(1L)).thenReturn(List.of(prog));

        service.recalcularVehiculo(vehiculo);

        assertEquals("ACTIVO", vehiculo.getEstado());
        assertEquals("PENDIENTE", prog.getEstado());
        verify(vehiculoRepository).save(vehiculo);
    }

    @Test
    void generarAlertaRecortaMensajeA255Caracteres() {
        String largo = "A".repeat(300);
        when(alertaRepository.existsByVehiculoIdAndTipoAndAtendidaFalse(1L, "MANTENIMIENTO_PROXIMO"))
                .thenReturn(false);
        when(alertaRepository.save(any(Alerta.class))).thenAnswer(i -> i.getArgument(0));

        Alerta alerta = service.generarAlerta(vehiculo, "MANTENIMIENTO_PROXIMO", "MEDIA", largo);

        assertEquals(255, alerta.getMensaje().length());
    }

    @Test
    void generarAlertaDevuelveNullSiVehiculoEsNulo() {
        assertNull(service.generarAlerta(null, "MANTENIMIENTO_PROXIMO", "MEDIA", "msg"));
        verify(alertaRepository, never()).save(any());
    }

    @Test
    void generarAlertaPermiteDocumentosDiferentesDelMismoVehiculo() {
        when(alertaRepository.save(any(Alerta.class)))
                .thenAnswer(i -> i.getArgument(0));

        Alerta primera = service.generarAlerta(
                vehiculo, "DOCUMENTO_VENCIDO", "ALTA", "Documento #1");

        Alerta segunda = service.generarAlerta(
                vehiculo, "DOCUMENTO_VENCIDO", "ALTA", "Documento #2");

        assertEquals("Documento #1", primera.getMensaje());
        assertEquals("Documento #2", segunda.getMensaje());
    }

    @Test
    void generarAlertaNoDuplicaDocumentoPendiente() {
        Alerta alerta = new Alerta(
                vehiculo, "DOCUMENTO_VENCIDO", "ALTA",
                "Documento #1", LocalDateTime.now(FIXED_CLOCK), false);

        when(alertaRepository
                .findFirstByVehiculoIdAndTipoInAndMensajeAndAtendidaFalse(
                        1L,
                        List.of("DOCUMENTO_POR_VENCER", "DOCUMENTO_VENCIDO"),
                        "Documento #1"))
                .thenReturn(java.util.Optional.of(alerta));

        assertNull(service.generarAlerta(
                vehiculo, "DOCUMENTO_VENCIDO", "ALTA", "Documento #1"));

        verify(alertaRepository, never()).save(any());
    }

    @Test
    void generarAlertaActualizaDeMediaAAlta() {
        Alerta alerta = new Alerta(
                vehiculo, "DOCUMENTO_POR_VENCER", "MEDIA",
                "Documento #1", LocalDateTime.now(FIXED_CLOCK), false);

        when(alertaRepository
                .findFirstByVehiculoIdAndTipoInAndMensajeAndAtendidaFalse(
                        1L,
                        List.of("DOCUMENTO_POR_VENCER", "DOCUMENTO_VENCIDO"),
                        "Documento #1"))
                .thenReturn(java.util.Optional.of(alerta));

        when(alertaRepository.save(alerta)).thenReturn(alerta);

        Alerta resultado = service.generarAlerta(
                vehiculo, "DOCUMENTO_VENCIDO", "ALTA", "Documento #1");

        assertEquals("ALTA", resultado.getNivel());
        assertEquals("DOCUMENTO_VENCIDO", resultado.getTipo());

        verify(alertaRepository).save(alerta);
    }
}
