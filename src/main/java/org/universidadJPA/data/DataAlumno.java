package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Usuario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataAlumno extends DataGenerico<Alumno> {

    public DataAlumno() {
        super(Alumno.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.apellido ASC, e.nombre ASC, e.dni ASC";
    }

    /**
     * Recupera un alumno por DNI cargando opcionalmente su Usuario vinculado mediante LEFT JOIN FETCH
     * para evitar LazyInitializationException al construir vistas de detalle.
     */
    public Alumno getByDniConUsuario(Alumno a) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar un DNI valido para realizar la busqueda.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            List<Alumno> resultados = em.createQuery(
                            "SELECT a FROM Alumno a LEFT JOIN FETCH a.usuario WHERE a.dni = :dni",
                            Alumno.class
                    )
                    .setParameter("dni", a.getDni())
                    .setMaxResults(1)
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al obtener Alumno por DNI con usuario");
        }
    }

    public List<Alumno> buscar(String q, String apellido) {
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(q, apellido, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Alumno> query = em.createQuery(
                    "SELECT e FROM Alumno e" + where + " ORDER BY " + getDefaultOrderBy(),
                    Alumno.class
            );
            params.forEach(query::setParameter);
            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar alumnos");
        }
    }

    public PaginaDTO<Alumno> buscarPaginado(String q, String apellido, PageRequest paginacion) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(q, apellido, condiciones, params);

        String where = condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            TypedQuery<Long> countQuery = em.createQuery(
                    "SELECT COUNT(e) FROM Alumno e" + where,
                    Long.class
            );
            TypedQuery<Alumno> dataQuery = em.createQuery(
                    "SELECT e FROM Alumno e" + where + " ORDER BY " + getDefaultOrderBy(),
                    Alumno.class
            );
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                countQuery.setParameter(entry.getKey(), entry.getValue());
                dataQuery.setParameter(entry.getKey(), entry.getValue());
            }

            Long total = countQuery.getSingleResult();
            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }

            List<Alumno> items = dataQuery
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            return new PaginaDTO<>(items, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar alumnos paginado");
        }
    }

    private void construirFiltros(String q, String apellido, List<String> condiciones, Map<String, Object> params) {
        if (q != null && !q.isBlank()) {
            condiciones.add("(LOWER(e.apellido) LIKE :q OR LOWER(e.nombre) LIKE :q OR CAST(e.dni AS string) LIKE :q)");
            params.put("q", "%" + q.trim().toLowerCase() + "%");
        }
        if (apellido != null && !apellido.isBlank()) {
            condiciones.add("LOWER(e.apellido) LIKE :apellido");
            params.put("apellido", "%" + apellido.trim().toLowerCase() + "%");
        }
    }

    public List<Alumno> getByApellido(Alumno a) {
        if (a == null || a.getApellido() == null || a.getApellido().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar un apellido valido para filtrar.");
        }
        return buscar(null, a.getApellido());
    }

    public PaginaDTO<Alumno> getByApellidoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getApellido() == null || a.getApellido().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar un apellido valido para filtrar.");
        }
        return buscarPaginado(null, a.getApellido(), paginacion);
    }

    /**
     * Devuelve una lista de alumnos pertenecientes a un usuario segun su ID.
     * @param usuario - Con el ID cargado
     * @return listadoAlumnos - Coincidentes con ese usuario.
     */
    public List<Alumno> getByUsuarioId(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Debe ingresar un usuario con ID valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            String jpql = "SELECT a FROM Alumno a WHERE a.usuario.id = :usuarioId ORDER BY a.apellido ASC, a.nombre ASC, a.dni ASC";
            TypedQuery<Alumno> query = em.createQuery(jpql, Alumno.class);
            query.setParameter("usuarioId", usuario.getId());

            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar alumnos por usuario");
        }
    }

    /**
     * Devuelve TRUE si el alumno indicado por DNI pertenece al usuario indicado por ID.
     * @param a - Alumno con DNI
     * @param u - Usuario con ID
     * @return boolean
     */
    public boolean perteneceAUsuario(Alumno a, Usuario u) {
        if (u == null || u.getId() == null) {
            throw new IllegalArgumentException("Debe ingresar un usuario con ID valido.");
        }
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe ingresar un alumno con DNI valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            String jpql = "SELECT COUNT(a) FROM Alumno a WHERE a.usuario.id = :usuarioId AND a.dni = :dni";
            Long count = em.createQuery(jpql, Long.class)
                    .setParameter("usuarioId", u.getId())
                    .setParameter("dni", a.getDni())
                    .getSingleResult();
            return count != null && count > 0;
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al verificar pertenencia alumno-usuario");
        }
    }
}
