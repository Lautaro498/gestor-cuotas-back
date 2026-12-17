package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ResumenCuotasDTO {

    @Expose
    private final long totalCuotas;

    @Expose
    private final long cuotasPagas;

    @Expose
    private final BigDecimal totalEmitido;

    @Expose
    private final BigDecimal totalBonificado;

    @Expose
    private final BigDecimal totalRecaudado;

    @Expose
    private final BigDecimal totalPendiente;

    public ResumenCuotasDTO() {
        this(0L, 0L, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public ResumenCuotasDTO(
            long totalCuotas,
            long cuotasPagas,
            BigDecimal totalEmitido,
            BigDecimal totalBonificado,
            BigDecimal totalRecaudado,
            BigDecimal totalPendiente
    ) {
        this.totalCuotas = totalCuotas;
        this.cuotasPagas = cuotasPagas;
        this.totalEmitido = (totalEmitido != null ? totalEmitido : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        this.totalBonificado = (totalBonificado != null ? totalBonificado : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        this.totalRecaudado = (totalRecaudado != null ? totalRecaudado : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        this.totalPendiente = (totalPendiente != null ? totalPendiente : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public long getTotalCuotas() {
        return totalCuotas;
    }

    public long getCuotasPagas() {
        return cuotasPagas;
    }

    public BigDecimal getTotalEmitido() {
        return totalEmitido;
    }

    public BigDecimal getTotalBonificado() {
        return totalBonificado;
    }

    public BigDecimal getTotalRecaudado() {
        return totalRecaudado;
    }

    public BigDecimal getTotalPendiente() {
        return totalPendiente;
    }
}
