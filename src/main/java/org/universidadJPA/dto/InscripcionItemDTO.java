package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Inscripcion;

import java.time.LocalDate;

public class InscripcionItemDTO {

    @Expose
    private Integer id;

    @Expose
    private LocalDate fechaInscripcion;

    @Expose
    private Boolean activo;

    @Expose
    private Integer dni;

    @Expose
    private String nombre;

    @Expose
    private String apellido;

    public InscripcionItemDTO() {
    }

    public InscripcionItemDTO(Inscripcion inscripcion) {
        if (inscripcion == null) {
            return;
        }
        this.id = inscripcion.getId();
        this.fechaInscripcion = inscripcion.getFechaInscripcion();
        this.activo = inscripcion.getActivo();

        Alumno alumno = inscripcion.getAlumno();
        if (alumno != null) {
            this.dni = alumno.getDni();
            this.nombre = alumno.getNombre();
            this.apellido = alumno.getApellido();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public Integer getDni() {
        return dni;
    }

    public void setDni(Integer dni) {
        this.dni = dni;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }
}