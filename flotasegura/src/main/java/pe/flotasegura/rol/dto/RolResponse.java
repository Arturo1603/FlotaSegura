package pe.flotasegura.rol.dto;

import pe.flotasegura.rol.model.Rol;

public record RolResponse(
        Long id,
        String nombre,
        String descripcion
) {

    public static RolResponse from(Rol rol) {
        return new RolResponse(
                rol.getId(),
                rol.getNombre(),
                rol.getDescripcion()
        );
    }
}
