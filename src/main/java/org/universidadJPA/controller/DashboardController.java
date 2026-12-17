package org.universidadJPA.controller;

import org.universidadJPA.data.DataDashboard;
import org.universidadJPA.dto.DashboardResumenDTO;
import org.universidadJPA.dto.EmisionCuotasCicloDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Capa de negocio para el Dashboard administrativo.
 * Valida parametros de consulta, delega las agregaciones a DataDashboard
 * y calcula porcentajes y estados de emision sin divisiones por cero ni NPE.
 */
public class DashboardController {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final int ANIO_MIN = 1;
    private static final int ANIO_MAX = 9999;

    private final DataDashboard dataDashboard;

    public DashboardController() {
        this(new DataDashboard());
    }

    public DashboardController(DataDashboard dataDashboard) {
        this.dataDashboard = dataDashboard;
    }

    public DashboardResumenDTO obtenerResumen(Integer anio, Integer mes) {
        return obtenerResumen(anio, mes, LocalDate.now());
    }

    public DashboardResumenDTO obtenerResumen(Integer anio, Integer mes, LocalDate fechaReferencia) {
        LocalDate hoy = (fechaReferencia != null) ? fechaReferencia : LocalDate.now();

        int anioConsultado = (anio != null) ? anio : hoy.getYear();
        int mesConsultado = (mes != null) ? mes : hoy.getMonthValue();

        validarPeriodo(anioConsultado, mesConsultado);

        DataDashboard.DashboardMetricasRaw raw = dataDashboard.obtenerMetricas(hoy, anioConsultado, mesConsultado);

        double porcentajeCuotasNoVencidasPagas = calcularPorcentaje(
                raw.cuotasNoVencidasPagas(),
                raw.cuotasNoVencidasTotal()
        );

        BigDecimal importeVencidoPorCobrar = safeBigDecimal(raw.importeTotalVencidas())
                .subtract(safeBigDecimal(raw.importePagadoEnVencidas()))
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal importeCobradoMes = safeBigDecimal(raw.importeCobradoMes());
        BigDecimal importeVenceMes = safeBigDecimal(raw.importeVenceMes());

        double porcentajeCobradoSobreVencimientoMes = calcularPorcentaje(importeCobradoMes, importeVenceMes);

        List<EmisionCuotasCicloDTO> emisionPorCiclo = new ArrayList<>();
        int ciclosConEmisionPendiente = 0;

        if (raw.ciclosEmision() != null) {
            for (DataDashboard.CicloEmisionRaw ciclo : raw.ciclosEmision()) {
                EmisionCuotasCicloDTO dto = new EmisionCuotasCicloDTO(
                        ciclo.cicloLectivoId(),
                        ciclo.anio(),
                        ciclo.nivel(),
                        ciclo.division(),
                        ciclo.preceptor(),
                        ciclo.alumnosActivos(),
                        ciclo.cuotasGeneradasMes(),
                        ciclo.ultimoMesGenerado()
                );
                if (dto.getEstadoEmision().esPendienteOParcial()) {
                    ciclosConEmisionPendiente++;
                }
                emisionPorCiclo.add(dto);
            }
        }

        int cursosAbiertos = emisionPorCiclo.size();

        return new DashboardResumenDTO(
                anioConsultado,
                mesConsultado,
                raw.anioLectivoReferencia(),
                raw.alumnosActivos(),
                raw.totalAlumnosRegistrados(),
                cursosAbiertos,
                raw.cuotasNoVencidasTotal(),
                raw.cuotasNoVencidasPagas(),
                porcentajeCuotasNoVencidasPagas,
                importeVencidoPorCobrar,
                raw.cantidadCuotasVencidas(),
                raw.cantidadAlumnosConMora(),
                importeCobradoMes,
                raw.cantidadPagosMes(),
                importeVenceMes,
                porcentajeCobradoSobreVencimientoMes,
                ciclosConEmisionPendiente,
                emisionPorCiclo
        );
    }

    private static void validarPeriodo(int anio, int mes) {
        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException("El parametro 'mes' debe estar comprendido entre 1 y 12.");
        }
        if (anio < ANIO_MIN || anio > ANIO_MAX) {
            throw new IllegalArgumentException("El parametro 'anio' debe ser un numero entero positivo valido.");
        }
    }

    private static double calcularPorcentaje(long numerador, long denominador) {
        if (denominador <= 0L) {
            return 0.0;
        }
        return BigDecimal.valueOf(numerador)
                .multiply(CIEN)
                .divide(BigDecimal.valueOf(denominador), 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static double calcularPorcentaje(BigDecimal numerador, BigDecimal denominador) {
        if (denominador == null || denominador.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        BigDecimal num = (numerador != null) ? numerador : BigDecimal.ZERO;
        return num.multiply(CIEN)
                .divide(denominador, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static BigDecimal safeBigDecimal(BigDecimal valor) {
        return (valor != null ? valor : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
