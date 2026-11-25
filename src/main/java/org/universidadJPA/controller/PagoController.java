package org.universidadJPA.controller;

import org.universidadJPA.data.DataCuota;
import org.universidadJPA.data.DataPago;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class PagoController extends ControllerGenerico<Pago, DataPago> {
    DataCuota cuotaDao;
    public PagoController() {
        super(new DataPago());
        cuotaDao = new DataCuota();
    }

    @Override
    public Pago add(Pago p) throws Exception {
        super.validarEntidad(p);
        if(p.getFormaPago() == null || p.getFormaPago().isBlank()) {
            throw new IllegalArgumentException("Debe detallarse una forma de pago");
        }

        Cuota cuota = cuotaDao.getById(p.getCuota());
        if(cuota == null) {
            throw new IllegalArgumentException("La cuota es inexistente");
        }
        if(p.getImporte() == null && p.getImporte().compareTo(new BigDecimal(0)) <= 0) {
            throw new IllegalArgumentException("El importe a pagar debe ser mayor a cero");
        }
        if(p.getFecha() == null) {
            p.setFecha(LocalDate.now());
        } else {
            if(p.getFecha().isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("La fecha a registrar no puede ser posterior a la actual");
            }
        }

        return super.add(p);
    }

    public List<Pago> getPagosByCuota(Cuota c) {
        if(c==null) {
            throw new IllegalArgumentException("La cuota no puede ser nula");
        }
        return  ((DataPago) dao).getByCuota(c);

    }
}
