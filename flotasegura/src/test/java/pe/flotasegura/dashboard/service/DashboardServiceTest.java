package pe.flotasegura.dashboard.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private VehiculoRepository vehiculoRepository;
    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;
    @Mock
    private AlertaRepository alertaRepository;
    @Mock
    private ReporteFallaRepository reporteFallaRepository;
    @Mock
    private RepuestoRepository repuestoRepository;
    @Mock
    private ProgramacionMantenimientoRepository programacionRepository;

    private DashboardService servicio;

    private final Vehiculo hilux = vehiculo("V1A-723", "ACTIVO");
    private final Vehiculo isuzu = vehiculo("T3C-215", "EN_TALLER");

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-08T15:00:00Z"), ZoneOffset.UTC);
        servicio = new DashboardService(vehiculoRepository, ordenTrabajoRepository, alertaRepository,
                reporteFallaRepository, repuestoRepository, programacionRepository, reloj);
    }

    private static Vehiculo vehiculo(String placa, String estado) {
        return new Vehiculo(null, placa, "Marca", "Modelo", 2021, "Camioneta", 10000, estado);
    }

    private static OrdenTrabajo orden(Vehiculo vehiculo, String tipo, String estado, String costo,
                                      LocalDateTime apertura, LocalDateTime cierre) {
        return new OrdenTrabajo(vehiculo, null, null, null, "OT-" + apertura, tipo, estado, 10000,
                BigDecimal.ZERO, costo == null ? null : new BigDecimal(costo), apertura, cierre);
    }

    private static ProgramacionMantenimiento programacion(String estado) {
        return new ProgramacionMantenimiento(null, null, 1000, LocalDate.of(2026, 1, 1), 6000,
                LocalDate.of(2026, 4, 1), estado);
    }

    private void conteos() {
        when(ordenTrabajoRepository.countByEstado("ABIERTA")).thenReturn(2L);
        when(alertaRepository.countByAtendidaFalse()).thenReturn(3L);
        when(reporteFallaRepository.countByEstado("ABIERTO")).thenReturn(1L);
        when(repuestoRepository.countBajoStock()).thenReturn(4L);
    }

    @Test
    void calculaLosIndicadoresDelPeriodo() {
        conteos();
        when(vehiculoRepository.findAll()).thenReturn(List.of(
                hilux, isuzu, vehiculo("A4D-908", "ACTIVO"), vehiculo("B5E-671", "BLOQUEADO"),
                vehiculo("F6F-330", "INACTIVO")));
        when(programacionRepository.findAll()).thenReturn(List.of(
                programacion("PENDIENTE"), programacion("PROXIMO"), programacion("VENCIDO"), programacion("PENDIENTE")));
        LocalDateTime d1 = LocalDateTime.of(2026, 12, 1, 9, 0);
        when(ordenTrabajoRepository.findAll()).thenReturn(List.of(
                // cerradas en el periodo: 1 día y 2 días en taller
                orden(hilux, "PREVENTIVA", "CERRADA", "120.00", d1, d1.plusDays(1)),
                orden(isuzu, "CORRECTIVA", "CERRADA", "980.50", d1.plusDays(2), d1.plusDays(4)),
                orden(isuzu, "PREVENTIVO", "CERRADA", "200.00", d1.plusDays(3), d1.plusDays(4)),
                // abierta en el periodo (cuenta por tipo, no en costos)
                orden(hilux, "CORRECTIVO", "ABIERTA", "50.00", d1.plusDays(5), null),
                // fuera del periodo
                orden(hilux, "PREVENTIVA", "CERRADA", "999.00", LocalDateTime.of(2026, 10, 1, 9, 0),
                        LocalDateTime.of(2026, 10, 2, 9, 0))));

        DashboardResponse r = servicio.obtener(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 8));

        assertEquals(5, r.totalVehiculos());
        assertEquals(2, r.ordenesAbiertas());
        assertEquals(3, r.alertasPendientes());
        assertEquals(1, r.fallasAbiertas());
        assertEquals(4, r.repuestosBajoStock());
        assertEquals(LocalDate.of(2026, 12, 1), r.desde());
        assertEquals(LocalDate.of(2026, 12, 8), r.hasta());
        // 2 ACTIVO de 4 vehículos en flota (el INACTIVO no cuenta)
        assertEquals(50.0, r.disponibilidadFlota());
        // 3 de 4 programaciones no vencidas
        assertEquals(75.0, r.cumplimientoPreventivo());
        assertEquals(new BigDecimal("1300.50"), r.costoMantenimiento());
        // (1 + 2 + 1) / 3 días
        assertEquals(1.3, r.tiempoPromedioTallerDias());
        assertEquals(2, r.ordenesPreventivas());
        assertEquals(2, r.ordenesCorrectivas());
        assertEquals(2, r.topCostoVehiculos().size());
        assertEquals("T3C-215", r.topCostoVehiculos().get(0).placa());
        assertEquals(new BigDecimal("1180.50"), r.topCostoVehiculos().get(0).costoTotal());
        assertEquals(2, r.topCostoVehiculos().get(0).ordenes());
        assertEquals("V1A-723", r.topCostoVehiculos().get(1).placa());
    }

    @Test
    void sinFechasUsaElMesEnCursoYSinDatosDevuelveCeros() {
        conteos();
        when(vehiculoRepository.findAll()).thenReturn(List.of());
        when(programacionRepository.findAll()).thenReturn(List.of());
        when(ordenTrabajoRepository.findAll()).thenReturn(List.of());

        DashboardResponse r = servicio.obtener(null, null);

        assertEquals(LocalDate.of(2026, 12, 1), r.desde());
        assertEquals(LocalDate.of(2026, 12, 8), r.hasta());
        assertEquals(0.0, r.disponibilidadFlota());
        assertEquals(0.0, r.cumplimientoPreventivo());
        assertEquals(BigDecimal.ZERO, r.costoMantenimiento());
        assertEquals(0.0, r.tiempoPromedioTallerDias());
        assertTrue(r.topCostoVehiculos().isEmpty());
    }

    @Test
    void rechazaUnPeriodoInvertido() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.obtener(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 1)));

        assertEquals("La fecha inicial no puede ser posterior a la fecha final.", ex.getMessage());
        verify(vehiculoRepository, never()).findAll();
    }

    @Test
    void elTopSeLimitaACincoVehiculosYToleraDatosIncompletos() {
        LocalDateTime d = LocalDateTime.of(2026, 12, 2, 8, 0);
        List<OrdenTrabajo> cerradas = new java.util.ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            cerradas.add(orden(vehiculo("P-" + i, "ACTIVO"), "PREVENTIVA", "CERRADA", i + "0.00", d, d.plusHours(12)));
        }
        cerradas.add(orden(null, "CORRECTIVA", "CERRADA", null, d, d.plusHours(12)));
        cerradas.add(orden(hilux, null, "CERRADA", "5.00", null, d));

        List<DashboardResponse.CostoVehiculo> top = DashboardService.topCostoPorVehiculo(cerradas);

        assertEquals(DashboardService.TOP_VEHICULOS, top.size());
        assertEquals("P-7", top.get(0).placa());
        assertEquals(0.5, DashboardService.tiempoPromedioTallerDias(cerradas));
        assertEquals(new BigDecimal("285.00"), DashboardService.costoTotal(cerradas));
    }
}
