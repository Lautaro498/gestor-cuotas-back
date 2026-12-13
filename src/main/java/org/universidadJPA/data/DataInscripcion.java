package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Inscripcion;

import java.util.ArrayList;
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

    public PaginaDTO<Inscripcion> getByCicloLectivoPaginado(CicloLectivo cl, PageRequest paginacion) {
        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("El cicloLectivo debe tener ID.");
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
            throw new RuntimeException("Error al buscar las inscripciones por alumno: " + e.getMessage());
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

    /**
     * Genera a partir de un listado de Inscripciones todas las que se incluyen en el listado. La Inscripcion debe estar
     * construida.
     * @param inscripcionesList - Listado de Inscripciones a guardar.
     * @return List<Inscripcion> - Listado de Inscripciones guardadas.
     */
    public List<Inscripcion> generarInscripcionesDesdeListado(List<Inscripcion> inscripcionesList) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {
            if(inscripcionesList.isEmpty()) {
                throw new RuntimeException("EL LISTADO DE INSCRIPCIONES NO PUEDE ESTAR VACIO");
            }
            em.getTransaction().begin();
            for (int i = 0; i < inscripcionesList.size(); i++) {
                Inscripcion insc = inscripcionesList.get(i);
                if(insc==null || insc.getAlumno() == null || insc.getAlumno().getId() ==null) {
                    throw new RuntimeException("La Inscripciones debe contener un Alumno con ID");
                }
                //NO DEBERIA ENTRAR NUNCA ACA
                if( insc.getCicloLectivo()==null || insc.getCicloLectivo().getId() == null) {
                    throw  new RuntimeException("Las inscripciones deben contener ciclo lectivo con id");
                }

                em.persist(insc);

                // Libera memoria del Persistence Context en lotes grandes
                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }

            }

            em.getTransaction().commit();
            return inscripcionesList;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if(e instanceof PersistenceException) {
                throw new IllegalArgumentException("Ya existen Inscripciones generadas para los alumnos en ese ciclo lectivo");
            }
            throw new RuntimeException("Error al guardar el lote de inscripciones: " + e.getMessage());
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    /**
     * Recibe un array de Inscripciones populadas con IDs existentes -verifica el modelo- y modificaciones realizadas
     * para actualizar. Por cuestiones de negocio el unico atributo a modificar es el activo.
     * @param inscripcionesModificar - Lista de Inscripciones con atributos modificados.
     * @return inscripcionesModificadas - Listado de inscripciones modificadas
     */
    public List<Inscripcion> updateFromList(List<Inscripcion> inscripcionesModificar) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {

            List<Inscripcion> inscModificadas = new ArrayList<>();
            if (inscripcionesModificar.isEmpty()) {
                throw new RuntimeException("EL LISTADO DE INSCRIPCIONES NO PUEDE ESTAR VACIO");
            }
            em.getTransaction().begin();
            for (int i = 0; i < inscripcionesModificar.size(); i++) {
                Inscripcion insc = inscripcionesModificar.get(i);
                if (insc == null || insc.getAlumno() == null || insc.getAlumno().getId() == null) {
                    throw new RuntimeException("La Inscripciones debe contener un Alumno con ID");
                }
                //NO DEBERIA ENTRAR NUNCA ACA
                if (insc.getCicloLectivo() == null || insc.getCicloLectivo().getId() == null) {
                    throw new RuntimeException("Las inscripciones deben contener ciclo lectivo con id");
                }

                Inscripcion inscModificada = em.merge(insc);
                inscModificadas.add(inscModificada);

                // Libera memoria del Persistence Context en lotes grandes
                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }

            }

            em.getTransaction().commit();
            return inscripcionesModificar;
        } catch (Exception e) {
                if(em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw new RuntimeException("Error al actualizar inscripciones: " + e.getMessage());
        } finally {
                if (em.isOpen()) {
                    em.close();
                }
        }
    }

    /**
     * Recibe la lista de inscripciones a crear y la lista de inscripciones a definir activo=false. No se valida que los listados coincidan, corresponde al controlador
     * hacerlo. Se supone que ambos tienen los mismos alumnos y mantienen la logica de negocio. Las inscripciones a BAJA deben tener modificado el atributo.
     * @param inscripcionesAGenerar - Listado de inscripciones a crear.
     * @param inscripcionesABaja - Listado de Inscripciones a dar de baja.
     * @return inscripcionesGeneradas - Listado de Inscripciones Generadas
     */
    public List<Inscripcion> migrarInscripcionesTransaccional(List<Inscripcion> inscripcionesAGenerar, List<Inscripcion> inscripcionesABaja) {
        if(inscripcionesAGenerar.isEmpty()) {
            throw new RuntimeException("EL LISTADO DE INSCRIPCIONES NO PUEDE ESTAR VACIO");
        }
        if(inscripcionesABaja.isEmpty()) {
            throw new RuntimeException("EL LISTADO DE INSCRIPCIONES A DAR DE BAJA NO PUEDE ESTAR VACIO");
        }
        if(! (inscripcionesABaja.size() == inscripcionesAGenerar.size()) ) {
            throw  new RuntimeException("Ambos listados deben tener la misma longitud");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {


            em.getTransaction().begin();

            //CREAR NUEVAS
            for (int i = 0; i < inscripcionesAGenerar.size(); i++) {
                Inscripcion insc = inscripcionesAGenerar.get(i);
                if(insc==null || insc.getAlumno() == null || insc.getAlumno().getId() ==null) {
                    throw new RuntimeException("La Inscripciones debe contener un Alumno con ID");
                }
                //NO DEBERIA ENTRAR NUNCA ACA
                if( insc.getCicloLectivo()==null || insc.getCicloLectivo().getId() == null) {
                    throw  new RuntimeException("Las inscripciones deben contener ciclo lectivo con id");
                }

                em.persist(insc);

                // Libera memoria del Persistence Context en lotes grandes
                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }

            }

            //ACTUALIZAR BAJAS

            List<Integer> idsBaja = inscripcionesABaja.stream()
                    .map(Inscripcion::getId)
                    .toList();

            em.createQuery("UPDATE Inscripcion i SET i.activo = FALSE WHERE i.id IN :ids")
                    .setParameter("ids", idsBaja)
                    .executeUpdate();

//            for (int i = 0; i < inscripcionesABaja.size(); i++) {
//                Inscripcion insc = inscripcionesABaja.get(i);
//                if (insc == null || insc.getId() == null) {
//                    throw new IllegalArgumentException("La inscripción a dar de baja debe contener un ID.");
//                }
//                if (insc.getAlumno() == null || insc.getAlumno().getId() == null) {
//                    throw new RuntimeException("La Inscripciones debe contener un Alumno con ID");
//                }
//                //NO DEBERIA ENTRAR NUNCA ACA
//                if (insc.getCicloLectivo() == null || insc.getCicloLectivo().getId() == null) {
//                    throw new RuntimeException("Las inscripciones deben contener ciclo lectivo con id");
//                }
//
//                em.merge(insc);
//                // Libera memoria del Persistence Context en lotes grandes
//                if (i > 0 && i % batchSize == 0) {
//                    em.flush();
//                    em.clear();
//                }
//            }

            em.getTransaction().commit();

            return inscripcionesAGenerar;
        } catch (Exception e) {
            if(em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if (e instanceof PersistenceException || e.getCause() instanceof PersistenceException) {
                throw new IllegalArgumentException("Ya existen inscripciones generadas para alguno de los alumnos en el ciclo lectivo destino.");
            }
            throw new RuntimeException("Error al actualizar inscripciones: " + e.getMessage());
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }


}
