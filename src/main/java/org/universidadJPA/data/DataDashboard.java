package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.exceptions.AppException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO de solo lectura para metricas agregadas del Dashboard administrativo.
 * Ejecuta unicamente consultas JPQL de agregacion/proyeccion en un unico EntityManager
 * sin cargar colecciones completas de entidades en memoria.
 */
public class DataDashboard {

    public record CicloEmisionRaw(
            Integer cicloLectivoId,
            Integer anio,
            Integer nivel,
            Integer division,
            String preceptor,
            long alumnosActivos,
            long cuotasGeneradasMes,
            Integer ultimoMesGenerado
    ) {
    }

    public record DashboardMetricasRaw(
            AnioLectivo anioLectivoReferencia,
            long alumnosActivos,
            long totalAlumnosRegistrados,
            long cuotasNoVencidasTotal,
            long cuotasNoVencidasPagas,
            long cantidadCuotasVencidas,
            long cantidadAlumnosConMora,
            BigDecimal importeTotalVencidas,
            BigDecimal importePagadoEnVencidas,
            BigDecimal importeCobradoMes,
            long cantidadPagosMes,
            BigDecimal importeVenceMes,
            List<CicloEmisionRaw> ciclosEmision
    ) {
    }

    public DashboardMetricasRaw obtenerMetricas(LocalDate hoy, int anioConsultado, int mesConsultado) {
        if (hoy == null) {
            throw new IllegalArgumentException("La fecha de referencia no puede ser nula.");
        }

        YearMonth periodo = YearMonth.of(anioConsultado, mesConsultado);
        LocalDate inicioMes = periodo.atDay(1);
        LocalDate finMes = periodo.atEndOfMonth();

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            // 1. Anio lectivo de referencia (vigente hoy -> anio consultado -> mas reciente -> null)
            AnioLectivo anioLectivoRef = buscarAnioLectivoReferencia(em, hoy, anioConsultado);
            Integer anioLectivoRefId = (anioLectivoRef != null) ? anioLectivoRef.getId() : null;

            // 2. Total de alumnos registrados y alumnos activos del anio lectivo de referencia
            long totalAlumnosRegistrados = toLong(
                    em.createQuery("SELECT COUNT(a) FROM Alumno a", Long.class).getSingleResult()
            );

            long alumnosActivos = 0L;
            if (anioLectivoRefId != null) {
                alumnosActivos = toLong(
                        em.createQuery(
                                        "SELECT COUNT(DISTINCT i.alumno.dni) " +
                                        "FROM Inscripcion i " +
                                        "WHERE i.activo = TRUE AND i.cicloLectivo.anioLectivo.id = :anioLectivoId",
                                        Long.class
                                )
                                .setParameter("anioLectivoId", anioLectivoRefId)
                                .getSingleResult()
                );
            }

            // 3. Cuotas no vencidas (vencimiento >= hoy)
            Object[] filaNoVencidas = em.createQuery(
                            "SELECT " +
                            "COUNT(c), " +
                            "COALESCE(SUM(CASE WHEN c.pagoCompleto = TRUE THEN 1L ELSE 0L END), 0L) " +
                            "FROM Cuota c " +
                            "WHERE c.vencimiento >= :hoy",
                            Object[].class
                    )
                    .setParameter("hoy", hoy)
                    .getSingleResult();

            long cuotasNoVencidasTotal = toLong(filaNoVencidas[0]);
            long cuotasNoVencidasPagas = toLong(filaNoVencidas[1]);

            // 4. Mora / cuotas vencidas impagas (pagoCompleto = false y vencimiento < hoy)
            Object[] filaVencidas = em.createQuery(
                            "SELECT " +
                            "COUNT(c), " +
                            "COUNT(DISTINCT c.inscripcion.alumno.dni), " +
                            "COALESCE(SUM(c.importe), :cero) " +
                            "FROM Cuota c " +
                            "WHERE c.pagoCompleto = FALSE AND c.vencimiento < :hoy",
                            Object[].class
                    )
                    .setParameter("cero", BigDecimal.ZERO)
                    .setParameter("hoy", hoy)
                    .getSingleResult();

            long cantidadCuotasVencidas = toLong(filaVencidas[0]);
            long cantidadAlumnosConMora = toLong(filaVencidas[1]);
            BigDecimal importeTotalVencidas = toBigDecimal(filaVencidas[2]);

            BigDecimal importePagadoEnVencidas = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            if (cantidadCuotasVencidas > 0) {
                Object pagadoRaw = em.createQuery(
                                "SELECT COALESCE(SUM(p.importe), :cero) " +
                                "FROM Pago p " +
                                "WHERE p.cuota.pagoCompleto = FALSE AND p.cuota.vencimiento < :hoy",
                                Object.class
                        )
                        .setParameter("cero", BigDecimal.ZERO)
                        .setParameter("hoy", hoy)
                        .getSingleResult();
                importePagadoEnVencidas = toBigDecimal(pagadoRaw);
            }

            // 5. Recaudacion real y vencimientos del mes consultado (inicioMes..finMes)
            Object[] filaPagosMes = em.createQuery(
                            "SELECT COALESCE(SUM(p.importe), :cero), COUNT(p) " +
                            "FROM Pago p " +
                            "WHERE p.fecha >= :inicioMes AND p.fecha <= :finMes",
                            Object[].class
                    )
                    .setParameter("cero", BigDecimal.ZERO)
                    .setParameter("inicioMes", inicioMes)
                    .setParameter("finMes", finMes)
                    .getSingleResult();

            BigDecimal importeCobradoMes = toBigDecimal(filaPagosMes[0]);
            long cantidadPagosMes = toLong(filaPagosMes[1]);

            Object venceMesRaw = em.createQuery(
                            "SELECT COALESCE(SUM(c.importe), :cero) " +
                            "FROM Cuota c " +
                            "WHERE c.vencimiento >= :inicioMes AND c.vencimiento <= :finMes",
                            Object.class
                    )
                    .setParameter("cero", BigDecimal.ZERO)
                    .setParameter("inicioMes", inicioMes)
                    .setParameter("finMes", finMes)
                    .getSingleResult();

            BigDecimal importeVenceMes = toBigDecimal(venceMesRaw);

            // 6. Estado de emision de cuotas por ciclo abierto del anio lectivo de referencia
            List<CicloEmisionRaw> ciclosEmision = (anioLectivoRefId != null)
                    ? obtenerEmisionPorCiclo(em, anioLectivoRefId, mesConsultado)
                    : List.of();

            return new DashboardMetricasRaw(
                    anioLectivoRef,
                    alumnosActivos,
                    totalAlumnosRegistrados,
                    cuotasNoVencidasTotal,
                    cuotasNoVencidasPagas,
                    cantidadCuotasVencidas,
                    cantidadAlumnosConMora,
                    importeTotalVencidas,
                    importePagadoEnVencidas,
                    importeCobradoMes,
                    cantidadPagosMes,
                    importeVenceMes,
                    ciclosEmision
            );
        } catch (IllegalArgumentException | AppException e) {
            throw e;
        } catch (Exception e) {
            throw new AppException("Error al calcular el resumen del dashboard", e);
        }
    }

    private AnioLectivo buscarAnioLectivoReferencia(EntityManager em, LocalDate hoy, int anioConsultado) {
        List<AnioLectivo> vigentes = em.createQuery(
                        "SELECT al FROM AnioLectivo al " +
                        "WHERE al.fechaInicio <= :hoy AND al.fechaFin >= :hoy " +
                        "ORDER BY al.anio DESC, al.id DESC",
                        AnioLectivo.class
                )
                .setParameter("hoy", hoy)
                .setMaxResults(1)
                .getResultList();
        if (!vigentes.isEmpty()) {
            return vigentes.getFirst();
        }

        List<AnioLectivo> porAnio = em.createQuery(
                        "SELECT al FROM AnioLectivo al " +
                        "WHERE al.anio = :anio " +
                        "ORDER BY al.id DESC",
                        AnioLectivo.class
                )
                .setParameter("anio", anioConsultado)
                .setMaxResults(1)
                .getResultList();
        if (!porAnio.isEmpty()) {
            return porAnio.getFirst();
        }

        List<AnioLectivo> masReciente = em.createQuery(
                        "SELECT al FROM AnioLectivo al " +
                        "ORDER BY al.anio DESC, al.id DESC",
                        AnioLectivo.class
                )
                .setMaxResults(1)
                .getResultList();
        return masReciente.isEmpty() ? null : masReciente.getFirst();
    }

    private List<CicloEmisionRaw> obtenerEmisionPorCiclo(EntityManager em, Integer anioLectivoId, int mesConsultado) {
        List<Object[]> filasCiclos = em.createQuery(
                        "SELECT cl.id, al.anio, cur.nivel, cur.division, cl.preceptor " +
                        "FROM CicloLectivo cl " +
                        "JOIN cl.anioLectivo al " +
                        "JOIN cl.curso cur " +
                        "WHERE al.id = :anioLectivoId " +
                        "ORDER BY cur.nivel ASC, cur.division ASC, cl.id ASC",
                        Object[].class
                )
                .setParameter("anioLectivoId", anioLectivoId)
                .getResultList();

        if (filasCiclos.isEmpty()) {
            return List.of();
        }

        // Activos por ciclo
        Map<Integer, Long> activosPorCiclo = new LinkedHashMap<>();
        List<Object[]> filasActivos = em.createQuery(
                        "SELECT i.cicloLectivo.id, COUNT(DISTINCT i.alumno.dni) " +
                        "FROM Inscripcion i " +
                        "WHERE i.activo = TRUE AND i.cicloLectivo.anioLectivo.id = :anioLectivoId " +
                        "GROUP BY i.cicloLectivo.id",
                        Object[].class
                )
                .setParameter("anioLectivoId", anioLectivoId)
                .getResultList();
        for (Object[] fila : filasActivos) {
            activosPorCiclo.put(toInteger(fila[0]), toLong(fila[1]));
        }

        // Alumnos actualmente inscriptos activos en el ciclo que ya poseen cuota para el mes en el anio lectivo
        Map<Integer, Long> generadasPorCiclo = new LinkedHashMap<>();
        List<Object[]> filasGeneradas = em.createQuery(
                        "SELECT i.cicloLectivo.id, COUNT(DISTINCT i.alumno.dni) " +
                        "FROM Inscripcion i " +
                        "WHERE i.activo = TRUE " +
                        "AND i.cicloLectivo.anioLectivo.id = :anioLectivoId " +
                        "AND EXISTS (" +
                        "    SELECT c.id FROM Cuota c " +
                        "    WHERE c.inscripcion.alumno.dni = i.alumno.dni " +
                        "    AND c.inscripcion.cicloLectivo.anioLectivo.id = :anioLectivoId " +
                        "    AND c.mes = :mes" +
                        ") " +
                        "GROUP BY i.cicloLectivo.id",
                        Object[].class
                )
                .setParameter("anioLectivoId", anioLectivoId)
                .setParameter("mes", mesConsultado)
                .getResultList();
        for (Object[] fila : filasGeneradas) {
            generadasPorCiclo.put(toInteger(fila[0]), toLong(fila[1]));
        }

        // Ultimo mes generado por ciclo en el anio lectivo
        Map<Integer, Integer> ultimoMesPorCiclo = new LinkedHashMap<>();
        List<Object[]> filasUltimoMes = em.createQuery(
                        "SELECT c.inscripcion.cicloLectivo.id, MAX(c.mes) " +
                        "FROM Cuota c " +
                        "WHERE c.inscripcion.cicloLectivo.anioLectivo.id = :anioLectivoId " +
                        "GROUP BY c.inscripcion.cicloLectivo.id",
                        Object[].class
                )
                .setParameter("anioLectivoId", anioLectivoId)
                .getResultList();
        for (Object[] fila : filasUltimoMes) {
            ultimoMesPorCiclo.put(toInteger(fila[0]), toInteger(fila[1]));
        }

        List<CicloEmisionRaw> resultado = new ArrayList<>(filasCiclos.size());
        for (Object[] fila : filasCiclos) {
            Integer cicloId = toInteger(fila[0]);
            Integer anio = toInteger(fila[1]);
            Integer nivel = toInteger(fila[2]);
            Integer division = toInteger(fila[3]);
            String preceptor = (String) fila[4];

            long activos = activosPorCiclo.getOrDefault(cicloId, 0L);
            long generadas = generadasPorCiclo.getOrDefault(cicloId, 0L);
            Integer ultimoMes = ultimoMesPorCiclo.get(cicloId);

            resultado.add(new CicloEmisionRaw(
                    cicloId,
                    anio,
                    nivel,
                    division,
                    preceptor,
                    activos,
                    generadas,
                    ultimoMes
            ));
        }
        return resultado;
    }

    private static long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private static Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        return Integer.valueOf(value.toString());
    }

    private static BigDecimal toBigDecimal(Object value) {
        return switch (value) {
            case null -> BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            case BigDecimal bd -> bd.setScale(2, RoundingMode.HALF_UP);
            case Number n -> BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
            default -> new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
        };
    }
}
