package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceException;
import org.universidadJPA.entities.AppException;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DataCuota extends DataGenerico<Cuota>{

    public DataCuota() {
        super(Cuota.class);
    }

    public Cuota addNewPago(Pago p) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            if (p.getCuota() == null) {
                throw new RuntimeException("El pago no contiene una cuota");
            }
            Cuota cuota = em.find(Cuota.class, p.getCuota().getId());

            if (cuota != null) {
                cuota.registrarNuevoPago(p);
                cuota = em.merge(cuota);
                System.out.println("Actualizado correctamente el registro con ID: " + cuota.getId());
            } else {

                throw new RuntimeException("El registro no existe.");
            }

            em.getTransaction().commit();

            return cuota;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            };
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }

    /**
     * EJEMPLO DIDACTICO: Transaccion atomica en el DAO (Anti-patron de capas).
     *
     * Ventaja: Garantiza atomicidad (todo o nada) y aprovecha Dirty Checking de Hibernate.
     * Problema: Rompe el Principio de Responsabilidad Unica (SRP) al meter reglas de
     * negocio dentro de la capa de acceso a datos.
     */
    public Cuota addNuevoPagoTransaccion(Pago nuevoPago) throws AppException {
    // [RUPTURA DE CAPAS] Validacion de datos de entrada (deberia estar en Controller)
        if (nuevoPago == null || nuevoPago.getCuota() == null || nuevoPago.getCuota().getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID de la cuota a pagar.");
        }
        if (nuevoPago.getImporte() == null || nuevoPago.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El importe del pago debe ser mayor a cero.");
        }

        EntityManager em = EntityManagerUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            // [TRANSACCIONALIDAD] Inicia una unica transaccion para toda la operacion
            tx.begin();

            // 1. Recupera la cuota en estado Managed dentro de esta sesion
            Cuota cuota = em.find(Cuota.class, nuevoPago.getCuota().getId());
            if (cuota == null) {
                throw new IllegalArgumentException("No existe la cuota con ID: " + nuevoPago.getCuota().getId());
            }

            // [RUPTURA DE CAPAS] Regla de estado de negocio evaluada dentro del DAO
            if (Boolean.TRUE.equals(cuota.getPagoCompleto())) {
                throw new IllegalStateException("La cuota ya se encuentra completamente pagada.");
            }

            // 2. Consulta directa a SQLite para sumar lo abonado previamente
            BigDecimal totalPrevio = em.createQuery(
                            "SELECT SUM(p.importe) FROM Pago p WHERE p.cuota.id = :cuotaId",
                            BigDecimal.class)
                    .setParameter("cuotaId", cuota.getId())
                    .getSingleResult();

            if (totalPrevio == null) {
                totalPrevio = BigDecimal.ZERO;
            }

            // [RUPTURA DE CAPAS] Calculo financiero y validacion de saldo en el DAO
            BigDecimal acumulado = totalPrevio.add(nuevoPago.getImporte());
            if (acumulado.compareTo(cuota.getImporte()) > 0) {
                BigDecimal saldoPendiente = cuota.getImporte().subtract(totalPrevio);
                throw new IllegalArgumentException("El pago excede el saldo pendiente de $" + saldoPendiente);
            }

            // [RUPTURA DE CAPAS] Decision de dominio: cambiar la bandera de la cuota
            if (acumulado.compareTo(cuota.getImporte()) >= 0) {
                cuota.setPagoCompleto(true);
                // No hace falta llamar a em.merge(cuota): al estar Managed,
                // Hibernate detecta el cambio por Dirty Checking al hacer commit.
            }

            // [RUPTURA DE CAPAS] Regla de valor por defecto (fecha actual)
            if (nuevoPago.getFecha() == null) {
                nuevoPago.setFecha(LocalDate.now());
            }

            // 3. Vincula y persiste el pago (persist() si rellena el ID en el objeto nuevoPago)
            nuevoPago.setCuota(cuota);
            cuota.addPago(nuevoPago);
            em.persist(nuevoPago);

            // [TRANSACCIONALIDAD] Commit atomico: ejecuta INSERT en pagos y UPDATE en cuotas juntos
            tx.commit();
            return cuota;

        } catch (IllegalArgumentException | IllegalStateException e) {
            // Reglas de negocio violadas: se revierte la transaccion y sube el error tal cual
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } catch (Exception e) {
            // Fallo tecnico de SQLite/Hibernate: se revierte y se envuelve en AppException
            if (tx.isActive()) {
                tx.rollback();
            }
            throw new AppException("Error al registrar el pago: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    /**
     * Genera a partir de un listado de cuotas todas las que se incluyen en el listado. La cuota ya debe tener
     * verificada su aplicación de Becas.
     * @param cuotasList - Debe contener populado la Inscripcion
     * @return List<Cuota> - Listado de Cuotas guardadas.
     */
    public List<Cuota> generarCuotasDesdeListado(List<Cuota> cuotasList) {
        EntityManager em = EntityManagerUtil.getEntityManager();
        int batchSize = 50;
        try {
            if(cuotasList.isEmpty()) {
                throw new RuntimeException("EL LISTADO DE CUOTAS NO PUEDE ESTAR VACIO");
            }
            em.getTransaction().begin();
            for (int i = 0; i < cuotasList.size(); i++) {
                Cuota c = cuotasList.get(i);
                if(c==null || c.getInscripcion() == null || c.getInscripcion().getId() ==null) {
                    throw new RuntimeException("La Cuota debe contener una inscripción con ID");
                }
                //El calculo de la beca y su verificación viene del controlador.
                em.persist(c);

                // Libera memoria del Persistence Context en lotes grandes
                if (i > 0 && i % batchSize == 0) {
                    em.flush();
                    em.clear();
                }

            }

            em.getTransaction().commit();
            return cuotasList;

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            if(e instanceof PersistenceException) {
                throw new IllegalArgumentException("Ya existen cuotas generadas para los alumnos en el rando de meses indicado");
            }
            throw new RuntimeException("Error al guardar el lote de cuotas: " + e.getMessage());
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }


}
