package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ResumenCuotasAlumnoDTO {

    @Expose
    private long totalCuotas;

    @Expose
    private long cuotasPagas;

    @Expose
    private long cuotasImpagas;

    @Expose
    private long cuotasVencidas;

    @Expose
    private BigDecimal totalAbonado;

    @Expose
    private BigDecimal saldoTotalDeudor;

    public ResumenCuotasAlumnoDTO() {
        this(0L, 0L, 0L, 0L, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public ResumenCuotasAlumnoDTO(
            long totalCuotas,
            long cuotasPagas,
            long cuotasImpagas,
            long cuotasVencidas,
            BigDecimal totalAbonado,
            BigDecimal saldoTotalDeudor
    ) {
        this.totalCuotas = totalCuotas;
        this.cuotasPagas = cuotasPagas;
        this.cuotasImpagas = cuotasImpagas;
        this.cuotasVencidas = cuotasVencidas;
        this.totalAbonado = (totalAbonado != null ? totalAbonado : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        this.saldoTotalDeudor = (saldoTotalDeudor != null ? saldoTotalDeudor : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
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

    public long getCuotasImpagas() {
        return cuotasImpagas;
    }

    public void setCuotasImpagas(long cuotasImpagas) {
        this.cuotasImpagas = cuotasImpagas;
    }

    public long getCuotasVencidas() {
        return cuotasVencidas;
    }

    public void setCuotasVencidas(long cuotasVencidas) {
        this.cuotasVencidas = cuotasVencidas;
    }

    public BigDecimal getTotalAbonado() {
        return totalAbonado;
    }

    public void setTotalAbonado(BigDecimal totalAbonado) {
        this.totalAbonado = totalAbonado;
    }

    public BigDecimal getSaldoTotalDeudor() {
        return saldoTotalDeudor;
    }

    public void setSaldoTotalDeudor(BigDecimal saldoTotalDeudor) {
        this.saldoTotalDeudor = saldoTotalDeudor;
    }
}
