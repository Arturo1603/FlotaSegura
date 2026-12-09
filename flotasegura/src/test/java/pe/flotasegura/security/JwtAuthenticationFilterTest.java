package pe.flotasegura.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private MockFilterChain ejecutar(MockHttpServletRequest request) throws Exception {
        MockFilterChain cadena = new MockFilterChain();
        new JwtAuthenticationFilter(jwtService).doFilter(request, new MockHttpServletResponse(), cadena);
        return cadena;
    }

    @Test
    void autenticaAlUsuarioConUnTokenValido() throws Exception {
        JwtService.JwtClaims claims = new JwtService.JwtClaims(1L, "a@x.pe", "Jefe de Flota", 9999999999L);
        when(jwtService.validar("token-valido")).thenReturn(Optional.of(claims));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/vehiculos");
        request.addHeader("Authorization", "Bearer token-valido");

        MockFilterChain cadena = ejecutar(request);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals(claims, auth.getPrincipal());
        assertEquals("Jefe de Flota", auth.getAuthorities().iterator().next().getAuthority());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void noAutenticaConUnTokenInvalido() throws Exception {
        when(jwtService.validar("malo")).thenReturn(Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/vehiculos");
        request.addHeader("Authorization", "Bearer malo");

        MockFilterChain cadena = ejecutar(request);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
    }

    @Test
    void ignoraPeticionesSinEncabezadoBearer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/vehiculos");
        request.addHeader("Authorization", "Basic abc");

        ejecutar(request);
        ejecutar(new MockHttpServletRequest("GET", "/api/v1/vehiculos"));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService, never()).validar(anyString());
    }
}
