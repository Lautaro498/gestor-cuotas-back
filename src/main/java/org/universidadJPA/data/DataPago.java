package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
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
        Set<Pago> pagos = daoCuota.addNewPago(p).getPagos();
        int length = pagos.toArray().length;
        return (Pago) pagos.toArray()[length-1]; //No devuelvo el pago generado.... devuelvo cualquier otro
        //throw new RuntimeException("Los pagos deben guardarse de forma transaccional. No es posible implementar en un mismo nivel de capa esta solución.");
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
