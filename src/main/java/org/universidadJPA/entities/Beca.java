package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "becas")
public class Beca implements EntityInterface {

    @Expose
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Expose
    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Expose
    @Column(name = "descuento", nullable = false)
    private Double descuento;

    @Expose
    @Column(name = "descripcion")
    private String descripcion;

    // ==========================================
    // RELACIÓN HACIA ABAJO (Sin @Expose)
    // ==========================================
    @OneToMany(mappedBy = "beca", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<BecaAlumno> asignaciones = new HashSet<>();

    public Beca() {}

    @Override
    public Integer getId() { return id; }
    @Override
    public void setId(Integer id) { this.id = id; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Double getDescuento() { return descuento; }
    public void setDescuento(Double descuento) { this.descuento = descuento; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Set<BecaAlumno> getAsignaciones() { return asignaciones; }
    public void setAsignaciones(Set<BecaAlumno> asignaciones) { this.asignaciones = asignaciones; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Beca)) return false;
        Beca beca = (Beca) o;
        return Objects.equals(this.getTipo(), beca.getTipo());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}