package org.universidadJPA.dto;

public enum EstadoCuota {
    PAGADA,
    PENDIENTE,
    VENCIDA,
    PARCIAL;

    public static EstadoCuota fromParam(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El parametro 'estado' no puede estar vacio. Valores permitidos: PAGADA, PENDIENTE, VENCIDA, PARCIAL."
            );
        }
        try {
            return EstadoCuota.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Estado de cuota invalido ('" + valor.trim() + "'). Valores permitidos: PAGADA, PENDIENTE, VENCIDA, PARCIAL."
            );
        }
    }
}
