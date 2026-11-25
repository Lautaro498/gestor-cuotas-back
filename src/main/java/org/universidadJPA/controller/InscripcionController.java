package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;

import java.time.LocalDate;

public class InscripcionController extends ControllerGenerico<Inscripcion, DataGenerico<Inscripcion>>{
    DataGenerico<CicloLectivo> cicloLectivoDao;
    DataAlumno alumnoDao;
    public InscripcionController() {
        super(new DataGenerico<>(Inscripcion.class));
        cicloLectivoDao = new DataGenerico<>(CicloLectivo.class);
        alumnoDao = new DataAlumno();
    }

    /**
     * Verifica que existan Alumno y Ciclo Lectivo. Asigna por defecto activo en True y la fecha de Inscripción la actual.
     *
     * @param inscripcion
     * @return Inscripcion registrada
     * @throws Exception
     */
    @Override
    public Inscripcion add(Inscripcion inscripcion) throws Exception {
        Alumno alumno = alumnoDao.getById(inscripcion.getAlumno());

        if(alumno==null) {
            throw new IllegalArgumentException("Alumno ingresado inexistente");
        }

        CicloLectivo cicloLectivo = cicloLectivoDao.getById(inscripcion.getCicloLectivo());
        if(cicloLectivo==null) {
            throw new IllegalArgumentException("Ciclo Lectivo ingresado inexistente");
        }

        inscripcion.setActivo(true);

        inscripcion.setFechaInscripcion(LocalDate.now());

        return super.add(inscripcion);
    }
}
