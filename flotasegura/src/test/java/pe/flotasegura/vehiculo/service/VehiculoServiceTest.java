package pe.flotasegura.vehiculo.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @InjectMocks
    private VehiculoService vehiculoService;

    private VehiculoRequest request(Long conductorId, String placa, String estado) {
        return new VehiculoRequest(conductorId, placa, "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, estado);
    }

    @Test
    void registrarGuardaElVehiculoConEstadoPorDefecto() {
        when(vehiculoRepository.existsByPlacaIgnoreCase("ABC-123")).thenReturn(false);
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));

        Vehiculo resultado = vehiculoService.registrar(request(null, "ABC-123", null));

        ArgumentCaptor<Vehiculo> captor = ArgumentCaptor.forClass(Vehiculo.class);
        verify(vehiculoRepository).save(captor.capture());
        assertEquals("ABC-123", captor.getValue().getPlaca());
        assertEquals("ACTIVO", captor.getValue().getEstado());
        assertNull(captor.getValue().getConductor());
        assertEquals("ABC-123", resultado.getPlaca());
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
        Vehiculo vehiculo = new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
        Rol rol = new Rol("CONDUCTOR", "Conductores");
        Usuario usuario = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "hash", "Q1", true, LocalDateTime.now());
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(lecturaKilometrajeRepository.save(any(LecturaKilometraje.class)))
                .thenAnswer(i -> i.getArgument(0));
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));

        LecturaKilometraje resultado = vehiculoService.registrarKilometraje(
                1L, new LecturaKilometrajeRequest(2L, 15250));

        assertEquals(15250, resultado.getKilometraje());
        assertEquals(15250, vehiculo.getKmActual());
        verify(vehiculoRepository).save(vehiculo);
    }

    @Test
    void registrarKilometrajeRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> vehiculoService.registrarKilometraje(99L, new LecturaKilometrajeRequest(1L, 100)));

        verify(lecturaKilometrajeRepository, never()).save(any(LecturaKilometraje.class));
    }
}
