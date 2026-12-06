package pe.flotasegura.auth.dto;

import pe.flotasegura.usuario.model.Usuario;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        UsuarioSesion usuario
) {

    public record UsuarioSesion(
            Long id,
            String nombres,
            String apellidos,
            String email,
            String rol,
            String nroLicencia
    ) {

        public static UsuarioSesion from(Usuario usuario) {
            return new UsuarioSesion(
                    usuario.getId(),
                    usuario.getNombres(),
                    usuario.getApellidos(),
                    usuario.getEmail(),
                    usuario.getRol().getNombre(),
                    usuario.getNroLicencia()
            );
        }
    }
}
