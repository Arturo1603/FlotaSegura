package pe.flotasegura.auth.controller;

import pe.flotasegura.auth.dto.CambioPasswordRequest;
import pe.flotasegura.auth.dto.LoginRequest;
import pe.flotasegura.auth.dto.LoginResponse;
import pe.flotasegura.auth.dto.MensajeResponse;
import pe.flotasegura.auth.dto.PerfilRequest;
import pe.flotasegura.auth.dto.RecuperarPasswordRequest;
import pe.flotasegura.auth.dto.RestablecerPasswordRequest;
import pe.flotasegura.auth.service.AuthService;
import pe.flotasegura.usuario.dto.UsuarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticación", description = "Operaciones de inicio de sesión y recuperación de contraseña (maqueta).")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(
            summary = "Iniciar sesión",
            description = "Valida el correo y devuelve un token de sesión simulado junto con los datos del usuario."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión iniciada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "401", description = "Credenciales incorrectas.")
    })
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(
            summary = "Recuperar contraseña",
            description = "Envía un enlace de recuperación si el correo está registrado; siempre responde de forma genérica."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Solicitud procesada."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos.")
    })
    @PostMapping("/recuperar")
    public MensajeResponse recuperar(@Valid @RequestBody RecuperarPasswordRequest request) {
        return authService.recuperar(request);
    }

    @Operation(
            summary = "Restablecer contraseña",
            description = "Cambia la contraseña usando el token recibido por correo (válido 30 minutos, un solo uso)."
    )
    @PostMapping("/restablecer")
    public MensajeResponse restablecer(@Valid @RequestBody RestablecerPasswordRequest request) {
        return authService.restablecer(request);
    }

    @Operation(
            summary = "Consultar el perfil de un usuario",
            description = "Devuelve los datos públicos del perfil de un usuario por su identificador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil encontrado."),
            @ApiResponse(responseCode = "404", description = "El usuario no existe.")
    })
    @GetMapping("/me/{usuarioId}")
    public UsuarioResponse obtenerPerfil(
            @Parameter(description = "Identificador del usuario.", example = "1")
            @PathVariable Long usuarioId) {
        return authService.obtenerPerfil(usuarioId);
    }

    @Operation(
            summary = "Actualizar el perfil de un usuario",
            description = "Actualiza nombres, apellidos, correo y número de licencia; no modifica el rol, el estado ni la contraseña."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El usuario no existe."),
            @ApiResponse(responseCode = "422", description = "El correo ya pertenece a otro usuario.")
    })
    @PutMapping("/perfil")
    public UsuarioResponse actualizarPerfil(@Valid @RequestBody PerfilRequest request) {
        return authService.actualizarPerfil(request);
    }

    @Operation(
            summary = "Cambiar la contraseña de un usuario",
            description = "Actualiza la contraseña del usuario (maqueta: no se verifica la contraseña actual)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contraseña actualizada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El usuario no existe.")
    })
    @PutMapping("/password")
    public MensajeResponse cambiarPassword(@Valid @RequestBody CambioPasswordRequest request) {
        return authService.cambiarPassword(request);
    }
}
