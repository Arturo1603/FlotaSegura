package pe.flotasegura.vehiculo.dto;

import pe.flotasegura.usuario.model.Usuario;

public record ConductorResponse(
        Long id,
        String nombre
) {

    public static ConductorResponse from(Usuario usuario) {
        return new ConductorResponse(
                usuario.getId(), usuario.getNombres() + " " + usuario.getApellidos()
        );
    }
}
