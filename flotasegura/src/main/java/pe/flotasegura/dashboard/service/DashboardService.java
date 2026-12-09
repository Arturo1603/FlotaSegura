package pe.flotasegura.dashboard.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.dashboard.dto.DashboardResponse.CostoVehiculo;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * HU16: indicadores del dashboard. Los conteos generales reflejan el estado actual de la flota;
 * los costos, tiempos y órdenes por tipo se calculan para el periodo [desde, hasta].
 * Si no se indica periodo, se usa el mes en curso.
 */
@Service
public class DashboardService {

    static final int TOP_VEHICULOS = 5;

    private final VehiculoRepository vehiculoRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final AlertaRepository alertaRepository;
    private final ReporteFallaRepository reporteFallaRepository;
    private final RepuestoRepository repuestoRepository;
    private final ProgramacionMantenimientoRepository programacionRepository;
    private final Clock clock;

    @Autowired
    public DashboardService(VehiculoRepository vehiculoRepository,
                            OrdenTrabajoRepository ordenTrabajoRepository,
                            AlertaRepository alertaRepository,
                            ReporteFallaRepository reporteFallaRepository,
                            RepuestoRepository repuestoRepository,
                            ProgramacionMantenimientoRepository programacionRepository) {
        this(vehiculoRepository, ordenTrabajoRepository, alertaRepository, reporteFallaRepository,
                repuestoRepository, programacionRepository, Clock.systemDefaultZone());
    }

    DashboardService(VehiculoRepository vehiculoRepository,
                     OrdenTrabajoRepository ordenTrabajoRepository,
                     AlertaRepository alertaRepository,
                     ReporteFallaRepository reporteFallaRepository,
                     RepuestoRepository repuestoRepository,
                     ProgramacionMantenimientoRepository programacionRepository,
                     Clock clock) {
        this.vehiculoRepository = vehiculoRepository;
        this.ordenTrabajoRepository = ordenTrabajoRepository;
        this.alertaRepository = alertaRepository;
        this.reporteFallaRepository = reporteFallaRepository;
        this.repuestoRepository = repuestoRepository;
        this.programacionRepository = programacionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponse obtener(LocalDate desde, LocalDate hasta) {
        LocalDate hoy = LocalDate.now(clock);
        LocalDate inicio = desde != null ? desde : hoy.withDayOfMonth(1);
        LocalDate fin = hasta != null ? hasta : hoy;
        if (inicio.isAfter(fin)) {
            throw new ReglaNegocioException("La fecha inicial no puede ser posterior a la fecha final.");
        }

        List<Vehiculo> vehiculos = vehiculoRepository.findAll();
        List<OrdenTrabajo> ordenes = ordenTrabajoRepository.findAll();
        List<ProgramacionMantenimiento> programaciones = programacionRepository.findAll();

        List<OrdenTrabajo> abiertasEnPeriodo = ordenes.stream()
                .filter(o -> dentro(o.getFechaApertura(), inicio, fin))
                .toList();
        List<OrdenTrabajo> cerradasEnPeriodo = ordenes.stream()
                .filter(o -> "CERRADA".equalsIgnoreCase(o.getEstado()))
                .filter(o -> dentro(o.getFechaCierre(), inicio, fin))
                .toList();

        long preventivas = abiertasEnPeriodo.stream().filter(DashboardService::esPreventiva).count();

        return new DashboardResponse(
                vehiculos.size(),
                ordenTrabajoRepository.countByEstado("ABIERTA"),
                alertaRepository.countByAtendidaFalse(),
                reporteFallaRepository.countByEstado("ABIERTO"),
                repuestoRepository.countBajoStock(),
                inicio,
                fin,
                disponibilidad(vehiculos),
                cumplimientoPreventivo(programaciones),
                costoTotal(cerradasEnPeriodo),
                tiempoPromedioTallerDias(cerradasEnPeriodo),
                preventivas,
                abiertasEnPeriodo.size() - preventivas,
                topCostoPorVehiculo(cerradasEnPeriodo)
        );
    }

    /** % de vehículos ACTIVO sobre los que forman parte de la flota (se excluyen los INACTIVO). */
    static double disponibilidad(List<Vehiculo> vehiculos) {
        long enFlota = vehiculos.stream().filter(v -> !"INACTIVO".equalsIgnoreCase(v.getEstado())).count();
        long operativos = vehiculos.stream().filter(v -> "ACTIVO".equalsIgnoreCase(v.getEstado())).count();
        return porcentaje(operativos, enFlota);
    }

    /** % de programaciones que no están vencidas (al día o próximas). */
    static double cumplimientoPreventivo(List<ProgramacionMantenimiento> programaciones) {
        long alDia = programaciones.stream().filter(p -> !"VENCIDO".equalsIgnoreCase(p.getEstado())).count();
        return porcentaje(alDia, programaciones.size());
    }

    static BigDecimal costoTotal(List<OrdenTrabajo> cerradas) {
        return cerradas.stream()
                .map(OrdenTrabajo::getCostoTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Promedio de días entre la apertura y el cierre de las órdenes cerradas (1 decimal). */
    static double tiempoPromedioTallerDias(List<OrdenTrabajo> cerradas) {
        List<Long> minutos = cerradas.stream()
                .filter(o -> o.getFechaApertura() != null && o.getFechaCierre() != null)
                .map(o -> Duration.between(o.getFechaApertura(), o.getFechaCierre()).toMinutes())
                .toList();
        if (minutos.isEmpty()) {
            return 0.0;
        }
        double promedioDias = minutos.stream().mapToLong(Long::longValue).average().orElse(0) / (60.0 * 24);
        return redondear(promedioDias);
    }

    /** Vehículos con mayor costo de mantenimiento en el periodo (máximo 5). */
    static List<CostoVehiculo> topCostoPorVehiculo(List<OrdenTrabajo> cerradas) {
        Map<String, BigDecimal> costos = new LinkedHashMap<>();
        Map<String, Long> cantidad = new LinkedHashMap<>();
        for (OrdenTrabajo orden : cerradas) {
            String placa = orden.getVehiculo() == null ? "Sin vehículo" : orden.getVehiculo().getPlaca();
            BigDecimal costo = orden.getCostoTotal() == null ? BigDecimal.ZERO : orden.getCostoTotal();
            costos.merge(placa, costo, BigDecimal::add);
            cantidad.merge(placa, 1L, Long::sum);
        }
        return costos.entrySet().stream()
                .map(e -> new CostoVehiculo(e.getKey(), e.getValue(), cantidad.get(e.getKey())))
                .sorted(Comparator.comparing(CostoVehiculo::costoTotal).reversed()
                        .thenComparing(CostoVehiculo::placa))
                .limit(TOP_VEHICULOS)
                .toList();
    }

    private static boolean esPreventiva(OrdenTrabajo orden) {
        return orden.getTipo() != null && orden.getTipo().toUpperCase(Locale.ROOT).startsWith("PREVENTIV");
    }

    private static boolean dentro(LocalDateTime fecha, LocalDate inicio, LocalDate fin) {
        if (fecha == null) {
            return false;
        }
        LocalDate dia = fecha.toLocalDate();
        return !dia.isBefore(inicio) && !dia.isAfter(fin);
    }

    private static double porcentaje(long parte, long total) {
        return total == 0 ? 0.0 : redondear(parte * 100.0 / total);
    }

    private static double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
