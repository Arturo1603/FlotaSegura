package pe.flotasegura.usuario.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.rol.repository.RolRepository;
import pe.flotasegura.usuario.dto.UsuarioRequest;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    private UsuarioRequest request(Long rolId, String email, Boolean activo) {
        return new UsuarioRequest(rolId, "Juan", "Pérez", email, "Secreta123", "Q12345678", activo);
    }

    @Test
    void registrarGuardaElUsuarioConValoresPorDefecto() {
        Rol rol = new Rol("MECANICO", "Taller");
        when(rolRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(usuarioRepository.existsByEmailIgnoreCase("juan@flotasegura.com")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$10$hashBCrypt");

        Usuario resultado = usuarioService.registrar(request(1L, "juan@flotasegura.com", null));

        assertSame(rol, resultado.getRol());
        assertEquals("juan@flotasegura.com", resultado.getEmail());
        // La contraseña nunca se guarda en texto plano: se guarda el hash BCrypt.
        assertEquals("$2a$10$hashBCrypt", resultado.getPasswordHash());
        assertTrue(resultado.getActivo());
        assertNotNull(resultado.getFechaCreacion());
    }

    @Test
    void registrarRechazaRolInexistente() {
        when(rolRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> usuarioService.registrar(request(99L, "juan@flotasegura.com", true)));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void registrarRechazaEmailDuplicado() {
        Rol rol = new Rol("MECANICO", "Taller");
        when(rolRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(usuarioRepository.existsByEmailIgnoreCase("juan@flotasegura.com")).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> usuarioService.registrar(request(1L, "juan@flotasegura.com", true)));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void buscarPorIdLanzaExcepcionSiNoExiste() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> usuarioService.buscarPorId(99L));
    }

    @Test
    void actualizarModificaElUsuarioCuandoLosDatosSonValidos() {
        Rol rol = new Rol("MECANICO", "Taller");
        Usuario existente = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "vieja", "Q1", true, LocalDateTime.now());
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(rolRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("juan@flotasegura.com", 1L)).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$10$hashBCrypt");

        Usuario resultado = usuarioService.actualizar(1L, request(1L, "juan@flotasegura.com", false));

        assertEquals("$2a$10$hashBCrypt", resultado.getPasswordHash());
        assertEquals(Boolean.FALSE, resultado.getActivo());
    }

    @Test
    void actualizarRechazaEmailDuplicado() {
        Rol rol = new Rol("MECANICO", "Taller");
        Usuario existente = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "vieja", "Q1", true, LocalDateTime.now());
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(rolRepository.findById(1L)).thenReturn(Optional.of(rol));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("otro@flotasegura.com", 1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> usuarioService.actualizar(1L, request(1L, "otro@flotasegura.com", true)));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void eliminarBorraElUsuarioExistente() {
        Rol rol = new Rol("MECANICO", "Taller");
        Usuario existente = new Usuario(rol, "Juan", "Pérez", "juan@flotasegura.com",
                "vieja", "Q1", true, LocalDateTime.now());
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(existente));

        usuarioService.eliminar(1L);

        verify(usuarioRepository).delete(existente);
    }
}
