package org.universidadJPA.controller;

import org.universidadJPA.entities.EntityInterface;

import java.util.List;

public interface ControllerInterface<T extends EntityInterface> {
    T add(T entidad) throws Exception;

    List<T> getAll() throws Exception;

    T findOne(T entidad) throws Exception;

    void delete(T entidad) throws Exception;

    T update(T entidad) throws Exception;

}
