package pe.flotasegura.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.servlet.Filter;
import pe.flotasegura.vehiculo.controller.VehiculoController;
import pe.flotasegura.vehiculo.service.VehiculoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import pe.flotasegura.documento.controller.VehiculoDocumentoController;
import pe.flotasegura.documento.service.DocumentoVehicularService;
import pe.flotasegura.alerta.controller.AlertaController;
import pe.flotasegura.alerta.service.AlertaService;
import pe.flotasegura.alerta.service.AlertaScheduler;
import pe.flotasegura.repuesto.controller.RepuestoController;
import pe.flotasegura.repuesto.service.RepuestoService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

class SecurityConfigTest {
    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class ConfiguracionPrueba {

        @Bean
        JwtService jwtService() {
            return new JwtService(
                    "clave-exclusiva-para-pruebas-unitarias",
                    3600,
                    Clock.fixed(
                            Instant.parse("2026-01-01T00:00:00Z"),
                            ZoneOffset.UTC
                    )
            );
        }

        @Bean
        JwtAuthenticationFilter jwtAuthenticationFilter(
                JwtService jwtService) {
            return new JwtAuthenticationFilter(jwtService);
        }

        @Bean
        VehiculoService vehiculoService() {
            return mock(VehiculoService.class);
        }

        @Bean
        VehiculoController vehiculoController(
                VehiculoService vehiculoService) {
            return new VehiculoController(vehiculoService);
        }

        @Bean
        DocumentoVehicularService documentoVehicularService() {
            return mock(DocumentoVehicularService.class);
        }

        @Bean
        VehiculoDocumentoController vehiculoDocumentoController(
                DocumentoVehicularService documentoVehicularService) {

            return new VehiculoDocumentoController(documentoVehicularService);
        }

        @Bean
        AlertaService alertaService() {
            return mock(AlertaService.class);
        }

        @Bean
        AlertaScheduler alertaScheduler() {
            return mock(AlertaScheduler.class);
        }

        @Bean
        AlertaController alertaController(
                AlertaService alertaService,
                AlertaScheduler alertaScheduler) {

            return new AlertaController(alertaService, alertaScheduler);
        }

        @Bean
        RepuestoService repuestoService() {
            return mock(RepuestoService.class);
        }

        @Bean
        RepuestoController repuestoController(
                RepuestoService repuestoService) {

            return new RepuestoController(repuestoService);
        }
    }

    @Test
    void elCodificadorUsaBCryptYNoGuardaTextoPlano() {
        PasswordEncoder encoder = new SecurityConfig(mock(JwtAuthenticationFilter.class)).passwordEncoder();

        String hash = encoder.encode("FlotaSegura2026");

        assertNotEquals("FlotaSegura2026", hash);
        assertTrue(hash.startsWith("$2"));
        assertTrue(encoder.matches("FlotaSegura2026", hash));
        assertFalse(encoder.matches("otraClave1", hash));
    }

