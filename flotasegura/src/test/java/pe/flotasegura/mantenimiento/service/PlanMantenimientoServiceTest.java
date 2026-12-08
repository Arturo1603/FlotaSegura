package pe.flotasegura.mantenimiento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.mantenimiento.dto.PlanMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanMantenimientoServiceTest {

    @Mock
    private PlanMantenimientoRepository planMantenimientoRepository;

    @InjectMocks
    private PlanMantenimientoService planMantenimientoService;

    private PlanMantenimientoRequest request(Boolean activo) {
        return new PlanMantenimientoRequest("Cambio de aceite", "CAMIONETA", 5000, 180, 500, activo);
    }

    @Test
    void registrarAplicaActivoYToleranciaPorDefecto() {
        PlanMantenimientoRequest req = new PlanMantenimientoRequest(
                "  Cambio de aceite  ", "  ", 5000, null, null, null);
        when(planMantenimientoRepository.existsByNombreIgnoreCase("Cambio de aceite")).thenReturn(false);
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.registrar(req);

        ArgumentCaptor<PlanMantenimiento> captor = ArgumentCaptor.forClass(PlanMantenimiento.class);
        verify(planMantenimientoRepository).save(captor.capture());
        assertEquals(Boolean.TRUE, captor.getValue().getActivo());
        assertEquals(0, captor.getValue().getToleranciaKm());
        assertNull(captor.getValue().getTipoVehiculo());
        assertEquals("Cambio de aceite", resultado.getNombre());
        assertEquals(5000, resultado.getIntervaloKm());
    }

    @Test
    void registrarRespetaElValorActivoIndicadoYSoloIntervaloDias() {
        PlanMantenimientoRequest req = new PlanMantenimientoRequest(
                "Revisión semestral", "CAMION", null, 180, 200, false);
        when(planMantenimientoRepository.existsByNombreIgnoreCase("Revisión semestral")).thenReturn(false);
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.registrar(req);

        assertEquals(Boolean.FALSE, resultado.getActivo());
        assertEquals(180, resultado.getIntervaloDias());
        assertNull(resultado.getIntervaloKm());
    }

    @Test
    void registrarRechazaSinIntervaloKmNiDias() {
        PlanMantenimientoRequest req = new PlanMantenimientoRequest(
                "Plan sin intervalos", "CAMIONETA", null, null, 500, true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> planMantenimientoService.registrar(req));

        assertTrue(ex.getMessage().contains("al menos un intervalo"));
        verify(planMantenimientoRepository, never()).save(any());
    }

    @Test
    void registrarRechazaIntervaloKmCero() {
        PlanMantenimientoRequest req = new PlanMantenimientoRequest(
                "Plan inválido", "CAMIONETA", 0, 180, 500, true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> planMantenimientoService.registrar(req));

        assertTrue(ex.getMessage().contains("mayores a cero"));
        verify(planMantenimientoRepository, never()).save(any());
    }

    @Test
    void registrarRechazaIntervaloDiasCero() {
        PlanMantenimientoRequest req = new PlanMantenimientoRequest(
                "Plan inválido", "CAMIONETA", 5000, 0, 500, true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> planMantenimientoService.registrar(req));

        assertTrue(ex.getMessage().contains("mayores a cero"));
        verify(planMantenimientoRepository, never()).save(any());
    }

    @Test
    void registrarRechazaNombreDuplicado() {
        when(planMantenimientoRepository.existsByNombreIgnoreCase("Cambio de aceite")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> planMantenimientoService.registrar(request(true)));

        assertTrue(ex.getMessage().contains("Ya existe un plan"));
        verify(planMantenimientoRepository, never()).save(any());
    }

    @Test
    void listarDevuelveTodosLosPlanes() {
        PlanMantenimiento plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);
        when(planMantenimientoRepository.findAll()).thenReturn(List.of(plan));

        List<PlanMantenimiento> resultado = planMantenimientoService.listar();

        assertEquals(1, resultado.size());
    }

    @Test
    void buscarPorIdLanzaExcepcionSiNoExiste() {
        when(planMantenimientoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> planMantenimientoService.buscarPorId(99L));
    }

    @Test
    void actualizarModificaElPlan() {
        PlanMantenimiento plan = new PlanMantenimiento("Viejo", "CAMIONETA", 1000, 30, 0, true);
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planMantenimientoRepository.existsByNombreIgnoreCaseAndIdNot("Cambio de aceite", 1L)).thenReturn(false);
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.actualizar(1L, request(false));

        assertEquals("Cambio de aceite", resultado.getNombre());
        assertEquals(Boolean.FALSE, resultado.getActivo());
    }

    @Test
    void actualizarRechazaNombreDuplicadoEnOtroPlan() {
        PlanMantenimiento plan = new PlanMantenimiento("Viejo", "CAMIONETA", 1000, 30, 0, true);
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planMantenimientoRepository.existsByNombreIgnoreCaseAndIdNot("Cambio de aceite", 1L)).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> planMantenimientoService.actualizar(1L, request(true)));

        assertTrue(ex.getMessage().contains("Ya existe un plan"));
        verify(planMantenimientoRepository, never()).save(any());
    }

    @Test
    void cambiarEstadoActualizaActivo() {
        PlanMantenimiento plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.cambiarEstado(1L, false);

        assertEquals(Boolean.FALSE, resultado.getActivo());
    }

    @Test
    void eliminarBorraPlanExistente() {
        PlanMantenimiento plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));

        planMantenimientoService.eliminar(1L);

        verify(planMantenimientoRepository).delete(plan);
    }

    @Test
    void eliminarRechazaPlanInexistente() {
        when(planMantenimientoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> planMantenimientoService.eliminar(99L));

        verify(planMantenimientoRepository, never()).delete(any(PlanMantenimiento.class));
    }
}
