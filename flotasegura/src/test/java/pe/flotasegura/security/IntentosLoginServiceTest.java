package pe.flotasegura.security;

import org.junit.jupiter.api.Test;
import pe.flotasegura.common.exception.CuentaBloqueadaException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntentosLoginServiceTest {

    private static final String EMAIL = "rosa@flotasegura.pe";

    /** Reloj que se puede adelantar para simular el paso del tiempo. */
    private static final class RelojMovil extends Clock {
        private Instant ahora = Instant.parse("2026-12-07T10:00:00Z");

        void avanzar(Duration duracion) {
            ahora = ahora.plus(duracion);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    private final RelojMovil reloj = new RelojMovil();
    private final IntentosLoginService servicio = new IntentosLoginService(reloj);

    @Test
    void dosFallosNoBloqueanLaCuenta() {
        servicio.registrarFallo(EMAIL);
        servicio.registrarFallo(EMAIL);

        assertDoesNotThrow(() -> servicio.verificarBloqueo(EMAIL));
        assertEquals(2, servicio.intentos(EMAIL));
    }

    @Test
    void tresFallosBloqueanLaCuenta15Minutos() {
        servicio.registrarFallo(EMAIL);
        servicio.registrarFallo(EMAIL);
        servicio.registrarFallo(EMAIL);

        CuentaBloqueadaException ex = assertThrows(CuentaBloqueadaException.class,
                () -> servicio.verificarBloqueo(EMAIL));
        assertTrue(ex.getMessage().contains("15 minuto"));

        reloj.avanzar(Duration.ofMinutes(14));
        assertThrows(CuentaBloqueadaException.class, () -> servicio.verificarBloqueo(EMAIL));

        reloj.avanzar(Duration.ofMinutes(1));
        assertDoesNotThrow(() -> servicio.verificarBloqueo(EMAIL));
        assertEquals(0, servicio.intentos(EMAIL));
    }

    @Test
    void elBloqueoNoDistingueMayusculasNiEspacios() {
        servicio.registrarFallo(EMAIL);
        servicio.registrarFallo(" ROSA@flotasegura.pe ");
        servicio.registrarFallo("Rosa@FlotaSegura.pe");

        assertThrows(CuentaBloqueadaException.class, () -> servicio.verificarBloqueo(EMAIL));
    }

    @Test
    void unIngresoExitosoReiniciaElContador() {
        servicio.registrarFallo(EMAIL);
        servicio.registrarFallo(EMAIL);
        servicio.registrarExito(EMAIL);
        servicio.registrarFallo(EMAIL);

        assertDoesNotThrow(() -> servicio.verificarBloqueo(EMAIL));
        assertEquals(1, servicio.intentos(EMAIL));
    }

    @Test
    void correoNuloSeTrataSinErrores() {
        assertDoesNotThrow(() -> servicio.verificarBloqueo(null));
        assertDoesNotThrow(() -> new IntentosLoginService().registrarFallo(null));
    }
}
