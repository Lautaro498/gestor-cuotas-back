package org.universidadJPA.controller;

import org.universidadJPA.data.DataPago;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Pago;

import java.util.List;
import java.util.Set;

public class PagoController extends ControllerGenerico<Pago, DataPago> {
    public PagoController() {
        super(new DataPago());
    }
    public List<Pago> getPagosByCuota(Cuota c) {
        List<Pago> pagos =  ((DataPago) dao).getByCuota(c);
        return pagos;
    }
}
