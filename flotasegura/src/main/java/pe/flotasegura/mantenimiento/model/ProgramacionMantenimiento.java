package pe.flotasegura.mantenimiento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.flotasegura.vehiculo.model.Vehiculo;

import java.time.LocalDate;

@Entity
@Table(name = "programacion_mantenimiento")
public class ProgramacionMantenimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_programacion")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_vehiculo", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_plan", nullable = false)
    private PlanMantenimiento plan;

    @Column(name = "ultimo_km")
    private Integer ultimoKm;

    @Column(name = "ultima_fecha")
    private LocalDate ultimaFecha;

    @Column(name = "proximo_km")
    private Integer proximoKm;

    @Column(name = "proxima_fecha")
    private LocalDate proximaFecha;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    protected ProgramacionMantenimiento() {
    }

    public ProgramacionMantenimiento(Vehiculo vehiculo, PlanMantenimiento plan,
                                     Integer ultimoKm, LocalDate ultimaFecha,
                                     Integer proximoKm, LocalDate proximaFecha,
                                     String estado) {
        this.vehiculo = vehiculo;
        this.plan = plan;
        this.ultimoKm = ultimoKm;
        this.ultimaFecha = ultimaFecha;
        this.proximoKm = proximoKm;
        this.proximaFecha = proximaFecha;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public void setVehiculo(Vehiculo vehiculo) { this.vehiculo = vehiculo; }
    public PlanMantenimiento getPlan() { return plan; }
    public void setPlan(PlanMantenimiento plan) { this.plan = plan; }
    public Integer getUltimoKm() { return ultimoKm; }
    public void setUltimoKm(Integer ultimoKm) { this.ultimoKm = ultimoKm; }
    public LocalDate getUltimaFecha() { return ultimaFecha; }
    public void setUltimaFecha(LocalDate ultimaFecha) { this.ultimaFecha = ultimaFecha; }
    public Integer getProximoKm() { return proximoKm; }
    public void setProximoKm(Integer proximoKm) { this.proximoKm = proximoKm; }
    public LocalDate getProximaFecha() { return proximaFecha; }
    public void setProximaFecha(LocalDate proximaFecha) { this.proximaFecha = proximaFecha; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
