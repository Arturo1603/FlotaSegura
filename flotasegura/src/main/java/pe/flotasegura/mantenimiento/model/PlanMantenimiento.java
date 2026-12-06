package pe.flotasegura.mantenimiento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "plan_mantenimiento")
public class PlanMantenimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "tipo_vehiculo", length = 20)
    private String tipoVehiculo;

    @Column(name = "intervalo_km")
    private Integer intervaloKm;

    @Column(name = "intervalo_dias")
    private Integer intervaloDias;

    @Column(name = "tolerancia_km")
    private Integer toleranciaKm;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    protected PlanMantenimiento() {
    }

    public PlanMantenimiento(String nombre, String tipoVehiculo, Integer intervaloKm,
                             Integer intervaloDias, Integer toleranciaKm, Boolean activo) {
        this.nombre = nombre;
        this.tipoVehiculo = tipoVehiculo;
        this.intervaloKm = intervaloKm;
        this.intervaloDias = intervaloDias;
        this.toleranciaKm = toleranciaKm;
        this.activo = activo;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTipoVehiculo() { return tipoVehiculo; }
    public void setTipoVehiculo(String tipoVehiculo) { this.tipoVehiculo = tipoVehiculo; }
    public Integer getIntervaloKm() { return intervaloKm; }
    public void setIntervaloKm(Integer intervaloKm) { this.intervaloKm = intervaloKm; }
    public Integer getIntervaloDias() { return intervaloDias; }
    public void setIntervaloDias(Integer intervaloDias) { this.intervaloDias = intervaloDias; }
    public Integer getToleranciaKm() { return toleranciaKm; }
    public void setToleranciaKm(Integer toleranciaKm) { this.toleranciaKm = toleranciaKm; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
