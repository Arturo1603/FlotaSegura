package pe.flotasegura.alerta.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.alerta.dto.AlertaRequest;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.service.AlertaService;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.alerta.service.AlertaScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AlertaControllerTest {

    @Mock
    private AlertaService alertaService;

    @Mock
    private AlertaScheduler alertaScheduler;

    @InjectMocks
    private AlertaController alertaController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    private Alerta alerta;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(alertaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        alerta = new Alerta(vehiculo, "MANTENIMIENTO", "ALTA",
                "Requiere mantenimiento", LocalDateTime.now(), false);
    }

    @Test
    void listarDevuelve200ConLasAlertas() throws Exception {
        when(alertaService.listar(null)).thenReturn(List.of(alerta));

        mockMvc.perform(get("/api/v1/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("MANTENIMIENTO"))
                .andExpect(jsonPath("$[0].atendida").value(false));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(alertaService.registrar(any(AlertaRequest.class))).thenReturn(alerta);
        AlertaRequest request = new AlertaRequest(1L, "MANTENIMIENTO", "ALTA", "Requiere mantenimiento");

        mockMvc.perform(post("/api/v1/alertas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("MANTENIMIENTO"));
    }

    @Test
    void atenderDevuelve200() throws Exception {
        when(alertaService.atender(1L)).thenReturn(alerta);

        mockMvc.perform(patch("/api/v1/alertas/1/atender"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("MANTENIMIENTO"));
    }

    @Test
    void generarDevuelveCantidadDeAlertas() throws Exception {
        when(alertaScheduler.generar()).thenReturn(2);

        mockMvc.perform(post("/api/v1/alertas/generar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(2));
    }
}
