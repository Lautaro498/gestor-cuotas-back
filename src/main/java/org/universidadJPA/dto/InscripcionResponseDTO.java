package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;

import java.time.LocalDate;

public class InscripcionResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer alumnoDni;

    @Expose
    private Integer cicloLectivoId;

    @Expose
    private LocalDate fechaInscripcion;

    @Expose
    private Boolean activo;

    public InscripcionResponseDTO() {
    }

    public InscripcionResponseDTO(Inscripcion inscripcion) {
        if (inscripcion == null) {
            return;
        }
        this.id = inscripcion.getId();
        this.fechaInscripcion = inscripcion.getFechaInscripcion();
        this.activo = inscripcion.getActivo();

        Alumno alumno = inscripcion.getAlumno();
        if (alumno != null) {
            this.alumnoDni = alumno.getDni();
        }

        CicloLectivo ciclo = inscripcion.getCicloLectivo();
        if (ciclo != null) {
            this.cicloLectivoId = ciclo.getId();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getAlumnoDni() {
        return alumnoDni;
    }

    public void setAlumnoDni(Integer alumnoDni) {
        this.alumnoDni = alumnoDni;
    }

    public Integer getCicloLectivoId() {
        return cicloLectivoId;
    }

    public void setCicloLectivoId(Integer cicloLectivoId) {
        this.cicloLectivoId = cicloLectivoId;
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
}
