package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;

import java.time.LocalDate;

public class InscripcionResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer alumnoDni;

    @Expose
    private String nombreAlumno;

    @Expose
    private Integer cicloLectivoId;

    @Expose
    private Integer anio;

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

    @Expose
    private String motivoBaja;

    public InscripcionResponseDTO() {
    }

    public InscripcionResponseDTO(Inscripcion inscripcion) {
        if (inscripcion == null) {
            return;
        }
        this.id = inscripcion.getId();
        this.fechaInscripcion = inscripcion.getFechaInscripcion();
        this.activo = inscripcion.getActivo();
        this.motivoBaja = inscripcion.getMotivoBaja();

        Alumno alumno = inscripcion.getAlumno();
        if (alumno != null) {
            this.alumnoDni = alumno.getDni();
            this.nombreAlumno = DtoFormatUtil.formatearNombreAlumno(alumno);
        }

        CicloLectivo ciclo = inscripcion.getCicloLectivo();
        if (ciclo != null) {
            this.cicloLectivoId = ciclo.getId();
            this.salon = ciclo.getSalon();
            this.preceptor = ciclo.getPreceptor();

            AnioLectivo anioLectivo = ciclo.getAnioLectivo();
            if (anioLectivo != null) {
                this.anio = anioLectivo.getAnio();
            }

            Curso curso = ciclo.getCurso();
            if (curso != null) {
                this.nivel = curso.getNivel();
                this.division = curso.getDivision();
            }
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

    public String getNombreAlumno() {
        return nombreAlumno;
    }

    public void setNombreAlumno(String nombreAlumno) {
        this.nombreAlumno = nombreAlumno;
    }

    public Integer getCicloLectivoId() {
        return cicloLectivoId;
    }

    public void setCicloLectivoId(Integer cicloLectivoId) {
        this.cicloLectivoId = cicloLectivoId;
    }

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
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

    public String getMotivoBaja() {
        return motivoBaja;
    }

    public void setMotivoBaja(String motivoBaja) {
        this.motivoBaja = motivoBaja;
    }
}
