package pe.flotasegura.dashboard.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.dashboard.service.DashboardService;

import java.time.LocalDate;

@Tag(name = "Dashboard", description = "Indicadores generales del sistema FlotaSegura.")
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(
            summary = "Obtener indicadores del dashboard",
            description = "Calcula los indicadores del periodo indicado (por defecto, el mes en curso): órdenes, alertas "
                    + "y fallas pendientes, disponibilidad, cumplimiento del preventivo, costo de mantenimiento, "
                    + "tiempo promedio en taller, órdenes preventivas y correctivas, y los 5 vehículos con mayor "
                    + "costo por km. El total de vehículos y los repuestos bajo stock reflejan el estado actual."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Indicadores del dashboard."),
            @ApiResponse(responseCode = "422", description = "La fecha inicial es posterior a la final.")
    })
    @GetMapping
    public DashboardResponse obtener(
            @Parameter(description = "Inicio del periodo (AAAA-MM-DD).")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fin del periodo (AAAA-MM-DD).")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return dashboardService.obtener(desde, hasta);
    }
}
