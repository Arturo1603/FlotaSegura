package pe.flotasegura.common.exception;

import pe.flotasegura.common.dto.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        mockMvc = MockMvcBuilders.standaloneSetup(new PruebaController())
                .setControllerAdvice(handler)
                .build();
    }

    @Test
    void recursoNoEncontradoDevuelve404() {
        ResponseEntity<ErrorResponse> respuesta = handler.manejarRecursoNoEncontrado(
                new NoResourceFoundException(HttpMethod.GET, "/api/v1/noexiste", ""));

        assertEquals(404, respuesta.getStatusCode().value());
        assertEquals("Recurso no encontrado.", respuesta.getBody().mensaje());
    }

    @Test
    void metodoNoSoportadoDevuelve405() throws Exception {
        mockMvc.perform(delete("/api/v1/prueba"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.estado").value(405))
                .andExpect(jsonPath("$.mensaje").value("Método HTTP no soportado."));
    }

    @Test
    void parametroConTipoInvalidoDevuelve400() throws Exception {
        mockMvc.perform(get("/api/v1/prueba/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.mensaje").value("Parámetro inválido: id."));
    }

    @RestController
    @RequestMapping("/api/v1/prueba")
    static class PruebaController {

        @GetMapping
        public String listar() {
            return "ok";
        }

        @GetMapping("/{id}")
        public String buscar(@PathVariable Long id) {
            return "id=" + id;
        }
    }

    @Test
    void manejarArchivoGrandeDevuelve413() {
        var respuesta = new GlobalExceptionHandler()
                .manejarArchivoGrande(
                        new MaxUploadSizeExceededException(5L * 1024 * 1024));

        assertEquals(413, respuesta.getStatusCode().value());
    }

    @Test
    void manejarArchivoInvalidoDevuelve400() {
        var respuesta = new GlobalExceptionHandler()
                .manejarArchivoInvalido(
                        new MultipartException("Archivo inválido"));

        assertEquals(400, respuesta.getStatusCode().value());
    }
}
