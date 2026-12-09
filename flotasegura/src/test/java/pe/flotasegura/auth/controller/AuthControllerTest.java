package pe.flotasegura.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pe.flotasegura.auth.dto.CambioPasswordRequest;
import pe.flotasegura.auth.dto.LoginRequest;
import pe.flotasegura.auth.dto.LoginResponse;
import pe.flotasegura.auth.dto.MensajeResponse;
import pe.flotasegura.auth.dto.PerfilRequest;
import pe.flotasegura.auth.dto.RecuperarPasswordRequest;
import pe.flotasegura.auth.service.AuthService;
import pe.flotasegura.common.exception.CredencialesInvalidasException;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.usuario.dto.UsuarioResponse;
import pe.flotasegura.common.exception.CuentaBloqueadaException;
import pe.flotasegura.auth.dto.RestablecerPasswordRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private static final String EMAIL = "rosa.vargas@flotasegura.pe";

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    private UsuarioResponse usuarioResponse() {
        return new UsuarioResponse(1L, "Rosa", "Vargas", EMAIL, "Q12345678", true,
                LocalDateTime.now(), 1L, "ADMINISTRADOR");
    }

    @Test
    void loginDevuelve200ConTokenYUsuario() throws Exception {
        LoginResponse respuesta = new LoginResponse(
                "header.payload.mock-signature",
                "Bearer",
                3600L,
                new LoginResponse.UsuarioSesion(1L, "Rosa", "Vargas", EMAIL, "ADMINISTRADOR", "Q12345678")
        );
        when(authService.login(any(LoginRequest.class))).thenReturn(respuesta);
        LoginRequest request = new LoginRequest(EMAIL, "FlotaSegura2026");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("header.payload.mock-signature"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.usuario.email").value(EMAIL))
                .andExpect(jsonPath("$.usuario.rol").value("ADMINISTRADOR"));
    }

    @Test
    void loginDevuelve401CuandoLasCredencialesSonInvalidas() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new CredencialesInvalidasException("Credenciales incorrectas."));
        LoginRequest request = new LoginRequest("noexiste@flotasegura.pe", "x");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.mensaje").value("Credenciales incorrectas."));
    }

    @Test
    void recuperarDevuelve200ConMensajeGenerico() throws Exception {
        String mensaje = "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.";
        when(authService.recuperar(any(RecuperarPasswordRequest.class)))
                .thenReturn(new MensajeResponse(mensaje));
        RecuperarPasswordRequest request = new RecuperarPasswordRequest(EMAIL);

        mockMvc.perform(post("/api/v1/auth/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value(mensaje));
    }

    @Test
    void obtenerPerfilDevuelve200() throws Exception {
        when(authService.obtenerPerfil(1L)).thenReturn(usuarioResponse());

        mockMvc.perform(get("/api/v1/auth/me/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.rolNombre").value("ADMINISTRADOR"));
    }

    @Test
    void obtenerPerfilDevuelve404CuandoNoExiste() throws Exception {
        when(authService.obtenerPerfil(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un usuario con el ID 99."));

        mockMvc.perform(get("/api/v1/auth/me/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }

    @Test
    void actualizarPerfilDevuelve200() throws Exception {
        when(authService.actualizarPerfil(any(PerfilRequest.class))).thenReturn(usuarioResponse());
        PerfilRequest request = new PerfilRequest(1L, "Rosa", "Vargas", EMAIL, "Q12345678");

        mockMvc.perform(put("/api/v1/auth/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void actualizarPerfilDevuelve422CuandoElEmailEstaOcupado() throws Exception {
        when(authService.actualizarPerfil(any(PerfilRequest.class)))
                .thenThrow(new ReglaNegocioException("Ya existe un usuario con el correo indicado."));
        PerfilRequest request = new PerfilRequest(1L, "Rosa", "Vargas",
                "ocupado@flotasegura.pe", null);

        mockMvc.perform(put("/api/v1/auth/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.estado").value(422));
    }

    @Test
    void cambiarPasswordDevuelve200() throws Exception {
        when(authService.cambiarPassword(any(CambioPasswordRequest.class)))
                .thenReturn(new MensajeResponse("Contraseña actualizada correctamente."));
        CambioPasswordRequest request = new CambioPasswordRequest(1L, "actual", "NuevaClave2026");

        mockMvc.perform(put("/api/v1/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Contraseña actualizada correctamente."));
    }

    @Test
    void cambiarPasswordDevuelve400CuandoEsCorta() throws Exception {
        CambioPasswordRequest request = new CambioPasswordRequest(1L, "actual", "Ab1");

        mockMvc.perform(put("/api/v1/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void cambiarPasswordDevuelve400SinLetraYDigito() throws Exception {
        CambioPasswordRequest request = new CambioPasswordRequest(1L, "actual", "sololetras");

        mockMvc.perform(put("/api/v1/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void loginDevuelve423CuandoLaCuentaEstaBloqueada() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new CuentaBloqueadaException("Cuenta bloqueada temporalmente."));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(EMAIL, "x"))))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.estado").value(423))
                .andExpect(jsonPath("$.mensaje").value("Cuenta bloqueada temporalmente."));
    }

    @Test
    void restablecerDevuelve200() throws Exception {
        when(authService.restablecer(any(RestablecerPasswordRequest.class)))
                .thenReturn(new MensajeResponse("Contraseña restablecida correctamente."));

        mockMvc.perform(post("/api/v1/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RestablecerPasswordRequest("token-123", "NuevaClave2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Contraseña restablecida correctamente."));
    }

    @Test
    void restablecerDevuelve400ConContrasenaDebil() throws Exception {
        mockMvc.perform(post("/api/v1/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RestablecerPasswordRequest("token-123", "corta"))))
                .andExpect(status().isBadRequest());
    }
}
