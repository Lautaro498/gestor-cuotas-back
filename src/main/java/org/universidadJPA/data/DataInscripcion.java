package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataInscripcion extends DataGenerico<Inscripcion> {

    private static final String SELECT_HYDRATED =
            "SELECT i FROM Inscripcion i " +
            "JOIN FETCH i.alumno a " +
            "JOIN FETCH i.cicloLectivo cl " +
            "JOIN FETCH cl.anioLectivo al " +
            "JOIN FETCH cl.curso cur";

    private static final String ORDER_DEFAULT = "i.fechaInscripcion DESC, i.id DESC";

    public DataInscripcion() {
        super(Inscripcion.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fechaInscripcion DESC, e.id DESC";
    }

    @Override
    public List<Inscripcion> getAll() {
        return buscar(null, null, null);
    }

    @Override
    public PaginaDTO<Inscripcion> getAllPaginado(PageRequest paginacion) {
        return buscarPaginado(null, null, null, paginacion);
    }

    @Override
    public Inscripcion getById(Inscripcion entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para realizar la busqueda.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            List<Inscripcion> resultados = em.createQuery(
                            SELECT_HYDRATED + " WHERE i.id = :id",
                            Inscripcion.class
                    )
                    .setParameter("id", entidad.getId())
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al obtener Inscripcion por ID");
        }
    }

    public List<Inscripcion> buscar(Integer alumnoDni, Integer anio, Boolean activo) {
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(alumnoDni, anio, activo, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Inscripcion> query = em.createQuery(
                    SELECT_HYDRATED + where + " ORDER BY " + ORDER_DEFAULT,
                    Inscripcion.class
            );
            params.forEach(query::setParameter);
            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar inscripciones");
        }
    }

    public PaginaDTO<Inscripcion> buscarPaginado(Integer alumnoDni, Integer anio, Boolean activo, PageRequest paginacion) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }

        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(alumnoDni, anio, activo, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Long> countQuery = em.createQuery(
                    "SELECT COUNT(i) FROM Inscripcion i" + where,
                    Long.class
            );
            TypedQuery<Inscripcion> dataQuery = em.createQuery(
                    SELECT_HYDRATED + where + " ORDER BY " + ORDER_DEFAULT,
                    Inscripcion.class
            );
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                countQuery.setParameter(entry.getKey(), entry.getValue());
                dataQuery.setParameter(entry.getKey(), entry.getValue());
            }

            Long total = countQuery.getSingleResult();
            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }

            List<Inscripcion> items = dataQuery
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar inscripciones paginadas");
        }
    }

    private void construirFiltros(
            Integer alumnoDni,
            Integer anio,
            Boolean activo,
            List<String> condiciones,
            Map<String, Object> params
    ) {
        if (alumnoDni != null) {
            condiciones.add("i.alumno.dni = :alumnoDni");
            params.put("alumnoDni", alumnoDni);
        }
        if (anio != null) {
            condiciones.add("i.cicloLectivo.anioLectivo.anio = :anio");
            params.put("anio", anio);
        }
        if (activo != null) {
            condiciones.add("i.activo = :activo");
            params.put("activo", activo);
        }
    }

    /**
     * Devuelve la inscripcion activa mas reciente del alumno (con su CicloLectivo hidratado),
     * o null si no posee ninguna activa.
     */
    public Inscripcion findActivaMasRecienteByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            List<Inscripcion> resultados = em.createQuery(
                            SELECT_HYDRATED +
                            " WHERE i.alumno.dni = :dni AND i.activo = TRUE " +
                            "ORDER BY al.anio DESC, i.fechaInscripcion DESC, i.id DESC",
                            Inscripcion.class
                    )
                    .setParameter("dni", alumno.getDni())
                    .setMaxResults(1)
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar la inscripcion activa mas reciente del alumno");
        }
    }

    public List<Inscripcion> getByCicloLectivo(CicloLectivo cl) {
        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("El ciclo lectivo debe tener un ID valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            String jpql = SELECT_HYDRATED +
                    " WHERE i.cicloLectivo.id = :cicloId AND i.activo = TRUE " +
                    "ORDER BY a.apellido ASC, a.nombre ASC, i.id ASC";
            TypedQuery<Inscripcion> query = em.createQuery(jpql, Inscripcion.class);
            query.setParameter("cicloId", cl.getId());

            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar las inscripciones por ciclo lectivo");
        }
    }

    public PaginaDTO<Inscripcion> getByCicloLectivoPaginado(CicloLectivo cl, PageRequest paginacion) {
        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("El ciclo lectivo debe tener un ID valido.");
        }
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            Long total = em.createQuery(
                            "SELECT COUNT(i) FROM Inscripcion i WHERE i.cicloLectivo.id = :cicloId AND i.activo = TRUE",
                            Long.class
                    )
                    .setParameter("cicloId", cl.getId())
                    .getSingleResult();

            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }

            List<Inscripcion> items = em.createQuery(
                            SELECT_HYDRATED +
                            " WHERE i.cicloLectivo.id = :cicloId AND i.activo = TRUE " +
                            "ORDER BY a.apellido ASC, a.nombre ASC, i.id ASC",
                            Inscripcion.class
                    )
                    .setParameter("cicloId", cl.getId())
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar inscripciones por ciclo lectivo paginadas");
        }
    }

    public List<Inscripcion> getByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return buscar(alumno.getDni(), null, null);
    }

    public PaginaDTO<Inscripcion> getByAlumnoPaginado(Alumno alumno, PageRequest paginacion) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return buscarPaginado(alumno.getDni(), null, null, paginacion);
    }

    public List<Inscripcion> migrarInscripcionesTransaccional(
            List<Inscripcion> inscripcionesAGenerar,
            List<Inscripcion> inscripcionesABaja
    ) {
        return migrarInscripcionesTransaccional(inscripcionesAGenerar, inscripcionesABaja, null);
    }

    /**
     * Ejecuta en una unica transaccion las bajas del ciclo anterior (con motivoBaja opcional)
     * y las altas en el ciclo nuevo.
     */
    public List<Inscripcion> migrarInscripcionesTransaccional(
            List<Inscripcion> inscripcionesAGenerar,
            List<Inscripcion> inscripcionesABaja,
            String motivoBaja
    ) {
        if (inscripcionesAGenerar == null || inscripcionesAGenerar.isEmpty()) {
            throw new IllegalArgumentException("El listado de inscripciones a generar no puede estar vacio.");
        }
        if (inscripcionesABaja == null || inscripcionesABaja.isEmpty()) {
            throw new IllegalArgumentException("El listado de inscripciones a dar de baja no puede estar vacio.");
        }
        if (inscripcionesABaja.size() != inscripcionesAGenerar.size()) {
            throw new IllegalArgumentException("Ambos listados de migracion deben tener la misma longitud.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {
            em.getTransaction().begin();

            for (int i = 0; i < inscripcionesAGenerar.size(); i++) {
                Inscripcion insc = inscripcionesAGenerar.get(i);
                if (insc == null || insc.getAlumno() == null || insc.getAlumno().getId() == null) {
                    throw new IllegalArgumentException("Cada inscripcion debe contener un alumno con DNI valido.");
                }
                if (insc.getCicloLectivo() == null || insc.getCicloLectivo().getId() == null) {
                    throw new IllegalArgumentException("Cada inscripcion debe contener un ciclo lectivo con ID valido.");
                }

                em.persist(insc);

                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }
            }

            List<Integer> idsBaja = inscripcionesABaja.stream()
                    .map(Inscripcion::getId)
                    .toList();

            em.createQuery("UPDATE Inscripcion i SET i.activo = FALSE, i.motivoBaja = :motivoBaja WHERE i.id IN :ids")
                    .setParameter("motivoBaja", motivoBaja)
                    .setParameter("ids", idsBaja)
                    .executeUpdate();

            em.getTransaction().commit();
            logger.info("TX COMMIT [MIGRACION_INSCRIPCIONES] altas={} bajas={}",
                    inscripcionesAGenerar.size(), idsBaja.size());

            return inscripcionesAGenerar;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                logger.warn("TX ROLLBACK [MIGRACION_INSCRIPCIONES] altas={} bajas={} motivo={}",
                        inscripcionesAGenerar.size(), inscripcionesABaja.size(), e.getMessage());
            }
            if ("23505".equals(extraerSqlState(e))) {
                throw new ReglaNegocioException(
                        "Ya existen inscripciones generadas para alguno de los alumnos en el ciclo lectivo destino.", e);
            }
            throw traducirErrorPersistencia(e, "Error al migrar inscripciones");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }
}
