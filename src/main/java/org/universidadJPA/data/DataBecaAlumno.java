package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Beca;
import org.universidadJPA.entities.BecaAlumno;

import java.time.LocalDate;
import java.util.List;

public class DataBecaAlumno extends DataGenerico<BecaAlumno> {
    public DataBecaAlumno() {
        super(BecaAlumno.class);
    }


    /**
    * Busca todas las becasAlumno activas en la fechaActual. Dado que por negocio un alumno puede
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
}
