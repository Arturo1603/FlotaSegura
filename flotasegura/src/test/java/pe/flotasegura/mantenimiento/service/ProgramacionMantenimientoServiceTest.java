package pe.flotasegura.mantenimiento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.mantenimiento.dto.ProgramacionMantenimientoRequest;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgramacionMantenimientoServiceTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2024-02-01T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ProgramacionMantenimientoRepository programacionMantenimientoRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private PlanMantenimientoRepository planMantenimientoRepository;

    @Mock
    private EstadoMantenimientoService estadoMantenimientoService;

    private ProgramacionMantenimientoService programacionMantenimientoService;

    private Vehiculo vehiculo;
    private PlanMantenimiento plan;

    @BeforeEach
    void setUp() {
        programacionMantenimientoService = new ProgramacionMantenimientoService(
                programacionMantenimientoRepository,
                vehiculoRepository,
                planMantenimientoRepository,
                estadoMantenimientoService,
                FIXED_CLOCK
        );
        vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);
    }

    private ProgramacionMantenimientoRequest request(Integer ultimoKm, LocalDate ultimaFecha,
                                                     Integer proximoKm, LocalDate proximaFecha,
                                                     String estado) {
        return new ProgramacionMantenimientoRequest(1L, 1L, ultimoKm, ultimaFecha,
                proximoKm, proximaFecha, estado);
    }

    @Test
    void registrarCalculaProximoKmYProximaFechaYClasificaEstado() {
        LocalDate ultima = LocalDate.of(2024, 1, 1);
        vehiculo.setKmActual(12000);
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(programacionMantenimientoRepository.save(any(ProgramacionMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        ProgramacionMantenimiento resultado = programacionMantenimientoService.registrar(
                request(10000, ultima, null, null, null));

        assertEquals(15000, resultado.getProximoKm());
        assertEquals(ultima.plusDays(180), resultado.getProximaFecha());
        assertEquals("PENDIENTE", resultado.getEstado());
        verify(estadoMantenimientoService).recalcularVehiculo(vehiculo);
    }

    @Test
    void registrarIgnoraEstadoArbitrarioYCalculaSegunReglas() {
        vehiculo.setKmActual(17500);
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(programacionMantenimientoRepository.save(any(ProgramacionMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        ProgramacionMantenimiento resultado = programacionMantenimientoService.registrar(
                request(10000, LocalDate.of(2024, 1, 1), 18000,
                        LocalDate.of(2024, 8, 1), "CUALQUIER_COSA"));

        assertEquals(18000, resultado.getProximoKm());
        assertEquals(LocalDate.of(2024, 8, 1), resultado.getProximaFecha());
        assertEquals("PROXIMO", resultado.getEstado());
        verify(estadoMantenimientoService).recalcularVehiculo(vehiculo);
    }

    @Test
    void registrarRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> programacionMantenimientoService.registrar(
                        request(10000, null, null, null, null)));

        verify(programacionMantenimientoRepository, never()).save(any(ProgramacionMantenimiento.class));
    }

    @Test
    void registrarRechazaPlanInexistente() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> programacionMantenimientoService.registrar(
                        request(10000, null, null, null, null)));

        verify(programacionMantenimientoRepository, never()).save(any(ProgramacionMantenimiento.class));
    }

    @Test
    void buscarPorIdLanzaExcepcionSiNoExiste() {
        when(programacionMantenimientoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> programacionMantenimientoService.buscarPorId(99L));
    }

    @Test
    void actualizarRecalculaLosProximosValoresYDisparaRecalculo() {
        LocalDate ultima = LocalDate.of(2024, 3, 1);
        ProgramacionMantenimiento existente = new ProgramacionMantenimiento(
                vehiculo, plan, 20000, LocalDate.of(2023, 1, 1), 25000,
                LocalDate.of(2023, 7, 1), "PENDIENTE");
        when(programacionMantenimientoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(planMantenimientoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(programacionMantenimientoRepository.save(any(ProgramacionMantenimiento.class)))
                .thenAnswer(i -> i.getArgument(0));

        ProgramacionMantenimiento resultado = programacionMantenimientoService.actualizar(
                1L, request(30000, ultima, null, null, null));

        assertEquals(35000, resultado.getProximoKm());
        assertEquals(ultima.plusDays(180), resultado.getProximaFecha());
        verify(estadoMantenimientoService).recalcularVehiculo(vehiculo);
    }
}
