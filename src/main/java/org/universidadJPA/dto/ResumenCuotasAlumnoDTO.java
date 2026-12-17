package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ResumenCuotasAlumnoDTO {

    @Expose
    private final long totalCuotas;

    @Expose
    private final long cuotasPagas;

    @Expose
    private final long cuotasImpagas;

    @Expose
    private final long cuotasVencidas;

    @Expose
    private final BigDecimal totalAbonado;

    @Expose
    private final BigDecimal saldoTotalDeudor;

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

    public long getCuotasPagas() {
        return cuotasPagas;
    }

    public long getCuotasImpagas() {
        return cuotasImpagas;
    }

    public long getCuotasVencidas() {
        return cuotasVencidas;
    }

    public BigDecimal getTotalAbonado() {
        return totalAbonado;
    }

    public BigDecimal getSaldoTotalDeudor() {
        return saldoTotalDeudor;
    }
}
