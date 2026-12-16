package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.EntityInterface;
import org.universidadJPA.exceptions.AppException;
import org.universidadJPA.exceptions.AutenticacionException;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DataGenerico<T extends EntityInterface> {

    private static final Pattern PATTERN_ENTIDAD_JPQL =
            Pattern.compile("^[A-Z][a-zA-Z0-9_]*$");
    private static final Pattern PATTERN_ORDER_BY_JPQL =
            Pattern.compile("^e(\\.[a-zA-Z_][a-zA-Z0-9_]*)+(\\s+(?i:ASC|DESC))?(\\s*,\\s*e(\\.[a-zA-Z_][a-zA-Z0-9_]*)+(\\s+(?i:ASC|DESC))?)*$");
    private static final Pattern PATTERN_WHERE_CARACTERES_SEGUROS =
            Pattern.compile("^[a-zA-Z0-9_.:,=<>!()\\s]+$");
    private static final Pattern PATTERN_PALABRAS_PROHIBIDAS_JPQL =
            Pattern.compile("\\b(SELECT|INSERT|UPDATE|DELETE|DROP|UNION|EXEC|ALTER|CREATE)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PATTERN_PARAMETRO_NOMBRADO =
            Pattern.compile(":([a-zA-Z_][a-zA-Z0-9_]*)");

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    // Almacena el tipo de clase (Ej. Alumno.class) para saber a que tabla apuntar
    private final Class<T> claseEntidad;

    public DataGenerico(Class<T> claseEntidad) {
        this.claseEntidad = claseEntidad;
    }

    /**
     * Traduce errores tecnicos de JPA/PostgreSQL a excepciones unificadas de la aplicacion.
     * Nunca re-envuelve excepciones de negocio/validacion ya clasificadas.
     */
    protected RuntimeException traducirErrorPersistencia(Exception e, String contextoTecnico) {
        if (e instanceof IllegalArgumentException
                || e instanceof IllegalStateException
                || e instanceof RecursoNoEncontradoException
                || e instanceof ReglaNegocioException
                || e instanceof AutenticacionException
                || e instanceof AppException) {
            return (RuntimeException) e;
        }

        String sqlState = extraerSqlState(e);
        if ("23505".equals(sqlState)) {
            return new ReglaNegocioException("Ya existe un registro con los mismos datos unicos.", e);
        }
        if ("23503".equals(sqlState)) {
            return new ReglaNegocioException(
                    "No se puede completar la operacion porque existen registros asociados.", e);
        }
        if ("23502".equals(sqlState)) {
            return new IllegalArgumentException("Faltan datos obligatorios para completar la operacion.");
        }

        return new AppException(contextoTecnico, e);
    }

    // Throwable encadena causas como una lista enlazada mediante getCause() (JPA -> Hibernate -> Driver JDBC);
    // el while recorre esa cadena hasta encontrar la SQLException subyacente y leer su SQLState.
    protected static String extraerSqlState(Throwable e) {
        Throwable actual = e;
        while (actual != null) {
            if (actual instanceof SQLException sqlEx && sqlEx.getSQLState() != null) {
                return sqlEx.getSQLState();
            }
            actual = actual.getCause();
        }
        return null;
    }

    // 1. CREATE - Inserta un nuevo registro
    public T add(T entidad) {
        if (entidad == null) {
            throw new IllegalArgumentException("La entidad a guardar no puede ser nula.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(entidad);
            em.getTransaction().commit();
            logger.info("TX COMMIT [ADD] entidad={} id={}", claseEntidad.getSimpleName(), entidad.getId());
            return entidad;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                logger.warn("TX ROLLBACK [ADD] entidad={} motivo={}", claseEntidad.getSimpleName(), e.getMessage());
            }
            throw traducirErrorPersistencia(e, "Error al guardar " + claseEntidad.getSimpleName());
        } finally {
            em.close();
        }
    }

    // 2. READ ALL - Devuelve todos los registros de la tabla
    public List<T> getAll() {
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            // Construye el JPQL dinamicamente: "SELECT e FROM Alumno e"
            String jpql = "SELECT e FROM " + claseEntidad.getSimpleName() + " e";
            return em.createQuery(jpql, claseEntidad).getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar todos los registros de " + claseEntidad.getSimpleName());
        }
    }

    // 3. READ ONE - Busca un registro por su Clave Primaria (ID)
    public T getById(T entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para realizar la busqueda.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            return em.find(claseEntidad, entidad.getId());
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al obtener " + claseEntidad.getSimpleName() + " por ID");
        }
    }

    // 4. UPDATE - Modifica un registro existente
    public T update(T entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para actualizar el registro.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            Integer idFisico = entidad.getId();
            T objetoEnBD = em.find(claseEntidad, idFisico);
            if (objetoEnBD == null) {
                throw new RecursoNoEncontradoException(
                        "No existe un registro de " + claseEntidad.getSimpleName() + " con ID " + idFisico + ".");
            }

            T entidadActualizada = em.merge(entidad);
            em.getTransaction().commit();
            logger.info("TX COMMIT [UPDATE] entidad={} id={}", claseEntidad.getSimpleName(), idFisico);
            return entidadActualizada;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                logger.warn("TX ROLLBACK [UPDATE] entidad={} id={} motivo={}",
                        claseEntidad.getSimpleName(), entidad.getId(), e.getMessage());
            }
            throw traducirErrorPersistencia(e, "Error al actualizar " + claseEntidad.getSimpleName());
        } finally {
            em.close();
        }
    }

    // 5. DELETE - Elimina un registro (Buscandolo primero por ID)
    public void delete(T entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para eliminar el registro.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Integer idFisico = entidad.getId();
            T encontrada = em.find(claseEntidad, idFisico);
            if (encontrada == null) {
                throw new RecursoNoEncontradoException(
                        "No existe un registro de " + claseEntidad.getSimpleName() + " con ID " + idFisico + ".");
            }
            em.remove(encontrada);
            em.getTransaction().commit();
            logger.info("TX COMMIT [DELETE] entidad={} id={}", claseEntidad.getSimpleName(), idFisico);
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                logger.warn("TX ROLLBACK [DELETE] entidad={} id={} motivo={}",
                        claseEntidad.getSimpleName(), entidad.getId(), e.getMessage());
            }
            throw traducirErrorPersistencia(e, "Error al eliminar " + claseEntidad.getSimpleName());
        } finally {
            em.close();
        }
    }

    // Debe redefinirse especialmente en los metodos que el orden no es por id
    protected String getDefaultOrderBy() {
        return "e.id ASC";
    }

    private static String validarEntidadJpql(String entidad) {
        if (entidad == null || !PATTERN_ENTIDAD_JPQL.matcher(entidad).matches()) {
            throw new IllegalArgumentException("Nombre de entidad JPQL invalido.");
        }
        return entidad;
    }

    private static String validarWhereJpql(String whereJpql, Map<String, Object> params) {
        if (whereJpql == null || whereJpql.isBlank()) {
            return "";
        }
        String limpio = whereJpql.trim();
        // Permite unicamente expresiones JPQL seguras sin comillas, punto y coma ni comentarios,
        // forzando que todo valor dinamico viaje obligatoriamente mediante parametros nombrados (:param).
        if (!PATTERN_WHERE_CARACTERES_SEGUROS.matcher(limpio).matches()
                || PATTERN_PALABRAS_PROHIBIDAS_JPQL.matcher(limpio).find()) {
            throw new IllegalArgumentException("Clausula WHERE JPQL no permitida.");
        }
        Matcher matcher = PATTERN_PARAMETRO_NOMBRADO.matcher(limpio);
        while (matcher.find()) {
            String nombreParam = matcher.group(1);
            if (params == null || !params.containsKey(nombreParam)) {
                throw new IllegalArgumentException("Falta el parametro JPQL obligatorio: " + nombreParam);
            }
        }
        return " WHERE " + limpio;
    }

    private static String validarOrderByJpql(String orderByJpql) {
        if (orderByJpql == null || orderByJpql.isBlank()) {
            throw new IllegalArgumentException("La clausula ORDER BY JPQL no puede estar vacia.");
        }
        String limpio = orderByJpql.trim();
        if (!PATTERN_ORDER_BY_JPQL.matcher(limpio).matches()) {
            throw new IllegalArgumentException("Clausula ORDER BY JPQL no permitida.");
        }
        return limpio;
    }

    /**
     * Ejecuta una consulta JPQL paginada sobre la entidad administrada por el DAO.
     * Realiza primero un conteo total ({@code COUNT}) con los mismos filtros para calcular
     * los metadatos de paginacion y, si existen resultados, recupera unicamente la porcion
     * solicitada aplicando {@code OFFSET} y {@code LIMIT} en base de datos.
     *
     * <p><b>Convencion obligatoria:</b> Tanto {@code whereJpql} como {@code orderByJpql}
     * deben ser fragmentos internos del DAO (nunca entrada directa del usuario) y referenciar
     * a la entidad raiz utilizando el alias {@code e} (ej. {@code "e.activo = TRUE"}, {@code "e.apellido ASC"}).
     * Todos los valores de usuario deben pasarse exclusivamente mediante {@code params}.</p>
     *
     * @param whereJpql   Condicion JPQL sin la palabra clave {@code WHERE} (puede ser {@code null}
     *                    o vacia para consultar sin filtros).
     * @param orderByJpql Criterio de ordenamiento sin la palabra clave {@code ORDER BY}. Si es
     *                    {@code null} o vacio, utiliza {@link #getDefaultOrderBy()}.
     * @param params      Mapa de parametros nombrados ({@code nombre -> valor}) aplicados tanto
     *                    a la consulta de conteo como a la de datos. Puede ser {@code null} o vacio.
     * @param paginacion  Objeto {@link PageRequest} ya validado con el numero de pagina y el tamanio.
     * @return {@link PaginaDTO} con los registros de la pagina solicitada y el total de elementos/paginas.
     * @throws AppException Si ocurre un error tecnico al construir o ejecutar las consultas en JPA.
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
        String entidad = validarEntidadJpql(claseEntidad.getSimpleName());
        String where = validarWhereJpql(whereJpql, params);
        String order = validarOrderByJpql(
                (orderByJpql != null && !orderByJpql.isBlank()) ? orderByJpql : getDefaultOrderBy()
        );

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            // 1. COUNT con los mismos filtros
            // Nota: es seguro ignorar los warnings del IDE sobre JPQL dinamico/SQL inseguro porque entidad,
            // where y order pasan por validacion estricta por lista blanca (sin literales, comillas ni comentarios)
            // y todos los valores de usuario se bindean exclusivamente mediante setParameter().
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
            throw traducirErrorPersistencia(e, "Error al consultar paginado en " + claseEntidad.getSimpleName());
        }
    }

    public PaginaDTO<T> getAllPaginado(PageRequest paginacion) {
        return ejecutarPaginado("", getDefaultOrderBy(), Map.of(), paginacion);
    }
}