package pe.flotasegura.orden.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.flotasegura.falla.model.ReporteFalla;
import pe.flotasegura.mantenimiento.model.ProgramacionMantenimiento;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.vehiculo.model.Vehiculo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orden_trabajo")
public class OrdenTrabajo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_orden")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_vehiculo", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne
    @JoinColumn(name = "id_programacion")
    private ProgramacionMantenimiento programacion;

    @ManyToOne
    @JoinColumn(name = "id_reporte")
    private ReporteFalla reporte;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_mecanico", nullable = false)
    private Usuario mecanico;

    @Column(name = "codigo", nullable = false, unique = true, length = 15)
    private String codigo;

    @Column(name = "tipo", nullable = false, length = 12)
    private String tipo;

    @Column(name = "estado", nullable = false, length = 15)
    private String estado;

    @Column(name = "km_ingreso")
    private Integer kmIngreso;

    @Column(name = "costo_mano_obra", nullable = false, precision = 10, scale = 2)
    private BigDecimal costoManoObra;

    @Column(name = "costo_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal costoTotal;

    @Column(name = "fecha_apertura", nullable = false)
    private LocalDateTime fechaApertura;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    protected OrdenTrabajo() {
    }

    public OrdenTrabajo(Vehiculo vehiculo, ProgramacionMantenimiento programacion,
                        ReporteFalla reporte, Usuario mecanico, String codigo, String tipo,
                        String estado, Integer kmIngreso, BigDecimal costoManoObra,
                        BigDecimal costoTotal, LocalDateTime fechaApertura, LocalDateTime fechaCierre) {
        this.vehiculo = vehiculo;
        this.programacion = programacion;
        this.reporte = reporte;
        this.mecanico = mecanico;
        this.codigo = codigo;
        this.tipo = tipo;
        this.estado = estado;
        this.kmIngreso = kmIngreso;
        this.costoManoObra = costoManoObra;
        this.costoTotal = costoTotal;
        this.fechaApertura = fechaApertura;
        this.fechaCierre = fechaCierre;
    }

    public Long getId() { return id; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public void setVehiculo(Vehiculo vehiculo) { this.vehiculo = vehiculo; }
    public ProgramacionMantenimiento getProgramacion() { return programacion; }
    public void setProgramacion(ProgramacionMantenimiento programacion) { this.programacion = programacion; }
    public ReporteFalla getReporte() { return reporte; }
    public void setReporte(ReporteFalla reporte) { this.reporte = reporte; }
    public Usuario getMecanico() { return mecanico; }
    public void setMecanico(Usuario mecanico) { this.mecanico = mecanico; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Integer getKmIngreso() { return kmIngreso; }
    public void setKmIngreso(Integer kmIngreso) { this.kmIngreso = kmIngreso; }
    public BigDecimal getCostoManoObra() { return costoManoObra; }
    public void setCostoManoObra(BigDecimal costoManoObra) { this.costoManoObra = costoManoObra; }
    public BigDecimal getCostoTotal() { return costoTotal; }
    public void setCostoTotal(BigDecimal costoTotal) { this.costoTotal = costoTotal; }
    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(LocalDateTime fechaApertura) { this.fechaApertura = fechaApertura; }
    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }
}
