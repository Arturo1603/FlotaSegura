package pe.flotasegura.mantenimiento.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.mantenimiento.dto.ProgramacionMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.service.ProgramacionMantenimientoService;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProgramacionMantenimientoControllerTest {

    @Mock
    private ProgramacionMantenimientoService programacionMantenimientoService;

    @InjectMocks
    private ProgramacionMantenimientoController programacionMantenimientoController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    private ProgramacionMantenimiento programacion;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(programacionMantenimientoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        PlanMantenimiento plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA",
                5000, 180, 500, true);
        programacion = new ProgramacionMantenimiento(vehiculo, plan, 10000,
                LocalDate.of(2024, 1, 1), 15000, LocalDate.of(2024, 6, 29), "PENDIENTE");
    }

    @Test
    void listarDevuelve200ConLasProgramaciones() throws Exception {
        when(programacionMantenimientoService.listar()).thenReturn(List.of(programacion));

        mockMvc.perform(get("/api/v1/programaciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vehiculoPlaca").value("ABC-123"))
                .andExpect(jsonPath("$[0].planNombre").value("Cambio de aceite"));
    }

    @Test
    void listarFiltraPorVehiculo() throws Exception {
        when(programacionMantenimientoService.listarPorVehiculo(1L)).thenReturn(List.of(programacion));

        mockMvc.perform(get("/api/v1/programaciones").param("vehiculoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vehiculoPlaca").value("ABC-123"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(programacionMantenimientoService.registrar(any(ProgramacionMantenimientoRequest.class)))
                .thenReturn(programacion);
        ProgramacionMantenimientoRequest request = new ProgramacionMantenimientoRequest(
                1L, 1L, 10000, LocalDate.of(2024, 1, 1), null, null, null);

        mockMvc.perform(post("/api/v1/programaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehiculoPlaca").value("ABC-123"))
                .andExpect(jsonPath("$.proximoKm").value(15000));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(programacionMantenimientoService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe una programación de mantenimiento con el ID 99."));

        mockMvc.perform(get("/api/v1/programaciones/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }
}
