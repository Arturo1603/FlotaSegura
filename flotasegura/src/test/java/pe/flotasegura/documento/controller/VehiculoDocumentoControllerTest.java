package pe.flotasegura.documento.controller;

import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.service.DocumentoVehicularService;
import pe.flotasegura.vehiculo.model.Vehiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class VehiculoDocumentoControllerTest {

    @Mock
    private DocumentoVehicularService documentoVehicularService;

    @InjectMocks
    private VehiculoDocumentoController documentoController;

    @TempDir
    Path directorio;

    private MockMvc mockMvc;
    private Vehiculo vehiculo;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(documentoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO");

        ReflectionTestUtils.setField(vehiculo, "id", 1L);
    }

    private MockMultipartHttpServletRequestBuilder solicitud(Long id) {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "soat.pdf", "application/pdf",
                new byte[]{37, 80, 68, 70, 45});

        var peticion = multipart(
                "/api/v1/vehiculos/{vehiculoId}/documentos", id);

        peticion.file(archivo);
        peticion.param("tipo", "SOAT");
        peticion.param("numero", "123");
        peticion.param("fechaEmision", "2026-01-15");
        peticion.param("fechaVencimiento", "2027-01-15");

        return peticion;
    }

    @Test
    void listarDevuelve200ConLosDocumentos() throws Exception {
        when(documentoVehicularService.listarPorVehiculo(1L))
                .thenReturn(List.of(new DocumentoVehicular(
                        vehiculo, "SOAT", "123", null, null, null)));

        mockMvc.perform(get("/api/v1/vehiculos/1/documentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("SOAT"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        DocumentoVehicular documento = new DocumentoVehicular(
                vehiculo, "SOAT", "123",
                LocalDate.of(2026, 1, 15),
                LocalDate.of(2027, 1, 15),
                "/documentos/archivos/12345678-1234-1234-1234-123456789012.pdf");

        ReflectionTestUtils.setField(documento, "id", 7L);

        when(documentoVehicularService.registrar(
                eq(1L), any(DocumentoVehicularRequest.class)))
                .thenReturn(documento);

        mockMvc.perform(solicitud(1L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("SOAT"))
                .andExpect(jsonPath("$.archivoUrl").value(
                        "/api/v1/vehiculos/1/documentos/7/archivo"));
    }

    @Test
    void listarDevuelve404CuandoElVehiculoNoExiste() throws Exception {
        when(documentoVehicularService.listarPorVehiculo(99L))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID 99."));

        mockMvc.perform(get("/api/v1/vehiculos/99/documentos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }

    @Test
    void registrarRechazaDatosIncompletos() throws Exception {
        mockMvc.perform(multipart("/api/v1/vehiculos/1/documentos"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrarRechazaFechasInvalidasCon422() throws Exception {
        when(documentoVehicularService.registrar(
                eq(1L), any(DocumentoVehicularRequest.class)))
                .thenThrow(new ReglaNegocioException(
                        "La fecha de vencimiento debe ser posterior a la fecha de emisión."));

        mockMvc.perform(solicitud(1L))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.estado").value(422));
    }

    @Test
    void registrarDevuelve404SiNoExisteVehiculo() throws Exception {
        when(documentoVehicularService.registrar(
                eq(99L), any(DocumentoVehicularRequest.class)))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID 99."));

        mockMvc.perform(solicitud(99L))
                .andExpect(status().isNotFound());
    }

    @Test
    void registrarRechazaSolicitudJson() throws Exception {
        mockMvc.perform(post("/api/v1/vehiculos/1/documentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void descargarDevuelveElArchivo() throws Exception {
        byte[] contenido = {37, 80, 68, 70, 45};

        Path archivo = Files.write(
                directorio.resolve("soat.pdf"), contenido);

        when(documentoVehicularService.descargar(1L, 7L))
                .thenReturn(archivo);

        mockMvc.perform(get(
                        "/api/v1/vehiculos/1/documentos/7/archivo"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"documento-7.pdf\""))
                .andExpect(content().bytes(contenido));
    }

    @Test
    void descargarDevuelve404SiNoExisteArchivo() throws Exception {
        when(documentoVehicularService.descargar(1L, 7L))
                .thenThrow(new RecursoNoEncontradoException(
                        "El archivo del documento no está disponible."));

        mockMvc.perform(get(
                        "/api/v1/vehiculos/1/documentos/7/archivo"))
                .andExpect(status().isNotFound());
    }
}