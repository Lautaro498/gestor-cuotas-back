package org.universidadJPA.controller;

import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.Beca;

import java.math.BigDecimal;


public class BecaController extends ControllerGenerico<Beca, DataGenerico<Beca>> {
    public BecaController() {
        super(new DataGenerico<>(Beca.class));
    }

    @Override
    public Beca add(Beca beca) throws Exception {
        super.validarEntidad(beca);


        if (beca == null || beca.getDescuento() == null
                || beca.getDescuento().compareTo(BigDecimal.ZERO) <= 0
                || beca.getDescuento().compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("El Descuento tiene que ser un valor entre 0 y 100");
        }
        if (beca.getTipo() == null || beca.getTipo().isBlank()) {
            throw new IllegalArgumentException("El tipo de beca es obligatorio");
        }

        return super.add(beca);
    }
}
