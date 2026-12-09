package pe.flotasegura.mantenimiento.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.flotasegura.alerta.model.Alerta;
import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.mantenimiento.repository.ProgramacionMantenimientoRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EstadoMantenimientoService {

    private static final Logger log = LoggerFactory.getLogger(EstadoMantenimientoService.class);
    private static final int MAX_MENSAJE_ALERTA = 255;

    private final ProgramacionMantenimientoRepository programacionMantenimientoRepository;
    private final VehiculoRepository vehiculoRepository;
    private final AlertaRepository alertaRepository;
    private final Clock clock;

    @Autowired
    public EstadoMantenimientoService(
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            VehiculoRepository vehiculoRepository,
            AlertaRepository alertaRepository) {
        this(programacionMantenimientoRepository, vehiculoRepository, alertaRepository, Clock.systemDefaultZone());
    }

    public EstadoMantenimientoService(
            ProgramacionMantenimientoRepository programacionMantenimientoRepository,
            VehiculoRepository vehiculoRepository,
            AlertaRepository alertaRepository,
            Clock clock) {
        this.programacionMantenimientoRepository = programacionMantenimientoRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.alertaRepository = alertaRepository;
        this.clock = clock;
    }

    @Transactional
    public void recalcularVehiculo(Vehiculo vehiculo) {
        if (vehiculo == null || vehiculo.getId() == null) {
            return;
        }
        LocalDate hoy = LocalDate.now(clock);
        List<ProgramacionMantenimiento> programaciones =
                programacionMantenimientoRepository.findByVehiculoId(vehiculo.getId());

        boolean superaTolerancia = false;

        for (ProgramacionMantenimiento programacion : programaciones) {
            if (programacion.getProximoKm() == null && programacion.getPlan() != null) {
                programacion.setProximoKm(ReglasMantenimiento.calcularProximoKm(
                        programacion.getUltimoKm(), programacion.getPlan().getIntervaloKm()));
            }
            if (programacion.getProximaFecha() == null && programacion.getPlan() != null) {
                programacion.setProximaFecha(ReglasMantenimiento.calcularProximaFecha(
                        programacion.getUltimaFecha(), programacion.getPlan().getIntervaloDias()));
            }

            String nuevoEstado = ReglasMantenimiento.clasificar(
                    vehiculo.getKmActual(),
                    programacion.getProximoKm(),
                    programacion.getProximaFecha(),
                    hoy
            );
            programacion.setEstado(nuevoEstado);
            programacionMantenimientoRepository.save(programacion);

            String nombrePlan = programacion.getPlan() != null
                    ? programacion.getPlan().getNombre()
                    : "Plan preventivo";
            if (ReglasMantenimiento.ESTADO_VENCIDO.equals(nuevoEstado)) {
                generarAlerta(
                        vehiculo,
                        "MANTENIMIENTO_VENCIDO",
                        "ALTA",
                        "Mantenimiento vencido para " + vehiculo.getPlaca() + ": " + nombrePlan + "."
                );
            } else if (ReglasMantenimiento.ESTADO_PROXIMO.equals(nuevoEstado)) {
                generarAlerta(
                        vehiculo,
                        "MANTENIMIENTO_PROXIMO",
                        "MEDIA",
                        "Mantenimiento próximo para " + vehiculo.getPlaca() + ": " + nombrePlan + "."
                );
            }

            Integer toleranciaKm = programacion.getPlan() != null
                    ? programacion.getPlan().getToleranciaKm()
                    : null;
            if (ReglasMantenimiento.excedeTolerancia(
                    vehiculo.getKmActual(), programacion.getProximoKm(), toleranciaKm)) {
                superaTolerancia = true;
            }
        }

        actualizarBloqueoVehiculo(vehiculo, superaTolerancia);
    }

    @Transactional
    public Alerta generarAlerta(
            Vehiculo vehiculo, String tipo,
            String nivel, String mensaje) {

        if (vehiculo == null || vehiculo.getId() == null) {
            return null;
        }

        String mensajeRecortado = recortarMensaje(mensaje);

        if ("DOCUMENTO_POR_VENCER".equals(tipo)
                || "DOCUMENTO_VENCIDO".equals(tipo)) {

            var pendiente = alertaRepository
                    .findFirstByVehiculoIdAndTipoInAndMensajeAndAtendidaFalse(
                            vehiculo.getId(),
                            List.of("DOCUMENTO_POR_VENCER", "DOCUMENTO_VENCIDO"),
                            mensajeRecortado
                    );

            if (pendiente.isPresent()) {
                Alerta alerta = pendiente.get();

                if ("DOCUMENTO_VENCIDO".equals(tipo)
                        && "DOCUMENTO_POR_VENCER".equals(alerta.getTipo())) {

                    alerta.setTipo(tipo);
                    alerta.setNivel(nivel);
                    alerta.setFechaGeneracion(LocalDateTime.now(clock));

                    return alertaRepository.save(alerta);
                }

                return null;
            }

        } else if (alertaRepository
                .existsByVehiculoIdAndTipoAndAtendidaFalse(
                        vehiculo.getId(), tipo)) {
            return null;
        }

        Alerta alerta = new Alerta(
                vehiculo,
                tipo,
                nivel,
                mensajeRecortado,
                LocalDateTime.now(clock),
                Boolean.FALSE
        );

        return alertaRepository.save(alerta);
    }

    private void actualizarBloqueoVehiculo(Vehiculo vehiculo, boolean superaTolerancia) {
        String estadoActual = vehiculo.getEstado();
        if (ReglasMantenimiento.VEHICULO_EN_TALLER.equals(estadoActual)
                || ReglasMantenimiento.VEHICULO_INACTIVO.equals(estadoActual)) {
            return;
        }
        if (superaTolerancia) {
            if (!ReglasMantenimiento.VEHICULO_BLOQUEADO.equals(estadoActual)) {
                vehiculo.setEstado(ReglasMantenimiento.VEHICULO_BLOQUEADO);
                vehiculoRepository.save(vehiculo);
                log.warn("AUDITORIA HU10: Vehículo {} bloqueado por mantenimiento vencido ({} -> BLOQUEADO).",
                        vehiculo.getPlaca(), estadoActual);
            }
            generarAlerta(
                    vehiculo,
                    "VEHICULO_BLOQUEADO",
                    "ALTA",
                    "Vehículo " + vehiculo.getPlaca() + " bloqueado por superar tolerancia de mantenimiento."
            );
        } else if (ReglasMantenimiento.VEHICULO_BLOQUEADO.equals(estadoActual)) {
            vehiculo.setEstado(ReglasMantenimiento.VEHICULO_ACTIVO);
            vehiculoRepository.save(vehiculo);
            log.info("AUDITORIA HU10: Vehículo {} desbloqueado al regularizar mantenimiento (BLOQUEADO -> ACTIVO).",
                    vehiculo.getPlaca());
        }
    }

    private String recortarMensaje(String mensaje) {
        if (mensaje == null) {
            return "";
        }
        return mensaje.length() > MAX_MENSAJE_ALERTA
                ? mensaje.substring(0, MAX_MENSAJE_ALERTA)
                : mensaje;
    }
}
