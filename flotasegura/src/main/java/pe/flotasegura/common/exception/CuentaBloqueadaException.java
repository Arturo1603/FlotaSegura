package pe.flotasegura.common.exception;

/**
 * Se lanza cuando una cuenta está bloqueada temporalmente por intentos fallidos de inicio de sesión.
 * GlobalExceptionHandler la convierte en una respuesta HTTP 423 (Locked).
 */
public class CuentaBloqueadaException extends RuntimeException {

    public CuentaBloqueadaException(String mensaje) {
        super(mensaje);
    }
}
