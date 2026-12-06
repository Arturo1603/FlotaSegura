package pe.flotasegura.usuario.dto;

import pe.flotasegura.usuario.model.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponse(
        Long id,
        String nombres,
        String apellidos,
        String email,
        String nroLicencia,
        Boolean activo,
        LocalDateTime fechaCreacion,
        Long rolId,
        String rolNombre
) {

    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getEmail(),
                usuario.getNroLicencia(),
                usuario.getActivo(),
                usuario.getFechaCreacion(),
                usuario.getRol().getId(),
                usuario.getRol().getNombre()
        );
    }
}
