package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "becasAlumnos")
public class BecaAlumno implements EntityInterface {

    @Expose
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // ==========================================
    // RELACIONES HACIA ARRIBA (Con @Expose y EAGER)
    // ==========================================
    @Expose
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "alumno_id", nullable = false)
    private Alumno alumno;

    @Expose
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "beca_id", nullable = false)
    private Beca beca;

    // ==========================================
    // ATRIBUTOS PROPIOS (Con @Expose)
    // ==========================================
    @Expose
    @Column(name = "detalle")
    private String detalle;

    @Expose
    @Column(name = "motivo_autorizado")
    private String motivoAutorizado;

    @Expose
    @Column(name = "nombre_autorizador")
    private String nombreAutorizador;

    @Expose
    @Column(name = "fecha_desde", nullable = false)
    private LocalDate fechaDesde;

    // Se permite nulo [0..1] indicando que puede no tener fecha de fin definida
    @Expose
    @Column(name = "fecha_hasta")
    private LocalDate fechaHasta;

    public BecaAlumno() {}

    @Override
    public Integer getId() { return id; }
    @Override
    public void setId(Integer id) { this.id = id; }
    public Alumno getAlumno() { return alumno; }
    public void setAlumno(Alumno alumno) { this.alumno = alumno; }
    public Beca getBeca() { return beca; }
    public void setBeca(Beca beca) { this.beca = beca; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public String getMotivoAutorizado() { return motivoAutorizado; }
    public void setMotivoAutorizado(String motivoAutorizado) { this.motivoAutorizado = motivoAutorizado; }
    public String getNombreAutorizador() { return nombreAutorizador; }
    public void setNombreAutorizador(String nombreAutorizador) { this.nombreAutorizador = nombreAutorizador; }
    public LocalDate getFechaDesde() { return fechaDesde; }
    public void setFechaDesde(LocalDate fechaDesde) { this.fechaDesde = fechaDesde; }
    public LocalDate getFechaHasta() { return fechaHasta; }
    public void setFechaHasta(LocalDate fechaHasta) { this.fechaHasta = fechaHasta; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BecaAlumno)) return false;
        BecaAlumno that = (BecaAlumno) o;
        return Objects.equals(this.getAlumno(), that.getAlumno()) &&
                Objects.equals(this.getBeca(), that.getBeca()) &&
                Objects.equals(this.getFechaDesde(), that.getFechaDesde());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}