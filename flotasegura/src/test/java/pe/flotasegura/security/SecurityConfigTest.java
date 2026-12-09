package pe.flotasegura.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SecurityConfigTest {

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
}
