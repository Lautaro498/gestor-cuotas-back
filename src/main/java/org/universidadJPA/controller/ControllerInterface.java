package org.universidadJPA.controller;

import org.universidadJPA.entities.EntityInterface;

import java.util.List;

public interface ControllerInterface<T extends EntityInterface> {
    T add(T entidad);

    List<T> getAll();

    T findOne(T entidad);

    void delete(T entidad);

    T update(T entidad);

}
