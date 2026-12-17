package org.universidadJPA.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public enum EstadoCuota {
    PAGADA,
    PENDIENTE,
    VENCIDA,
    PARCIAL,
    IMPAGA;

    public static EstadoCuota fromParam(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El parametro 'estado' no puede estar vacio. Valores permitidos: PAGADA, PENDIENTE, VENCIDA, PARCIAL, IMPAGA."
            );
        }
        try {
            return EstadoCuota.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Estado de cuota invalido ('" + valor.trim() + "'). Valores permitidos: PAGADA, PENDIENTE, VENCIDA, PARCIAL, IMPAGA."
            );
        }
    }

    /**
     * Calcula el estado concreto derivado de una cuota (nunca devuelve IMPAGA).
     * Precedencia:
     * - PAGADA: pagoCompleto == true
     * - VENCIDA: pagoCompleto == false && vencimiento < hoy
     * - PARCIAL: pagoCompleto == false && vencimiento >= hoy && totalPagado > 0
     * - PENDIENTE: pagoCompleto == false && vencimiento >= hoy && totalPagado == 0
     */
    public static EstadoCuota calcularEstado(Boolean pagoCompleto, LocalDate vencimiento, BigDecimal totalPagado) {
        if (Boolean.TRUE.equals(pagoCompleto)) {
            return PAGADA;
        }
        LocalDate hoy = LocalDate.now();
        if (vencimiento != null && vencimiento.isBefore(hoy)) {
            return VENCIDA;
        }
        if (totalPagado != null && totalPagado.compareTo(BigDecimal.ZERO) > 0) {
            return PARCIAL;
        }
        return PENDIENTE;
    }
}
