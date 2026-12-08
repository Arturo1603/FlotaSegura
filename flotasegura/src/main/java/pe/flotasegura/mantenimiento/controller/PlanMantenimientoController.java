package pe.flotasegura.mantenimiento.controller;

import pe.flotasegura.mantenimiento.dto.PlanMantenimientoRequest;
import pe.flotasegura.mantenimiento.dto.PlanMantenimientoResponse;
import pe.flotasegura.mantenimiento.model.PlanMantenimiento;
import pe.flotasegura.mantenimiento.service.PlanMantenimientoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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

// TODO(HU08/Seguridad): Restringir /api/v1/planes/** a Administrador y Jefe de Flota en SecurityConfig cuando se habilite Spring Security.
@Tag(name = "Planes de mantenimiento", description = "Operaciones sobre los planes de mantenimiento preventivo.")
@RestController
@RequestMapping("/api/v1/planes")
public class PlanMantenimientoController {

    private final PlanMantenimientoService planMantenimientoService;

    public PlanMantenimientoController(PlanMantenimientoService planMantenimientoService) {
        this.planMantenimientoService = planMantenimientoService;
    }

    @Operation(
            summary = "Registrar un plan de mantenimiento",
            description = "Crea un plan de mantenimiento preventivo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Plan creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanMantenimientoResponse registrar(@Valid @RequestBody PlanMantenimientoRequest request) {
        PlanMantenimiento plan = planMantenimientoService.registrar(request);
        return PlanMantenimientoResponse.from(plan);
    }

    @Operation(
            summary = "Listar planes de mantenimiento",
            description = "Devuelve todos los planes de mantenimiento registrados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de planes.")
    })
    @GetMapping
    public List<PlanMantenimientoResponse> listar() {
        return planMantenimientoService.listar().stream().map(PlanMantenimientoResponse::from).toList();
    }

    @Operation(
            summary = "Consultar un plan de mantenimiento",
            description = "Devuelve un plan de mantenimiento por su identificador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Plan encontrado."),
            @ApiResponse(responseCode = "404", description = "El plan no existe.")
    })
    @GetMapping("/{id}")
    public PlanMantenimientoResponse buscarPorId(
            @Parameter(description = "Identificador del plan.", example = "1")
            @PathVariable Long id) {
        return PlanMantenimientoResponse.from(planMantenimientoService.buscarPorId(id));
    }

    @Operation(
            summary = "Actualizar un plan de mantenimiento",
            description = "Actualiza los datos de un plan de mantenimiento existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Plan actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El plan no existe."),
            @ApiResponse(responseCode = "422", description = "Regla de negocio incumplida.")
    })
    @PutMapping("/{id}")
    public PlanMantenimientoResponse actualizar(
            @Parameter(description = "Identificador del plan.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody PlanMantenimientoRequest request) {
        PlanMantenimiento plan = planMantenimientoService.actualizar(id, request);
        return PlanMantenimientoResponse.from(plan);
    }

    @Operation(
            summary = "Activar o desactivar un plan de mantenimiento",
            description = "Cambia el estado activo de un plan de mantenimiento existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado del plan actualizado."),
            @ApiResponse(responseCode = "404", description = "El plan no existe.")
    })
    @PatchMapping("/{id}/estado")
    public PlanMantenimientoResponse cambiarEstado(
            @Parameter(description = "Identificador del plan.", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Nuevo estado activo.", example = "false")
            @RequestParam boolean activo) {
        return PlanMantenimientoResponse.from(planMantenimientoService.cambiarEstado(id, activo));
    }

    @Operation(
            summary = "Eliminar un plan de mantenimiento",
            description = "Elimina un plan de mantenimiento existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Plan eliminado correctamente."),
            @ApiResponse(responseCode = "404", description = "El plan no existe.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Identificador del plan.", example = "1")
            @PathVariable Long id) {
        planMantenimientoService.eliminar(id);
    }
}
