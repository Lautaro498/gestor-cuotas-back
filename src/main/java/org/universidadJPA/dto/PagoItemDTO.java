package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PagoItemDTO {

    @Expose
    private Integer id;

    @Expose
    private LocalDate fecha;

    @Expose
    private String formaPago;

    @Expose
    private BigDecimal importe;

    public PagoItemDTO() {
    }

    public PagoItemDTO(Pago pago) {
        if (pago == null) {
            return;
        }
        this.id = pago.getId();
        this.fecha = pago.getFecha();
        this.formaPago = pago.getFormaPago();
        this.importe = pago.getImporte();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public String getFormaPago() {
        return formaPago;
    }

    public void setFormaPago(String formaPago) {
        this.formaPago = formaPago;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }
}

