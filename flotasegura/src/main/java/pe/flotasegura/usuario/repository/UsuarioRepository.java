package pe.flotasegura.usuario.repository;

import pe.flotasegura.usuario.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByRolId(Long rolId);

    List<Usuario> findByRolId(Long rolId);

    List<Usuario> findByRolNombreIgnoreCase(String nombre);
}
