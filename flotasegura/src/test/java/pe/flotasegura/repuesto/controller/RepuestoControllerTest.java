package pe.flotasegura.repuesto.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.repuesto.dto.RepuestoRequest;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.service.RepuestoService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
}
