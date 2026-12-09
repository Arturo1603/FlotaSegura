package pe.flotasegura.mantenimiento.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReglasMantenimientoTest {

    @Test
    void calcularProximoKmDevuelveSumaSiEsValido() {
        assertEquals(15000, ReglasMantenimiento.calcularProximoKm(10000, 5000));
        assertNull(ReglasMantenimiento.calcularProximoKm(null, 5000));
        assertNull(ReglasMantenimiento.calcularProximoKm(10000, null));
        assertNull(ReglasMantenimiento.calcularProximoKm(10000, 0));
    }

    @Test
    void calcularProximaFechaDevuelveFechaMasDiasSiEsValido() {
        LocalDate base = LocalDate.of(2026, 1, 1);
        assertEquals(LocalDate.of(2026, 6, 30), ReglasMantenimiento.calcularProximaFecha(base, 180));
        assertNull(ReglasMantenimiento.calcularProximaFecha(null, 180));
        assertNull(ReglasMantenimiento.calcularProximaFecha(base, null));
        assertNull(ReglasMantenimiento.calcularProximaFecha(base, 0));
    }

    @ParameterizedTest
    @CsvSource({
            "18999, 20000, PENDIENTE",
            "19000, 20000, PROXIMO",
            "19001, 20000, PROXIMO",
            "19999, 20000, PROXIMO",
            "20000, 20000, VENCIDO",
            "20001, 20000, VENCIDO"
    })
    void clasificarPorKilometrajeEnValoresLimite(int kmActual, int proximoKm, String esperado) {
        String resultado = ReglasMantenimiento.clasificar(
                kmActual, proximoKm, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1));
        assertEquals(esperado, resultado);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-06-14, 2026-06-30, PENDIENTE",
            "2026-06-15, 2026-06-30, PROXIMO",
            "2026-06-16, 2026-06-30, PROXIMO",
            "2026-06-30, 2026-06-30, PROXIMO",
            "2026-07-01, 2026-06-30, VENCIDO"
    })
    void clasificarPorFechaEnValoresLimite(LocalDate hoy, LocalDate proximaFecha, String esperado) {
        String resultado = ReglasMantenimiento.clasificar(10000, 20000, proximaFecha, hoy);
        assertEquals(esperado, resultado);
    }

    @Test
    void clasificarAplicaReglaDeLoQueOcurraPrimero() {
        // Fecha al día pero km vencido -> VENCIDO
        assertEquals("VENCIDO", ReglasMantenimiento.clasificar(
                20000, 20000, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)));
        // Km al día pero fecha próxima -> PROXIMO
        assertEquals("PROXIMO", ReglasMantenimiento.clasificar(
                10000, 20000, LocalDate.of(2026, 1, 16), LocalDate.of(2026, 1, 1)));
    }

    @ParameterizedTest
    @CsvSource({
            "20500, 20000, 500, false",
            "20501, 20000, 500, true",
            "20001, 20000, 0, true"
    })
    void excedeToleranciaEvaluaLimite(int kmActual, int proximoKm, int tolerancia, boolean esperado) {
        assertEquals(esperado, ReglasMantenimiento.excedeTolerancia(kmActual, proximoKm, tolerancia));
    }

    @Test
    void excedeToleranciaRechazaNulosOToleranciaNegativa() {
        assertFalse(ReglasMantenimiento.excedeTolerancia(null, 20000, 500));
        assertFalse(ReglasMantenimiento.excedeTolerancia(21000, null, 500));
        assertFalse(ReglasMantenimiento.excedeTolerancia(21000, 20000, null));
        assertFalse(ReglasMantenimiento.excedeTolerancia(21000, 20000, -1));
    }

    @Test
    void puedeOperarEnRutaSoloPermiteEstadoActivo() {
        assertTrue(ReglasMantenimiento.puedeOperarEnRuta("ACTIVO"));
        assertFalse(ReglasMantenimiento.puedeOperarEnRuta("BLOQUEADO"));
        assertFalse(ReglasMantenimiento.puedeOperarEnRuta("EN_TALLER"));
        assertFalse(ReglasMantenimiento.puedeOperarEnRuta("INACTIVO"));
        assertFalse(ReglasMantenimiento.puedeOperarEnRuta(null));
    }

    @ParameterizedTest
    @CsvSource({
            "ABIERTA, EN_PROCESO, true",
            "ABIERTA, ANULADA, true",
            "ABIERTA, CERRADA, false",
            "EN_PROCESO, CERRADA, true",
            "EN_PROCESO, ANULADA, false",
            "CERRADA, ABIERTA, false",
            "ANULADA, EN_PROCESO, false"
    })
    void transicionValidaRespetaMaquinaDeEstados(String actual, String nuevo, boolean esperado) {
        assertEquals(esperado, ReglasMantenimiento.transicionValida(actual, nuevo));
    }

    @Test
    void transicionValidaRechazaNulos() {
        assertFalse(ReglasMantenimiento.transicionValida(null, "EN_PROCESO"));
        assertFalse(ReglasMantenimiento.transicionValida("ABIERTA", null));
        assertTrue(ReglasMantenimiento.transicionValida("abierta", "en_proceso"));
    }

    @ParameterizedTest
    @CsvSource({
            "2026-12-08, VENCIDO",
            "2026-12-09, PROXIMO",
            "2026-12-10, PROXIMO",
            "2027-01-08, PROXIMO",
            "2027-01-09, PENDIENTE"
    })
    void clasificarDocumentoEvaluaFechasLimite(
            LocalDate vencimiento, String esperado) {

        assertEquals(
                esperado,
                ReglasMantenimiento.clasificarDocumento(
                        vencimiento, LocalDate.of(2026, 12, 9))
        );
    }

    @Test
    void clasificarDocumentoSinVencimiento() {
        assertEquals(
                "PENDIENTE",
                ReglasMantenimiento.clasificarDocumento(
                        null, LocalDate.of(2026, 12, 9))
        );
    }
}
