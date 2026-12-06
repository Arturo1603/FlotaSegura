package pe.flotasegura.rol.controller;

import pe.flotasegura.rol.dto.RolRequest;
import pe.flotasegura.rol.dto.RolResponse;
import pe.flotasegura.rol.model.Rol;
import pe.flotasegura.rol.service.RolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Roles", description = "Operaciones sobre los roles del sistema.")
@RestController
@RequestMapping("/api/v1/roles")
public class RolController {

    private final RolService rolService;

    public RolController(RolService rolService) {
        this.rolService = rolService;
    }

    @Operation(
            summary = "Registrar un rol",
            description = "Crea un rol. El nombre no puede repetirse."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Rol creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "422", description = "Ya existe un rol con ese nombre.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RolResponse registrar(@Valid @RequestBody RolRequest request) {
        Rol rol = rolService.registrar(request);
        return RolResponse.from(rol);
    }

    @Operation(
            summary = "Listar roles",
            description = "Devuelve todos los roles registrados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de roles.")
    })
    @GetMapping
    public List<RolResponse> listar() {
        return rolService.listar().stream().map(RolResponse::from).toList();
    }

    @Operation(
            summary = "Consultar un rol",
            description = "Devuelve un rol por su identificador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rol encontrado."),
            @ApiResponse(responseCode = "404", description = "El rol no existe.")
    })
    @GetMapping("/{id}")
    public RolResponse buscarPorId(
            @Parameter(description = "Identificador del rol.", example = "1")
            @PathVariable Long id) {
        return RolResponse.from(rolService.buscarPorId(id));
    }

    @Operation(
            summary = "Actualizar un rol",
            description = "Actualiza los datos de un rol existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rol actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El rol no existe."),
            @ApiResponse(responseCode = "422", description = "Ya existe un rol con ese nombre.")
    })
    @PutMapping("/{id}")
    public RolResponse actualizar(
            @Parameter(description = "Identificador del rol.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody RolRequest request) {
        Rol rol = rolService.actualizar(id, request);
        return RolResponse.from(rol);
    }

    @Operation(
            summary = "Eliminar un rol",
            description = "Elimina un rol existente que no tenga usuarios asignados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Rol eliminado correctamente."),
            @ApiResponse(responseCode = "404", description = "El rol no existe."),
            @ApiResponse(responseCode = "422", description = "El rol tiene usuarios asignados.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Identificador del rol.", example = "1")
            @PathVariable Long id) {
        rolService.eliminar(id);
    }
}
