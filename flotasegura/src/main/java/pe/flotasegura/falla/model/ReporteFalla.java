package pe.flotasegura.falla.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.vehiculo.model.Vehiculo;

import java.time.LocalDateTime;

@Entity
@Table(name = "reporte_falla")
public class ReporteFalla {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_vehiculo", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_conductor", nullable = false)
    private Usuario conductor;

    @Column(name = "descripcion", nullable = false, length = 500)
    private String descripcion;

    @Column(name = "severidad", nullable = false, length = 10)
    private String severidad;

    @Column(name = "foto_url", length = 255)
    private String fotoUrl;

    @Column(name = "fecha_reporte", nullable = false)
    private LocalDateTime fechaReporte;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    protected ReporteFalla() {
    }

    public ReporteFalla(Vehiculo vehiculo, Usuario conductor, String descripcion,
                        String severidad, String fotoUrl, LocalDateTime fechaReporte,
                        String estado) {
        this.vehiculo = vehiculo;
        this.conductor = conductor;
        this.descripcion = descripcion;
        this.severidad = severidad;
        this.fotoUrl = fotoUrl;
        this.fechaReporte = fechaReporte;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public void setVehiculo(Vehiculo vehiculo) { this.vehiculo = vehiculo; }
    public Usuario getConductor() { return conductor; }
    public void setConductor(Usuario conductor) { this.conductor = conductor; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getSeveridad() { return severidad; }
    public void setSeveridad(String severidad) { this.severidad = severidad; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    public LocalDateTime getFechaReporte() { return fechaReporte; }
    public void setFechaReporte(LocalDateTime fechaReporte) { this.fechaReporte = fechaReporte; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
