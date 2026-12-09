package pe.flotasegura.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String CLAVE = "una-clave-secreta-de-al-menos-32-caracteres";
    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC);
    private final JwtService jwtService = new JwtService(CLAVE, 3600, reloj);

    @Test
    void generaUnTokenValidoConLosDatosDelUsuario() {
        String token = jwtService.generarToken(5L, "ana@flotasegura.pe", "Mecánico");

        JwtService.JwtClaims claims = jwtService.validar(token).orElseThrow();

        assertEquals(3, token.split("\\.").length);
        assertEquals(5L, claims.usuarioId());
        assertEquals("ana@flotasegura.pe", claims.email());
        assertEquals("Mecánico", claims.rol());
        assertEquals(reloj.instant().getEpochSecond() + 3600, claims.expiracion());
        assertEquals(3600, jwtService.getExpiracionSegundos());
    }

    @Test
    void escapaLasComillasDelCorreo() {
        String token = jwtService.generarToken(1L, "raro\"correo@x.pe", "Rol \\ especial");

        JwtService.JwtClaims claims = jwtService.validar(token).orElseThrow();

        assertEquals("raro\"correo@x.pe", claims.email());
        assertEquals("Rol \\ especial", claims.rol());
    }

    @Test
    void rechazaUnTokenConLaFirmaAlterada() {
        String[] partes = jwtService.generarToken(1L, "a@x.pe", "Conductor").split("\\.");

        assertTrue(jwtService.validar(partes[0] + "." + partes[1] + ".firmaFalsa").isEmpty());
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        JwtService otro = new JwtService("otra-clave-secreta-de-al-menos-32-caracteres", 3600, reloj);

        assertTrue(jwtService.validar(otro.generarToken(1L, "a@x.pe", "Conductor")).isEmpty());
    }

    @Test
    void rechazaUnTokenExpirado() {
        String token = jwtService.generarToken(1L, "a@x.pe", "Conductor");
        JwtService masTarde = new JwtService(CLAVE, 3600, Clock.offset(reloj, Duration.ofSeconds(3600)));

        assertTrue(masTarde.validar(token).isEmpty());
    }

    @Test
    void rechazaTokensMalFormados() {
        assertTrue(jwtService.validar(null).isEmpty());
        assertTrue(jwtService.validar("solo.dos").isEmpty());
        assertTrue(jwtService.validar("a.b.c").isEmpty());
        assertTrue(jwtService.validar("%%%.%%%.%%%").isEmpty());
    }

    @Test
    void rechazaUnPayloadSinLosCamposRequeridos() {
        String[] partes = jwtService.generarToken(1L, "a@x.pe", "Conductor").split("\\.");
        String payloadSinCampos = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"otro\":1}".getBytes());

        assertTrue(jwtService.validar(partes[0] + "." + payloadSinCampos + "." + partes[2]).isEmpty());
    }

    @Test
    void exigeUnaClaveDeAlMenos32Caracteres() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("corta", 3600));
        assertThrows(IllegalArgumentException.class, () -> new JwtService(null, 3600));
    }
}
