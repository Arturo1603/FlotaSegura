package pe.flotasegura.orden.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.orden.dto.OrdenTrabajoRequest;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.service.OrdenTrabajoService;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.vehiculo.model.Vehiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class OrdenTrabajoControllerTest {

    @Mock
    private OrdenTrabajoService ordenTrabajoService;

    @InjectMocks
    private OrdenTrabajoController ordenTrabajoController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    private OrdenTrabajo orden;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(ordenTrabajoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        Usuario mecanico = new Usuario(new Rol("MECANICO", "Taller"), "Pedro", "Gómez",
                "pedro@flotasegura.com", "hash", "Q2", true, LocalDateTime.now());
        orden = new OrdenTrabajo(vehiculo, null, null, mecanico, "OT-0001", "PREVENTIVO",
                "ABIERTA", 15000, new BigDecimal("120.00"), new BigDecimal("120.00"),
                LocalDateTime.now(), null);
    }

    @Test
    void listarDevuelve200ConLasOrdenes() throws Exception {
        when(ordenTrabajoService.listar(null, null, null)).thenReturn(List.of(orden));

        mockMvc.perform(get("/api/v1/ordenes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("OT-0001"))
                .andExpect(jsonPath("$[0].vehiculoPlaca").value("ABC-123"));
    }

    @Test
    void listarPasaLosFiltrosAlServicio() throws Exception {
        when(ordenTrabajoService.listar("ABIERTA", 2L, 1L)).thenReturn(List.of(orden));

        mockMvc.perform(get("/api/v1/ordenes")
                        .param("estado", "ABIERTA")
                        .param("mecanicoId", "2")
                        .param("vehiculoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("OT-0001"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(ordenTrabajoService.registrar(any(OrdenTrabajoRequest.class))).thenReturn(orden);
        OrdenTrabajoRequest request = new OrdenTrabajoRequest(1L, null, null, 2L,
                "OT-0001", "PREVENTIVO", null, 15000, new BigDecimal("120.00"));

        mockMvc.perform(post("/api/v1/ordenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("OT-0001"));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(ordenTrabajoService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe una orden de trabajo con el ID 99."));

        mockMvc.perform(get("/api/v1/ordenes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }
}
