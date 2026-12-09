package pe.flotasegura.security;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import pe.flotasegura.usuario.controller.UsuarioController;
import pe.flotasegura.usuario.service.UsuarioService;

import java.time.Clock;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HU02: solo el Administrador consulta y gestiona usuarios. */
class SecurityConfigUsuariosTest {

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class ConfiguracionPrueba {

        @Bean
        JwtService jwtService() {
            return new JwtService("clave-exclusiva-para-pruebas-unitarias", 3600, Clock.systemUTC());
        }

        @Bean
        JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService) {
            return new JwtAuthenticationFilter(jwtService);
        }

        @Bean
        UsuarioService usuarioService() {
            return mock(UsuarioService.class);
        }

        @Bean
        UsuarioController usuarioController(UsuarioService usuarioService) {
            return new UsuarioController(usuarioService);
        }
    }

    @Test
    void soloElAdministradorConsultaYGestionaUsuarios() throws Exception {
        try (var contexto = new AnnotationConfigWebApplicationContext()) {
            contexto.setServletContext(new MockServletContext());
            contexto.register(SecurityConfig.class, ConfiguracionPrueba.class);
            contexto.refresh();

            MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                    .addFilters(contexto.getBean("springSecurityFilterChain", Filter.class))
                    .build();
            JwtService jwt = contexto.getBean(JwtService.class);
            String admin = "Bearer " + jwt.generarToken(1L, "admin@prueba.pe", "Administrador");
            String jefe = "Bearer " + jwt.generarToken(2L, "jefe@prueba.pe", "Jefe de Flota");
            String conductor = "Bearer " + jwt.generarToken(5L, "conductor@prueba.pe", "Conductor");

            mvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/v1/usuarios").header("Authorization", conductor))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/usuarios").header("Authorization", jefe))
                    .andExpect(status().isForbidden());
            mvc.perform(patch("/api/v1/usuarios/6/estado").header("Authorization", jefe)
                            .contentType("application/json").content("{\"activo\": false}"))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/usuarios").header("Authorization", admin))
                    .andExpect(status().isOk());
        }
    }
}
