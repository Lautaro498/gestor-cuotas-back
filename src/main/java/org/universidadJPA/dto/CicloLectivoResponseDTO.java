package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Curso;

public class CicloLectivoResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer anioLectivoId;

    @Expose
    private Integer anio;

    @Expose
    private Integer cursoId;

    @Expose
    private Integer nivel;

    @Expose
    private Integer division;

    @Expose
    private Integer salon;

    @Expose
    private Integer cantidadAlumnos;

    @Expose
    private String preceptor;

    public CicloLectivoResponseDTO() {
    }

    public CicloLectivoResponseDTO(CicloLectivo ciclo) {
        if (ciclo == null) {
            return;
        }
        this.id = ciclo.getId();
        this.salon = ciclo.getSalon();
        this.cantidadAlumnos = ciclo.getCantidadAlumnos();
        this.preceptor = ciclo.getPreceptor();

        AnioLectivo anioLectivo = ciclo.getAnioLectivo();
        if (anioLectivo != null) {
            this.anioLectivoId = anioLectivo.getId();
            this.anio = anioLectivo.getAnio();
        }

        Curso curso = ciclo.getCurso();
        if (curso != null) {
            this.cursoId = curso.getId();
            this.nivel = curso.getNivel();
            this.division = curso.getDivision();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getAnioLectivoId() {
        return anioLectivoId;
    }

    public void setAnioLectivoId(Integer anioLectivoId) {
        this.anioLectivoId = anioLectivoId;
    }

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }

    public Integer getCursoId() {
        return cursoId;
    }

    public void setCursoId(Integer cursoId) {
        this.cursoId = cursoId;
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

    public Integer getCantidadAlumnos() {
        return cantidadAlumnos;
    }

    public void setCantidadAlumnos(Integer cantidadAlumnos) {
        this.cantidadAlumnos = cantidadAlumnos;
    }

    public String getPreceptor() {
        return preceptor;
    }

    public void setPreceptor(String preceptor) {
        this.preceptor = preceptor;
    }
}
