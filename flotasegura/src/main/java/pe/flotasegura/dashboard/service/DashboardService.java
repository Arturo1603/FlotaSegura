package pe.flotasegura.dashboard.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.dashboard.dto.DashboardResponse.CostoPorKmVehiculo;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.orden.model.OrdenTrabajo;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.LecturaKilometrajeRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * HU16: indicadores del dashboard para el periodo [desde, hasta] (por defecto, el mes en curso).
 * Todo indicador que tiene fecha se calcula dentro del periodo. Solo el total de vehículos y los
 * repuestos bajo stock son una foto del momento, porque no dependen de una fecha.
 */
@Service
public class DashboardService {

    static final int TOP_VEHICULOS = 5;
    private static final List<String> ESTADOS_FINALES = List.of("CERRADA", "ANULADA");

    private final VehiculoRepository vehiculoRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final AlertaRepository alertaRepository;
    private final ReporteFallaRepository reporteFallaRepository;
    private final RepuestoRepository repuestoRepository;
    private final ProgramacionMantenimientoRepository programacionRepository;
    private final LecturaKilometrajeRepository lecturaRepository;
    private final Clock clock;

    @Autowired
    public DashboardService(VehiculoRepository vehiculoRepository,
                            OrdenTrabajoRepository ordenTrabajoRepository,
                            AlertaRepository alertaRepository,
                            ReporteFallaRepository reporteFallaRepository,
                            RepuestoRepository repuestoRepository,
                            ProgramacionMantenimientoRepository programacionRepository,
                            LecturaKilometrajeRepository lecturaRepository) {
        this(vehiculoRepository, ordenTrabajoRepository, alertaRepository, reporteFallaRepository,
                repuestoRepository, programacionRepository, lecturaRepository, Clock.systemDefaultZone());
    }

    DashboardService(VehiculoRepository vehiculoRepository,
                     OrdenTrabajoRepository ordenTrabajoRepository,
                     AlertaRepository alertaRepository,
                     ReporteFallaRepository reporteFallaRepository,
                     RepuestoRepository repuestoRepository,
                     ProgramacionMantenimientoRepository programacionRepository,
                     LecturaKilometrajeRepository lecturaRepository,
                     Clock clock) {
        this.vehiculoRepository = vehiculoRepository;
        this.ordenTrabajoRepository = ordenTrabajoRepository;
        this.alertaRepository = alertaRepository;
        this.reporteFallaRepository = reporteFallaRepository;
        this.repuestoRepository = repuestoRepository;
        this.programacionRepository = programacionRepository;
        this.lecturaRepository = lecturaRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardResponse obtener(LocalDate desde, LocalDate hasta) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate hoy = ahora.toLocalDate();
        LocalDate inicio = desde != null ? desde : hoy.withDayOfMonth(1);
        LocalDate fin = hasta != null ? hasta : hoy;
        if (inicio.isAfter(fin)) {
            throw new ReglaNegocioException("La fecha inicial no puede ser posterior a la fecha final.");
        }
        Periodo periodo = new Periodo(inicio, fin, ahora);

        List<Vehiculo> vehiculos = vehiculoRepository.findAll();
        List<OrdenTrabajo> ordenes = ordenTrabajoRepository.findAll();

        List<OrdenTrabajo> abiertasEnPeriodo = ordenes.stream()
                .filter(o -> periodo.contiene(o.getFechaApertura()))
                .toList();
        List<OrdenTrabajo> cerradasEnPeriodo = ordenes.stream()
                .filter(o -> "CERRADA".equalsIgnoreCase(o.getEstado()))
                .filter(o -> periodo.contiene(o.getFechaCierre()))
                .toList();
        long preventivas = abiertasEnPeriodo.stream().filter(DashboardService::esPreventiva).count();

        return new DashboardResponse(
                vehiculos.size(),
                abiertasEnPeriodo.stream().filter(o -> !esFinal(o)).count(),
                alertasPendientes(alertaRepository.findAll(), periodo),
                fallasAbiertas(reporteFallaRepository.findAll(), periodo),
                repuestoRepository.countBajoStock(),
                inicio,
                fin,
                disponibilidad(vehiculos, ordenes, periodo),
                cumplimientoPreventivo(cerradasEnPeriodo, programacionRepository.findAll(), periodo),
                costoTotal(cerradasEnPeriodo),
                tiempoPromedioTallerDias(cerradasEnPeriodo),
                preventivas,
                abiertasEnPeriodo.size() - preventivas,
                topCostoPorKm(cerradasEnPeriodo, lecturaRepository.findAll(), periodo)
        );
    }

