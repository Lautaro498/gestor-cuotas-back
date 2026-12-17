package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;

import java.time.LocalDate;
import java.util.List;

public class DataBecaAlumno extends DataGenerico<BecaAlumno> {

    private static final String SELECT_HYDRATED =
            "SELECT ba FROM BecaAlumno ba JOIN FETCH ba.alumno a JOIN FETCH ba.beca b";

    private static final String ORDER_DEFAULT = "ba.fechaDesde DESC, ba.id DESC";

    public DataBecaAlumno() {
        super(BecaAlumno.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fechaDesde DESC, e.id DESC";
    }

    @Override
    public List<BecaAlumno> getAll() {
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            return em.createQuery(SELECT_HYDRATED + " ORDER BY " + ORDER_DEFAULT, BecaAlumno.class)
                    .getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar todas las becas asignadas");
        }
    }

    @Override
    public BecaAlumno getById(BecaAlumno entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para realizar la busqueda.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            List<BecaAlumno> resultados = em.createQuery(
                            SELECT_HYDRATED + " WHERE ba.id = :id",
                            BecaAlumno.class
                    )
                    .setParameter("id", entidad.getId())
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al obtener BecaAlumno por ID");
        }
    }

    @Override
    public PaginaDTO<BecaAlumno> getAllPaginado(PageRequest paginacion) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            Long total = em.createQuery("SELECT COUNT(ba) FROM BecaAlumno ba", Long.class)
                    .getSingleResult();
            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }
            List<BecaAlumno> items = em.createQuery(
                            SELECT_HYDRATED + " ORDER BY " + ORDER_DEFAULT,
                            BecaAlumno.class
                    )
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();
            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar becas asignadas paginadas");
        }
    }

    /**
     * Busca la beca activa de un alumno en una fecha dada.
     */
    public BecaAlumno findByAlumnoAndFecha(Alumno a, LocalDate fecha) {
        if (a == null || a.getDni() == null || fecha == null) {
            throw new IllegalArgumentException("Debe indicar un alumno y una fecha validos.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            String jpql = SELECT_HYDRATED +
                    " WHERE ba.alumno.dni = :dni " +
                    "AND ba.fechaDesde <= :fecha " +
                    "AND (ba.fechaHasta IS NULL OR ba.fechaHasta >= :fecha) " +
                    "ORDER BY ba.fechaDesde DESC, ba.id DESC";
            List<BecaAlumno> resultados = em.createQuery(jpql, BecaAlumno.class)
                    .setParameter("dni", a.getDni())
                    .setParameter("fecha", fecha)
                    .setMaxResults(1)
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar beca vigente para el alumno");
        }
    }

    public boolean existeSolapamiento(Alumno a, LocalDate nuevaDesde, LocalDate nuevaHasta) {
        if (a == null || a.getDni() == null || nuevaDesde == null) {
            throw new IllegalArgumentException("Debe indicar alumno y fechaDesde validos para validar solapamiento.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(ba) FROM BecaAlumno ba " +
                    "WHERE ba.alumno.dni = :dni " +
                    "AND (ba.fechaHasta IS NULL OR ba.fechaHasta >= :nuevaDesde)"
            );
            if (nuevaHasta != null) {
                jpql.append(" AND ba.fechaDesde <= :nuevaHasta");
            }

            //noinspection JpaQlInspection,SqlSourceToSinkFlow
            var query = em.createQuery(jpql.toString(), Long.class)
                    .setParameter("dni", a.getDni())
                    .setParameter("nuevaDesde", nuevaDesde);
            if (nuevaHasta != null) {
                query.setParameter("nuevaHasta", nuevaHasta);
            }

            Long count = query.getSingleResult();
            return count != null && count > 0;
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al verificar solapamiento de becas");
        }
    }

    public List<BecaAlumno> getByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            String jpql = SELECT_HYDRATED +
                    " WHERE ba.alumno.dni = :dni " +
                    "ORDER BY " + ORDER_DEFAULT;
            return em.createQuery(jpql, BecaAlumno.class)
                    .setParameter("dni", alumno.getDni())
                    .getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar las becas por alumno");
        }
    }

    public PaginaDTO<BecaAlumno> getByAlumnoPaginado(Alumno alumno, PageRequest paginacion) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            Long total = em.createQuery(
                            "SELECT COUNT(ba) FROM BecaAlumno ba WHERE ba.alumno.dni = :dni",
                            Long.class
                    )
                    .setParameter("dni", alumno.getDni())
                    .getSingleResult();
            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }
            List<BecaAlumno> items = em.createQuery(
                            SELECT_HYDRATED + " WHERE ba.alumno.dni = :dni ORDER BY " + ORDER_DEFAULT,
                            BecaAlumno.class
                    )
                    .setParameter("dni", alumno.getDni())
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();
            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar becas por alumno paginadas");
        }
    }
}
