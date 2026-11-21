package org.universidadJPA.controller;

import org.universidadJPA.data.DataCurso;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Curso;

public class CursoController extends ControllerGenerico<Curso, DataCurso>{

    public CursoController() {
        super(new DataCurso());
    }
}
