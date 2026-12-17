package org.universidadJPA.controller;

import org.universidadJPA.data.DataCuota;
import org.universidadJPA.data.DataPago;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PagoController extends ControllerGenerico<Pago, DataPago> {
    DataCuota cuotaDao;

    public PagoController() {
        super(new DataPago());
        cuotaDao = new DataCuota();
    }

    @Override
    public Pago add(Pago p) {
        super.validarEntidad(p);

        if (p.getCuota() == null || p.getCuota().getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID de la cuota a pagar.");
        }
        if (p.getFormaPago() == null || p.getFormaPago().isBlank()) {
            throw new IllegalArgumentException("Debe detallarse una forma de pago.");
        }
        if (p.getImporte() == null || p.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El importe a pagar debe ser mayor a cero.");
        }

        if (p.getFecha() == null) {
            p.setFecha(LocalDate.now());
        } else if (p.getFecha().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha a registrar no puede ser posterior a la actual.");
        }

        // Asegura que siempre sea un alta nueva
        p.setId(null);

        return super.add(p);
    }

    public List<Pago> findByFiltros(String formaPago, LocalDate fechaDesde, LocalDate fechaHasta) {
        validarRangoFechas(fechaDesde, fechaHasta);
        return ((DataPago) dao).findByFiltros(formaPago, fechaDesde, fechaHasta);
    }

    public PaginaDTO<Pago> findByFiltrosPaginado(
            String formaPago,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        validarRangoFechas(fechaDesde, fechaHasta);
        return ((DataPago) dao).findByFiltrosPaginado(formaPago, fechaDesde, fechaHasta, paginacion);
    }

    private void validarRangoFechas(LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new IllegalArgumentException("La fechaDesde (" + fechaDesde + ") no puede ser posterior a fechaHasta (" + fechaHasta + ").");
        }
    }

    public List<Pago> getPagosByCuota(Cuota c) {
        if (c == null || c.getId() == null) {
            throw new IllegalArgumentException("La cuota debe contener un ID valido.");
        }
        return ((DataPago) dao).getByCuota(c);
    }
}
