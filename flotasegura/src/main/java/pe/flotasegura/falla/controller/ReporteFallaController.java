package pe.flotasegura.falla.controller;

import pe.flotasegura.falla.dto.ReporteFallaRequest;
import pe.flotasegura.falla.dto.ReporteFallaResponse;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.service.ReporteFallaService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Fallas", description = "Operaciones sobre los reportes de falla de los vehículos.")
@RestController
@RequestMapping("/api/v1/fallas")
public class ReporteFallaController {

    private final ReporteFallaService reporteFallaService;

    public ReporteFallaController(ReporteFallaService reporteFallaService) {
        this.reporteFallaService = reporteFallaService;
    }

    @Operation(
            summary = "Registrar un reporte de falla",
            description = "Crea un reporte de falla para un vehículo. El vehículo y el conductor deben existir."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reporte creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo o el conductor no existen.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReporteFallaResponse registrar(@Valid @RequestBody ReporteFallaRequest request) {
        ReporteFalla reporte = reporteFallaService.registrar(request);
        return ReporteFallaResponse.from(reporte);
    }

    @Operation(
            summary = "Listar reportes de falla",
            description = "Devuelve los reportes de falla; permite filtrar por estado, conductor y vehículo."
    )
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Listado de reportes.")})
    @GetMapping
    public List<ReporteFallaResponse> listar(
            @Parameter(description = "Estado por el que filtrar.", example = "ABIERTO")
            @RequestParam(required = false) String estado,
            @Parameter(description = "Identificador del conductor por el que filtrar.", example = "5")
            @RequestParam(required = false) Long conductorId,
            @Parameter(description = "Identificador del vehículo por el que filtrar.", example = "1")
            @RequestParam(required = false) Long vehiculoId) {
        return reporteFallaService.listar(estado, conductorId, vehiculoId).stream()
                .map(ReporteFallaResponse::from)
                .toList();
    }

    @Operation(summary = "Consultar un reporte de falla", description = "Devuelve un reporte por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte encontrado."),
            @ApiResponse(responseCode = "404", description = "El reporte no existe.")
    })
    @GetMapping("/{id}")
    public ReporteFallaResponse buscarPorId(
            @Parameter(description = "Identificador del reporte.", example = "1")
            @PathVariable Long id) {
        return ReporteFallaResponse.from(reporteFallaService.buscarPorId(id));
    }
}
