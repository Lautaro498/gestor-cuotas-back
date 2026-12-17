package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.CuotaConResumenPagos;
import org.universidadJPA.dto.EstadoCuota;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.ResumenCuotasAlumnoDTO;
import org.universidadJPA.dto.ResumenCuotasDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataCuota extends DataGenerico<Cuota> {

    /**
     * Consulta de listado optimizada: hidrata solo relaciones @ManyToOne sin cargar c.pagos (LAZY).
     * Permite aplicar OFFSET/LIMIT directamente en SQL sin HHH90003004 ni N+1.
     */
    private static final String SELECT_LISTADO =
            "SELECT c FROM Cuota c " +
            "JOIN FETCH c.inscripcion i " +
            "JOIN FETCH i.alumno a " +
            "JOIN FETCH i.cicloLectivo cl " +
            "JOIN FETCH cl.anioLectivo al " +
            "JOIN FETCH cl.curso cur " +
            "LEFT JOIN FETCH c.becaAlumno ba " +
            "LEFT JOIN FETCH ba.beca b";

    /**
     * Consulta de detalle puntual (GET /api/cuotas/{id} y PUT /api/cuotas): incluye c.pagos.
     */
    private static final String SELECT_DETALLE =
            "SELECT DISTINCT c FROM Cuota c " +
            "JOIN FETCH c.inscripcion i " +
            "JOIN FETCH i.alumno a " +
            "JOIN FETCH i.cicloLectivo cl " +
            "JOIN FETCH cl.anioLectivo al " +
            "JOIN FETCH cl.curso cur " +
            "LEFT JOIN FETCH c.becaAlumno ba " +
            "LEFT JOIN FETCH ba.beca b " +
            "LEFT JOIN FETCH c.pagos p";

    private static final String ORDER_GLOBAL =
            "c.inscripcion.cicloLectivo.anioLectivo.anio DESC, c.mes DESC, c.id DESC";

    private static final String ORDER_POR_ALUMNO =
            "c.vencimiento DESC, c.id DESC";

    public DataCuota() {
        super(Cuota.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.inscripcion.cicloLectivo.anioLectivo.anio DESC, e.mes DESC, e.id DESC";
    }

    @Override
    public List<Cuota> getAll() {
        return buscar(null, null, null, null);
    }

    @Override
    public PaginaDTO<Cuota> getAllPaginado(PageRequest paginacion) {
        return buscarPaginado(null, null, null, null, paginacion);
    }

    @Override
    public Cuota getById(Cuota entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para realizar la busqueda.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            List<Cuota> resultados = em.createQuery(
                            SELECT_DETALLE + " WHERE c.id = :id",
                            Cuota.class
                    )
                    .setParameter("id", entidad.getId())
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al obtener Cuota por ID");
        }
    }

    /**
     * Genera a partir de un listado de cuotas todas las que se incluyen en el listado. La cuota ya debe tener
     * verificada su aplicacion de Becas.
     * @param cuotasList - Debe contener populada la Inscripcion
     * @return List<Cuota> - Listado de Cuotas guardadas.
     */
    public List<Cuota> generarCuotasDesdeListado(List<Cuota> cuotasList) {
        if (cuotasList == null || cuotasList.isEmpty()) {
            throw new IllegalArgumentException("El listado de cuotas no puede estar vacio.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {
            em.getTransaction().begin();
            for (int i = 0; i < cuotasList.size(); i++) {
                Cuota c = cuotasList.get(i);
                if (c == null || c.getInscripcion() == null || c.getInscripcion().getId() == null) {
                    throw new IllegalArgumentException("La cuota debe contener una inscripcion con ID.");
                }
                em.persist(c);

                // Libera memoria del Persistence Context en lotes grandes
                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }
            }

            em.getTransaction().commit();
            logger.info("TX COMMIT [GENERAR_CUOTAS] cantidad={}", cuotasList.size());
            return cuotasList;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                logger.warn("TX ROLLBACK [GENERAR_CUOTAS] cantidad={} motivo={}", cuotasList.size(), e.getMessage());
            }
            if ("23505".equals(extraerSqlState(e))) {
                throw new ReglaNegocioException(
                        "Ya existen cuotas generadas para alguno de los alumnos en el rango de meses indicado.", e);
            }
            throw traducirErrorPersistencia(e, "Error al guardar el lote de cuotas");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    /**
     * Listado liviano de cuotas sin cargar c.pagos + agregacion SUM/COUNT en una unica query adicional.
     */
    public List<CuotaConResumenPagos> buscarConResumen(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado
    ) {
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(alumnoDni, cicloId, mes, estado, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        String orderBy = (alumnoDni != null) ? ORDER_POR_ALUMNO : ORDER_GLOBAL;

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Cuota> query = em.createQuery(
                    SELECT_LISTADO + where + " ORDER BY " + orderBy,
                    Cuota.class
            );
            params.forEach(query::setParameter);
            List<Cuota> cuotas = query.getResultList();
            return combinarConResumenPagos(em, cuotas);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar cuotas");
        }
    }

    /**
     * Listado paginado SQL directo sin JOIN FETCH de coleccion + 1 query agregada SUM/COUNT sobre los IDs de la pagina.
     */
    public PaginaDTO<CuotaConResumenPagos> buscarConResumenPaginado(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }

        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(alumnoDni, cicloId, mes, estado, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        String orderBy = (alumnoDni != null) ? ORDER_POR_ALUMNO : ORDER_GLOBAL;

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Long> countQuery = em.createQuery(
                    "SELECT COUNT(c) FROM Cuota c" + where,
                    Long.class
            );
            params.forEach(countQuery::setParameter);
            Long total = countQuery.getSingleResult();
            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }

            TypedQuery<Cuota> dataQuery = em.createQuery(
                    SELECT_LISTADO + where + " ORDER BY " + orderBy,
                    Cuota.class
            );
            params.forEach(dataQuery::setParameter);
            List<Cuota> cuotas = dataQuery
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            List<CuotaConResumenPagos> items = combinarConResumenPagos(em, cuotas);
            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar cuotas paginadas");
        }
    }

    private List<CuotaConResumenPagos> combinarConResumenPagos(EntityManager em, List<Cuota> cuotas) {
        if (cuotas == null || cuotas.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = cuotas.stream().map(Cuota::getId).toList();
        List<Object[]> filas = em.createQuery(
                        "SELECT p.cuota.id, COALESCE(SUM(p.importe), :cero), COUNT(p.id) " +
                        "FROM Pago p WHERE p.cuota.id IN :cuotaIds GROUP BY p.cuota.id",
                        Object[].class
                )
                .setParameter("cero", BigDecimal.ZERO)
                .setParameter("cuotaIds", ids)
                .getResultList();

        Map<Integer, BigDecimal> totalPorCuota = new LinkedHashMap<>();
        Map<Integer, Integer> cantidadPorCuota = new LinkedHashMap<>();
        for (Object[] fila : filas) {
            Integer cuotaId = (Integer) fila[0];
            totalPorCuota.put(cuotaId, toBigDecimal(fila[1]));
            cantidadPorCuota.put(cuotaId, (int) toLong(fila[2]));
        }

        List<CuotaConResumenPagos> resultado = new ArrayList<>(cuotas.size());
        for (Cuota cuota : cuotas) {
            BigDecimal totalPagado = totalPorCuota.getOrDefault(cuota.getId(), BigDecimal.ZERO);
            int cantidadPagos = cantidadPorCuota.getOrDefault(cuota.getId(), 0);
            resultado.add(new CuotaConResumenPagos(cuota, totalPagado, cantidadPagos));
        }
        return resultado;
    }

    /**
     * Calcula resumen agregado de cuotas del alumno sin cargar entidades Cuota ni Pago en memoria.
     */
    public ResumenCuotasAlumnoDTO getResumenByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            Object[] filaCuotas = em.createQuery(
                            "SELECT " +
                            "COUNT(c), " +
                            "COALESCE(SUM(CASE WHEN c.pagoCompleto = TRUE THEN 1L ELSE 0L END), 0L), " +
                            "COALESCE(SUM(CASE WHEN c.pagoCompleto = FALSE THEN 1L ELSE 0L END), 0L), " +
                            "COALESCE(SUM(CASE WHEN c.pagoCompleto = FALSE AND c.vencimiento < :hoy THEN 1L ELSE 0L END), 0L), " +
                            "COALESCE(SUM(CASE WHEN c.pagoCompleto = FALSE THEN c.importe ELSE :cero END), :cero) " +
                            "FROM Cuota c WHERE c.inscripcion.alumno.dni = :dni",
                            Object[].class
                    )
                    .setParameter("hoy", LocalDate.now())
                    .setParameter("cero", BigDecimal.ZERO)
                    .setParameter("dni", alumno.getDni())
                    .getSingleResult();

            long totalCuotas = toLong(filaCuotas[0]);
            if (totalCuotas == 0) {
                return new ResumenCuotasAlumnoDTO();
            }

            long cuotasPagas = toLong(filaCuotas[1]);
            long cuotasImpagas = toLong(filaCuotas[2]);
            long cuotasVencidas = toLong(filaCuotas[3]);
            BigDecimal importeTotalImpagas = toBigDecimal(filaCuotas[4]);

            Object[] filaPagos = em.createQuery(
                            "SELECT " +
                            "COALESCE(SUM(p.importe), :cero), " +
                            "COALESCE(SUM(CASE WHEN p.cuota.pagoCompleto = FALSE THEN p.importe ELSE :cero END), :cero) " +
                            "FROM Pago p WHERE p.cuota.inscripcion.alumno.dni = :dni",
                            Object[].class
                    )
                    .setParameter("cero", BigDecimal.ZERO)
                    .setParameter("dni", alumno.getDni())
                    .getSingleResult();

            BigDecimal totalAbonado = toBigDecimal(filaPagos[0]);
            BigDecimal pagadoEnImpagas = toBigDecimal(filaPagos[1]);
            BigDecimal saldoTotalDeudor = importeTotalImpagas.subtract(pagadoEnImpagas).max(BigDecimal.ZERO);

            return new ResumenCuotasAlumnoDTO(
                    totalCuotas,
                    cuotasPagas,
                    cuotasImpagas,
                    cuotasVencidas,
                    totalAbonado,
                    saldoTotalDeudor
            );
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al calcular resumen de cuotas del alumno");
        }
    }

    /**
     * Calcula KPIs agregados en BD para GET /api/cuotas/resumen aplicando los mismos filtros combinables.
     */
    public ResumenCuotasDTO getResumenGeneral(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado
    ) {
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(alumnoDni, cicloId, mes, estado, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Object[]> queryCuotas = em.createQuery(
                    "SELECT " +
                    "COUNT(c), " +
                    "COALESCE(SUM(CASE WHEN c.pagoCompleto = TRUE THEN 1L ELSE 0L END), 0L), " +
                    "COALESCE(SUM(c.importeBase), :cero), " +
                    "COALESCE(SUM(c.importe), :cero) " +
                    "FROM Cuota c" + where,
                    Object[].class
            );
            queryCuotas.setParameter("cero", BigDecimal.ZERO);
            params.forEach(queryCuotas::setParameter);

            Object[] fila = queryCuotas.getSingleResult();
            long totalCuotas = toLong(fila[0]);
            if (totalCuotas == 0) {
                return new ResumenCuotasDTO();
            }

            long cuotasPagas = toLong(fila[1]);
            BigDecimal totalBase = toBigDecimal(fila[2]);
            BigDecimal totalEmitido = toBigDecimal(fila[3]);
            BigDecimal totalBonificado = totalBase.subtract(totalEmitido).max(BigDecimal.ZERO);

            TypedQuery<Object> queryPagos = em.createQuery(
                    "SELECT COALESCE(SUM(p.importe), :cero) " +
                    "FROM Pago p WHERE p.cuota.id IN (SELECT c.id FROM Cuota c" + where + ")",
                    Object.class
            );
            queryPagos.setParameter("cero", BigDecimal.ZERO);
            params.forEach(queryPagos::setParameter);

            BigDecimal totalRecaudado = toBigDecimal(queryPagos.getSingleResult());
            BigDecimal totalPendiente = totalEmitido.subtract(totalRecaudado).max(BigDecimal.ZERO);

            return new ResumenCuotasDTO(
                    totalCuotas,
                    cuotasPagas,
                    totalEmitido,
                    totalBonificado,
                    totalRecaudado,
                    totalPendiente
            );
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al calcular resumen agregado de cuotas");
        }
    }

    public List<Cuota> buscar(Integer alumnoDni, Integer cicloId, Integer mes, EstadoCuota estado) {
        return buscarConResumen(alumnoDni, cicloId, mes, estado).stream()
                .map(CuotaConResumenPagos::cuota)
                .toList();
    }

    public PaginaDTO<Cuota> buscarPaginado(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado,
            PageRequest paginacion
    ) {
        return buscarConResumenPaginado(alumnoDni, cicloId, mes, estado, paginacion)
                .map(CuotaConResumenPagos::cuota);
    }

    private void construirFiltros(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado,
            List<String> condiciones,
            Map<String, Object> params
    ) {
        if (alumnoDni != null) {
            condiciones.add("c.inscripcion.alumno.dni = :alumnoDni");
            params.put("alumnoDni", alumnoDni);
        }
        if (cicloId != null) {
            condiciones.add("c.inscripcion.cicloLectivo.id = :cicloId");
            params.put("cicloId", cicloId);
        }
        if (mes != null) {
            condiciones.add("c.mes = :mes");
            params.put("mes", mes);
        }
        if (estado != null) {
            switch (estado) {
                case PAGADA -> condiciones.add("c.pagoCompleto = TRUE");
                case IMPAGA -> condiciones.add("c.pagoCompleto = FALSE");
                case VENCIDA -> {
                    condiciones.add("c.pagoCompleto = FALSE AND c.vencimiento < :hoy");
                    params.put("hoy", LocalDate.now());
                }
                case PARCIAL -> {
                    condiciones.add(
                            "c.pagoCompleto = FALSE AND c.vencimiento >= :hoy " +
                            "AND (SELECT COALESCE(SUM(pg.importe), 0) FROM Pago pg WHERE pg.cuota = c) > 0"
                    );
                    params.put("hoy", LocalDate.now());
                }
                case PENDIENTE -> {
                    condiciones.add(
                            "c.pagoCompleto = FALSE AND c.vencimiento >= :hoy " +
                            "AND (SELECT COALESCE(SUM(pg.importe), 0) FROM Pago pg WHERE pg.cuota = c) = 0"
                    );
                    params.put("hoy", LocalDate.now());
                }
            }
        }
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

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof BigDecimal bd) {
            return bd.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }

    public List<Cuota> getByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return buscar(alumno.getDni(), null, null, null);
    }

    public PaginaDTO<Cuota> getByAlumnoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return buscarPaginado(a.getDni(), null, null, null, paginacion);
    }
}
