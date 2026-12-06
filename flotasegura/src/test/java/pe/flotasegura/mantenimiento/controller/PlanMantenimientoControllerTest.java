package pe.flotasegura.mantenimiento.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.mantenimiento.dto.PlanMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.service.PlanMantenimientoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PlanMantenimientoControllerTest {

    @Mock
    private PlanMantenimientoService planMantenimientoService;

    @InjectMocks
    private PlanMantenimientoController planMantenimientoController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockMvc mockMvc;

    private PlanMantenimiento plan;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(planMantenimientoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);
    }

    @Test
    void listarDevuelve200ConLosPlanes() throws Exception {
        when(planMantenimientoService.listar()).thenReturn(List.of(plan));

        mockMvc.perform(get("/api/v1/planes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Cambio de aceite"))
                .andExpect(jsonPath("$[0].intervaloKm").value(5000));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(planMantenimientoService.registrar(any(PlanMantenimientoRequest.class))).thenReturn(plan);
        PlanMantenimientoRequest request = new PlanMantenimientoRequest(
                "Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);

        mockMvc.perform(post("/api/v1/planes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Cambio de aceite"));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(planMantenimientoService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un plan de mantenimiento con el ID 99."));

        mockMvc.perform(get("/api/v1/planes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }
}
