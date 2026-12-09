package pe.flotasegura.repuesto.controller;

import pe.flotasegura.repuesto.dto.MovimientoInventarioRequest;
import pe.flotasegura.repuesto.dto.MovimientoInventarioResponse;
import pe.flotasegura.repuesto.dto.RepuestoRequest;
import pe.flotasegura.repuesto.dto.RepuestoResponse;
import pe.flotasegura.repuesto.model.MovimientoInventario;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.service.RepuestoService;
import pe.flotasegura.security.JwtService;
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
import org.springframework.security.core.Authentication;

import java.util.List;

@Tag(name = "Repuestos", description = "Operaciones sobre el inventario de repuestos.")
@RestController
@RequestMapping("/api/v1/repuestos")
public class RepuestoController {

    private final RepuestoService repuestoService;

    public RepuestoController(RepuestoService repuestoService) {
        this.repuestoService = repuestoService;
    }

    @Operation(
            summary = "Registrar un repuesto",
            description = "Crea un repuesto. El código no puede repetirse."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Repuesto creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "422", description = "Ya existe un repuesto con ese código.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepuestoResponse registrar(@Valid @RequestBody RepuestoRequest request) {
        Repuesto repuesto = repuestoService.registrar(request);
        return RepuestoResponse.from(repuesto);
    }

    @Operation(summary = "Listar repuestos", description = "Devuelve todos los repuestos registrados.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Listado de repuestos.")})
    @GetMapping
    public List<RepuestoResponse> listar() {
        return repuestoService.listar().stream().map(RepuestoResponse::from).toList();
    }

    @Operation(summary = "Consultar un repuesto", description = "Devuelve un repuesto por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Repuesto encontrado."),
            @ApiResponse(responseCode = "404", description = "El repuesto no existe.")
    })
    @GetMapping("/{id}")
    public RepuestoResponse buscarPorId(
            @Parameter(description = "Identificador del repuesto.", example = "1")
            @PathVariable Long id) {
        return RepuestoResponse.from(repuestoService.buscarPorId(id));
    }

    @Operation(summary = "Actualizar un repuesto", description = "Actualiza los datos de un repuesto existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Repuesto actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El repuesto no existe."),
            @ApiResponse(responseCode = "422", description = "Ya existe un repuesto con ese código.")
    })
    @PutMapping("/{id}")
    public RepuestoResponse actualizar(
            @Parameter(description = "Identificador del repuesto.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody RepuestoRequest request) {
        Repuesto repuesto = repuestoService.actualizar(id, request);
        return RepuestoResponse.from(repuesto);
    }

    @Operation(summary = "Eliminar un repuesto", description = "Elimina un repuesto existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Repuesto eliminado correctamente."),
            @ApiResponse(responseCode = "404", description = "El repuesto no existe.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Identificador del repuesto.", example = "1")
            @PathVariable Long id) {
        repuestoService.eliminar(id);
    }

    @Operation(
            summary = "Registrar un movimiento de inventario",
            description = "Registra una ENTRADA o SALIDA y actualiza el stock del repuesto."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Movimiento registrado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El repuesto o el usuario no existen."),
            @ApiResponse(responseCode = "422", description = "Tipo inválido o stock insuficiente.")
    })
    @PostMapping("/{id}/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoInventarioResponse registrarMovimiento(
            @Parameter(description = "Identificador del repuesto.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody MovimientoInventarioRequest request,
            Authentication autenticacion) {

        JwtService.JwtClaims claims =
                (JwtService.JwtClaims) autenticacion.getPrincipal();

        MovimientoInventario movimiento =
                repuestoService.registrarMovimiento(
                        id, claims.usuarioId(), request);

        return MovimientoInventarioResponse.from(
                movimiento,
                movimiento.getRepuesto().getStockActual());
    }

    @Operation(
            summary = "Listar movimientos de un repuesto",
            description = "Devuelve los movimientos de inventario de un repuesto, del más reciente al más antiguo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de movimientos."),
            @ApiResponse(responseCode = "404", description = "El repuesto no existe.")
    })
    @GetMapping("/{id}/movimientos")
    public List<MovimientoInventarioResponse> listarMovimientos(
            @Parameter(description = "Identificador del repuesto.", example = "1")
            @PathVariable Long id) {
        return repuestoService.listarMovimientos(id);
    }
}
