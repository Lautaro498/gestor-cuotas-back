package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Beca;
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
    * Busca todas las becasAlumno activas en la fecha dada. Dado que por negocio un alumno puede
    * tener unicamente una sola beca en un momento determinado, devuelve una beca que es la activa.
     */
    public BecaAlumno findByAlumnoAndFecha(Alumno a, LocalDate fecha) {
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
        } finally {
            em.close();
        }
    }

    public boolean existeSolapamiento(Alumno a, LocalDate nuevaDesde, LocalDate nuevaHasta) {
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
            throw new RuntimeException("Error al buscar las becas por alumno: " + e.getMessage());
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
