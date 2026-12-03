package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;

import java.util.List;
import java.util.Map;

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

    public PaginaDTO<Alumno> getByApellidoPaginado(Alumno a, PageRequest paginacion) {
        return ejecutarPaginado(
                "LOWER(e.apellido) LIKE :apellido",
                getDefaultOrderBy(),
                Map.of("apellido", "%" + a.getApellido().toLowerCase() + "%"),
                paginacion
        );
    }


}