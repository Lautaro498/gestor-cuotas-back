package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.EstadoCuota;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataCuota extends DataGenerico<Cuota> {

    private static final String SELECT_HYDRATED =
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
            "c.vencimiento ASC, c.id ASC";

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
                            SELECT_HYDRATED + " WHERE c.id = :id",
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

    public List<Cuota> buscar(Integer alumnoDni, Integer cicloId, Integer mes, EstadoCuota estado) {
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(alumnoDni, cicloId, mes, estado, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        String orderBy = (alumnoDni != null) ? ORDER_POR_ALUMNO : ORDER_GLOBAL;

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Cuota> query = em.createQuery(
                    SELECT_HYDRATED + where + " ORDER BY " + orderBy,
                    Cuota.class
            );
            params.forEach(query::setParameter);
            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar cuotas");
        }
    }

    /**
     * Paginacion server-side en 2 pasos (COUNT + IDs paginados + JOIN FETCH por IN :ids)
     * para evitar HHH90003004 (paginacion en memoria por JOIN FETCH sobre coleccion c.pagos).
     */
    public PaginaDTO<Cuota> buscarPaginado(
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

            TypedQuery<Integer> idsQuery = em.createQuery(
                    "SELECT c.id FROM Cuota c" + where + " ORDER BY " + orderBy,
                    Integer.class
            );
            params.forEach(idsQuery::setParameter);
            List<Integer> ids = idsQuery
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            if (ids.isEmpty()) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), total);
            }

            List<Cuota> cuotasHidratadas = em.createQuery(
                            SELECT_HYDRATED + " WHERE c.id IN :ids",
                            Cuota.class
                    )
                    .setParameter("ids", ids)
                    .getResultList();

            Map<Integer, Cuota> porId = new LinkedHashMap<>();
            for (Cuota cuota : cuotasHidratadas) {
                porId.put(cuota.getId(), cuota);
            }

            List<Cuota> ordenadas = new ArrayList<>(ids.size());
            for (Integer id : ids) {
                Cuota c = porId.get(id);
                if (c != null) {
                    ordenadas.add(c);
                }
            }

            return new PaginaDTO<>(ordenadas, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar cuotas paginadas");
        }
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
                case PARCIAL -> condiciones.add(
                        "c.pagoCompleto = FALSE AND (SELECT COALESCE(SUM(pg.importe), 0) FROM Pago pg WHERE pg.cuota = c) > 0"
                );
                case VENCIDA -> {
                    condiciones.add("c.pagoCompleto = FALSE AND c.vencimiento < :hoy");
                    params.put("hoy", LocalDate.now());
                }
                case PENDIENTE -> {
                    condiciones.add("c.pagoCompleto = FALSE AND c.vencimiento >= :hoy");
                    params.put("hoy", LocalDate.now());
                }
            }
        }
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
