package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ResumenCuotasDTO {

    @Expose
    private long totalCuotas;

    @Expose
    private long cuotasPagas;

    @Expose
    private BigDecimal totalEmitido;

    @Expose
    private BigDecimal totalBonificado;

    @Expose
    private BigDecimal totalRecaudado;

    @Expose
    private BigDecimal totalPendiente;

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

    public void setTotalCuotas(long totalCuotas) {
        this.totalCuotas = totalCuotas;
    }

    public long getCuotasPagas() {
        return cuotasPagas;
    }

    public void setCuotasPagas(long cuotasPagas) {
        this.cuotasPagas = cuotasPagas;
    }

    public BigDecimal getTotalEmitido() {
        return totalEmitido;
    }

    public void setTotalEmitido(BigDecimal totalEmitido) {
        this.totalEmitido = totalEmitido;
    }

    public BigDecimal getTotalBonificado() {
        return totalBonificado;
    }

    public void setTotalBonificado(BigDecimal totalBonificado) {
        this.totalBonificado = totalBonificado;
    }

    public BigDecimal getTotalRecaudado() {
        return totalRecaudado;
    }

    public void setTotalRecaudado(BigDecimal totalRecaudado) {
        this.totalRecaudado = totalRecaudado;
    }

    public BigDecimal getTotalPendiente() {
        return totalPendiente;
    }

    public void setTotalPendiente(BigDecimal totalPendiente) {
        this.totalPendiente = totalPendiente;
    }
}
