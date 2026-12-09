package pe.flotasegura.usuario.controller;

import pe.flotasegura.security.JwtService;
import pe.flotasegura.usuario.dto.EstadoUsuarioRequest;
import pe.flotasegura.usuario.dto.UsuarioRequest;
import pe.flotasegura.usuario.dto.UsuarioResponse;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Usuarios", description = "Operaciones sobre los usuarios del sistema.")
@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(
            summary = "Registrar un usuario",
            description = "Crea un usuario. El rol debe existir y el correo electrónico no puede repetirse."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El rol indicado no existe."),
            @ApiResponse(responseCode = "422", description = "Ya existe un usuario con ese correo electrónico.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@Valid @RequestBody UsuarioRequest request) {
        Usuario usuario = usuarioService.registrar(request);
        return UsuarioResponse.from(usuario);
    }

    @Operation(
            summary = "Listar usuarios",
            description = "Devuelve todos los usuarios registrados; permite filtrar por rol."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de usuarios.")
    })
    @GetMapping
    public List<UsuarioResponse> listar(
            @Parameter(description = "Identificador del rol para filtrar.", example = "1")
            @RequestParam(required = false) Long rolId) {
        List<Usuario> usuarios = rolId == null
                ? usuarioService.listar()
                : usuarioService.listarPorRol(rolId);
        return usuarios.stream().map(UsuarioResponse::from).toList();
    }

    @Operation(
            summary = "Consultar un usuario",
            description = "Devuelve un usuario por su identificador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado."),
            @ApiResponse(responseCode = "404", description = "El usuario no existe.")
    })
    @GetMapping("/{id}")
    public UsuarioResponse buscarPorId(
            @Parameter(description = "Identificador del usuario.", example = "1")
            @PathVariable Long id) {
        return UsuarioResponse.from(usuarioService.buscarPorId(id));
    }

    @Operation(
            summary = "Actualizar un usuario",
            description = "Actualiza los datos de un usuario existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El usuario o el rol no existen."),
            @ApiResponse(responseCode = "422", description = "Ya existe un usuario con ese correo electrónico.")
    })
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(
            @Parameter(description = "Identificador del usuario.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRequest request) {
        Usuario usuario = usuarioService.actualizar(id, request);
        return UsuarioResponse.from(usuario);
    }

    @Operation(
            summary = "Activar o desactivar un usuario",
            description = "Un usuario inactivo no puede iniciar sesión. Solo el Administrador. "
                    + "No se permite desactivar la propia cuenta."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado."),
            @ApiResponse(responseCode = "403", description = "El usuario no es Administrador."),
            @ApiResponse(responseCode = "404", description = "No existe el usuario."),
            @ApiResponse(responseCode = "422", description = "Se intentó desactivar la propia cuenta.")
    })
    @PatchMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(
            @Parameter(description = "Identificador del usuario.", example = "5")
            @PathVariable Long id,
            @Valid @RequestBody EstadoUsuarioRequest request,
            Authentication autenticacion) {
        Long usuarioActualId = autenticacion != null
                && autenticacion.getPrincipal() instanceof JwtService.JwtClaims claims
                ? claims.usuarioId() : null;
        return UsuarioResponse.from(usuarioService.cambiarEstado(id, request.activo(), usuarioActualId));
    }

    @Operation(
            summary = "Eliminar un usuario",
            description = "Elimina un usuario existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado correctamente."),
            @ApiResponse(responseCode = "404", description = "El usuario no existe.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Identificador del usuario.", example = "1")
            @PathVariable Long id) {
        usuarioService.eliminar(id);
    }
}
