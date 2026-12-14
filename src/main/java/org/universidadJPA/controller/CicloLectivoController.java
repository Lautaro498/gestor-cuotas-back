package org.universidadJPA.controller;

import org.universidadJPA.data.DataCurso;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.*;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;

public class CicloLectivoController extends ControllerGenerico<CicloLectivo, DataGenerico<CicloLectivo>> {
    DataCurso cursoDao;
    DataGenerico<AnioLectivo> anioLectivoDao;

    public CicloLectivoController() {
        super(new DataGenerico<>(CicloLectivo.class));
        cursoDao = new DataCurso();
        anioLectivoDao = new DataGenerico<>(AnioLectivo.class);
    }

    /**
     * Verifica que exista Curso y AnioLectivo.
     * @param cicloLectivo Ciclo lectivo a registrar.
     * @return CicloLectivo registrado.
     */
    @Override
    public CicloLectivo add(CicloLectivo cicloLectivo) {
        super.validarEntidad(cicloLectivo);

        if(cicloLectivo.getCurso()==null) {
            throw new IllegalArgumentException("El ciclo lectivo debe tener un IdCurso");
        }
        if(cicloLectivo.getAnioLectivo()==null) {
            throw new IllegalArgumentException("El ciclo lectivo debe tener un AnioLectivo");
        }

        Curso curso = cursoDao.getById(cicloLectivo.getCurso());
        if (curso == null) {
            throw new RecursoNoEncontradoException("El Curso es inexistente");
        }

        AnioLectivo anio = anioLectivoDao.getById(cicloLectivo.getAnioLectivo());
        if(anio==null) {
            throw new RecursoNoEncontradoException("El AnioLectivo es inexistente");
        }

        cicloLectivo.setAnioLectivo(anio);
        cicloLectivo.setCurso(curso);


        return super.add(cicloLectivo);
    }
}
