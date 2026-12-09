package pe.flotasegura.vehiculo.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.PlanMantenimientoRepository;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.mantenimiento.service.EstadoMantenimientoService;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.dto.LecturaKilometrajeRequest;
import pe.flotasegura.vehiculo.dto.VehiculoRequest;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.LecturaKilometrajeRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.access.AccessDeniedException;


import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.Mockito.mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehiculoServiceTest {

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private LecturaKilometrajeRepository lecturaKilometrajeRepository;

    @Mock
    private PlanMantenimientoRepository planMantenimientoRepository;

    @Mock
    private ProgramacionMantenimientoRepository programacionMantenimientoRepository;

    @Mock
    private EstadoMantenimientoService estadoMantenimientoService;

    private VehiculoService vehiculoService;

    @BeforeEach
    void setUp() {
        vehiculoService = new VehiculoService(
                vehiculoRepository,
                usuarioRepository,
                lecturaKilometrajeRepository,
                planMantenimientoRepository,
                programacionMantenimientoRepository,
                estadoMantenimientoService,
                Clock.fixed(
                        Instant.parse("2026-01-01T10:00:00Z"),
                        ZoneOffset.UTC
                )
        );
    }

    private VehiculoRequest request(Long conductorId, String placa, String estado) {
        return new VehiculoRequest(conductorId, placa, "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, estado);
    }

    @Test
    void registrarGuardaElVehiculoConEstadoPorDefecto() {
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));
        when(planMantenimientoRepository.findActivosParaTipoVehiculo("CAMIONETA")).thenReturn(List.of());

        Vehiculo resultado = vehiculoService.registrar(request(null, "ABC-123", null));

        ArgumentCaptor<Vehiculo> captor = ArgumentCaptor.forClass(Vehiculo.class);
        verify(vehiculoRepository).save(captor.capture());
        assertEquals("ABC-123", captor.getValue().getPlaca());
        assertEquals("ACTIVO", captor.getValue().getEstado());
        assertNull(captor.getValue().getConductor());
        assertEquals("ABC-123", resultado.getPlaca());
    }

    @Test
    void registrarAsignaProgramacionesDePlanesActivosPorTipo() {
        PlanMantenimiento plan = new PlanMantenimiento("Cambio de aceite", "CAMIONETA", 5000, 180, 500, true);
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));
        when(planMantenimientoRepository.findActivosParaTipoVehiculo("CAMIONETA")).thenReturn(List.of(plan));

        vehiculoService.registrar(request(null, "ABC-123", "ACTIVO"));

        ArgumentCaptor<ProgramacionMantenimiento> captor = ArgumentCaptor.forClass(ProgramacionMantenimiento.class);
        verify(programacionMantenimientoRepository).save(captor.capture());
        ProgramacionMantenimiento programacion = captor.getValue();
        assertEquals(plan, programacion.getPlan());
        assertEquals(15000, programacion.getUltimoKm());
        assertEquals(20000, programacion.getProximoKm());
        assertNotNull(programacion.getProximaFecha());
        assertEquals("PENDIENTE", programacion.getEstado());
    }

    @Test
    void registrarResuelveElConductorCuandoSeIndica() {
        Rol rol = new Rol("CONDUCTOR", "Conductores");
        Usuario conductor = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "hash", "Q1", true, LocalDateTime.now());
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(conductor));
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));

        Vehiculo resultado = vehiculoService.registrar(request(5L, "ABC-123", "ACTIVO"));

        assertEquals(conductor, resultado.getConductor());
    }

    @Test
    void registrarRechazaPlacaDuplicada() {
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> vehiculoService.registrar(request(null, "ABC-123", null)));

        verify(vehiculoRepository, never()).save(any(Vehiculo.class));
    }

    @Test
    void registrarRechazaConductorInexistente() {
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> vehiculoService.registrar(request(99L, "ABC-123", null)));

        verify(vehiculoRepository, never()).save(any(Vehiculo.class));
    }

    @Test
    void buscarPorIdLanzaExcepcionSiNoExiste() {
        when(vehiculoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> vehiculoService.buscarPorId(99L));
    }

    @Test
    void registrarKilometrajeActualizaElKilometrajeDelVehiculo() {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);

        Vehiculo vehiculo = new Vehiculo(
                conductor, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(usuarioRepository.findById(5L))
                .thenReturn(Optional.of(conductor));

        when(lecturaKilometrajeRepository.save(any(LecturaKilometraje.class)))
                .thenAnswer(i -> i.getArgument(0));

        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(i -> i.getArgument(0));

        LecturaKilometraje resultado = vehiculoService.registrarKilometraje(
                1L, 5L, "Conductor",
                new LecturaKilometrajeRequest(15250)
        );

        assertEquals(15250, resultado.getKilometraje());
        assertEquals(15250, vehiculo.getKmActual());
        assertEquals(conductor, resultado.getUsuario());
        assertEquals(
                LocalDateTime.of(2026, 1, 1, 10, 0),
                resultado.getFechaLectura()
        );

        verify(vehiculoRepository).save(vehiculo);
        verify(estadoMantenimientoService).recalcularVehiculo(vehiculo);
    }

    @Test
    void registrarKilometrajeRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> vehiculoService.registrarKilometraje(
                        99L, 5L, "Conductor",
                        new LecturaKilometrajeRequest(100))
        );

        verify(lecturaKilometrajeRepository, never()).save(any());
    }

    @Test
    void registrarKilometrajeRechazaUnValorMenorAlUltimo() {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);

        Vehiculo vehiculo = new Vehiculo(
                conductor, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> vehiculoService.registrarKilometraje(
                        1L, 5L, "Conductor",
                        new LecturaKilometrajeRequest(14999))
        );

        assertEquals(
                "El kilometraje no puede ser menor al último registrado.",
                ex.getMessage()
        );

        assertEquals(15000, vehiculo.getKmActual());

        verify(lecturaKilometrajeRepository, never()).save(any());
        verify(vehiculoRepository, never()).save(any());
        verify(estadoMantenimientoService, never()).recalcularVehiculo(any());
    }

    @Test
    void registrarKilometrajeAceptaUnValorIgualAlUltimo() {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);

        Vehiculo vehiculo = new Vehiculo(
                conductor, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(usuarioRepository.findById(5L))
                .thenReturn(Optional.of(conductor));

        when(lecturaKilometrajeRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        LecturaKilometraje resultado = vehiculoService.registrarKilometraje(
                1L, 5L, "Conductor",
                new LecturaKilometrajeRequest(15000)
        );

        assertEquals(15000, resultado.getKilometraje());

        verify(estadoMantenimientoService).recalcularVehiculo(vehiculo);
    }

    @Test
    void registrarKilometrajeRechazaOtroConductor() {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);

        Vehiculo vehiculo = new Vehiculo(
                conductor, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        AccessDeniedException ex = assertThrows(
                AccessDeniedException.class,
                () -> vehiculoService.registrarKilometraje(
                        1L, 6L, "Conductor",
                        new LecturaKilometrajeRequest(16000))
        );

        assertEquals(
                "El vehículo no está asignado al conductor.",
                ex.getMessage()
        );

        verify(lecturaKilometrajeRepository, never()).save(any());
    }

    @Test
    void registrarKilometrajeRechazaVehiculoSinConductor() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        assertThrows(
                AccessDeniedException.class,
                () -> vehiculoService.registrarKilometraje(
                        1L, 5L, "Conductor",
                        new LecturaKilometrajeRequest(16000))
        );

        verify(lecturaKilometrajeRepository, never()).save(any());
    }

    @Test
    void registrarKilometrajeRechazaUsuarioInexistente() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> vehiculoService.registrarKilometraje(
                        1L, 99L, "Administrador",
                        new LecturaKilometrajeRequest(16000))
        );

        verify(lecturaKilometrajeRepository, never()).save(any());
    }

    @Test
    void listarKilometrajesDevuelveElHistorial() {
        Usuario conductor = mock(Usuario.class);

        when(conductor.getId()).thenReturn(5L);

        Vehiculo vehiculo = new Vehiculo(
                conductor, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        LecturaKilometraje lectura = new LecturaKilometraje(
                vehiculo, conductor, 15000,
                LocalDateTime.of(2026, 1, 1, 10, 0)
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(lecturaKilometrajeRepository
                .findByVehiculoIdOrderByFechaLecturaDesc(1L))
                .thenReturn(List.of(lectura));

        assertEquals(
                List.of(lectura),
                vehiculoService.listarKilometrajes(1L, 5L, "Conductor")
        );
    }

    @Test
    void listarKilometrajesRechazaVehiculoNoAsignado() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        assertThrows(
                AccessDeniedException.class,
                () -> vehiculoService.listarKilometrajes(
                        1L, 5L, "Conductor")
        );

        verify(lecturaKilometrajeRepository, never())
                .findByVehiculoIdOrderByFechaLecturaDesc(any());
    }

    @Test
    void listarMisVehiculosConsultaLosVehiculosDelConductor() {
        when(vehiculoRepository.findByConductorId(5L))
                .thenReturn(List.of());

        assertEquals(List.of(), vehiculoService.listarMisVehiculos(5L));

        verify(vehiculoRepository).findByConductorId(5L);
    }

    @Test
    void asignarRutaPermiteVehiculoActivo() {
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        Rol rol = new Rol("Conductor", "Conductores");
        Usuario conductor = new Usuario(rol, "Carlos", "Rojas", "carlos@flotasegura.pe",
                "hash", "Q1", true, LocalDateTime.now());
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(conductor));
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));

        Vehiculo resultado = vehiculoService.asignarRuta(1L, 5L);

        assertEquals(conductor, resultado.getConductor());
        verify(vehiculoRepository).save(vehiculo);
    }

    @Test
    void asignarRutaRechazaVehiculoBloqueado() {
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 26000, "BLOQUEADO");
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> vehiculoService.asignarRuta(1L, 5L));

        assertEquals("El vehículo ABC-123 está bloqueado por mantenimiento vencido y no puede operar en ruta.",
                ex.getMessage());
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void registrarSalidaPermiteVehiculoActivoYRechazaBloqueadoOEnTaller() {
        Vehiculo activo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        Vehiculo bloqueado = new Vehiculo(null, "XYZ-999", "Toyota", "Hilux", 2020,
                "CAMIONETA", 26000, "BLOQUEADO");
        Vehiculo enTaller = new Vehiculo(null, "TLL-111", "Toyota", "Hilux", 2020,
                "CAMIONETA", 21000, "EN_TALLER");
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(activo));
        when(vehiculoRepository.findById(2L)).thenReturn(Optional.of(bloqueado));
        when(vehiculoRepository.findById(3L)).thenReturn(Optional.of(enTaller));

        assertEquals("ABC-123", vehiculoService.registrarSalida(1L).getPlaca());

        ReglaNegocioException exBloqueado = assertThrows(ReglaNegocioException.class,
                () -> vehiculoService.registrarSalida(2L));
        assertEquals("El vehículo XYZ-999 está bloqueado por mantenimiento vencido y no puede operar en ruta.",
                exBloqueado.getMessage());

        ReglaNegocioException exTaller = assertThrows(ReglaNegocioException.class,
                () -> vehiculoService.registrarSalida(3L));
        assertEquals("El vehículo TLL-111 no está disponible para operar en ruta (estado: EN_TALLER).",
                exTaller.getMessage());
    }

    @Test
    void actualizarRechazaAsignarConductorAVehiculoBloqueado() {
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 26000, "BLOQUEADO");
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(vehiculoRepository.existsByPlacaIgnoreCaseAndIdNot("ABC-123", 1L)).thenReturn(false);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> vehiculoService.actualizar(1L, request(5L, "ABC-123", "BLOQUEADO")));

        assertEquals("El vehículo ABC-123 está bloqueado por mantenimiento vencido y no puede asignarse a ruta.",
                ex.getMessage());
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void registrarRechazaUsuarioQueNoEsConductor() {
        Rol rol = new Rol("Mecánico", "Mecánicos");

        Usuario usuario = new Usuario(
                rol,
                "Juan",
                "Pérez",
                "juan@flotasegura.com",
                "hash",
                "Q1",
                true,
                LocalDateTime.now()
        );

        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);

        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario));

        assertThrows(ReglaNegocioException.class, () -> vehiculoService.registrar(
                request(5L, "ABC-123", null))
        );

        verify(vehiculoRepository, never()).save(any(Vehiculo.class));
    }

    @Test
    void registrarSiempreAsignaEstadoActivo() {
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);

        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));

        when(planMantenimientoRepository
                .findActivosParaTipoVehiculo("CAMIONETA"))
                .thenReturn(List.of());

        Vehiculo resultado = vehiculoService.registrar(
                request(null, "ABC-123", "BLOQUEADO")
        );

        assertEquals("ACTIVO", resultado.getEstado());
    }

    @Test
    void rechazaAnioFuturo() {
        VehiculoRequest request = new VehiculoRequest(
                null,
                "ABC-123",
                "Toyota",
                "Hilux",
                Year.now().getValue() + 1,
                "CAMIONETA",
                15000,
                null
        );

        assertFalse(request.isAnioValido());
    }

    @Test
    void aceptaAnioActual() {
        VehiculoRequest request = new VehiculoRequest(
                null,
                "ABC-123",
                "Toyota",
                "Hilux",
                Year.now().getValue(),
                "CAMIONETA",
                15000,
                null
        );

        assertTrue(request.isAnioValido());
    }

    @Test
    void listarSinFiltrosDevuelveTodosLosVehiculos() {
        when(vehiculoRepository.findAll()).thenReturn(List.of());

        assertEquals(List.of(), vehiculoService.listar(null, null));

        verify(vehiculoRepository).findAll();
    }

    @Test
    void listarPermiteFiltrarPorTipo() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "Camioneta", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findByTipoIgnoreCase("Camioneta"))
                .thenReturn(List.of(vehiculo));

        assertEquals(
                List.of(vehiculo),
                vehiculoService.listar("Camioneta", null)
        );
    }

    @Test
    void listarPermiteFiltrarPorEstado() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "Camioneta", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findByEstadoIgnoreCase("ACTIVO"))
                .thenReturn(List.of(vehiculo));

        assertEquals(
                List.of(vehiculo),
                vehiculoService.listar(null, "ACTIVO")
        );
    }

    @Test
    void listarPermiteCombinarTipoYEstado() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "Camioneta", 15000, "ACTIVO"
        );

        when(vehiculoRepository
                .findByTipoIgnoreCaseAndEstadoIgnoreCase(
                        "Camioneta", "ACTIVO"))
                .thenReturn(List.of(vehiculo));

        assertEquals(
                List.of(vehiculo),
                vehiculoService.listar("Camioneta", "ACTIVO")
        );
    }

    @Test
    void listarConductoresConsultaSoloElRolConductor() {
        when(usuarioRepository.findByRolNombreIgnoreCase("Conductor"))
                .thenReturn(List.of());

        assertEquals(
                List.of(),
                vehiculoService.listarConductores()
        );

        verify(usuarioRepository)
                .findByRolNombreIgnoreCase("Conductor");
    }

    @Test
    void actualizarConservaKilometrajeYEstado() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 20000, "EN_TALLER"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(vehiculoRepository
                .existsByPlacaIgnoreCaseAndIdNot("ABC-123", 1L))
                .thenReturn(false);

        when(vehiculoRepository.save(any(Vehiculo.class)))
                .thenAnswer(i -> i.getArgument(0));

        Vehiculo resultado = vehiculoService.actualizar(
                1L,
                request(null, "ABC-123", "ACTIVO")
        );

        assertEquals(20000, resultado.getKmActual());
        assertEquals("EN_TALLER", resultado.getEstado());

        verify(estadoMantenimientoService)
                .recalcularVehiculo(resultado);
    }

    @Test
    void actualizarRechazaPlacaDuplicada() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO"
        );

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(vehiculoRepository
                .existsByPlacaIgnoreCaseAndIdNot("XYZ-999", 1L))
                .thenReturn(true);

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> vehiculoService.actualizar(
                        1L,
                        request(null, "XYZ-999", null))
        );

        assertEquals(
                "Ya existe un vehículo con la placa indicada.",
                ex.getMessage()
        );

        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void eliminarBorraElVehiculo() {
        Vehiculo vehiculo = new Vehiculo(
                null, "ABC-123", "Toyota", "Hilux",
                2020, "CAMIONETA", 15000, "ACTIVO");

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        vehiculoService.eliminar(1L);

        verify(vehiculoRepository).delete(vehiculo);
    }

    @Test
    void servicioConRelojPredeterminadoPermiteListar() {
        VehiculoService servicio = new VehiculoService(
                vehiculoRepository,
                usuarioRepository,
                lecturaKilometrajeRepository,
                planMantenimientoRepository,
                programacionMantenimientoRepository,
                estadoMantenimientoService);

        when(vehiculoRepository.findAll())
                .thenReturn(List.of());

        assertEquals(List.of(), servicio.listar());

        verify(vehiculoRepository).findAll();
    }
}
