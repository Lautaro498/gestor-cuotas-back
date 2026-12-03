package org.universidadJPA.data;
import jakarta.persistence.EntityManager;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.EntityInterface;

import java.util.List;

public class DataGenerico<T extends EntityInterface> {

    // Almacena el tipo de clase (Ej. Alumno.class) para saber a qué tabla apuntar
    private final Class<T> claseEntidad;

    public DataGenerico(Class<T> claseEntidad) {
        this.claseEntidad = claseEntidad;
    }

    // 1. CREATE - Inserta un nuevo registro
    public T add(T entidad) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(entidad);
            em.getTransaction().commit();
            return entidad;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RuntimeException("Error al guardar: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    // 2. READ ALL - Devuelve todos los registros de la tabla
    public List<T> getAll() {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            // Construye el JPQL dinámicamente: "SELECT a FROM Alumno a"
            String jpql = "SELECT e FROM " + claseEntidad.getSimpleName() + " e";
            return em.createQuery(jpql, claseEntidad).getResultList();
        } catch (Exception e) {
            throw new RuntimeException("Error al Listar Todos: " + e.getMessage());
        }
        finally {
            em.close();
        }
    }

    // 3. READ ONE - Busca un registro por su Clave Primaria (ID)
    public T getById(T entidad) {

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            if (entidad == null || entidad.getId() == null) {
                throw new RuntimeException("No se puede buscar un objeto sin ID o vacio");
            }
            return em.find(claseEntidad, entidad.getId());
        } catch (Exception e) {
            throw new RuntimeException("Error al obtener por ID: " + e.getMessage());
        }
        finally {
            em.close();
        }
    }

    // 4. UPDATE - Modifica un registro existente
    public T update(T entidad) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        T entidadActualizada = null;
        try {
            if (entidad == null || entidad.getId() == null) {
                throw new RuntimeException("No se puede buscar un objeto sin ID o vacio");
            }
            em.getTransaction().begin();

            Integer idFisico = entidad.getId();

            // Verificamos que realmente exista en la base antes de pisarlo
            T objetoEnBD = em.find(claseEntidad, idFisico);

            if (objetoEnBD != null) {
                entidadActualizada = em.merge(entidad);
                System.out.println("Actualizado correctamente el registro con ID: " + idFisico);
            } else {

                throw new RuntimeException("El registro no existe.");
            }

            em.getTransaction().commit();

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            };
            e.printStackTrace();
            throw new RuntimeException("Error al actualizar entidad: " + e.getMessage());
        } finally {
            em.close();
        }
        return entidadActualizada;


    }

    // 5. DELETE - Elimina un registro (Buscándolo primero por ID)
    public void delete(T entidad) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            T encontrada = em.find(claseEntidad, entidad.getId());
            if (encontrada != null) {
                em.remove(encontrada);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            };
            throw new RuntimeException("Error al eliminar: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    // Debe redefinirse especialmente en los metodos que el orden no es por id
    protected String getDefaultOrderBy() {
        return "e.id ASC";
    }

    public PaginaDTO<T> getAllPaginado(int page, int size) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String entidad = claseEntidad.getSimpleName();

            Long total = em.createQuery("SELECT COUNT(e) FROM " + entidad + " e", Long.class)
                    .getSingleResult();

            if (total == 0) {
                return new PaginaDTO<>(List.of(), page, size, 0);
            }

            String jpql = "SELECT e FROM " + entidad + " e ORDER BY " + getDefaultOrderBy();
            List<T> items = em.createQuery(jpql, claseEntidad)
                    .setFirstResult((page - 1) * size)
                    .setMaxResults(size)
                    .getResultList();

            return new PaginaDTO<>(items, page, size, total);
        } catch (Exception e) {
            throw new RuntimeException("Error al listar paginado: " + e.getMessage());
        } finally {
            em.close();
        }
    }
}