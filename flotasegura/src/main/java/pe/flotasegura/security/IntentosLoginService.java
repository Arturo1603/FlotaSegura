package pe.flotasegura.security;

import org.springframework.stereotype.Component;
import pe.flotasegura.common.exception.CuentaBloqueadaException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controla los intentos fallidos de inicio de sesión (HU01, CA3):
 * después de 3 intentos fallidos seguidos, la cuenta se bloquea 15 minutos.
 */
@Component
public class IntentosLoginService {

    static final int MAX_INTENTOS = 3;
    static final Duration DURACION_BLOQUEO = Duration.ofMinutes(15);

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final Clock clock;

    public IntentosLoginService() {
        this(Clock.systemUTC());
    }

    IntentosLoginService(Clock clock) {
        this.clock = clock;
    }

    /** Lanza CuentaBloqueadaException si el correo está bloqueado en este momento. */
    public void verificarBloqueo(String email) {
        Registro registro = registros.get(clave(email));
        if (registro == null || registro.bloqueadoHasta() == null) {
            return;
        }
        if (clock.instant().isBefore(registro.bloqueadoHasta())) {
            long minutos = Math.max(1, Duration.between(clock.instant(), registro.bloqueadoHasta()).toMinutes());
            throw new CuentaBloqueadaException("Cuenta bloqueada temporalmente por intentos fallidos. "
                    + "Intente nuevamente en " + minutos + " minuto(s).");
        }
        registros.remove(clave(email));
    }

    public void registrarFallo(String email) {
        registros.compute(clave(email), (k, actual) -> {
            int intentos = (actual == null ? 0 : actual.intentos()) + 1;
            Instant bloqueo = intentos >= MAX_INTENTOS ? clock.instant().plus(DURACION_BLOQUEO) : null;
            return new Registro(intentos, bloqueo);
        });
    }

    public void registrarExito(String email) {
        registros.remove(clave(email));
    }

    int intentos(String email) {
        Registro registro = registros.get(clave(email));
        return registro == null ? 0 : registro.intentos();
    }

    private static String clave(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private record Registro(int intentos, Instant bloqueadoHasta) {
    }
}
