package pe.flotasegura.dashboard.controller;

import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Indicadores generales del sistema FlotaSegura.")
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final VehiculoRepository vehiculoRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final AlertaRepository alertaRepository;
    private final ReporteFallaRepository reporteFallaRepository;
    private final RepuestoRepository repuestoRepository;

    public DashboardController(VehiculoRepository vehiculoRepository,
                               OrdenTrabajoRepository ordenTrabajoRepository,
                               AlertaRepository alertaRepository,
                               ReporteFallaRepository reporteFallaRepository,
                               RepuestoRepository repuestoRepository) {
        this.vehiculoRepository = vehiculoRepository;
        this.ordenTrabajoRepository = ordenTrabajoRepository;
        this.alertaRepository = alertaRepository;
        this.reporteFallaRepository = reporteFallaRepository;
        this.repuestoRepository = repuestoRepository;
    }

    @Operation(
            summary = "Obtener indicadores del dashboard",
            description = "Devuelve los conteos de vehículos, órdenes abiertas, alertas pendientes, fallas abiertas y repuestos bajo stock."
    )
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Indicadores del dashboard.")})
    @GetMapping
    public DashboardResponse obtener() {
        return new DashboardResponse(
                vehiculoRepository.count(),
                ordenTrabajoRepository.countByEstado("ABIERTA"),
                alertaRepository.countByAtendidaFalse(),
                reporteFallaRepository.countByEstado("ABIERTO"),
                repuestoRepository.countBajoStock()
        );
    }
}
