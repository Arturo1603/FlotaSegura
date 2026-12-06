package pe.flotasegura.vehiculo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.flotasegura.usuario.model.Usuario;

import java.time.LocalDateTime;

@Entity
@Table(name = "lectura_kilometraje")
public class LecturaKilometraje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lectura")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_vehiculo", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "kilometraje", nullable = false)
    private Integer kilometraje;

    @Column(name = "fecha_lectura", nullable = false)
    private LocalDateTime fechaLectura;

    protected LecturaKilometraje() {
    }

    public LecturaKilometraje(Vehiculo vehiculo, Usuario usuario, Integer kilometraje,
                              LocalDateTime fechaLectura) {
        this.vehiculo = vehiculo;
        this.usuario = usuario;
        this.kilometraje = kilometraje;
        this.fechaLectura = fechaLectura;
    }

    public Long getId() { return id; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public void setVehiculo(Vehiculo vehiculo) { this.vehiculo = vehiculo; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Integer getKilometraje() { return kilometraje; }
    public void setKilometraje(Integer kilometraje) { this.kilometraje = kilometraje; }
    public LocalDateTime getFechaLectura() { return fechaLectura; }
    public void setFechaLectura(LocalDateTime fechaLectura) { this.fechaLectura = fechaLectura; }
}
