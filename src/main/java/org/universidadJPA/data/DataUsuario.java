package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.entities.Usuario;

public class DataUsuario extends DataGenerico<Usuario> {

    public DataUsuario() {
        super(Usuario.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.email ASC, e.id ASC";
    }

    public Usuario getByEmail(Usuario u) {
        if (u == null || u.getEmail() == null || u.getEmail().isBlank()) {
            throw new IllegalArgumentException("Debe ingresar un email valido.");
        }
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            String emailBuscado = u.getEmail().trim().toLowerCase();
            String jpql = "SELECT u FROM Usuario u WHERE LOWER(u.email) = :email";
            TypedQuery<Usuario> query = em.createQuery(jpql, Usuario.class);
            query.setParameter("email", emailBuscado);

            return query.getSingleResult();
        } catch (NoResultException e) {
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Error al buscar Usuario por email: " + e.getMessage());
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }
}
