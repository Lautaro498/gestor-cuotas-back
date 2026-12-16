package org.universidadJPA.controller;

import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.EntityInterface;

import java.util.List;

public class ControllerGenerico<T extends EntityInterface, D extends  DataGenerico<T>> implements ControllerInterface<T> {

    // Protected permite que AlumnoControllerImpl use este mismo DAO
    protected DataGenerico<T> dao;
    /*
     * Codigo en desuso: el limite maximo de tamanio de pagina (100) se centralizo en PageRequest.MAX_SIZE.
     * private static final int MAX_PAGE_SIZE = 100;
     */




    public ControllerGenerico(D daoEspecifico) {
        this.dao = daoEspecifico;
    }

    /**
     * Ingresa una entidad y lanza un error en caso de que sea nul
     * @param entidad - Entidad de la clase Generica T
     * @throws IllegalArgumentException - En caso de que sea null se lanza.
     */
    public void validarEntidad(T entidad){
        if(entidad == null) {
            throw new IllegalArgumentException("Debe ingresar una entidad valida distinta de nulo");
        }
    }

    public T add(T entidad) {
        // Comportamiento por defecto: guardar sin hacer preguntas
        return dao.add(entidad);
    }


    public List<T> getAll() {
        return dao.getAll();
    }

    public T findOne(T entidad) {
        return dao.getById(entidad);
    }

    public void delete(T entidad) {
        dao.delete(entidad);
    }

    public T update(T entidad) {
        return dao.update(entidad);
    }

    public PaginaDTO<T> getAllPaginado(int page, int size) {
        return dao.getAllPaginado(new PageRequest(page,size));
    }
}