    /** Alertas generadas en el periodo que siguen sin atender. */
    static long alertasPendientes(List<Alerta> alertas, Periodo periodo) {
        return alertas.stream()
                .filter(a -> !Boolean.TRUE.equals(a.getAtendida()))
                .filter(a -> periodo.contiene(a.getFechaGeneracion()))
                .count();
    }

    /** Fallas reportadas en el periodo que siguen abiertas. */
    static long fallasAbiertas(List<ReporteFalla> fallas, Periodo periodo) {
        return fallas.stream()
                .filter(f -> "ABIERTO".equalsIgnoreCase(f.getEstado()))
                .filter(f -> periodo.contiene(f.getFechaReporte()))
                .count();
    }

    /**
     * % del tiempo del periodo en que la flota estuvo disponible, es decir, fuera del taller.
     * Para cada vehículo (sin contar los INACTIVO) se restan las horas que tuvo órdenes de trabajo
     * abiertas dentro del periodo; las órdenes que se superponen no se cuentan dos veces.
     * Devuelve null si el periodo aún no empieza o no hay vehículos.
     */
    static Double disponibilidad(List<Vehiculo> vehiculos, List<OrdenTrabajo> ordenes, Periodo periodo) {
        List<Vehiculo> enFlota = vehiculos.stream()
                .filter(v -> !"INACTIVO".equalsIgnoreCase(v.getEstado()))
                .toList();
        long minutosPeriodo = periodo.minutos();
        if (enFlota.isEmpty() || minutosPeriodo <= 0) {
            return null;
        }
        long minutosEnTaller = 0;
        for (Vehiculo vehiculo : enFlota) {
            List<LocalDateTime[]> tramos = new ArrayList<>();
            for (OrdenTrabajo orden : ordenes) {
                if (orden.getVehiculo() == null || !Objects.equals(orden.getVehiculo().getId(), vehiculo.getId())
                        || orden.getFechaApertura() == null || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
                    continue;
                }
                LocalDateTime salida = orden.getFechaCierre() != null ? orden.getFechaCierre() : periodo.fin();
                periodo.recortar(orden.getFechaApertura(), salida).ifPresent(tramos::add);
            }
            minutosEnTaller += minutosSinSuperponer(tramos);
        }
        double disponible = 100.0 - (minutosEnTaller * 100.0 / (minutosPeriodo * enFlota.size()));
        return redondear(disponible);
    }

    /**
     * % de mantenimientos preventivos cumplidos en el periodo: órdenes preventivas cerradas en el periodo
     * entre esas órdenes más las programaciones que vencieron en el periodo sin atenderse.
     * Devuelve null si en el periodo no hubo mantenimientos preventivos por cumplir.
     */
    static Double cumplimientoPreventivo(List<OrdenTrabajo> cerradas, List<ProgramacionMantenimiento> programaciones,
                                         Periodo periodo) {
        long cumplidas = cerradas.stream().filter(DashboardService::esPreventiva).count();
        long vencidas = programaciones.stream()
                .filter(p -> "VENCIDO".equalsIgnoreCase(p.getEstado()))
                .filter(p -> p.getProximaFecha() != null && periodo.contieneDia(p.getProximaFecha()))
                .count();
        long total = cumplidas + vencidas;
        return total == 0 ? null : redondear(cumplidas * 100.0 / total);
    }

