package pe.flotasegura.dashboard.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.dashboard.dto.DashboardResponse.CostoPorKmVehiculo;
import pe.flotasegura.dashboard.service.DashboardService.Periodo;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.LecturaKilometrajeRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    @Mock
    private LecturaKilometrajeRepository lecturaRepository;

    private DashboardService servicio;

    /** "Ahora" en las pruebas: 8 de diciembre de 2026, 15:00. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 8, 15, 0);
    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 8);

    private final Vehiculo hilux = vehiculo(1L, "V1A-723", "ACTIVO");
    private final Vehiculo isuzu = vehiculo(2L, "T3C-215", "EN_TALLER");

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-08T15:00:00Z"), ZoneOffset.UTC);
        servicio = new DashboardService(vehiculoRepository, ordenTrabajoRepository, alertaRepository,
                reporteFallaRepository, repuestoRepository, programacionRepository, lecturaRepository, reloj);
    }

    private static Vehiculo vehiculo(Long id, String placa, String estado) {
        Vehiculo vehiculo = new Vehiculo(null, placa, "Marca", "Modelo", 2021, "Camioneta", 10000, estado);
        ReflectionTestUtils.setField(vehiculo, "id", id);
        return vehiculo;
    }

    private static LocalDateTime dic(int dia, int hora) {
        return LocalDateTime.of(2026, 12, dia, hora, 0);
    }

    private static OrdenTrabajo orden(Vehiculo vehiculo, String tipo, String estado, String costo,
                                      LocalDateTime apertura, LocalDateTime cierre) {
        return new OrdenTrabajo(vehiculo, null, null, null, "OT", tipo, estado, 10000,
                BigDecimal.ZERO, costo == null ? null : new BigDecimal(costo), apertura, cierre);
    }

    private static ProgramacionMantenimiento programacion(String estado, LocalDate proximaFecha) {
        return new ProgramacionMantenimiento(null, null, 1000, LocalDate.of(2026, 1, 1), 6000, proximaFecha, estado);
    }

    private static LecturaKilometraje lectura(Vehiculo vehiculo, int km, LocalDateTime fecha) {
        return new LecturaKilometraje(vehiculo, null, km, fecha);
    }

    private static Periodo periodo() {
        return new Periodo(DESDE, HASTA, AHORA);
    }

    @Test
    void todosLosIndicadoresConFechaRespetanElPeriodo() {
        when(vehiculoRepository.findAll()).thenReturn(List.of(hilux, isuzu, vehiculo(3L, "F6F-330", "INACTIVO")));
        when(ordenTrabajoRepository.findAll()).thenReturn(List.of(
                orden(hilux, "PREVENTIVA", "CERRADA", "120.00", dic(1, 9), dic(2, 9)),
                orden(isuzu, "CORRECTIVA", "CERRADA", "980.50", dic(3, 9), dic(5, 9)),
                // sigue abierta y se superpone con la anterior: el taller se cuenta una sola vez
                orden(isuzu, "PREVENTIVA", "EN_PROCESO", null, dic(4, 9), null),
                // fuera del periodo
                orden(hilux, "PREVENTIVA", "CERRADA", "999.00", LocalDateTime.of(2026, 10, 1, 9, 0),
                        LocalDateTime.of(2026, 10, 2, 9, 0)),
                // anulada: no cuenta como tiempo en taller ni como pendiente
                orden(hilux, "CORRECTIVA", "ANULADA", null, dic(6, 9), null)));
        when(alertaRepository.findAll()).thenReturn(List.of(
                new Alerta(hilux, "DOCUMENTO", "ALTA", "SOAT por vencer", dic(2, 8), false),
                new Alerta(hilux, "DOCUMENTO", "ALTA", "Atendida", dic(3, 8), true),
                new Alerta(isuzu, "KM", "MEDIA", "De otro mes", LocalDateTime.of(2026, 11, 1, 8, 0), false)));
        when(reporteFallaRepository.findAll()).thenReturn(List.of(
                new ReporteFalla(isuzu, null, "Frenos", "ALTA", null, dic(4, 10), "ABIERTO"),
                new ReporteFalla(isuzu, null, "Luces", "BAJA", null, dic(4, 11), "OT_CREADA"),
                new ReporteFalla(hilux, null, "Ruido", "BAJA", null, LocalDateTime.of(2026, 11, 3, 9, 0), "ABIERTO")));
        when(programacionRepository.findAll()).thenReturn(List.of(
                programacion("VENCIDO", LocalDate.of(2026, 12, 5)),
                programacion("VENCIDO", LocalDate.of(2026, 11, 20)),
                programacion("PENDIENTE", LocalDate.of(2026, 12, 6))));
        when(lecturaRepository.findAll()).thenReturn(List.of(
                lectura(hilux, 10000, LocalDateTime.of(2026, 11, 30, 18, 0)),
                lectura(hilux, 10600, dic(5, 18)),
                lectura(isuzu, 50000, dic(2, 7)),
                lectura(isuzu, 50980, dic(7, 7))));
        when(repuestoRepository.countBajoStock()).thenReturn(4L);

        DashboardResponse r = servicio.obtener(DESDE, HASTA);

        assertEquals(3, r.totalVehiculos());
        assertEquals(4, r.repuestosBajoStock());
        assertEquals(1, r.ordenesAbiertas());
        assertEquals(1, r.alertasPendientes());
        assertEquals(1, r.fallasAbiertas());
        // periodo: 10 980 min x 2 vehículos; en taller: Hilux 1 día + Isuzu del 3/12 9:00 al 8/12 15:00
        assertEquals(59.0, r.disponibilidadFlota());
        // 1 preventiva cerrada frente a 1 programación vencida en el periodo
        assertEquals(50.0, r.cumplimientoPreventivo());
        assertEquals(new BigDecimal("1100.50"), r.costoMantenimiento());
        assertEquals(1.5, r.tiempoPromedioTallerDias());
        assertEquals(2, r.ordenesPreventivas());
        assertEquals(2, r.ordenesCorrectivas());

        List<CostoPorKmVehiculo> top = r.topCostoPorKm();
        assertEquals(2, top.size());
        assertEquals("T3C-215", top.get(0).placa());
        assertEquals(980, top.get(0).kmRecorridos());
        assertEquals(new BigDecimal("1.00"), top.get(0).costoPorKm());
        assertEquals("V1A-723", top.get(1).placa());
        assertEquals(600, top.get(1).kmRecorridos());
        assertEquals(new BigDecimal("0.20"), top.get(1).costoPorKm());
    }

    @Test
    void sinFechasUsaElMesEnCursoYSinDatosDevuelveVacios() {
        when(vehiculoRepository.findAll()).thenReturn(List.of());
        when(ordenTrabajoRepository.findAll()).thenReturn(List.of());
        when(alertaRepository.findAll()).thenReturn(List.of());
        when(reporteFallaRepository.findAll()).thenReturn(List.of());
        when(programacionRepository.findAll()).thenReturn(List.of());
        when(lecturaRepository.findAll()).thenReturn(List.of());

        DashboardResponse r = servicio.obtener(null, null);

        assertEquals(DESDE, r.desde());
        assertEquals(HASTA, r.hasta());
        assertNull(r.disponibilidadFlota());
        assertNull(r.cumplimientoPreventivo());
        assertEquals(BigDecimal.ZERO, r.costoMantenimiento());
        assertEquals(0.0, r.tiempoPromedioTallerDias());
        assertTrue(r.topCostoPorKm().isEmpty());
    }

    @Test
    void rechazaUnPeriodoInvertido() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> servicio.obtener(HASTA, DESDE));

        assertEquals("La fecha inicial no puede ser posterior a la fecha final.", ex.getMessage());
        verify(vehiculoRepository, never()).findAll();
    }

    @Test
    void unPeriodoFuturoNoTieneDisponibilidad() {
        Periodo futuro = new Periodo(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), AHORA);

        assertEquals(0, futuro.minutos());
        assertNull(DashboardService.disponibilidad(List.of(hilux), List.of(), futuro));
    }

    @Test
    void sinOrdenesLaFlotaEstuvoDisponibleTodoElPeriodo() {
        assertEquals(100.0, DashboardService.disponibilidad(List.of(hilux, isuzu), List.of(), periodo()));
    }

    @Test
    void cumplimientoCompletoSiNoHayVencidas() {
        List<OrdenTrabajo> cerradas = List.of(orden(hilux, "PREVENTIVO", "CERRADA", "50", dic(1, 9), dic(1, 12)));

        assertEquals(100.0, DashboardService.cumplimientoPreventivo(cerradas, List.of(), periodo()));
    }

    @Test
    void elRankingExcluyeVehiculosSinKmYSeLimitaACinco() {
        List<OrdenTrabajo> cerradas = new ArrayList<>();
        List<LecturaKilometraje> lecturas = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            Vehiculo v = vehiculo(10L + i, "P-" + i, "ACTIVO");
            cerradas.add(orden(v, "PREVENTIVA", "CERRADA", i + "00.00", dic(2, 8), dic(2, 12)));
            lecturas.add(lectura(v, 1000, dic(1, 8)));
            lecturas.add(lectura(v, 2000, dic(6, 8)));
        }
        // con costo pero sin lecturas en el periodo: no se puede comparar por km
        Vehiculo sinLecturas = vehiculo(30L, "S-1", "ACTIVO");
        cerradas.add(orden(sinLecturas, "CORRECTIVA", "CERRADA", "5000.00", dic(3, 8), dic(3, 12)));
        lecturas.add(lectura(sinLecturas, 500, LocalDateTime.of(2026, 11, 1, 8, 0)));
        // órdenes sin vehículo o sin costo no rompen el cálculo
        cerradas.add(orden(null, "CORRECTIVA", "CERRADA", "10.00", dic(3, 8), dic(3, 9)));

        List<CostoPorKmVehiculo> top = DashboardService.topCostoPorKm(cerradas, lecturas, periodo());

        assertEquals(DashboardService.TOP_VEHICULOS, top.size());
        assertEquals("P-7", top.get(0).placa());
        assertEquals(new BigDecimal("0.70"), top.get(0).costoPorKm());
        assertTrue(top.stream().noneMatch(c -> c.placa().equals("S-1")));
    }

    @Test
    void tiempoEnTallerIgnoraOrdenesSinFechas() {
        List<OrdenTrabajo> cerradas = List.of(
                orden(hilux, "PREVENTIVA", "CERRADA", null, dic(2, 8), dic(2, 20)),
                orden(hilux, "PREVENTIVA", "CERRADA", "5.00", null, dic(2, 8)));

        assertEquals(0.5, DashboardService.tiempoPromedioTallerDias(cerradas));
        assertEquals(new BigDecimal("5.00"), DashboardService.costoTotal(cerradas));
    }
}
