package pe.flotasegura.rol.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.rol.dto.RolRequest;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.rol.repository.RolRepository;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RolServiceTest {

    @Mock
    private RolRepository rolRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private RolService rolService;

    @Test
    void registrarGuardaElRolCuandoElNombreNoExiste() {
        when(rolRepository.existsByNombreIgnoreCase("ADMINISTRADOR")).thenReturn(false);
        when(rolRepository.save(any(Rol.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Rol resultado = rolService.registrar(new RolRequest("ADMINISTRADOR", "Acceso total"));

        ArgumentCaptor<Rol> captor = ArgumentCaptor.forClass(Rol.class);
        verify(rolRepository).save(captor.capture());
        assertEquals("ADMINISTRADOR", captor.getValue().getNombre());
        assertEquals("Acceso total", captor.getValue().getDescripcion());
        assertEquals("ADMINISTRADOR", resultado.getNombre());
    }

    @Test
    void registrarRechazaNombreDuplicado() {
        when(rolRepository.existsByNombreIgnoreCase("ADMINISTRADOR")).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> rolService.registrar(new RolRequest("ADMINISTRADOR", "Acceso total")));

        verify(rolRepository, never()).save(any(Rol.class));
    }

    @Test
    void listarDevuelveLosRolesDelRepositorio() {
        when(rolRepository.findAll()).thenReturn(List.of(
                new Rol("ADMINISTRADOR", "Acceso total"),
                new Rol("MECANICO", "Taller")));

        List<Rol> roles = rolService.listar();

        assertEquals(2, roles.size());
    }

    @Test
    void buscarPorIdLanzaExcepcionSiNoExiste() {
        when(rolRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> rolService.buscarPorId(99L));
    }

    @Test
    void actualizarRechazaNombreDuplicadoExcluyendoElPropioId() {
        Rol existente = new Rol("MECANICO", "Taller");
        when(rolRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(rolRepository.existsByNombreIgnoreCaseAndIdNot("ADMINISTRADOR", 1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> rolService.actualizar(1L, new RolRequest("ADMINISTRADOR", "Acceso total")));

        verify(rolRepository, never()).save(any(Rol.class));
    }

    @Test
    void actualizarModificaElRolCuandoLosDatosSonValidos() {
        Rol existente = new Rol("MECANICO", "Taller");
        when(rolRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(rolRepository.existsByNombreIgnoreCaseAndIdNot("SUPERVISOR", 1L)).thenReturn(false);
        when(rolRepository.save(any(Rol.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Rol resultado = rolService.actualizar(1L, new RolRequest("SUPERVISOR", "Supervisión"));

        assertEquals("SUPERVISOR", resultado.getNombre());
        assertEquals("Supervisión", resultado.getDescripcion());
    }

    @Test
    void eliminarRechazaRolesConUsuariosAsignados() {
        Rol existente = new Rol("MECANICO", "Taller");
        when(rolRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.existsByRolId(1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> rolService.eliminar(1L));

        verify(rolRepository, never()).delete(any(Rol.class));
    }

    @Test
    void eliminarBorraElRolSinUsuarios() {
        Rol existente = new Rol("MECANICO", "Taller");
        when(rolRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.existsByRolId(1L)).thenReturn(false);

        rolService.eliminar(1L);

        verify(rolRepository).delete(existente);
    }
}
