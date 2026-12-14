package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Usuario;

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

    public List<Alumno> getByApellido(Alumno a) {
        if (a == null || a.getApellido() == null || a.getApellido().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar un apellido valido para filtrar.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String apellidoBuscado = a.getApellido().trim();
            String jpql = "SELECT a FROM Alumno a WHERE a.apellido LIKE :apellido";
            TypedQuery<Alumno> query = em.createQuery(jpql, Alumno.class);
            query.setParameter("apellido", "%" + apellidoBuscado + "%");

            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar alumnos por apellido");
        } finally {
            em.close();
        }
    }

    public PaginaDTO<Alumno> getByApellidoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getApellido() == null || a.getApellido().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar un apellido valido para filtrar.");
        }
        return ejecutarPaginado(
                "LOWER(e.apellido) LIKE :apellido",
                getDefaultOrderBy(),
                Map.of("apellido", "%" + a.getApellido().trim().toLowerCase() + "%"),
                paginacion
        );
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
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String jpql = "SELECT a FROM Alumno a WHERE a.usuario.id = :usuarioId ORDER BY a.apellido ASC, a.nombre ASC, a.dni ASC";
            TypedQuery<Alumno> query = em.createQuery(jpql, Alumno.class);
            query.setParameter("usuarioId", usuario.getId());

            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al buscar alumnos por usuario");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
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
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String jpql = "SELECT COUNT(a) FROM Alumno a WHERE a.usuario.id = :usuarioId AND a.dni = :dni";
            Long count = em.createQuery(jpql, Long.class)
                    .setParameter("usuarioId", u.getId())
                    .setParameter("dni", a.getDni())
                    .getSingleResult();
            return count != null && count > 0;
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al verificar pertenencia alumno-usuario");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }
}