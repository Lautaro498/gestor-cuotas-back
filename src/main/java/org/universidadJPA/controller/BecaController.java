package org.universidadJPA.controller;

import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.Beca;


public class BecaController extends ControllerGenerico<Beca, DataGenerico<Beca>> {
    public BecaController() {
        super(new DataGenerico<>(Beca.class));
    }

    @Override
    public Beca add(Beca beca) throws Exception {
        if(!(beca.getDescuento() <= 100 && beca.getDescuento() > 0)) {
            throw new IllegalArgumentException("El Descuento tiene que ser un valor entre 0 y 100");
        }
        return super.add(beca);
    }
}
