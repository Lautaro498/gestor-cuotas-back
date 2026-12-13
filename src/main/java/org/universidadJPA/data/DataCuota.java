package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class DataCuota extends DataGenerico<Cuota>{

    public DataCuota() {
        super(Cuota.class);
    }

    //TODO Verficiar para que se ordene por mes, año e id
    @Override
    protected String getDefaultOrderBy() {
        return "e.mes DESC, e.id DESC";
    }

    /**
     * Genera a partir de un listado de cuotas todas las que se incluyen en el listado. La cuota ya debe tener
     * verificada su aplicación de Becas.
     * @param cuotasList - Debe contener populado la Inscripcion
     * @return List<Cuota> - Listado de Cuotas guardadas.
     */
    public List<Cuota> generarCuotasDesdeListado(List<Cuota> cuotasList) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {
            if(cuotasList.isEmpty()) {
                throw new RuntimeException("EL LISTADO DE CUOTAS NO PUEDE ESTAR VACIO");
            }
            em.getTransaction().begin();
            for (int i = 0; i < cuotasList.size(); i++) {
                Cuota c = cuotasList.get(i);
                if(c==null || c.getInscripcion() == null || c.getInscripcion().getId() ==null) {
                    throw new RuntimeException("La Cuota debe contener una inscripción con ID");
                }
                //El calculo de la beca y su verificación viene del controlador.
                em.persist(c);

                // Libera memoria del Persistence Context en lotes grandes
                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }

            }

            em.getTransaction().commit();
            return cuotasList;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if(e instanceof PersistenceException) {
                throw new IllegalArgumentException("Ya existen cuotas generadas para los alumnos en el rando de meses indicado");
            }
            throw new RuntimeException("Error al guardar el lote de cuotas: " + e.getMessage());
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    public List<Cuota> getByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String jpql = "SELECT c FROM Cuota c " +
                    "WHERE c.inscripcion.alumno.dni = :dni " +
                    "ORDER BY c.vencimiento ASC";

            return em.createQuery(jpql, Cuota.class)
                    .setParameter("dni", alumno.getDni())
                    .getResultList();
        } catch (Exception e) {
            throw new RuntimeException("Error al listar cuotas por alumno: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    public PaginaDTO<Cuota> getByAlumnoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return ejecutarPaginado(
                "e.inscripcion.alumno.dni = :dni",
                "e.vencimiento ASC, e.id ASC",
                Map.of("dni", a.getDni()),
                paginacion
        );
    }


}
