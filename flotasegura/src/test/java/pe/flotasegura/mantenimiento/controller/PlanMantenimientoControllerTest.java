package pe.flotasegura.mantenimiento.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
    void buscarPorIdDevuelve200CuandoExiste() throws Exception {
        when(planMantenimientoService.buscarPorId(1L)).thenReturn(plan);

        mockMvc.perform(get("/api/v1/planes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Cambio de aceite"));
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
    void registrarDevuelve400CuandoFaltaNombreOToleranciaNegativa() throws Exception {
        PlanMantenimientoRequest request = new PlanMantenimientoRequest(
                "", "CAMIONETA", 5000, 180, -10, true);

        mockMvc.perform(post("/api/v1/planes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void registrarDevuelve422CuandoReglaDeNegocioFalla() throws Exception {
        when(planMantenimientoService.registrar(any(PlanMantenimientoRequest.class)))
                .thenThrow(new ReglaNegocioException("Debe especificar al menos un intervalo mayor a cero (kilómetros o días)."));
        PlanMantenimientoRequest request = new PlanMantenimientoRequest(
                "Plan sin intervalo", "CAMIONETA", null, null, 500, true);

        mockMvc.perform(post("/api/v1/planes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.estado").value(422))
                .andExpect(jsonPath("$.mensaje").value("Debe especificar al menos un intervalo mayor a cero (kilómetros o días)."));
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        when(planMantenimientoService.actualizar(eq(1L), any(PlanMantenimientoRequest.class))).thenReturn(plan);
        PlanMantenimientoRequest request = new PlanMantenimientoRequest(
                "Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);

        mockMvc.perform(put("/api/v1/planes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Cambio de aceite"));
    }

    @Test
    void cambiarEstadoDevuelve200() throws Exception {
        PlanMantenimiento inactivo = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, false);
        when(planMantenimientoService.cambiarEstado(1L, false)).thenReturn(inactivo);

        mockMvc.perform(patch("/api/v1/planes/1/estado").param("activo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        doNothing().when(planMantenimientoService).eliminar(1L);

        mockMvc.perform(delete("/api/v1/planes/1"))
                .andExpect(status().isNoContent());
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
