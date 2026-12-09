package pe.flotasegura.alerta.controller;

import pe.flotasegura.alerta.dto.AlertaRequest;
import pe.flotasegura.alerta.dto.AlertaResponse;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.service.AlertaService;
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
import pe.flotasegura.alerta.service.AlertaScheduler;

import java.util.List;

@Tag(name = "Alertas", description = "Operaciones sobre las alertas del sistema.")
@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaController {

    private final AlertaService alertaService;
    private final AlertaScheduler alertaScheduler;

    public AlertaController(
            AlertaService alertaService,
            AlertaScheduler alertaScheduler) {

        this.alertaService = alertaService;
        this.alertaScheduler = alertaScheduler;
    }

    @Operation(
            summary = "Registrar una alerta",
            description = "Crea una alerta para un vehículo existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Alerta creada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertaResponse registrar(@Valid @RequestBody AlertaRequest request) {
        Alerta alerta = alertaService.registrar(request);
        return AlertaResponse.from(alerta);
    }

    @Operation(
            summary = "Listar alertas",
            description = "Devuelve las alertas; permite filtrar por estado de atención."
    )
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Listado de alertas.")})
    @GetMapping
    public List<AlertaResponse> listar(
            @Parameter(description = "Estado de atención por el que filtrar.", example = "false")
            @RequestParam(required = false) Boolean atendida) {
        return alertaService.listar(atendida).stream().map(AlertaResponse::from).toList();
    }

    @Operation(
            summary = "Atender una alerta",
            description = "Marca una alerta como atendida."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alerta atendida correctamente."),
            @ApiResponse(responseCode = "404", description = "La alerta no existe.")
    })
    @PatchMapping("/{id}/atender")
    public AlertaResponse atender(
            @Parameter(description = "Identificador de la alerta.", example = "1")
            @PathVariable Long id) {
        return AlertaResponse.from(alertaService.atender(id));
    }

    @Operation(
            summary = "Generar alertas de documentos",
            description = "Ejecuta la revisión de vencimientos sin duplicar alertas pendientes."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Revisión ejecutada correctamente."),
            @ApiResponse(responseCode = "401",
                    description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403",
                    description = "Usuario sin permisos.")
    })
    @PostMapping("/generar")
    public int generar() {
        return alertaScheduler.generar();
    }
}
