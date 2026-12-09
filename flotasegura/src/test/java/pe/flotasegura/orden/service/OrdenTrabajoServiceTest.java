package pe.flotasegura.orden.service;

import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.mantenimiento.service.EstadoMantenimientoService;
import pe.flotasegura.orden.dto.CambioEstadoRequest;
import pe.flotasegura.orden.dto.ConsumoRepuestoRequest;
import pe.flotasegura.orden.dto.OrdenTrabajoRequest;
import pe.flotasegura.orden.model.DetalleOrdenRepuesto;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.repository.DetalleOrdenRepuestoRepository;
import pe.flotasegura.orden.repository.HistorialEstadoOrdenRepository;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.model.MovimientoInventario;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.repository.MovimientoInventarioRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrdenTrabajoServiceTest {

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @Mock
    private HistorialEstadoOrdenRepository historialEstadoOrdenRepository;

    @Mock
    private DetalleOrdenRepuestoRepository detalleOrdenRepuestoRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProgramacionMantenimientoRepository programacionMantenimientoRepository;

    @Mock
    private ReporteFallaRepository reporteFallaRepository;

    @Mock
    private RepuestoRepository repuestoRepository;

    @Mock
    private MovimientoInventarioRepository movimientoInventarioRepository;

    @Mock
    private EstadoMantenimientoService estadoMantenimientoService;

    @InjectMocks
    private OrdenTrabajoService ordenTrabajoService;

    private Vehiculo vehiculo() {
        return new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    private Usuario mecanico() {
        return new Usuario(new Rol("MECANICO", "Taller"), "Pedro", "Gómez",
                "pedro@flotasegura.com", "hash", "Q2", true, LocalDateTime.now());
    }

    private ProgramacionMantenimiento programacion(Vehiculo vehiculo) {
        PlanMantenimiento plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA",
                5000, 180, 500, true);
        return new ProgramacionMantenimiento(vehiculo, plan, 10000,
                LocalDate.of(2024, 1, 1), 15000, LocalDate.of(2024, 6, 29), "PENDIENTE");
    }

    private ReporteFalla reporte(Vehiculo vehiculo) {
        return new ReporteFalla(vehiculo, mecanico(), "Falla", "ALTA",
                null, LocalDateTime.now(), "ABIERTO");
    }

    private OrdenTrabajo orden(String estado, BigDecimal manoObra, BigDecimal total) {
        return new OrdenTrabajo(vehiculo(), null, null, mecanico(), "OT-0001",
                "PREVENTIVO", estado, 15000, manoObra, total, LocalDateTime.now(), null);
    }

    private OrdenTrabajoRequest request() {
        return new OrdenTrabajoRequest(1L, 1L, null, 2L, "OT-0001",
                "PREVENTIVO", null, 15000, null);
    }

    @Test
    void registrarCreaLaOrdenConHistorialInicial() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(programacionMantenimientoRepository.findById(1L))
                .thenReturn(Optional.of(programacion(vehiculo())));
        when(ordenTrabajoRepository.existsByCodigoIgnoreCase("OT-0001")).thenReturn(false);
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajo resultado = ordenTrabajoService.registrar(request());

        assertEquals("ABIERTA", resultado.getEstado());
        assertEquals(0, BigDecimal.ZERO.compareTo(resultado.getCostoTotal()));
        assertEquals(0, BigDecimal.ZERO.compareTo(resultado.getCostoManoObra()));
        assertNotNull(resultado.getFechaApertura());
        verify(historialEstadoOrdenRepository).save(any());
    }

    @Test
    void registrarRechazaCodigoDuplicado() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(programacionMantenimientoRepository.findById(1L))
                .thenReturn(Optional.of(programacion(vehiculo())));
        when(ordenTrabajoRepository.existsByCodigoIgnoreCase("OT-0001")).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> ordenTrabajoService.registrar(request()));

        verify(ordenTrabajoRepository, never()).save(any(OrdenTrabajo.class));
    }

    @Test
    void registrarGeneraCodigoCuandoEsNulo() {
        String prefijo = "OT-" + LocalDate.now().getYear() + "-";
        String esperado = prefijo + "0006";
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(programacionMantenimientoRepository.findById(1L))
                .thenReturn(Optional.of(programacion(vehiculo())));
        when(ordenTrabajoRepository.countByCodigoStartingWith(prefijo)).thenReturn(5L);
        when(ordenTrabajoRepository.existsByCodigo(esperado)).thenReturn(false);
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajoRequest sinCodigo = new OrdenTrabajoRequest(1L, 1L, null, 2L, null,
                "PREVENTIVO", null, 15000, null);

        OrdenTrabajo resultado = ordenTrabajoService.registrar(sinCodigo);

        assertEquals(esperado, resultado.getCodigo());
    }

    @Test
    void registrarPreservaCodigoSuministrado() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(programacionMantenimientoRepository.findById(1L))
                .thenReturn(Optional.of(programacion(vehiculo())));
        when(ordenTrabajoRepository.existsByCodigoIgnoreCase("OT-2026-0100")).thenReturn(false);
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajoRequest conCodigo = new OrdenTrabajoRequest(1L, 1L, null, 2L, "OT-2026-0100",
                "PREVENTIVO", null, 15000, null);

        OrdenTrabajo resultado = ordenTrabajoService.registrar(conCodigo);

        assertEquals("OT-2026-0100", resultado.getCodigo());
    }

    @Test
    void registrarRechazaPreventivaSinProgramacion() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));

        OrdenTrabajoRequest sinProgramacion = new OrdenTrabajoRequest(1L, null, null, 2L, null,
                "PREVENTIVA", null, 15000, null);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> ordenTrabajoService.registrar(sinProgramacion));
        assertEquals("Una orden preventiva requiere una programación.", ex.getMessage());
        verify(ordenTrabajoRepository, never()).save(any(OrdenTrabajo.class));
    }

    @Test
    void registrarRechazaCorrectivaSinReporte() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));

        OrdenTrabajoRequest sinReporte = new OrdenTrabajoRequest(1L, null, null, 2L, null,
                "CORRECTIVA", null, 15000, null);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> ordenTrabajoService.registrar(sinReporte));
        assertEquals("Una orden correctiva requiere un reporte de falla.", ex.getMessage());
        verify(ordenTrabajoRepository, never()).save(any(OrdenTrabajo.class));
    }

    @Test
    void registrarNormalizaTipoPreventivoAPreventiva() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(programacionMantenimientoRepository.findById(1L))
                .thenReturn(Optional.of(programacion(vehiculo())));
        when(ordenTrabajoRepository.existsByCodigoIgnoreCase("OT-0001")).thenReturn(false);
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajoRequest preventivo = new OrdenTrabajoRequest(1L, 1L, null, 2L, "OT-0001",
                "preventivo", null, 15000, null);

        OrdenTrabajo resultado = ordenTrabajoService.registrar(preventivo);

        assertEquals("PREVENTIVA", resultado.getTipo());
    }

    @Test
    void registrarRechazaTipoInvalido() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));

        OrdenTrabajoRequest tipoInvalido = new OrdenTrabajoRequest(1L, null, null, 2L, null,
                "EXTRA", null, 15000, null);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> ordenTrabajoService.registrar(tipoInvalido));
        assertEquals("Tipo de orden inválido. Use PREVENTIVA o CORRECTIVA.", ex.getMessage());
    }

    @Test
    void listarFiltraPorEstadoMecanicoYVehiculo() {
        Vehiculo vehiculoUno = vehiculo();
        ReflectionTestUtils.setField(vehiculoUno, "id", 1L);
        Vehiculo vehiculoDos = new Vehiculo(null, "XYZ-999", "Nissan", "Frontier", 2018,
                "CAMIONETA", 100000, "ACTIVO");
        ReflectionTestUtils.setField(vehiculoDos, "id", 2L);

        Usuario mecanicoDos = mecanico();
        ReflectionTestUtils.setField(mecanicoDos, "id", 2L);
        Usuario mecanicoTres = new Usuario(new Rol("MECANICO", "Taller"), "Jorge", "Flores",
                "jorge@flotasegura.com", "hash", null, true, LocalDateTime.now());
        ReflectionTestUtils.setField(mecanicoTres, "id", 3L);

        OrdenTrabajo ordenUno = new OrdenTrabajo(vehiculoUno, null, null, mecanicoDos, "OT-1",
                "PREVENTIVA", "ABIERTA", 15000, BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDateTime.now(), null);
        OrdenTrabajo ordenDos = new OrdenTrabajo(vehiculoDos, null, null, mecanicoTres, "OT-2",
                "CORRECTIVA", "CERRADA", 100000, BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDateTime.now(), null);
        when(ordenTrabajoRepository.findAll()).thenReturn(List.of(ordenUno, ordenDos));

        assertEquals(1, ordenTrabajoService.listar("abierta", null, null).size());
        assertEquals(1, ordenTrabajoService.listar(null, 3L, null).size());
        assertEquals(1, ordenTrabajoService.listar(null, null, 1L).size());
        assertEquals(2, ordenTrabajoService.listar(null, null, null).size());
    }

    @Test
    void cambiarEstadoACerradaFijaLaFechaDeCierre() {
        OrdenTrabajo orden = orden("EN_PROCESO", new BigDecimal("120.00"), new BigDecimal("120.00"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajo resultado = ordenTrabajoService.cambiarEstado(
                1L, new CambioEstadoRequest("CERRADA", 2L, "Trabajo finalizado"));

        assertEquals("CERRADA", resultado.getEstado());
        assertNotNull(resultado.getFechaCierre());
        verify(historialEstadoOrdenRepository).save(any());
        verify(estadoMantenimientoService).recalcularVehiculo(orden.getVehiculo());
    }

    @Test
    void cambiarEstadoACerradaEnPreventivaReiniciaProgramacionYRestauraVehiculoActivo() {
        Vehiculo vehiculo = vehiculo();
        vehiculo.setEstado("EN_TALLER");
        vehiculo.setKmActual(21000);
        ProgramacionMantenimiento prog = programacion(vehiculo);
        OrdenTrabajo orden = new OrdenTrabajo(vehiculo, prog, null, mecanico(), "OT-2026-0001",
                "PREVENTIVA", "EN_PROCESO", 21000, BigDecimal.ZERO, BigDecimal.ZERO,
                LocalDateTime.now(), null);
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajo resultado = ordenTrabajoService.cambiarEstado(
                1L, new CambioEstadoRequest("CERRADA", 2L, "Preventivo completado"));

        assertEquals("CERRADA", resultado.getEstado());
        assertEquals("ACTIVO", vehiculo.getEstado());
        assertEquals(21000, prog.getUltimoKm());
        assertEquals(26000, prog.getProximoKm());
        verify(programacionMantenimientoRepository).save(prog);
        verify(vehiculoRepository).save(vehiculo);
        verify(estadoMantenimientoService).recalcularVehiculo(vehiculo);
    }

    @Test
    void cambiarEstadoANoCerradaNoFijaFechaDeCierre() {
        OrdenTrabajo orden = orden("ABIERTA", new BigDecimal("120.00"), new BigDecimal("120.00"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(mecanico()));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialEstadoOrdenRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajo resultado = ordenTrabajoService.cambiarEstado(
                1L, new CambioEstadoRequest("EN_PROCESO", 2L, null));

        assertEquals("EN_PROCESO", resultado.getEstado());
        assertEquals("EN_TALLER", resultado.getVehiculo().getEstado());
        assertNull(resultado.getFechaCierre());
        verify(vehiculoRepository).save(resultado.getVehiculo());
    }

    @Test
    void agregarRepuestoDescuentaStockYRecalculaCostoTotal() {
        OrdenTrabajo orden = orden("ABIERTA", new BigDecimal("120.00"), new BigDecimal("120.00"));
        Repuesto repuesto = new Repuesto("FIL-001", "Filtro de aceite", "UND", 10, 5,
                new BigDecimal("35.50"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));
        when(repuestoRepository.findById(3L)).thenReturn(Optional.of(repuesto));
        when(detalleOrdenRepuestoRepository.findByOrdenId(1L)).thenReturn(List.of());
        when(detalleOrdenRepuestoRepository.save(any(DetalleOrdenRepuesto.class)))
                .thenAnswer(i -> i.getArgument(0));
        when(repuestoRepository.save(any(Repuesto.class))).thenAnswer(i -> i.getArgument(0));
        when(movimientoInventarioRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(i -> i.getArgument(0));
        when(ordenTrabajoRepository.save(any(OrdenTrabajo.class))).thenAnswer(i -> i.getArgument(0));

        DetalleOrdenRepuesto detalle = ordenTrabajoService.agregarRepuesto(
                1L, new ConsumoRepuestoRequest(3L, 2));

        assertEquals(8, repuesto.getStockActual());
        assertEquals(0, new BigDecimal("71.00").compareTo(detalle.getSubtotal()));
        assertEquals(0, new BigDecimal("191.00").compareTo(orden.getCostoTotal()));
        verify(movimientoInventarioRepository).save(any(MovimientoInventario.class));
    }

    @Test
    void agregarRepuestoRechazaStockInsuficiente() {
        OrdenTrabajo orden = orden("ABIERTA", new BigDecimal("120.00"), new BigDecimal("120.00"));
        Repuesto repuesto = new Repuesto("FIL-001", "Filtro de aceite", "UND", 1, 5,
                new BigDecimal("35.50"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));
        when(repuestoRepository.findById(3L)).thenReturn(Optional.of(repuesto));

        assertThrows(ReglaNegocioException.class,
                () -> ordenTrabajoService.agregarRepuesto(1L, new ConsumoRepuestoRequest(3L, 2)));

        verify(detalleOrdenRepuestoRepository, never()).save(any(DetalleOrdenRepuesto.class));
    }

    @Test
    void cambiarEstadoRechazaTransicionInvalida() {
        OrdenTrabajo orden = orden("ABIERTA", new BigDecimal("120.00"), new BigDecimal("120.00"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));

        assertThrows(ReglaNegocioException.class, () -> ordenTrabajoService.cambiarEstado(
                1L, new CambioEstadoRequest("CERRADA", 2L, "Salto inválido")));

        verify(ordenTrabajoRepository, never()).save(any(OrdenTrabajo.class));
        verify(historialEstadoOrdenRepository, never()).save(any());
    }

    @Test
    void agregarRepuestoRechazaOrdenCerrada() {
        OrdenTrabajo orden = orden("CERRADA", new BigDecimal("120.00"), new BigDecimal("120.00"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));

        assertThrows(ReglaNegocioException.class,
                () -> ordenTrabajoService.agregarRepuesto(1L, new ConsumoRepuestoRequest(3L, 2)));

        verify(repuestoRepository, never()).findById(anyLong());
    }

    @Test
    void agregarRepuestoRechazaOrdenAnulada() {
        OrdenTrabajo orden = orden("ANULADA", new BigDecimal("120.00"), new BigDecimal("120.00"));
        when(ordenTrabajoRepository.findById(1L)).thenReturn(Optional.of(orden));

        assertThrows(ReglaNegocioException.class,
                () -> ordenTrabajoService.agregarRepuesto(1L, new ConsumoRepuestoRequest(3L, 2)));

        verify(repuestoRepository, never()).findById(anyLong());
    }
}
