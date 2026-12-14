package org.universidadJPA.data;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.EntityInterface;

import java.util.List;
import java.util.Map;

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

    /**
     * Ejecuta una consulta JPQL paginada sobre la entidad administrada por el DAO.
     * Realiza primero un conteo total ({@code COUNT}) con los mismos filtros para calcular
     * los metadatos de paginacion y, si existen resultados, recupera unicamente la porcion
     * solicitada aplicando {@code OFFSET} y {@code LIMIT} en base de datos.
     *
     * <p><b>Convencion obligatoria:</b> Tanto {@code whereJpql} como {@code orderByJpql}
     * deben referenciar a la entidad raiz utilizando el alias {@code e}
     * (ej. {@code "e.activo = TRUE"}, {@code "e.apellido ASC"}).</p>
     *
     * @param whereJpql   Condicion JPQL sin la palabra clave {@code WHERE} (puede ser {@code null}
     *                    o vacia para consultar sin filtros).
     * @param orderByJpql Criterio de ordenamiento sin la palabra clave {@code ORDER BY}. Si es
     *                    {@code null} o vacio, utiliza {@link #getDefaultOrderBy()}.
     * @param params      Mapa de parametros nombrados ({@code nombre -> valor}) aplicados tanto
     *                    a la consulta de conteo como a la de datos. Puede ser {@code null} o vacio.
     * @param paginacion  Objeto {@link PageRequest} ya validado con el numero de pagina y el tamanio.
     * @return {@link PaginaDTO} con los registros de la pagina solicitada y el total de elementos/paginas.
     * @throws RuntimeException Si ocurre un error al construir o ejecutar las consultas en JPA.
     */
    protected PaginaDTO<T> ejecutarPaginado(
            String whereJpql,
            String orderByJpql,
            Map<String, Object> params,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String entidad = claseEntidad.getSimpleName();
            String where = (whereJpql != null && !whereJpql.isBlank()) ? " WHERE " + whereJpql : "";
            String order = (orderByJpql != null && !orderByJpql.isBlank()) ? orderByJpql : getDefaultOrderBy();

            // 1. COUNT con los mismos filtros
            // Nota: el warning del IDE ("Cannot resolve symbol 'e'") se debe a que el nombre de la entidad se concatena dinamicamente en JPQL generico; en ejecucion es valido (la alternativa sin concatenacion seria CriteriaBuilder).
            //noinspection JpaQlInspection
            TypedQuery<Long> countQuery = em.createQuery(
                    "SELECT COUNT(e) FROM " + entidad + " e" + where,
                    Long.class
            );
            // 2. SELECT con filtros y orden
            //noinspection JpaQlInspection
            TypedQuery<T> dataQuery = em.createQuery(
                    "SELECT e FROM " + entidad + " e" + where + " ORDER BY " + order,
                    claseEntidad
            );

            if (params != null) {
                for (Map.Entry<String, Object> entry : params.entrySet()) {
                    countQuery.setParameter(entry.getKey(), entry.getValue());
                    dataQuery.setParameter(entry.getKey(), entry.getValue());
                }
            }

            Long total = countQuery.getSingleResult();
            if (total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }

            List<T> items = dataQuery
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw new RuntimeException("Error al consultar paginado en " + claseEntidad.getSimpleName() + ": " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    public PaginaDTO<T> getAllPaginado(PageRequest paginacion) {
        return ejecutarPaginado("", getDefaultOrderBy(), Map.of(), paginacion);
    }


}