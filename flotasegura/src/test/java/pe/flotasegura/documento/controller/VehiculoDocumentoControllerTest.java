package pe.flotasegura.documento.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.service.DocumentoVehicularService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VehiculoDocumentoControllerTest {

    @Mock
    private DocumentoVehicularService documentoVehicularService;

    @InjectMocks
    private VehiculoDocumentoController documentoController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    private Vehiculo vehiculo;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(documentoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    @Test
    void listarDevuelve200ConLosDocumentos() throws Exception {
        when(documentoVehicularService.listarPorVehiculo(1L)).thenReturn(List.of(
                new DocumentoVehicular(vehiculo, "SOAT", "123", null, null, null)));

        mockMvc.perform(get("/api/v1/vehiculos/1/documentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("SOAT"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(documentoVehicularService.registrar(eq(1L), any(DocumentoVehicularRequest.class)))
                .thenReturn(new DocumentoVehicular(vehiculo, "SOAT", "123",
                        LocalDate.of(2024, 1, 15), LocalDate.of(2025, 1, 15), null));
        DocumentoVehicularRequest request = new DocumentoVehicularRequest(
                "SOAT", "123", LocalDate.of(2024, 1, 15), LocalDate.of(2025, 1, 15), null);

        mockMvc.perform(post("/api/v1/vehiculos/1/documentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("SOAT"));
    }

    @Test
    void listarDevuelve404CuandoElVehiculoNoExiste() throws Exception {
        when(documentoVehicularService.listarPorVehiculo(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un vehículo con el ID 99."));

        mockMvc.perform(get("/api/v1/vehiculos/99/documentos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }
}
