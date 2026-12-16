package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;

import java.time.LocalDate;

public class InscripcionActualDTO {

    @Expose
    private Integer inscripcionId;

    @Expose
    private Integer cicloLectivoId;

    @Expose
    private Integer anioLectivo;

    @Expose
    private Integer nivel;

    @Expose
    private Integer division;

    @Expose
    private Integer salon;

    @Expose
    private String preceptor;

    @Expose
    private LocalDate fechaInscripcion;

    @Expose
    private Boolean activo;

    public InscripcionActualDTO() {
    }

    public InscripcionActualDTO(Inscripcion inscripcion) {
        if (inscripcion == null) {
            return;
        }
        this.inscripcionId = inscripcion.getId();
        this.fechaInscripcion = inscripcion.getFechaInscripcion();
        this.activo = inscripcion.getActivo();

        CicloLectivo ciclo = inscripcion.getCicloLectivo();
        if (ciclo != null) {
            this.cicloLectivoId = ciclo.getId();
            this.salon = ciclo.getSalon();
            this.preceptor = ciclo.getPreceptor();

            AnioLectivo al = ciclo.getAnioLectivo();
            if (al != null) {
                this.anioLectivo = al.getAnio();
            }

            Curso curso = ciclo.getCurso();
            if (curso != null) {
                this.nivel = curso.getNivel();
                this.division = curso.getDivision();
            }
        }
    }

    public Integer getInscripcionId() {
        return inscripcionId;
    }

    public void setInscripcionId(Integer inscripcionId) {
        this.inscripcionId = inscripcionId;
    }

    public Integer getCicloLectivoId() {
        return cicloLectivoId;
    }

    public void setCicloLectivoId(Integer cicloLectivoId) {
        this.cicloLectivoId = cicloLectivoId;
    }

    public Integer getAnioLectivo() {
        return anioLectivo;
    }

    public void setAnioLectivo(Integer anioLectivo) {
        this.anioLectivo = anioLectivo;
    }

    public Integer getNivel() {
        return nivel;
    }

    public void setNivel(Integer nivel) {
        this.nivel = nivel;
    }

    public Integer getDivision() {
        return division;
    }

    public void setDivision(Integer division) {
        this.division = division;
    }

    public Integer getSalon() {
        return salon;
    }

    public void setSalon(Integer salon) {
        this.salon = salon;
    }

    public String getPreceptor() {
        return preceptor;
    }

    public void setPreceptor(String preceptor) {
        this.preceptor = preceptor;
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
