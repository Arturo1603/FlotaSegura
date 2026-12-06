package pe.flotasegura.mantenimiento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.mantenimiento.dto.PlanMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void registrarAplicaActivoPorDefecto() {
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.registrar(request(null));

        ArgumentCaptor<PlanMantenimiento> captor = ArgumentCaptor.forClass(PlanMantenimiento.class);
        verify(planMantenimientoRepository).save(captor.capture());
        assertEquals(Boolean.TRUE, captor.getValue().getActivo());
        assertEquals("Cambio de aceite", resultado.getNombre());
        assertEquals(5000, resultado.getIntervaloKm());
    }

    @Test
    void registrarRespetaElValorActivoIndicado() {
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.registrar(request(false));

        assertEquals(Boolean.FALSE, resultado.getActivo());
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
        when(planMantenimientoRepository.save(any(PlanMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        PlanMantenimiento resultado = planMantenimientoService.actualizar(1L, request(false));

        assertEquals("Cambio de aceite", resultado.getNombre());
        assertEquals(Boolean.FALSE, resultado.getActivo());
    }

    @Test
    void eliminarRechazaPlanInexistente() {
        when(planMantenimientoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> planMantenimientoService.eliminar(99L));

        verify(planMantenimientoRepository, never()).delete(any(PlanMantenimiento.class));
    }
}
