package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "inscripciones", uniqueConstraints = {
        // Evita duplicar la matrícula del mismo alumno en el mismo ciclo
        @UniqueConstraint(columnNames = {"alumno_id", "cicloLectivo_id"})
})
public class Inscripcion implements EntityInterface {

    @Expose
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Relación "hacia arriba" - Lleva @Expose para identificar al alumno en el JSON
    @Expose
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "alumno_id", nullable = false)
    private Alumno alumno;

    // Relación "hacia arriba" - Lleva @Expose para identificar el año y curso
    @Expose
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cicloLectivo_id", nullable = false)
    private CicloLectivo cicloLectivo;

    @Expose
    @Column(name = "fecha_inscripcion")
    private LocalDate fechaInscripcion;

    @Expose
    @Column(name = "activo", nullable = false)
    private Boolean activo = true; // Todo registro nuevo nace como activo por defecto

    @Expose
    @Column(name = "motivo_baja", length = 255)
    private String motivoBaja;

    public Inscripcion() {}

    public Alumno getAlumno() {
        return alumno;
    }

    public void setAlumno(Alumno alumno) {
        this.alumno = alumno;
    }

    public CicloLectivo getCicloLectivo() {
        return cicloLectivo;
    }

    public void setCicloLectivo(CicloLectivo cicloLectivo) {
        this.cicloLectivo = cicloLectivo;
    }

    public LocalDate getFechaInscripcion() {
        return fechaInscripcion;
    }

    public void setFechaInscripcion(LocalDate fechaInscripcion) {
        this.fechaInscripcion = fechaInscripcion;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    public String getMotivoBaja() {
        return motivoBaja;
    }

    public void setMotivoBaja(String motivoBaja) {
        this.motivoBaja = motivoBaja;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Inscripcion)) return false;
        Inscripcion that = (Inscripcion) o;
        return Objects.equals(this.getAlumno(), that.getAlumno()) &&
                Objects.equals(this.getCicloLectivo(), that.getCicloLectivo());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public Integer getId() {
        return this.id;
    }

    @Override
    public void setId(Integer id) {
        this.id=id;
    }
}