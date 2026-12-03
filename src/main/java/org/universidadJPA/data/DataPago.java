package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public class DataPago extends DataGenerico<Pago> {

    DataCuota daoCuota;

    public DataPago() {
        super(Pago.class);
        daoCuota = new DataCuota();
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fecha DESC, e.id DESC";
    }

    public BigDecimal getTotalPagadoPorCuota(Cuota cuota) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            BigDecimal total = em.createQuery(
                            "SELECT COALESCE(SUM(p.importe), 0) FROM Pago p WHERE p.cuota.id = :cuotaId",
                            BigDecimal.class)
                    .setParameter("cuotaId", cuota.getId())
                    .getSingleResult();
            return total != null ? total : BigDecimal.ZERO;
        } finally {
            em.close();
        }
    }

    @Override
    public Pago add(Pago p) {
        if (p == null || p.getCuota() == null || p.getCuota().getId() == null) {
            throw new IllegalArgumentException("El pago debe contener una cuota con ID.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            // PESSIMISTIC_WRITE bloquea la fila de la cuota hasta el commit
            // evitando que dos pagos simultaneos (ej. caja + webhook) superen el saldo
            Cuota cuota = em.find(Cuota.class, p.getCuota().getId(), LockModeType.PESSIMISTIC_WRITE);
            if (cuota == null) {
                throw new IllegalArgumentException("La cuota a pagar es inexistente.");
            }

            // Regla de dominio centralizada en la entidad (valida saldo y actualiza pagoCompleto)
            cuota.registrarNuevoPago(p);

            // persist() rellena el ID real en 'p'; Dirty Checking actualiza cuota.pagoCompleto
            em.persist(p);

            em.getTransaction().commit();
            return p;

        } catch (IllegalArgumentException | IllegalStateException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e; // Sube el mensaje limpio de negocio hacia el Servlet
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RuntimeException("Error al registrar el pago: " + e.getMessage(), e);
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    @Override
    public Pago update(Pago entidad) {
        throw new RuntimeException("No es posible actualizar un pago registrado");
    }

    @Override
    public void delete(Pago entidad) {
        throw new RuntimeException("No es posible eliminar un pago registrado");
    }

    public List<Pago> getByCuota(Cuota cuota) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Pago p WHERE p.cuota.id = :cuotaId ORDER BY p.fecha ASC",
                            Pago.class)
                    .setParameter("cuotaId", cuota.getId())
                    .getResultList();
        } catch (Exception e) {
            throw new RuntimeException("Error al listar pagos por cuota: " + e.getMessage());
        }
        finally {
            em.close();
        }
    }


}
