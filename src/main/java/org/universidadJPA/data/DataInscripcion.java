package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.exceptions.ReglaNegocioException;

// import java.util.ArrayList; // Usado unicamente por updateFromList (codigo en desuso)
import java.util.List;
import java.util.Map;

public class DataInscripcion extends DataGenerico<Inscripcion> {

    public DataInscripcion() {
        super(Inscripcion.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fechaInscripcion DESC, e.id DESC";
    }

    public List<Inscripcion> getByCicloLectivo(CicloLectivo cl) {
        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("El ciclo lectivo debe tener un ID valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            String jpql = "SELECT i FROM Inscripcion i WHERE i.cicloLectivo.id = :cicloId AND i.activo = TRUE";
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
        return ejecutarPaginado(
                "e.cicloLectivo.id = :cicloId AND e.activo = TRUE",
                "e.alumno.apellido ASC, e.alumno.nombre ASC, e.id ASC",
                Map.of("cicloId", cl.getId()),
                paginacion
        );
    }

    public List<Inscripcion> getByAlumno(Alumno alumno) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String jpql = "SELECT i FROM Inscripcion i " +
                    "WHERE i.alumno.dni = :dni " +
                    "ORDER BY i.fechaInscripcion DESC, i.id DESC";
            return em.createQuery(jpql, Inscripcion.class)
                    .setParameter("dni", alumno.getDni())
                    .getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar las inscripciones por alumno");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    public PaginaDTO<Inscripcion> getByAlumnoPaginado(Alumno alumno, PageRequest paginacion) {
        if (alumno == null || alumno.getDni() == null) {
            throw new IllegalArgumentException("El alumno debe contener un DNI valido.");
        }
        return ejecutarPaginado(
                "e.alumno.dni = :dni",
                "e.fechaInscripcion DESC, e.id DESC",
                Map.of("dni", alumno.getDni()),
                paginacion
        );
    }

    /*
     * Codigo en desuso: generarInscripcionesDesdeListado y updateFromList fueron reemplazados por
     * migrarInscripcionesTransaccional(...) para ejecutar las altas del ciclo nuevo y las bajas del ciclo
     * anterior dentro de una unica transaccion atomica (evitando estados inconsistentes ante un fallo intermedio).
     *
     * public List<Inscripcion> generarInscripcionesDesdeListado(List<Inscripcion> inscripcionesList) {
     *     if (inscripcionesList == null || inscripcionesList.isEmpty()) {
     *         throw new IllegalArgumentException("El listado de inscripciones no puede estar vacio.");
     *     }
     *
     *     EntityManager em = EntityManagerUtil.getEntityManager();
     *     int batchSize = 50;
     *     try {
     *         em.getTransaction().begin();
     *         for (int i = 0; i < inscripcionesList.size(); i++) {
     *             Inscripcion insc = inscripcionesList.get(i);
     *             if (insc == null || insc.getAlumno() == null || insc.getAlumno().getId() == null) {
     *                 throw new IllegalArgumentException("Cada inscripcion debe contener un alumno con DNI valido.");
     *             }
     *             if (insc.getCicloLectivo() == null || insc.getCicloLectivo().getId() == null) {
     *                 throw new IllegalArgumentException("Cada inscripcion debe contener un ciclo lectivo con ID valido.");
     *             }
     *
     *             em.persist(insc);
     *
     *             if (i > 0 && i % batchSize == 0) {
     *                 em.flush();
     *                 em.clear();
     *             }
     *         }
     *
     *         em.getTransaction().commit();
     *         logger.info("TX COMMIT [GENERAR_INSCRIPCIONES] cantidad={}", inscripcionesList.size());
     *         return inscripcionesList;
     *
     *     } catch (Exception e) {
     *         if (em.getTransaction().isActive()) {
     *             em.getTransaction().rollback();
     *             logger.warn("TX ROLLBACK [GENERAR_INSCRIPCIONES] cantidad={} motivo={}",
     *                     inscripcionesList.size(), e.getMessage());
     *         }
     *         if ("23505".equals(extraerSqlState(e))) {
     *             throw new ReglaNegocioException(
     *                     "Ya existen inscripciones generadas para alguno de los alumnos en ese ciclo lectivo.", e);
     *         }
     *         throw traducirErrorPersistencia(e, "Error al guardar el lote de inscripciones");
     *     } finally {
     *         if (em.isOpen()) {
     *             em.close();
     *         }
     *     }
     * }
     *
     * public List<Inscripcion> updateFromList(List<Inscripcion> inscripcionesModificar) {
     *     if (inscripcionesModificar == null || inscripcionesModificar.isEmpty()) {
     *         throw new IllegalArgumentException("El listado de inscripciones a actualizar no puede estar vacio.");
     *     }
     *
     *     EntityManager em = EntityManagerUtil.getEntityManager();
     *     int batchSize = 50;
     *     try {
     *         List<Inscripcion> inscModificadas = new ArrayList<>();
     *         em.getTransaction().begin();
     *         for (int i = 0; i < inscripcionesModificar.size(); i++) {
     *             Inscripcion insc = inscripcionesModificar.get(i);
     *             if (insc == null || insc.getAlumno() == null || insc.getAlumno().getId() == null) {
     *                 throw new IllegalArgumentException("Cada inscripcion debe contener un alumno con DNI valido.");
     *             }
     *             if (insc.getCicloLectivo() == null || insc.getCicloLectivo().getId() == null) {
     *                 throw new IllegalArgumentException("Cada inscripcion debe contener un ciclo lectivo con ID valido.");
     *             }
     *
     *             Inscripcion inscModificada = em.merge(insc);
     *             inscModificadas.add(inscModificada);
     *
     *             if (i > 0 && i % batchSize == 0) {
     *                 em.flush();
     *                 em.clear();
     *             }
     *         }
     *
     *         em.getTransaction().commit();
     *         logger.info("TX COMMIT [UPDATE_INSCRIPCIONES] cantidad={}", inscModificadas.size());
     *         return inscModificadas;
     *     } catch (Exception e) {
     *         if (em.getTransaction().isActive()) {
     *             em.getTransaction().rollback();
     *             logger.warn("TX ROLLBACK [UPDATE_INSCRIPCIONES] cantidad={} motivo={}",
     *                     inscripcionesModificar.size(), e.getMessage());
     *         }
     *         throw traducirErrorPersistencia(e, "Error al actualizar el lote de inscripciones");
     *     } finally {
     *         if (em.isOpen()) {
     *             em.close();
     *         }
     *     }
     * }
     */

    /**
     * Ejecuta en una unica transaccion las bajas del ciclo anterior y las altas en el ciclo nuevo.
     */
    public List<Inscripcion> migrarInscripcionesTransaccional(
            List<Inscripcion> inscripcionesAGenerar,
            List<Inscripcion> inscripcionesABaja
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

            em.createQuery("UPDATE Inscripcion i SET i.activo = FALSE WHERE i.id IN :ids")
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
