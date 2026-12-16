package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Pago;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

// import java.math.BigDecimal; // Usado unicamente por getTotalPagadoPorCuota (codigo en desuso)
import java.util.List;

public class DataPago extends DataGenerico<Pago> {

    public DataPago() {
        super(Pago.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fecha DESC, e.id DESC";
    }

    /*
     * Codigo en desuso: el calculo del total pagado y saldo pendiente de una cuota se centralizo
     * en los metodos de dominio de la entidad Cuota (Cuota.getTotalPagado() / Cuota.registrarNuevoPago())
     * y en los DTOs de respuesta (PagosPorCuotaDTO / CuotaResponseDTO), evitando consultas duplicadas.
     *
     * public BigDecimal getTotalPagadoPorCuota(Cuota cuota) {
     *     if (cuota == null || cuota.getId() == null) {
     *         throw new IllegalArgumentException("Debe indicar una cuota con ID valido.");
     *     }
     *     try (EntityManager em = EntityManagerUtil.getEntityManager()) {
     *         BigDecimal total = em.createQuery(
     *                         "SELECT COALESCE(SUM(p.importe), 0) FROM Pago p WHERE p.cuota.id = :cuotaId",
     *                         BigDecimal.class)
     *                 .setParameter("cuotaId", cuota.getId())
     *                 .getSingleResult();
     *         return total != null ? total : BigDecimal.ZERO;
     *     } catch (Exception e) {
     *         throw traducirErrorPersistencia(e, "Error al calcular el total pagado de la cuota");
     *     }
     * }
     */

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
                throw new RecursoNoEncontradoException("La cuota a pagar es inexistente.");
            }

            // Regla de dominio centralizada en la entidad (valida saldo y actualiza pagoCompleto)
            cuota.registrarNuevoPago(p);

            // persist() rellena el ID real en 'p'; Dirty Checking actualiza cuota.pagoCompleto
            em.persist(p);

            em.getTransaction().commit();
            logger.info("TX COMMIT [PAGO] pagoId={} cuotaId={} importe={} pagoCompleto={}",
                    p.getId(), cuota.getId(), p.getImporte(), cuota.getPagoCompleto());
            return p;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
                logger.warn("TX ROLLBACK [PAGO] cuotaId={} importe={} motivo={}",
                        p.getCuota().getId(), p.getImporte(), e.getMessage());
            }
            throw traducirErrorPersistencia(e, "Error al registrar el pago");
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    @Override
    public Pago update(Pago entidad) {
        throw new ReglaNegocioException("No es posible actualizar un pago registrado.");
    }

    @Override
    public void delete(Pago entidad) {
        throw new ReglaNegocioException("No es posible eliminar un pago registrado.");
    }

    public List<Pago> getByCuota(Cuota cuota) {
        if (cuota == null || cuota.getId() == null) {
            throw new IllegalArgumentException("Debe indicar una cuota con ID valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT p FROM Pago p WHERE p.cuota.id = :cuotaId ORDER BY p.fecha ASC",
                            Pago.class)
                    .setParameter("cuotaId", cuota.getId())
                    .getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar pagos por cuota");
        }
    }
}
