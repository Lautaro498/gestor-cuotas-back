package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;

public class AlumnoResumenDTO {

    @Expose
    private final Integer dni;

    @Expose
    private final String nombre;

    public AlumnoResumenDTO(Alumno alumno) {
        if (alumno == null) {
            this.dni = null;
            this.nombre = null;
            return;
        }
        this.dni = alumno.getDni();
        this.nombre = DtoFormatUtil.formatearNombreAlumno(alumno);
    }

    public Integer getDni() {
        return dni;
    }

    public String getNombre() {
        return nombre;
    }
}
