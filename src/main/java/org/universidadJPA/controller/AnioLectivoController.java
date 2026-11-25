package org.universidadJPA.controller;

import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.AnioLectivo;

public class AnioLectivoController extends ControllerGenerico<AnioLectivo, DataGenerico<AnioLectivo>> {
    public AnioLectivoController() {
        super(new DataGenerico<>(AnioLectivo.class));
    }

    @Override
    public AnioLectivo add(AnioLectivo al) throws Exception {
        super.validarEntidad(al);
        if(al.getFechaInicio() == null || al.getFechaFin() == null) {
            throw new IllegalArgumentException("Debe incluirse la fecha de inicio y fin del año lectivo");
        }
        if(al.getFechaInicio().isAfter(al.getFechaFin())) {
            throw new IllegalArgumentException("La fecha de Inicio no puede ser posterior a la fecha de fin");
        }
        return super.add(al);
    }
}
