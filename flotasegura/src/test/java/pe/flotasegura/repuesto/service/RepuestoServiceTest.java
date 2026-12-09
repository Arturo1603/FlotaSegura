package pe.flotasegura.repuesto.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.repuesto.dto.MovimientoInventarioRequest;
import pe.flotasegura.repuesto.dto.MovimientoInventarioResponse;
import pe.flotasegura.repuesto.dto.RepuestoRequest;
import pe.flotasegura.repuesto.model.MovimientoInventario;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.repository.MovimientoInventarioRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.flotasegura.repuesto.dto.RepuestoResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

@ExtendWith(MockitoExtension.class)
class RepuestoServiceTest {

    @Mock
    private RepuestoRepository repuestoRepository;

    @Mock
    private MovimientoInventarioRepository movimientoInventarioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private RepuestoService repuestoService;

    private Repuesto repuesto(int stock) {
        return new Repuesto("FIL-001", "Filtro de aceite", "UND", stock, 5,
                new BigDecimal("35.50"));
    }

    private Usuario usuario() {
        return new Usuario(new Rol("ALMACEN", "Almacén"), "Juan", "Pérez",
                "juan@flotasegura.com", "hash", "Q1", true, LocalDateTime.now());
    }

    @Test
    void registrarGuardaElRepuesto() {
        when(repuestoRepository.existsByCodigoIgnoreCase("FIL-001")).thenReturn(false);
        when(repuestoRepository.save(any(Repuesto.class))).thenAnswer(i -> i.getArgument(0));
        RepuestoRequest request = new RepuestoRequest("FIL-001", "Filtro de aceite", "UND",
                20, 5, new BigDecimal("35.50"));

        Repuesto resultado = repuestoService.registrar(request);

        assertEquals("FIL-001", resultado.getCodigo());
        assertEquals(20, resultado.getStockActual());
    }

    @Test
    void registrarRechazaCodigoDuplicado() {
        when(repuestoRepository.existsByCodigoIgnoreCase("FIL-001")).thenReturn(true);
        RepuestoRequest request = new RepuestoRequest("FIL-001", "Filtro", "UND",
                20, 5, new BigDecimal("35.50"));

        assertThrows(ReglaNegocioException.class, () -> repuestoService.registrar(request));

        verify(repuestoRepository, never()).save(any(Repuesto.class));
    }

    @Test
    void buscarPorIdLanzaExcepcionSiNoExiste() {
        when(repuestoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> repuestoService.buscarPorId(99L));
    }

    @Test
    void listarMovimientosCalculaElSaldoDescendente() {
        Repuesto repuesto = repuesto(24);
        Usuario usuario = usuario();
        MovimientoInventario salidaReciente = new MovimientoInventario(repuesto, usuario, "SALIDA", 1,
                "Consumo reciente", LocalDateTime.of(2026, 11, 28, 15, 35));
        MovimientoInventario salidaAntigua = new MovimientoInventario(repuesto, usuario, "SALIDA", 1,
                "Consumo antiguo", LocalDateTime.of(2025, 8, 15, 11, 0));
        MovimientoInventario entradaInicial = new MovimientoInventario(repuesto, usuario, "ENTRADA", 40,
                "Compra inicial", LocalDateTime.of(2025, 1, 15, 10, 0));
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(repuesto));
        when(movimientoInventarioRepository.findByRepuestoIdOrderByFechaDesc(1L))
                .thenReturn(List.of(salidaReciente, salidaAntigua, entradaInicial));

        List<MovimientoInventarioResponse> resultado = repuestoService.listarMovimientos(1L);

