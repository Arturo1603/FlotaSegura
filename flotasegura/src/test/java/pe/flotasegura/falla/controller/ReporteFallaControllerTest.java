package pe.flotasegura.falla.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.falla.dto.ReporteFallaRequest;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.service.ReporteFallaService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReporteFallaControllerTest {

    @Mock
    private ReporteFallaService reporteFallaService;

    @InjectMocks
    private ReporteFallaController reporteFallaController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    private ReporteFalla reporte;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(reporteFallaController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        Usuario conductor = new Usuario(new Rol("CONDUCTOR", "Conductores"), "Juan", "Pérez",
                "juan@flotasegura.com", "hash", "Q1", true, LocalDateTime.now());
        reporte = new ReporteFalla(vehiculo, conductor, "Ruido en el motor", "ALTA",
                null, LocalDateTime.now(), "ABIERTO");
    }

    @Test
    void listarDevuelve200ConLosReportes() throws Exception {
        when(reporteFallaService.listar(null, null, null)).thenReturn(List.of(reporte));

        mockMvc.perform(get("/api/v1/fallas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descripcion").value("Ruido en el motor"))
                .andExpect(jsonPath("$[0].vehiculoPlaca").value("ABC-123"));
    }

    @Test
    void listarPasaLosFiltrosAlServicio() throws Exception {
        when(reporteFallaService.listar("ABIERTO", 2L, 1L)).thenReturn(List.of(reporte));

        mockMvc.perform(get("/api/v1/fallas")
                        .param("estado", "ABIERTO")
                        .param("conductorId", "2")
                        .param("vehiculoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descripcion").value("Ruido en el motor"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(reporteFallaService.registrar(any(ReporteFallaRequest.class))).thenReturn(reporte);
        ReporteFallaRequest request = new ReporteFallaRequest(1L, 2L, "Ruido en el motor",
                "ALTA", null, null);

        mockMvc.perform(post("/api/v1/fallas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descripcion").value("Ruido en el motor"));
    }

    @Test
    void registrarRechazaDescripcionCorta() throws Exception {
        ReporteFallaRequest request = new ReporteFallaRequest(1L, 2L, "corta",
                "ALTA", null, null);

        mockMvc.perform(post("/api/v1/fallas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(reporteFallaService, never()).registrar(any(ReporteFallaRequest.class));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(reporteFallaService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un reporte de falla con el ID 99."));

        mockMvc.perform(get("/api/v1/fallas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }
}
