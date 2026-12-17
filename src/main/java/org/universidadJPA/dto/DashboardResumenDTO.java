package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.AnioLectivo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class DashboardResumenDTO {

    @Expose
    private final int anioConsultado;

    @Expose
    private final int mesConsultado;

    @Expose
    private final AnioLectivo anioLectivoVigente;

    @Expose
    private final long alumnosActivos;

    @Expose
    private final long totalAlumnosRegistrados;

    @Expose
    private final int cursosAbiertos;

    @Expose
    private final long cuotasNoVencidasTotal;

    @Expose
    private final long cuotasNoVencidasPagas;

    @Expose
    private final double porcentajeCuotasNoVencidasPagas;

    @Expose
    private final BigDecimal importeVencidoPorCobrar;

    @Expose
    private final long cantidadCuotasVencidas;

    @Expose
    private final long cantidadAlumnosConMora;

    @Expose
    private final BigDecimal importeCobradoMes;

    @Expose
    private final long cantidadPagosMes;

    @Expose
    private final BigDecimal importeVenceMes;

    @Expose
    private final double porcentajeCobradoSobreVencimientoMes;

    @Expose
    private final int ciclosConEmisionPendiente;

    @Expose
    private final List<EmisionCuotasCicloDTO> emisionCuotasPorCiclo;

    public DashboardResumenDTO(
            int anioConsultado,
            int mesConsultado,
            AnioLectivo anioLectivoVigente,
            long alumnosActivos,
            long totalAlumnosRegistrados,
            int cursosAbiertos,
            long cuotasNoVencidasTotal,
            long cuotasNoVencidasPagas,
            double porcentajeCuotasNoVencidasPagas,
            BigDecimal importeVencidoPorCobrar,
            long cantidadCuotasVencidas,
            long cantidadAlumnosConMora,
            BigDecimal importeCobradoMes,
            long cantidadPagosMes,
            BigDecimal importeVenceMes,
            double porcentajeCobradoSobreVencimientoMes,
            int ciclosConEmisionPendiente,
            List<EmisionCuotasCicloDTO> emisionCuotasPorCiclo
    ) {
        this.anioConsultado = anioConsultado;
        this.mesConsultado = mesConsultado;
        this.anioLectivoVigente = anioLectivoVigente;
        this.alumnosActivos = alumnosActivos;
        this.totalAlumnosRegistrados = totalAlumnosRegistrados;
        this.cursosAbiertos = cursosAbiertos;
        this.cuotasNoVencidasTotal = cuotasNoVencidasTotal;
        this.cuotasNoVencidasPagas = cuotasNoVencidasPagas;
        this.porcentajeCuotasNoVencidasPagas = porcentajeCuotasNoVencidasPagas;
        this.importeVencidoPorCobrar = normalizarImporte(importeVencidoPorCobrar);
        this.cantidadCuotasVencidas = cantidadCuotasVencidas;
        this.cantidadAlumnosConMora = cantidadAlumnosConMora;
        this.importeCobradoMes = normalizarImporte(importeCobradoMes);
        this.cantidadPagosMes = cantidadPagosMes;
        this.importeVenceMes = normalizarImporte(importeVenceMes);
        this.porcentajeCobradoSobreVencimientoMes = porcentajeCobradoSobreVencimientoMes;
        this.ciclosConEmisionPendiente = ciclosConEmisionPendiente;
        this.emisionCuotasPorCiclo = emisionCuotasPorCiclo != null ? List.copyOf(emisionCuotasPorCiclo) : List.of();
    }

    private static BigDecimal normalizarImporte(BigDecimal valor) {
        return (valor != null ? valor : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    public int getAnioConsultado() {
        return anioConsultado;
    }

    public int getMesConsultado() {
        return mesConsultado;
    }

    public AnioLectivo getAnioLectivoVigente() {
        return anioLectivoVigente;
    }

    public long getAlumnosActivos() {
        return alumnosActivos;
    }

    public long getTotalAlumnosRegistrados() {
        return totalAlumnosRegistrados;
    }

    public int getCursosAbiertos() {
        return cursosAbiertos;
    }

    public long getCuotasNoVencidasTotal() {
        return cuotasNoVencidasTotal;
    }

    public long getCuotasNoVencidasPagas() {
        return cuotasNoVencidasPagas;
    }

    public double getPorcentajeCuotasNoVencidasPagas() {
        return porcentajeCuotasNoVencidasPagas;
    }

    public BigDecimal getImporteVencidoPorCobrar() {
        return importeVencidoPorCobrar;
    }

    public long getCantidadCuotasVencidas() {
        return cantidadCuotasVencidas;
    }

    public long getCantidadAlumnosConMora() {
        return cantidadAlumnosConMora;
    }

    public BigDecimal getImporteCobradoMes() {
        return importeCobradoMes;
    }

    public long getCantidadPagosMes() {
        return cantidadPagosMes;
    }

    public BigDecimal getImporteVenceMes() {
        return importeVenceMes;
    }

    public double getPorcentajeCobradoSobreVencimientoMes() {
        return porcentajeCobradoSobreVencimientoMes;
    }

    public int getCiclosConEmisionPendiente() {
        return ciclosConEmisionPendiente;
    }

    public List<EmisionCuotasCicloDTO> getEmisionCuotasPorCiclo() {
        return emisionCuotasPorCiclo;
    }
}
