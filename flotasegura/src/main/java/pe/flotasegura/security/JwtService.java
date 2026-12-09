package pe.flotasegura.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Genera y valida tokens JWT firmados con HMAC-SHA256 (HS256).
 * El token contiene el ID del usuario (sub), su correo, su rol y la fecha de expiración.
 */
@Component
public class JwtService {

    private static final String ALGORITMO = "HmacSHA256";
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Pattern SUB = Pattern.compile("\"sub\":\"(\\d+)\"");
    private static final Pattern EMAIL = Pattern.compile("\"email\":\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern ROL = Pattern.compile("\"rol\":\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern EXP = Pattern.compile("\"exp\":(\\d+)");

    private final byte[] secreto;
    private final long expiracionSegundos;
    private final Clock clock;

    @Autowired
    public JwtService(@Value("${flotasegura.jwt.secret}") String secreto,
                      @Value("${flotasegura.jwt.expiracion-segundos:3600}") long expiracionSegundos) {
        this(secreto, expiracionSegundos, Clock.systemUTC());
    }

    JwtService(String secreto, long expiracionSegundos, Clock clock) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("La clave JWT debe tener al menos 32 caracteres.");
        }
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.expiracionSegundos = expiracionSegundos;
        this.clock = clock;
    }

    public long getExpiracionSegundos() {
        return expiracionSegundos;
    }

    public String generarToken(Long usuarioId, String email, String rol) {
        long exp = clock.instant().getEpochSecond() + expiracionSegundos;
        String payload = "{\"sub\":\"" + usuarioId + "\",\"email\":\"" + escapar(email)
                + "\",\"rol\":\"" + escapar(rol) + "\",\"exp\":" + exp + "}";
        String contenido = base64(HEADER.getBytes(StandardCharsets.UTF_8)) + "."
                + base64(payload.getBytes(StandardCharsets.UTF_8));
        return contenido + "." + base64(firmar(contenido));
    }

    /**
     * Devuelve los datos del token si la firma es correcta y no ha expirado; en otro caso, vacío.
     */
    public Optional<JwtClaims> validar(String token) {
        if (token == null) {
            return Optional.empty();
        }
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            return Optional.empty();
        }
        try {
            byte[] firmaEsperada = firmar(partes[0] + "." + partes[1]);
            byte[] firmaRecibida = Base64.getUrlDecoder().decode(partes[2]);
            if (!MessageDigest.isEqual(firmaEsperada, firmaRecibida)) {
                return Optional.empty();
            }
            String payload = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
            long exp = Long.parseLong(extraer(EXP, payload));
            if (clock.instant().getEpochSecond() >= exp) {
                return Optional.empty();
            }
            return Optional.of(new JwtClaims(
                    Long.valueOf(extraer(SUB, payload)),
                    desescapar(extraer(EMAIL, payload)),
                    desescapar(extraer(ROL, payload)),
                    exp));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private byte[] firmar(String contenido) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(secreto, ALGORITMO));
            return mac.doFinal(contenido.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo firmar el token JWT.", ex);
        }
    }

    private static String extraer(Pattern patron, String texto) {
        Matcher m = patron.matcher(texto);
        if (!m.find()) {
            throw new IllegalArgumentException("Token sin el campo requerido.");
        }
        return m.group(1);
    }

    private static String base64(byte[] datos) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(datos);
    }

    private static String escapar(String valor) {
        return valor == null ? "" : valor.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String desescapar(String valor) {
        return valor.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    /** Datos contenidos en un token válido. */
    public record JwtClaims(Long usuarioId, String email, String rol, long expiracion) {
    }
}
