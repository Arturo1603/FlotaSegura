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
import pe.flotasegura.security.JwtService;
import pe.flotasegura.vehiculo.dto.LecturaKilometrajeRequest;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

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

    private UsernamePasswordAuthenticationToken autenticacionConductor() {
        return new UsernamePasswordAuthenticationToken(
                new JwtService.JwtClaims(
                        5L, "conductor@prueba.pe", "Conductor", 0L
                ),
                null,
                List.of(new SimpleGrantedAuthority("Conductor"))
        );
    }

    @Test
    void registrarKilometrajeDevuelve201() throws Exception {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);

        LecturaKilometraje lectura = new LecturaKilometraje(
                vehiculo, conductor, 16000,
                LocalDateTime.of(2026, 1, 1, 10, 0)
        );

        when(vehiculoService.registrarKilometraje(
                1L, 5L, "Conductor",
                new LecturaKilometrajeRequest(16000)))
                .thenReturn(lectura);

        mockMvc.perform(post("/api/v1/vehiculos/1/kilometraje")
                        .principal(autenticacionConductor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"kilometraje":16000}
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kilometraje").value(16000))
                .andExpect(jsonPath("$.usuarioId").value(5));
    }

    @Test
    void registrarKilometrajeRechazaValorNegativo() throws Exception {
        mockMvc.perform(post("/api/v1/vehiculos/1/kilometraje")
                        .principal(autenticacionConductor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"kilometraje":-100}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void registrarKilometrajeRechazaValorMenorCon422() throws Exception {
        when(vehiculoService.registrarKilometraje(
                1L, 5L, "Conductor",
                new LecturaKilometrajeRequest(14999)))
                .thenThrow(new ReglaNegocioException(
                        "El kilometraje no puede ser menor al último registrado."
                ));

        mockMvc.perform(post("/api/v1/vehiculos/1/kilometraje")
                        .principal(autenticacionConductor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"kilometraje":14999}
                            """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje").value(
                        "El kilometraje no puede ser menor al último registrado."
                ));
    }

    @Test
    void registrarKilometrajeRechazaVehiculoNoAsignadoCon403()
            throws Exception {

        when(vehiculoService.registrarKilometraje(
                2L, 5L, "Conductor",
                new LecturaKilometrajeRequest(16000)))
                .thenThrow(new AccessDeniedException(
                        "El vehículo no está asignado al conductor."
                ));

        mockMvc.perform(post("/api/v1/vehiculos/2/kilometraje")
                        .principal(autenticacionConductor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"kilometraje":16000}
                            """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403))
                .andExpect(jsonPath("$.mensaje").value(
                        "El vehículo no está asignado al conductor."
                ));
    }

    @Test
    void registrarKilometrajeDevuelve404CuandoNoExisteVehiculo()
            throws Exception {

        when(vehiculoService.registrarKilometraje(
                99L, 5L, "Conductor",
                new LecturaKilometrajeRequest(16000)))
                .thenThrow(new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID 99."
                ));

        mockMvc.perform(post("/api/v1/vehiculos/99/kilometraje")
                        .principal(autenticacionConductor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"kilometraje":16000}
                            """))
                .andExpect(status().isNotFound());
    }

    @Test
    void listarKilometrajesDevuelve200() throws Exception {
        when(vehiculoService.listarKilometrajes(
                1L, 5L, "Conductor"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/vehiculos/1/kilometraje")
                        .principal(autenticacionConductor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void listarMisVehiculosDevuelveLosVehiculosDelUsuario()
            throws Exception {

        when(vehiculoService.listarMisVehiculos(5L))
                .thenReturn(List.of(vehiculo));

        mockMvc.perform(get("/api/v1/vehiculos/mis-vehiculos")
                        .principal(autenticacionConductor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].placa").value("ABC-123"));

        verify(vehiculoService).listarMisVehiculos(5L);
    }

    @Test
    void buscarPorIdDevuelve200() throws Exception {
        when(vehiculoService.buscarPorId(1L))
                .thenReturn(vehiculo);

        mockMvc.perform(get("/api/v1/vehiculos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value("ABC-123"));
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/v1/vehiculos/1"))
                .andExpect(status().isNoContent());

        verify(vehiculoService).eliminar(1L);
    }
}
