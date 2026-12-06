package pe.flotasegura.usuario.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.rol.model.Rol;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
}
