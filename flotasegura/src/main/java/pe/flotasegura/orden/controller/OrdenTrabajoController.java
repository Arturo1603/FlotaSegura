package pe.flotasegura.orden.controller;

import pe.flotasegura.orden.dto.CambioEstadoRequest;
import pe.flotasegura.orden.dto.ConsumoRepuestoRequest;
import pe.flotasegura.orden.dto.DetalleOrdenRepuestoResponse;
import pe.flotasegura.orden.dto.HistorialEstadoOrdenResponse;
import pe.flotasegura.orden.dto.OrdenTrabajoRequest;
import pe.flotasegura.orden.dto.OrdenTrabajoResponse;
import pe.flotasegura.orden.model.DetalleOrdenRepuesto;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.service.OrdenTrabajoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Órdenes de trabajo", description = "Operaciones sobre las órdenes de trabajo de mantenimiento.")
@RestController
@RequestMapping("/api/v1/ordenes")
public class OrdenTrabajoController {

    private final OrdenTrabajoService ordenTrabajoService;

    public OrdenTrabajoController(OrdenTrabajoService ordenTrabajoService) {
        this.ordenTrabajoService = ordenTrabajoService;
    }

    @Operation(
            summary = "Registrar una orden de trabajo",
            description = "Crea una orden de trabajo, valida el código único y registra el estado inicial en el historial."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Orden creada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo, el mecánico, la programación o el reporte no existen."),
            @ApiResponse(responseCode = "422", description = "Ya existe una orden con ese código.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenTrabajoResponse registrar(@Valid @RequestBody OrdenTrabajoRequest request) {
        OrdenTrabajo orden = ordenTrabajoService.registrar(request);
        return OrdenTrabajoResponse.from(orden);
    }

    @Operation(
            summary = "Listar órdenes de trabajo",
            description = "Devuelve las órdenes registradas; permite filtrar por estado, mecánico y vehículo."
    )
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Listado de órdenes.")})
    @GetMapping
    public List<OrdenTrabajoResponse> listar(
            @Parameter(description = "Estado por el que filtrar.", example = "ABIERTA")
            @RequestParam(required = false) String estado,
            @Parameter(description = "Identificador del mecánico por el que filtrar.", example = "3")
            @RequestParam(required = false) Long mecanicoId,
            @Parameter(description = "Identificador del vehículo por el que filtrar.", example = "1")
            @RequestParam(required = false) Long vehiculoId) {
        return ordenTrabajoService.listar(estado, mecanicoId, vehiculoId).stream()
                .map(OrdenTrabajoResponse::from)
                .toList();
    }

    @Operation(summary = "Consultar una orden de trabajo", description = "Devuelve una orden por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Orden encontrada."),
            @ApiResponse(responseCode = "404", description = "La orden no existe.")
    })
    @GetMapping("/{id}")
    public OrdenTrabajoResponse buscarPorId(
            @Parameter(description = "Identificador de la orden.", example = "1")
            @PathVariable Long id) {
        return OrdenTrabajoResponse.from(ordenTrabajoService.buscarPorId(id));
    }

    @Operation(
            summary = "Cambiar el estado de una orden",
            description = "Cambia el estado de la orden, registra el cambio en el historial y, si el estado es CERRADA, fija la fecha de cierre."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "La orden o el usuario no existen.")
    })
    @PatchMapping("/{id}/estado")
    public OrdenTrabajoResponse cambiarEstado(
            @Parameter(description = "Identificador de la orden.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoRequest request) {
        OrdenTrabajo orden = ordenTrabajoService.cambiarEstado(id, request);
        return OrdenTrabajoResponse.from(orden);
    }

    @Operation(
            summary = "Agregar un repuesto a una orden",
            description = "Registra el consumo de un repuesto, descuenta el stock, genera un movimiento de salida y recalcula el costo total."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Repuesto agregado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "La orden o el repuesto no existen."),
            @ApiResponse(responseCode = "422", description = "Stock insuficiente.")
    })
    @PostMapping("/{id}/repuestos")
    @ResponseStatus(HttpStatus.CREATED)
    public DetalleOrdenRepuestoResponse agregarRepuesto(
            @Parameter(description = "Identificador de la orden.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ConsumoRepuestoRequest request) {
        DetalleOrdenRepuesto detalle = ordenTrabajoService.agregarRepuesto(id, request);
        return DetalleOrdenRepuestoResponse.from(detalle);
    }

    @Operation(
            summary = "Listar el historial de estados de una orden",
            description = "Devuelve el historial de estados de una orden, del más antiguo al más reciente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial de la orden."),
            @ApiResponse(responseCode = "404", description = "La orden no existe.")
    })
    @GetMapping("/{id}/historial")
    public List<HistorialEstadoOrdenResponse> listarHistorial(
            @Parameter(description = "Identificador de la orden.", example = "1")
            @PathVariable Long id) {
        return ordenTrabajoService.listarHistorial(id).stream()
                .map(HistorialEstadoOrdenResponse::from)
                .toList();
    }

    @Operation(
            summary = "Listar los repuestos de una orden",
            description = "Devuelve los repuestos consumidos en una orden."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Repuestos de la orden."),
            @ApiResponse(responseCode = "404", description = "La orden no existe.")
    })
    @GetMapping("/{id}/repuestos")
    public List<DetalleOrdenRepuestoResponse> listarRepuestos(
            @Parameter(description = "Identificador de la orden.", example = "1")
            @PathVariable Long id) {
        return ordenTrabajoService.listarDetalles(id).stream()
                .map(DetalleOrdenRepuestoResponse::from)
                .toList();
    }
}
