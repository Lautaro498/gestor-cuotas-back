package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.entities.Alumno;

import java.util.List;

public class DataAlumno extends DataGenerico<Alumno>{

    public DataAlumno() {
        super(Alumno.class);
    }

    public List<Alumno> getByApellido(Alumno a) throws Exception{
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String apellidoBuscado = a.getApellido();
            String jpql = "SELECT a FROM Alumno a WHERE a.apellido LIKE :apellido";
            TypedQuery<Alumno> query = em.createQuery(jpql, Alumno.class);
            query.setParameter("apellido", "%" + apellidoBuscado + "%");

            return query.getResultList();
        } catch (Exception e){
            throw new RuntimeException("Error [DataAlumno]}: " + e.getMessage());
        }
        finally {
            em.close();
        }
    }


}