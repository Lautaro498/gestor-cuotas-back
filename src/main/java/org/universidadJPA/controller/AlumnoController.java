package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.entities.Alumno;
import java.util.List;

public final class AlumnoController extends ControllerGenerico<Alumno, DataAlumno> {


    public AlumnoController() {
        super(new DataAlumno());
    }


    public List<Alumno> getByApellido(Alumno a) throws Exception{
        return ((DataAlumno) dao).getByApellido(a);
    }
}
