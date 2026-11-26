package org.universidadJPA.controller;

import org.universidadJPA.data.DataCurso;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.*;

import javax.xml.crypto.Data;
import java.util.List;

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
     * @param cicloLectivo
     * @return CicloLectivo registrado.
     * @throws Exception
     */
    @Override
    public CicloLectivo add(CicloLectivo cicloLectivo) throws Exception {
        super.validarEntidad(cicloLectivo);

        if(cicloLectivo.getCurso()==null) {
            throw new IllegalArgumentException("El ciclo lectivo debe tener un IdCurso");
        }

        Curso curso = cursoDao.getById(cicloLectivo.getCurso());
        if (curso == null) {
            throw new IllegalArgumentException("El Curso es inexistente");
        }

        AnioLectivo anio = anioLectivoDao.getById(cicloLectivo.getAnioLectivo());
        if(anio==null) {
            throw  new IllegalArgumentException("El AnioLectivo es inexistente");
        }

        cicloLectivo.setAnioLectivo(anio);
        cicloLectivo.setCurso(curso);


        return super.add(cicloLectivo);
    }
}