        assertEquals(3, resultado.size());
        assertEquals(24, resultado.get(0).saldo());
        assertEquals(25, resultado.get(1).saldo());
        assertEquals(26, resultado.get(2).saldo());
    }

    @Test
    void listarMovimientosDevuelveListaVaciaSinMovimientos() {
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(repuesto(24)));
        when(movimientoInventarioRepository.findByRepuestoIdOrderByFechaDesc(1L))
                .thenReturn(List.of());

        List<MovimientoInventarioResponse> resultado = repuestoService.listarMovimientos(1L);

        assertEquals(0, resultado.size());
    }

    @Test
    void registrarMovimientoEntradaAumentaElStock() {
        Repuesto repuesto = repuesto(20);
        Usuario usuario = usuario();
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(repuesto));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(repuestoRepository.save(any(Repuesto.class))).thenAnswer(i -> i.getArgument(0));
        when(movimientoInventarioRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(i -> i.getArgument(0));

        MovimientoInventario movimiento = repuestoService.registrarMovimiento(
                1L, 2L, new MovimientoInventarioRequest( "ENTRADA", 10, "Compra"));

        assertEquals(30, repuesto.getStockActual());
        assertEquals("ENTRADA", movimiento.getTipo());
        verify(repuestoRepository).save(repuesto);
    }

    @Test
    void registrarMovimientoSalidaDisminuyeElStock() {
        Repuesto repuesto = repuesto(20);
        Usuario usuario = usuario();
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(repuesto));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(repuestoRepository.save(any(Repuesto.class))).thenAnswer(i -> i.getArgument(0));
        when(movimientoInventarioRepository.save(any(MovimientoInventario.class)))
                .thenAnswer(i -> i.getArgument(0));

        MovimientoInventario movimiento = repuestoService.registrarMovimiento(
                1L, 2L, new MovimientoInventarioRequest( "SALIDA", 5, "Consumo"));

        assertEquals(15, repuesto.getStockActual());
        assertEquals("SALIDA", movimiento.getTipo());
    }

    @Test
    void registrarMovimientoRechazaStockInsuficiente() {
        Repuesto repuesto = repuesto(3);
        Usuario usuario = usuario();
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(repuesto));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));

        assertThrows(ReglaNegocioException.class, () -> repuestoService.registrarMovimiento(
                1L, 2L, new MovimientoInventarioRequest( "SALIDA", 10, "Consumo")));

        assertEquals(3, repuesto.getStockActual());

        verify(repuestoRepository, never()).save(any(Repuesto.class));

        verify(movimientoInventarioRepository, never()).save(any(MovimientoInventario.class));
    }

    @Test
    void registrarMovimientoRechazaTipoInvalido() {
        Repuesto repuesto = repuesto(20);
        Usuario usuario = usuario();
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(repuesto));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));

        assertThrows(ReglaNegocioException.class, () -> repuestoService.registrarMovimiento(
                1L, 2L, new MovimientoInventarioRequest( "OTRO", 1, "x")));

        verify(movimientoInventarioRepository, never()).save(any(MovimientoInventario.class));
    }
    @Test
    void salidaGeneraAlertaCuandoElStockQuedaDebajoDelMinimo() {
        Repuesto repuesto = repuesto(10);

        when(repuestoRepository.findById(1L))
                .thenReturn(Optional.of(repuesto));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(usuario()));

        when(movimientoInventarioRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        repuestoService.registrarMovimiento(
                1L, 2L,
                new MovimientoInventarioRequest(
                        "SALIDA", 6, "Consumo"));

        assertEquals(4, repuesto.getStockActual());
        assertTrue(RepuestoResponse.from(repuesto).stockBajo());
    }

    @Test
    void stockIgualAlMinimoNoGeneraAlerta() {
        Repuesto repuesto = repuesto(5);

        assertFalse(RepuestoResponse.from(repuesto).stockBajo());
    }

    @Test
    void entradaEliminaLaAlertaAlRecuperarElStock() {
        Repuesto repuesto = repuesto(3);

        when(repuestoRepository.findById(1L))
                .thenReturn(Optional.of(repuesto));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(usuario()));

        when(movimientoInventarioRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        assertTrue(RepuestoResponse.from(repuesto).stockBajo());

        repuestoService.registrarMovimiento(
                1L, 2L,
                new MovimientoInventarioRequest(
                        "ENTRADA", 10, "Reposición"));

        assertEquals(13, repuesto.getStockActual());
        assertFalse(RepuestoResponse.from(repuesto).stockBajo());
    }

    @Test
    void actualizarConservaElStockActual() {
        Repuesto repuesto = repuesto(20);

        when(repuestoRepository.findById(1L))
                .thenReturn(Optional.of(repuesto));

        when(repuestoRepository.save(repuesto))
                .thenReturn(repuesto);

        RepuestoRequest request = new RepuestoRequest(
                "FIL-001", "Filtro actualizado", "UND",
                100, 5, new BigDecimal("35.50"));

        Repuesto resultado = repuestoService.actualizar(1L, request);

        assertEquals(20, resultado.getStockActual());
        assertEquals("Filtro actualizado", resultado.getNombre());
    }

    @Test
    void listarDevuelveLosRepuestos() {
        Repuesto repuesto = repuesto(20);

        when(repuestoRepository.findAll())
                .thenReturn(List.of(repuesto));

        assertEquals(List.of(repuesto), repuestoService.listar());
    }

    @Test
    void eliminarBorraElRepuesto() {
        Repuesto repuesto = repuesto(20);

        when(repuestoRepository.findById(1L))
                .thenReturn(Optional.of(repuesto));

        repuestoService.eliminar(1L);

        verify(repuestoRepository).delete(repuesto);
    }

    @Test
    void actualizarRechazaCodigoDuplicado() {
        when(repuestoRepository.findById(1L))
                .thenReturn(Optional.of(repuesto(20)));

        when(repuestoRepository.existsByCodigoIgnoreCaseAndIdNot(
                "FIL-001", 1L)).thenReturn(true);

        RepuestoRequest request = new RepuestoRequest(
                "FIL-001", "Filtro", "UND",
                20, 5, new BigDecimal("35.50"));

        assertThrows(ReglaNegocioException.class,
                () -> repuestoService.actualizar(1L, request));

        verify(repuestoRepository, never()).save(any());
    }

    @Test
    void registrarMovimientoRechazaUsuarioInexistente() {
        when(repuestoRepository.findById(1L))
                .thenReturn(Optional.of(repuesto(20)));

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> repuestoService.registrarMovimiento(
                        1L, 99L,
                        new MovimientoInventarioRequest(
                                "ENTRADA", 5, "Compra")));

        verify(movimientoInventarioRepository, never()).save(any());
    }
}
