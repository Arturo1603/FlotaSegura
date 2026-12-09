package pe.flotasegura.mantenimiento.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ReglasMantenimiento {

    public static final int UMBRAL_KM_PROXIMO = 1000;
    public static final int UMBRAL_DIAS_PROXIMO = 15;
    public static final int UMBRAL_DIAS_DOCUMENTO = 30;

    public static final String ESTADO_PENDIENTE = "PENDIENTE";
    public static final String ESTADO_PROXIMO = "PROXIMO";
    public static final String ESTADO_VENCIDO = "VENCIDO";

    public static final String VEHICULO_ACTIVO = "ACTIVO";
    public static final String VEHICULO_EN_TALLER = "EN_TALLER";
    public static final String VEHICULO_BLOQUEADO = "BLOQUEADO";
    public static final String VEHICULO_INACTIVO = "INACTIVO";

    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            "ABIERTA", Set.of("EN_PROCESO", "ANULADA"),
            "EN_PROCESO", Set.of("CERRADA")
    );

    private ReglasMantenimiento() {
    }

    public static Integer calcularProximoKm(Integer ultimoKm, Integer intervaloKm) {
        if (ultimoKm != null && intervaloKm != null && intervaloKm > 0) {
            return ultimoKm + intervaloKm;
        }
        return null;
    }

    public static LocalDate calcularProximaFecha(LocalDate ultimaFecha, Integer intervaloDias) {
        if (ultimaFecha != null && intervaloDias != null && intervaloDias > 0) {
            return ultimaFecha.plusDays(intervaloDias);
        }
        return null;
    }

    public static String clasificar(Integer kmActual, Integer proximoKm, LocalDate proximaFecha, LocalDate hoy) {
        boolean vencidoPorKm = proximoKm != null && kmActual != null && kmActual >= proximoKm;
        boolean vencidoPorFecha = proximaFecha != null && hoy != null && hoy.isAfter(proximaFecha);
        if (vencidoPorKm || vencidoPorFecha) {
            return ESTADO_VENCIDO;
        }

        boolean proximoPorKm = proximoKm != null && kmActual != null
                && (proximoKm - kmActual) <= UMBRAL_KM_PROXIMO;
        boolean proximoPorFecha = proximaFecha != null && hoy != null
                && ChronoUnit.DAYS.between(hoy, proximaFecha) <= UMBRAL_DIAS_PROXIMO;
        if (proximoPorKm || proximoPorFecha) {
            return ESTADO_PROXIMO;
        }

        return ESTADO_PENDIENTE;
    }

    public static String clasificarDocumento(
            LocalDate vencimiento, LocalDate hoy) {

        if (vencimiento == null) {
            return ESTADO_PENDIENTE;
        }

        if (vencimiento.isBefore(hoy)) {
            return ESTADO_VENCIDO;
        }

        if (ChronoUnit.DAYS.between(hoy, vencimiento)
                <= UMBRAL_DIAS_DOCUMENTO) {
            return ESTADO_PROXIMO;
        }

        return ESTADO_PENDIENTE;
    }

    public static boolean excedeTolerancia(Integer kmActual, Integer proximoKm, Integer toleranciaKm) {
        if (kmActual == null || proximoKm == null || toleranciaKm == null || toleranciaKm < 0) {
            return false;
        }
        return kmActual > proximoKm + toleranciaKm;
    }

    public static boolean puedeOperarEnRuta(String estadoVehiculo) {
        return VEHICULO_ACTIVO.equals(estadoVehiculo);
    }

    public static boolean transicionValida(String estadoActual, String nuevoEstado) {
        if (estadoActual == null || nuevoEstado == null) {
            return false;
        }
        Set<String> permitidos = TRANSICIONES.get(estadoActual.trim().toUpperCase(Locale.ROOT));
        return permitidos != null && permitidos.contains(nuevoEstado.trim().toUpperCase(Locale.ROOT));
    }
}
