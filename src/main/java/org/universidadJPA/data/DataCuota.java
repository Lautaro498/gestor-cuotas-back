package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.util.List;
import java.util.Map;

public class DataCuota extends DataGenerico<Cuota> {

    public DataCuota() {
        super(Cuota.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.inscripcion.cicloLectivo.anioLectivo.anio DESC, e.mes DESC, e.id DESC";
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
            throw traducirErrorPersistencia(e, "Error al listar cuotas por alumno");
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
