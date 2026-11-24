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

        public PagoItemDTO(Pago pago) {
            this.id = pago.getId();
            this.fecha = pago.getFecha();
            this.formaPago = pago.getFormaPago();
            this.importe = pago.getImporte();
        }
    }

