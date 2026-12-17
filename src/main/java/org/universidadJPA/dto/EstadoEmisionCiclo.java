package org.universidadJPA.dto;

public enum EstadoEmisionCiclo {
    SIN_ALUMNOS,
    COMPLETO,
    PARCIAL,
    PENDIENTE;

    /**
     * Determina el estado de emision de cuotas de un ciclo lectivo para un mes dado:
     * - SIN_ALUMNOS: alumnosActivos <= 0
     * - PENDIENTE: alumnosActivos > 0 && cuotasGeneradasMes <= 0
     * - COMPLETO: alumnosActivos > 0 && alumnosSinCuotaMes == 0
     * - PARCIAL: cuotasGeneradasMes > 0 && alumnosSinCuotaMes > 0
     */
    public static EstadoEmisionCiclo calcularEstado(long alumnosActivos, long cuotasGeneradasMes) {
        if (alumnosActivos <= 0) {
            return SIN_ALUMNOS;
        }
        long generadas = Math.max(0L, cuotasGeneradasMes);
        long sinCuota = Math.max(0L, alumnosActivos - generadas);
        if (sinCuota == 0) {
            return COMPLETO;
        }
        if (generadas > 0) {
            return PARCIAL;
        }
        return PENDIENTE;
    }

    public boolean esPendienteOParcial() {
        return this == PENDIENTE || this == PARCIAL;
    }
}
