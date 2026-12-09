package pe.flotasegura.vehiculo.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.vehiculo.dto.AsignarRutaRequest;
import pe.flotasegura.vehiculo.dto.VehiculoRequest;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.service.VehiculoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import pe.flotasegura.usuario.model.Usuario;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@ExtendWith(MockitoExtension.class)
class VehiculoControllerTest {

    @Mock
    private VehiculoService vehiculoService;

    @InjectMocks
    private VehiculoController vehiculoController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockMvc mockMvc;

    private Vehiculo vehiculo;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(vehiculoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    @Test
    void listarDevuelve200ConLosVehiculos() throws Exception {
        when(vehiculoService.listar(null, null)).thenReturn(List.of(vehiculo));

        mockMvc.perform(get("/api/v1/vehiculos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].placa").value("ABC-123"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        when(vehiculoService.registrar(any(VehiculoRequest.class))).thenReturn(vehiculo);
        VehiculoRequest request = new VehiculoRequest(null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO");

        mockMvc.perform(post("/api/v1/vehiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placa").value("ABC-123"));
    }

    @Test
    void asignarRutaDevuelve200YRechazaBloqueadoCon422() throws Exception {
        when(vehiculoService.asignarRuta(1L, 5L)).thenReturn(vehiculo);
        mockMvc.perform(patch("/api/v1/vehiculos/1/asignar-ruta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AsignarRutaRequest(5L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value("ABC-123"));

        when(vehiculoService.asignarRuta(2L, 5L))
                .thenThrow(new ReglaNegocioException(
                        "El vehículo XYZ-999 está bloqueado por mantenimiento vencido y no puede operar en ruta."));
        mockMvc.perform(patch("/api/v1/vehiculos/2/asignar-ruta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AsignarRutaRequest(5L))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.estado").value(422));
    }

    @Test
    void registrarSalidaDevuelve200YRechazaBloqueadoCon422() throws Exception {
        when(vehiculoService.registrarSalida(1L)).thenReturn(vehiculo);
        mockMvc.perform(post("/api/v1/vehiculos/1/salida"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));

        when(vehiculoService.registrarSalida(2L))
                .thenThrow(new ReglaNegocioException(
                        "El vehículo XYZ-999 está bloqueado por mantenimiento vencido y no puede operar en ruta."));
        mockMvc.perform(post("/api/v1/vehiculos/2/salida"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.estado").value(422));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(vehiculoService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un vehículo con el ID 99."));

        mockMvc.perform(get("/api/v1/vehiculos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }

    @Test
    void listarDevuelve200ConFiltros() throws Exception {
        when(vehiculoService.listar("CAMIONETA", "ACTIVO"))
                .thenReturn(List.of(vehiculo));

        mockMvc.perform(get("/api/v1/vehiculos")
                        .param("tipo", "CAMIONETA")
                        .param("estado", "ACTIVO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].placa").value("ABC-123"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"));
    }

    @Test
    void listarConductoresDevuelveSusDatosBasicos() throws Exception {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);
        when(conductor.getNombres()).thenReturn("Carlos");
        when(conductor.getApellidos()).thenReturn("Rojas");

        when(vehiculoService.listarConductores())
                .thenReturn(List.of(conductor));

        mockMvc.perform(get("/api/v1/vehiculos/conductores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].nombre").value("Carlos Rojas"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void actualizarDevuelve200() throws Exception {
        when(vehiculoService.actualizar(
                org.mockito.ArgumentMatchers.eq(1L),
                any(VehiculoRequest.class)))
                .thenReturn(vehiculo);

        VehiculoRequest request = new VehiculoRequest(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, null
        );

        mockMvc.perform(put("/api/v1/vehiculos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value("ABC-123"));
    }

    @Test
    void registrarRechazaKilometrajeNegativo() throws Exception {
        VehiculoRequest request = new VehiculoRequest(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", -100, null
        );

        mockMvc.perform(post("/api/v1/vehiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void registrarRechazaAnioFuturo() throws Exception {
        VehiculoRequest request = new VehiculoRequest(
                null, "ABC-123", "Toyota", "Hilux",
                9999, "CAMIONETA", 15000, null
        );

        mockMvc.perform(post("/api/v1/vehiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void registrarRechazaPlacaDuplicada() throws Exception {
        when(vehiculoService.registrar(any(VehiculoRequest.class)))
                .thenThrow(new ReglaNegocioException(
                        "Ya existe un vehículo con la placa indicada."
                ));

        VehiculoRequest request = new VehiculoRequest(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, null
        );

        mockMvc.perform(post("/api/v1/vehiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje")
                        .value("Ya existe un vehículo con la placa indicada."));
    }
}