    @Test
    void escribeErroresEnFormatoJson() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityConfig.escribirError(response, 401, "Unauthorized", "Debe iniciar sesión.");

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        String cuerpo = response.getContentAsString();
        assertTrue(cuerpo.contains("\"estado\":401"));
        assertTrue(cuerpo.contains("\"mensaje\":\"Debe iniciar sesión.\""));
    }

    @Test
    void permiteElOrigenDelFrontendAngular() {
        var source = new SecurityConfig(mock(JwtAuthenticationFilter.class)).corsConfigurationSource();
        var request = new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/v1/vehiculos");

        var config = source.getCorsConfiguration(request);

        assertTrue(config.getAllowedOrigins().contains("http://localhost:4200"));
        assertTrue(config.getAllowedMethods().contains("PATCH"));
    }

    @Test
    void protegeLasOperacionesDeGestionDeVehiculos() throws Exception {
        try (var contexto = new AnnotationConfigWebApplicationContext()) {
            contexto.setServletContext(new MockServletContext());

            contexto.register(
                    SecurityConfig.class,
                    ConfiguracionPrueba.class
            );

            contexto.refresh();

            MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                    .addFilters(contexto.getBean(
                            "springSecurityFilterChain",
                            Filter.class))
                    .build();

            JwtService jwtService = contexto.getBean(JwtService.class);

            String tokenConductor = jwtService.generarToken(
                    5L, "conductor@prueba.pe", "Conductor");

            String tokenJefe = jwtService.generarToken(
                    2L, "jefe@prueba.pe", "Jefe de Flota");

            String tokenAdministrador = jwtService.generarToken(
                    1L, "admin@prueba.pe", "Administrador");

            String tokenMecanico = jwtService.generarToken(
                    3L, "mecanico@prueba.pe", "Mecánico");

            mvc.perform(get("/api/v1/vehiculos/conductores"))
                    .andExpect(status().isUnauthorized());

            mvc.perform(get("/api/v1/vehiculos/conductores")
                            .header("Authorization",
                                    "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(post("/api/v1/vehiculos")
                            .header("Authorization",
                                    "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/vehiculos/conductores")
                            .header("Authorization",
                                    "Bearer " + tokenJefe))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/v1/vehiculos/conductores")
                            .header("Authorization",
                                    "Bearer " + tokenAdministrador))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/v1/vehiculos/1/kilometraje"))
                    .andExpect(status().isUnauthorized());

            mvc.perform(post("/api/v1/vehiculos/1/kilometraje")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isForbidden());

            mvc.perform(post("/api/v1/vehiculos/1/kilometraje")
                            .header("Authorization", "Bearer " + tokenJefe))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/vehiculos/1/kilometraje")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/vehiculos/mis-vehiculos")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/v1/vehiculos/mis-vehiculos")
                            .header("Authorization", "Bearer " + tokenJefe))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/vehiculos/1/kilometraje")
                            .header("Authorization", "Bearer " + tokenJefe))
                    .andExpect(status().isOk());
            mvc.perform(patch("/api/v1/vehiculos/1/asignar-ruta")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/vehiculos/1/documentos"))
                    .andExpect(status().isUnauthorized());

            mvc.perform(get("/api/v1/vehiculos/1/documentos")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(post("/api/v1/vehiculos/1/documentos")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/vehiculos/1/documentos/7/archivo")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/vehiculos/1/documentos")
                            .header("Authorization", "Bearer " + tokenJefe))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/v1/vehiculos/1/documentos")
                            .header("Authorization", "Bearer " + tokenAdministrador))
                    .andExpect(status().isOk());

            mvc.perform(post("/api/v1/alertas/generar"))
                    .andExpect(status().isUnauthorized());

            mvc.perform(post("/api/v1/alertas/generar")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(post("/api/v1/alertas/generar")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isForbidden());

            mvc.perform(post("/api/v1/alertas/generar")
                            .header("Authorization", "Bearer " + tokenJefe))
                    .andExpect(status().isOk());

            mvc.perform(post("/api/v1/alertas/generar")
                            .header("Authorization", "Bearer " + tokenAdministrador))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/v1/alertas")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/alertas")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/v1/repuestos"))
                    .andExpect(status().isUnauthorized());

            mvc.perform(get("/api/v1/repuestos")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());

            mvc.perform(get("/api/v1/repuestos")
                            .header("Authorization", "Bearer " + tokenJefe))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/v1/repuestos")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isOk());

            mvc.perform(post("/api/v1/repuestos/1/movimientos")
                            .header("Authorization", "Bearer " + tokenMecanico))
                    .andExpect(status().isForbidden());

            mvc.perform(post("/api/v1/repuestos/1/movimientos")
                            .header("Authorization", "Bearer " + tokenConductor))
                    .andExpect(status().isForbidden());
        }
    }
}
