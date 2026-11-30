package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;

import java.util.List;

public class MigrarCicloLectivoDTO {
    @Expose
    Integer cicloAnteriorId;

    @Expose
    Integer cicloNuevoId;

    //Implemento solo por los alumnos que pasaron. Es mas practico para cuando cambian de modalidad.
//    @Expose
//    List<Integer> alumnosDniExentos;

    @Expose
    List<Integer> alumnosDniPasaron;

    public MigrarCicloLectivoDTO() {
    }

    public MigrarCicloLectivoDTO(Integer cicloAnteriorId, Integer cicloNuevoId, List<Integer> alumnosDniPasaron) {
        this.cicloAnteriorId = cicloAnteriorId;
        this.cicloNuevoId = cicloNuevoId;
        this.alumnosDniPasaron = alumnosDniPasaron;
    }

    public Integer getCicloAnteriorId() {
        return cicloAnteriorId;
    }

    public void setCicloAnteriorId(Integer cicloAnteriorId) {
        this.cicloAnteriorId = cicloAnteriorId;
    }

    public Integer getCicloNuevoId() {
        return cicloNuevoId;
    }

    public void setCicloNuevoId(Integer cicloNuevoId) {
        this.cicloNuevoId = cicloNuevoId;
    }

//    public List<Integer> getAlumnosDniExentos() {
//        return alumnosDniExentos;
//    }
//
//    public void setAlumnosDniExentos(List<Integer> alumnosDniExentos) {
//        this.alumnosDniExentos = alumnosDniExentos;
//    }

    public List<Integer> getAlumnosDniPasaron() {
        return alumnosDniPasaron;
    }

    public void setAlumnosDniPasaron(List<Integer> alumnosDniPasaron) {
        this.alumnosDniPasaron = alumnosDniPasaron;
    }
}


