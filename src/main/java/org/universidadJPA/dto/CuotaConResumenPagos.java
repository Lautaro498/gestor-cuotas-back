package org.universidadJPA.dto;

import org.universidadJPA.entities.Cuota;

import java.math.BigDecimal;

/**
 * Proyeccion interna liviana que combina una entidad Cuota (sin coleccion pagos cargada)
 * con los agregados de pagos (totalPagado y cantidadPagos) obtenidos via SUM/COUNT en SQL.
 */
public record CuotaConResumenPagos(Cuota cuota, BigDecimal totalPagado, int cantidadPagos) {
}
