package pe.flotasegura.mantenimiento.controller;

import pe.flotasegura.mantenimiento.dto.ProgramacionMantenimientoRequest;
import pe.flotasegura.mantenimiento.dto.ProgramacionMantenimientoResponse;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.service.ProgramacionMantenimientoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Programaciones de mantenimiento", description = "Operaciones sobre las programaciones de mantenimiento por vehículo.")
@RestController
@RequestMapping("/api/v1/programaciones")
public class ProgramacionMantenimientoController {

    private final ProgramacionMantenimientoService programacionMantenimientoService;

    public ProgramacionMantenimientoController(
            ProgramacionMantenimientoService programacionMantenimientoService) {
        this.programacionMantenimientoService = programacionMantenimientoService;
    }

    @Operation(
            summary = "Registrar una programación de mantenimiento",
            description = "Crea una programación. Si no se indican el próximo kilometraje o la próxima fecha, se calculan con el intervalo del plan."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Programación creada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo o el plan no existen.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramacionMantenimientoResponse registrar(
            @Valid @RequestBody ProgramacionMantenimientoRequest request) {
        ProgramacionMantenimiento programacion = programacionMantenimientoService.registrar(request);
        return ProgramacionMantenimientoResponse.from(programacion);
    }

    @Operation(
            summary = "Listar programaciones de mantenimiento",
            description = "Devuelve las programaciones registradas; permite filtrar por vehículo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de programaciones.")
    })
    @GetMapping
    public List<ProgramacionMantenimientoResponse> listar(
            @Parameter(description = "Identificador del vehículo por el que filtrar.", example = "1")
            @RequestParam(required = false) Long vehiculoId) {
        List<ProgramacionMantenimiento> programaciones = vehiculoId == null
                ? programacionMantenimientoService.listar()
                : programacionMantenimientoService.listarPorVehiculo(vehiculoId);
        return programaciones.stream()
                .map(ProgramacionMantenimientoResponse::from)
                .toList();
    }

    @Operation(
            summary = "Consultar una programación de mantenimiento",
            description = "Devuelve una programación por su identificador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Programación encontrada."),
            @ApiResponse(responseCode = "404", description = "La programación no existe.")
    })
    @GetMapping("/{id}")
    public ProgramacionMantenimientoResponse buscarPorId(
            @Parameter(description = "Identificador de la programación.", example = "1")
            @PathVariable Long id) {
        return ProgramacionMantenimientoResponse.from(programacionMantenimientoService.buscarPorId(id));
    }

    @Operation(
            summary = "Actualizar una programación de mantenimiento",
            description = "Actualiza una programación existente y recalcula los próximos valores si no se indican."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Programación actualizada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "La programación, el vehículo o el plan no existen.")
    })
    @PutMapping("/{id}")
    public ProgramacionMantenimientoResponse actualizar(
            @Parameter(description = "Identificador de la programación.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ProgramacionMantenimientoRequest request) {
        ProgramacionMantenimiento programacion = programacionMantenimientoService.actualizar(id, request);
        return ProgramacionMantenimientoResponse.from(programacion);
    }
}
