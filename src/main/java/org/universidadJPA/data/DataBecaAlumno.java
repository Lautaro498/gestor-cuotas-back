package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class DataBecaAlumno extends DataGenerico<BecaAlumno> {

    public DataBecaAlumno() {
        super(BecaAlumno.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fechaDesde DESC, e.id DESC";
    }

    /**
     * Busca la beca activa de un alumno en una fecha dada.
     */
    public BecaAlumno findByAlumnoAndFecha(Alumno a, LocalDate fecha) {
        if (a == null || a.getDni() == null || fecha == null) {
            throw new IllegalArgumentException("Debe indicar un alumno y una fecha validos.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String jpql = "SELECT ba FROM BecaAlumno ba " +
                    "WHERE ba.alumno.dni = :dni " +
                    "AND ba.fechaDesde <= :fecha " +
                    "AND (ba.fechaHasta IS NULL OR ba.fechaHasta >= :fecha) " +
                    "ORDER BY ba.fechaDesde DESC";
            List<BecaAlumno> resultados = em.createQuery(jpql, BecaAlumno.class)
                    .setParameter("dni", a.getDni())
                    .setParameter("fecha", fecha)
                    .setMaxResults(1)
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar beca vigente para el alumno");
        } finally {
            em.close();
        }
    }

    public boolean existeSolapamiento(Alumno a, LocalDate nuevaDesde, LocalDate nuevaHasta) {
        if (a == null || a.getDni() == null || nuevaDesde == null) {
            throw new IllegalArgumentException("Debe indicar alumno y fechaDesde validos para validar solapamiento.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(ba) FROM BecaAlumno ba " +
                    "WHERE ba.alumno.dni = :dni " +
                    "AND (ba.fechaHasta IS NULL OR ba.fechaHasta >= :nuevaDesde)"
            );
            if (nuevaHasta != null) {
                jpql.append(" AND ba.fechaDesde <= :nuevaHasta");
            }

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
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    public List<BecaAlumno> getByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String jpql = "SELECT ba FROM BecaAlumno ba " +
                    "WHERE ba.alumno.dni = :dni " +
                    "ORDER BY ba.fechaDesde DESC, ba.id DESC";
            return em.createQuery(jpql, BecaAlumno.class)
                    .setParameter("dni", alumno.getDni())
                    .getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar las becas por alumno");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    public PaginaDTO<BecaAlumno> getByAlumnoPaginado(Alumno alumno, PageRequest paginacion) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return ejecutarPaginado(
                "e.alumno.dni = :dni",
                "e.fechaDesde DESC, e.id DESC",
                Map.of("dni", alumno.getDni()),
                paginacion
        );
    }
}
