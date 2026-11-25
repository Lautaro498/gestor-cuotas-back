package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;

import java.util.List;

public class DataInscripcion extends DataGenerico<Inscripcion> {

    public DataInscripcion() {
        super(Inscripcion.class);
    }

    public List<Inscripcion> getByCicloLectivo (CicloLectivo cl) {
        if(cl.getId()==null) {
            throw new RuntimeException("El cicloLectivo debe tener ID");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();

        try {
            String jplq = "SELECT i FROM Inscripcion i WHERE i.cicloLectivo.id = :cicloId AND i.activo=TRUE ";
            TypedQuery<Inscripcion> query =  em.createQuery(jplq, Inscripcion.class);
            query.setParameter("cicloId", cl.getId());

            return query.getResultList();
        } catch (Exception e) {
            throw new RuntimeException("Error al buscar las inscripciones por ciclo lectivo:  " + e.getMessage());
        } finally {
            em.close();
        }
    }
}
