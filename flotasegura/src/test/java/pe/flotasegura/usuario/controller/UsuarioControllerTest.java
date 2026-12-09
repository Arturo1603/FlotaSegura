package pe.flotasegura.usuario.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.security.JwtService;
import pe.flotasegura.usuario.dto.UsuarioRequest;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private UsuarioController usuarioController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(usuarioController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listarDevuelve200ConLosUsuarios() throws Exception {
        Rol rol = new Rol("MECANICO", "Taller");
        Usuario usuario = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "hash", "Q1", true, LocalDateTime.now());
        when(usuarioService.listar()).thenReturn(List.of(usuario));

        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombres").value("Juan"))
                .andExpect(jsonPath("$[0].rolNombre").value("MECANICO"));
    }

    @Test
    void registrarDevuelve201() throws Exception {
        Rol rol = new Rol("MECANICO", "Taller");
        Usuario usuario = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "hash", "Q1", true, LocalDateTime.now());
        when(usuarioService.registrar(any(UsuarioRequest.class))).thenReturn(usuario);
        UsuarioRequest request = new UsuarioRequest(1L, "Juan", "Pérez",
                "juan@flotasegura.com", "Secreta123", "Q1", true);

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("juan@flotasegura.com"));
    }

    @Test
    void buscarPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(usuarioService.buscarPorId(99L))
                .thenThrow(new RecursoNoEncontradoException("No existe un usuario con el ID 99."));

        mockMvc.perform(get("/api/v1/usuarios/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404))
                .andExpect(jsonPath("$.mensaje").value("No existe un usuario con el ID 99."));
    }

    // --- HU02 ---

    private UsernamePasswordAuthenticationToken administrador() {
        JwtService.JwtClaims claims = new JwtService.JwtClaims(1L, "rosa.vargas@flotasegura.pe", "Administrador", 0L);
        return new UsernamePasswordAuthenticationToken(claims, null, List.of());
    }

    @Test
    void cambiarEstadoDevuelve200YUsaElUsuarioAutenticado() throws Exception {
        Usuario usuario = new Usuario(new Rol("Conductor", "Conduce"), "Ana", "Gutiérrez",
                "ana@flotasegura.pe", "hash", "Q2", false, LocalDateTime.now());
        when(usuarioService.cambiarEstado(6L, false, 1L)).thenReturn(usuario);

        mockMvc.perform(patch("/api/v1/usuarios/6/estado")
                        .principal(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void cambiarEstadoDevuelve422AlDesactivarLaPropiaCuenta() throws Exception {
        when(usuarioService.cambiarEstado(1L, false, 1L))
                .thenThrow(new ReglaNegocioException("No puedes desactivar tu propia cuenta."));

        mockMvc.perform(patch("/api/v1/usuarios/1/estado")
                        .principal(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activo\": false}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje").value("No puedes desactivar tu propia cuenta."));
    }

    @Test
    void cambiarEstadoDevuelve400SinElCampoActivo() throws Exception {
        mockMvc.perform(patch("/api/v1/usuarios/6/estado")
                        .principal(administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrarDevuelve400ConContrasenaDebil() throws Exception {
        UsuarioRequest request = new UsuarioRequest(1L, "Juan", "Pérez",
                "juan@flotasegura.com", "solotexto", "Q1", true);

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(usuarioService, never()).registrar(any(UsuarioRequest.class));
    }
}
