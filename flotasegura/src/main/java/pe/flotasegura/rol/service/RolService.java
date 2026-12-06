package pe.flotasegura.rol.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.rol.dto.RolRequest;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.rol.repository.RolRepository;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RolService {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;

    public RolService(RolRepository rolRepository, UsuarioRepository usuarioRepository) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Rol registrar(RolRequest request) {
        if (rolRepository.existsByNombreIgnoreCase(request.nombre())) {
            throw new ReglaNegocioException("Ya existe un rol con el nombre indicado.");
        }
        return rolRepository.save(new Rol(request.nombre(), request.descripcion()));
    }

    @Transactional(readOnly = true)
    public List<Rol> listar() {
        return rolRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Rol buscarPorId(Long id) {
        return rolRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un rol con el ID " + id + "."));
    }

    @Transactional
    public Rol actualizar(Long id, RolRequest request) {
        Rol rol = buscarPorId(id);
        if (rolRepository.existsByNombreIgnoreCaseAndIdNot(request.nombre(), id)) {
            throw new ReglaNegocioException("Ya existe un rol con el nombre indicado.");
        }
        rol.setNombre(request.nombre());
        rol.setDescripcion(request.descripcion());
        return rolRepository.save(rol);
    }

    @Transactional
    public void eliminar(Long id) {
        Rol rol = buscarPorId(id);
        if (usuarioRepository.existsByRolId(id)) {
            throw new ReglaNegocioException("No se puede eliminar el rol porque tiene usuarios asignados.");
        }
        rolRepository.delete(rol);
    }
}
