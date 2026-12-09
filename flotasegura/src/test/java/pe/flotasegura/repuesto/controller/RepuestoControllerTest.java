package pe.flotasegura.repuesto.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.repuesto.dto.RepuestoRequest;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.service.RepuestoService;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.repuesto.dto.MovimientoInventarioRequest;
import pe.flotasegura.repuesto.model.MovimientoInventario;
import pe.flotasegura.security.JwtService;
import pe.flotasegura.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

@ExtendWith(MockitoExtension.class)
class RepuestoControllerTest {

    @Mock
    private RepuestoService repuestoService;

    @InjectMocks
    private RepuestoController repuestoController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    private Repuesto repuesto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(repuestoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        repuesto = new Repuesto("FIL-001", "Filtro de aceite", "UND", 20, 5,
                new BigDecimal("35.50"));
    }

    @Test
    void listarDevuelve200ConLosRepuestos() throws Exception {
        when(repuestoService.listar()).thenReturn(List.of(repuesto));

        mockMvc.perform(get("/api/v1/repuestos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("FIL-001"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(repuestoService.registrar(any(RepuestoRequest.class))).thenReturn(repuesto);
        RepuestoRequest request = new RepuestoRequest("FIL-001", "Filtro de aceite", "UND",
                20, 5, new BigDecimal("35.50"));

        mockMvc.perform(post("/api/v1/repuestos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("FIL-001"));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(repuestoService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un repuesto con el ID 99."));

        mockMvc.perform(get("/api/v1/repuestos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }

    private UsernamePasswordAuthenticationToken autenticacionJefe() {
        return new UsernamePasswordAuthenticationToken(
                new JwtService.JwtClaims(
                        2L, "jefe@prueba.pe", "Jefe de Flota", 0L),
                null,
                List.of(new SimpleGrantedAuthority("Jefe de Flota"))
        );
    }

    @Test
    void listarIdentificaRepuestosConStockBajo() throws Exception {
        repuesto.setStockActual(3);

        when(repuestoService.listar()).thenReturn(List.of(repuesto));

        mockMvc.perform(get("/api/v1/repuestos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockBajo").value(true));
    }

    @Test
    void registrarMovimientoDevuelve201() throws Exception {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(2L);

        repuesto.setStockActual(25);

        MovimientoInventario movimiento = new MovimientoInventario(
                repuesto, usuario, "ENTRADA", 5,
                "Compra", LocalDateTime.of(2026, 12, 9, 10, 0));

        when(repuestoService.registrarMovimiento(
                1L, 2L,
                new MovimientoInventarioRequest("ENTRADA", 5, "Compra")))
                .thenReturn(movimiento);

        mockMvc.perform(post("/api/v1/repuestos/1/movimientos")
                        .principal(autenticacionJefe())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "tipo": "ENTRADA",
                                "cantidad": 5,
                                "motivo": "Compra"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").value(2))
                .andExpect(jsonPath("$.saldo").value(25));
    }

    @Test
    void registrarMovimientoRechazaStockInsuficiente() throws Exception {
        when(repuestoService.registrarMovimiento(
                1L, 2L,
                new MovimientoInventarioRequest("SALIDA", 100, "Consumo")))
                .thenThrow(new ReglaNegocioException(
                        "El stock actual es insuficiente para realizar la salida."));

        mockMvc.perform(post("/api/v1/repuestos/1/movimientos")
                        .principal(autenticacionJefe())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "tipo": "SALIDA",
                                "cantidad": 100,
                                "motivo": "Consumo"
                            }
                            """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void registrarMovimientoRechazaCantidadNegativa() throws Exception {
        mockMvc.perform(post("/api/v1/repuestos/1/movimientos")
                        .principal(autenticacionJefe())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "tipo": "SALIDA",
                                "cantidad": -5,
                                "motivo": "Consumo"
                            }
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void buscarPorIdDevuelve200() throws Exception {
        when(repuestoService.buscarPorId(1L)).thenReturn(repuesto);

        mockMvc.perform(get("/api/v1/repuestos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("FIL-001"));
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        RepuestoRequest request = new RepuestoRequest(
                "FIL-001", "Filtro de aceite", "UND",
                20, 5, new BigDecimal("35.50"));

        when(repuestoService.actualizar(1L, request))
                .thenReturn(repuesto);

        mockMvc.perform(put("/api/v1/repuestos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("FIL-001"));
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/v1/repuestos/1"))
                .andExpect(status().isNoContent());

        verify(repuestoService).eliminar(1L);
    }

    @Test
    void listarMovimientosDevuelve200() throws Exception {
        when(repuestoService.listarMovimientos(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/repuestos/1/movimientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
