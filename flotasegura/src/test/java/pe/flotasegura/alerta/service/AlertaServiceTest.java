package pe.flotasegura.alerta.service;

import pe.flotasegura.alerta.dto.AlertaRequest;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertaServiceTest {

    @Mock
    private AlertaRepository alertaRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @InjectMocks
    private AlertaService alertaService;

    private Vehiculo vehiculo() {
        return new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    @Test
    void registrarCreaLaAlertaComoNoAtendida() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(alertaRepository.save(any(Alerta.class))).thenAnswer(i -> i.getArgument(0));
        AlertaRequest request = new AlertaRequest(1L, "MANTENIMIENTO", "ALTA", "Requiere mantenimiento");

        Alerta resultado = alertaService.registrar(request);

        assertFalse(resultado.getAtendida());
        assertNotNull(resultado.getFechaGeneracion());
        assertEquals("MANTENIMIENTO", resultado.getTipo());
    }

    @Test
    void registrarRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.empty());
        AlertaRequest request = new AlertaRequest(1L, "MANTENIMIENTO", "ALTA", "x");

        assertThrows(RecursoNoEncontradoException.class, () -> alertaService.registrar(request));

        verify(alertaRepository, never()).save(any(Alerta.class));
    }

    @Test
    void atenderMarcaLaAlertaComoAtendida() {
        Alerta alerta = new Alerta(vehiculo(), "MANTENIMIENTO", "ALTA",
                "Requiere mantenimiento", LocalDateTime.now(), false);
        when(alertaRepository.findById(1L)).thenReturn(Optional.of(alerta));
        when(alertaRepository.save(any(Alerta.class))).thenAnswer(i -> i.getArgument(0));

        Alerta resultado = alertaService.atender(1L);

        assertTrue(resultado.getAtendida());
        verify(alertaRepository).save(alerta);
    }

    @Test
    void listarDevuelveTodasLasAlertas() {
        Alerta alerta = new Alerta(
                vehiculo(), "MANTENIMIENTO", "ALTA",
                "Requiere mantenimiento",
                LocalDateTime.now(), false);

        when(alertaRepository.findAll())
                .thenReturn(List.of(alerta));

        assertEquals(List.of(alerta), alertaService.listar(null));
    }

    @Test
    void listarPermiteFiltrarAlertasPendientes() {
        when(alertaRepository.findByAtendida(false))
                .thenReturn(List.of());

        assertEquals(List.of(), alertaService.listar(false));

        verify(alertaRepository).findByAtendida(false);
    }

    @Test
    void atenderRechazaAlertaInexistente() {
        when(alertaRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> alertaService.atender(99L));

        verify(alertaRepository, never()).save(any());
    }
}