    static BigDecimal costoTotal(List<OrdenTrabajo> cerradas) {
        return cerradas.stream()
                .map(OrdenTrabajo::getCostoTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Promedio de días entre la apertura y el cierre de las órdenes cerradas en el periodo (1 decimal). */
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

    /**
     * Los 5 vehículos con mayor costo de mantenimiento por kilómetro recorrido en el periodo.
     * Km recorridos = última lectura del periodo menos la última lectura anterior al periodo
     * (o la primera del periodo si no hay una anterior). Los vehículos sin km recorridos no
     * se pueden comparar por kilómetro y quedan fuera del ranking.
     */
    static List<CostoPorKmVehiculo> topCostoPorKm(List<OrdenTrabajo> cerradas, List<LecturaKilometraje> lecturas,
                                                 Periodo periodo) {
        Map<Long, Vehiculo> vehiculos = new HashMap<>();
        Map<Long, BigDecimal> costos = new HashMap<>();
        Map<Long, Long> cantidad = new HashMap<>();
        for (OrdenTrabajo orden : cerradas) {
            if (orden.getVehiculo() == null || orden.getVehiculo().getId() == null) {
                continue;
            }
            Long id = orden.getVehiculo().getId();
            vehiculos.put(id, orden.getVehiculo());
            costos.merge(id, orden.getCostoTotal() == null ? BigDecimal.ZERO : orden.getCostoTotal(), BigDecimal::add);
            cantidad.merge(id, 1L, Long::sum);
        }

        List<CostoPorKmVehiculo> ranking = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entrada : costos.entrySet()) {
            long km = kmRecorridos(entrada.getKey(), lecturas, periodo);
            if (km <= 0) {
                continue;
            }
            BigDecimal costoPorKm = entrada.getValue().divide(BigDecimal.valueOf(km), 2, RoundingMode.HALF_UP);
            ranking.add(new CostoPorKmVehiculo(vehiculos.get(entrada.getKey()).getPlaca(), entrada.getValue(), km,
                    costoPorKm, cantidad.get(entrada.getKey())));
        }
        return ranking.stream()
                .sorted(Comparator.comparing(CostoPorKmVehiculo::costoPorKm).reversed()
                        .thenComparing(CostoPorKmVehiculo::placa))
                .limit(TOP_VEHICULOS)
                .toList();
    }

    static long kmRecorridos(Long vehiculoId, List<LecturaKilometraje> lecturas, Periodo periodo) {
        List<LecturaKilometraje> delVehiculo = lecturas.stream()
                .filter(l -> l.getVehiculo() != null && Objects.equals(l.getVehiculo().getId(), vehiculoId))
                .filter(l -> l.getFechaLectura() != null && l.getKilometraje() != null)
                .toList();
        Optional<LecturaKilometraje> ultimaDelPeriodo = delVehiculo.stream()
                .filter(l -> periodo.contiene(l.getFechaLectura()))
                .max(Comparator.comparing(LecturaKilometraje::getFechaLectura));
        if (ultimaDelPeriodo.isEmpty()) {
            return 0;
        }
        Optional<LecturaKilometraje> base = delVehiculo.stream()
                .filter(l -> l.getFechaLectura().isBefore(periodo.inicio()))
                .max(Comparator.comparing(LecturaKilometraje::getFechaLectura));
        if (base.isEmpty()) {
            base = delVehiculo.stream()
                    .filter(l -> periodo.contiene(l.getFechaLectura()))
                    .min(Comparator.comparing(LecturaKilometraje::getFechaLectura));
        }
        return Math.max(0, ultimaDelPeriodo.get().getKilometraje() - base.get().getKilometraje());
    }

    private static long minutosSinSuperponer(List<LocalDateTime[]> tramos) {
        tramos.sort(Comparator.comparing(t -> t[0]));
        long total = 0;
        LocalDateTime inicio = null;
        LocalDateTime fin = null;
        for (LocalDateTime[] tramo : tramos) {
            if (fin == null || tramo[0].isAfter(fin)) {
                if (fin != null) {
                    total += Duration.between(inicio, fin).toMinutes();
                }
                inicio = tramo[0];
                fin = tramo[1];
            } else if (tramo[1].isAfter(fin)) {
                fin = tramo[1];
            }
        }
        if (fin != null) {
            total += Duration.between(inicio, fin).toMinutes();
        }
        return total;
    }

    private static boolean esPreventiva(OrdenTrabajo orden) {
        return orden.getTipo() != null && orden.getTipo().toUpperCase(Locale.ROOT).startsWith("PREVENTIV");
    }

    private static boolean esFinal(OrdenTrabajo orden) {
        return orden.getEstado() != null && ESTADOS_FINALES.contains(orden.getEstado().toUpperCase(Locale.ROOT));
    }

    private static double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }

    /**
     * Periodo de análisis: desde las 00:00 del día inicial hasta el final del día final,
     * sin pasar del momento actual (no se cuenta tiempo que aún no ocurre).
     */
    record Periodo(LocalDate desde, LocalDate hasta, LocalDateTime ahora) {

        LocalDateTime inicio() {
            return desde.atStartOfDay();
        }

        LocalDateTime fin() {
            LocalDateTime finDelDia = hasta.plusDays(1).atStartOfDay();
            return finDelDia.isAfter(ahora) ? ahora : finDelDia;
        }

        long minutos() {
            return Math.max(0, Duration.between(inicio(), fin()).toMinutes());
        }

        boolean contiene(LocalDateTime fecha) {
            return fecha != null && contieneDia(fecha.toLocalDate());
        }

        boolean contieneDia(LocalDate dia) {
            return !dia.isBefore(desde) && !dia.isAfter(hasta);
        }

        Optional<LocalDateTime[]> recortar(LocalDateTime entrada, LocalDateTime salida) {
            LocalDateTime desdeRecorte = entrada.isAfter(inicio()) ? entrada : inicio();
            LocalDateTime hastaRecorte = salida.isBefore(fin()) ? salida : fin();
            return desdeRecorte.isBefore(hastaRecorte)
                    ? Optional.of(new LocalDateTime[]{desdeRecorte, hastaRecorte})
                    : Optional.empty();
        }
    }
}
