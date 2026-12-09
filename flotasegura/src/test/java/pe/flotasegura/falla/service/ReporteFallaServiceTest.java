package pe.flotasegura.falla.service;

import pe.flotasegura.alerta.dto.AlertaRequest;
import pe.flotasegura.alerta.service.AlertaService;
import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.falla.dto.ReporteFallaRequest;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.orden.dto.OrdenTrabajoRequest;
import pe.flotasegura.orden.service.OrdenTrabajoService;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteFallaServiceTest {

    @Mock
    private ReporteFallaRepository reporteFallaRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AlertaService alertaService;

    @Mock
    private OrdenTrabajoService ordenTrabajoService;

    @InjectMocks
    private ReporteFallaService reporteFallaService;

    private Vehiculo vehiculo() {
        return new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    private Usuario conductor() {
        return new Usuario(new Rol("CONDUCTOR", "Conductores"), "Juan", "Pérez",
                "juan@flotasegura.com", "hash", "Q1", true, LocalDateTime.now());
    }

    private ReporteFallaRequest request(String estado) {
        return new ReporteFallaRequest(1L, 2L, "Ruido en el motor", "ALTA", null, estado);
    }

    @Test
    void registrarGuardaElReporteConEstadoPorDefecto() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(conductor()));
        when(reporteFallaRepository.save(any(ReporteFalla.class))).thenAnswer(i -> i.getArgument(0));

        ReporteFalla resultado = reporteFallaService.registrar(request(null));

        assertEquals("ABIERTO", resultado.getEstado());
        assertNotNull(resultado.getFechaReporte());
        assertEquals("Ruido en el motor", resultado.getDescripcion());
    }

    @Test
    void registrarRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> reporteFallaService.registrar(request(null)));

        verify(reporteFallaRepository, never()).save(any(ReporteFalla.class));
    }

    @Test
    void listarFiltraPorEstadoConductorYVehiculo() {
        Vehiculo vehiculoUno = vehiculo();
        ReflectionTestUtils.setField(vehiculoUno, "id", 1L);
        Vehiculo vehiculoDos = new Vehiculo(null, "XYZ-999", "Nissan", "Frontier", 2018,
                "CAMIONETA", 100000, "ACTIVO");
        ReflectionTestUtils.setField(vehiculoDos, "id", 2L);

        Usuario conductorDos = conductor();
        ReflectionTestUtils.setField(conductorDos, "id", 2L);
        Usuario conductorTres = new Usuario(new Rol("CONDUCTOR", "Conductores"), "Ana", "Salinas",
                "ana@flotasegura.com", "hash", null, true, LocalDateTime.now());
        ReflectionTestUtils.setField(conductorTres, "id", 3L);

        ReporteFalla reporteUno = new ReporteFalla(vehiculoUno, conductorDos, "Falla uno", "ALTA",
                null, LocalDateTime.now(), "ABIERTO");
        ReporteFalla reporteDos = new ReporteFalla(vehiculoDos, conductorTres, "Falla dos", "BAJA",
                null, LocalDateTime.now(), "CERRADO");
        when(reporteFallaRepository.findAll()).thenReturn(List.of(reporteUno, reporteDos));

        assertEquals(1, reporteFallaService.listar("abierto", null, null).size());
        assertEquals(1, reporteFallaService.listar(null, 3L, null).size());
        assertEquals(1, reporteFallaService.listar(null, null, 1L).size());
        assertEquals(2, reporteFallaService.listar(null, null, null).size());
    }

    @Test
    void registrarRechazaConductorInexistente() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> reporteFallaService.registrar(request(null)));

        verify(reporteFallaRepository, never()).save(any(ReporteFalla.class));
    }

    @Test
    void registrarFallaAltaConMecanicoActivoCreaAlertaYOrden() {
        Usuario mecanico = new Usuario(new Rol("Mecánico", "Taller"), "Pedro", "Gómez",
                "pedro@flotasegura.com", "hash", "Q2", true, LocalDateTime.now());
        ReflectionTestUtils.setField(mecanico, "id", 3L);
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(conductor()));
        when(reporteFallaRepository.save(any(ReporteFalla.class))).thenAnswer(i -> i.getArgument(0));
        when(usuarioRepository.findAll()).thenReturn(List.of(mecanico));

        ReporteFalla resultado = reporteFallaService.registrar(request(null));

        assertEquals("OT_CREADA", resultado.getEstado());
        verify(alertaService).registrar(any(AlertaRequest.class));
        verify(ordenTrabajoService).registrar(any(OrdenTrabajoRequest.class));
    }

    @Test
    void registrarFallaAltaSinMecanicosSoloCreaAlerta() {
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(conductor()));
        when(reporteFallaRepository.save(any(ReporteFalla.class))).thenAnswer(i -> i.getArgument(0));
        when(usuarioRepository.findAll()).thenReturn(List.of());

        ReporteFalla resultado = reporteFallaService.registrar(request(null));

        assertEquals("ABIERTO", resultado.getEstado());
        verify(alertaService).registrar(any(AlertaRequest.class));
        verify(ordenTrabajoService, never()).registrar(any(OrdenTrabajoRequest.class));
    }

    @Test
    void registrarFallaMediaNoCreaAlertaNiOrden() {
        ReporteFallaRequest media = new ReporteFallaRequest(1L, 2L, "Ruido en el motor",
                "MEDIA", null, null);
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo()));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(conductor()));
        when(reporteFallaRepository.save(any(ReporteFalla.class))).thenAnswer(i -> i.getArgument(0));

        ReporteFalla resultado = reporteFallaService.registrar(media);

        assertEquals("ABIERTO", resultado.getEstado());
        verify(alertaService, never()).registrar(any(AlertaRequest.class));
        verify(ordenTrabajoService, never()).registrar(any(OrdenTrabajoRequest.class));
    }
}
