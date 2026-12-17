package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Pago;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataPago extends DataGenerico<Pago> {

    private static final String SELECT_HYDRATED =
            "SELECT DISTINCT p FROM Pago p " +
            "JOIN FETCH p.cuota c " +
            "JOIN FETCH c.inscripcion i " +
            "JOIN FETCH i.alumno a " +
            "JOIN FETCH i.cicloLectivo cl " +
            "JOIN FETCH cl.anioLectivo al " +
            "LEFT JOIN FETCH c.pagos cp";

    private static final String ORDER_DEFAULT = "p.fecha DESC, p.id DESC";

    public DataPago() {
        super(Pago.class);
    }

    @Override
    protected String getDefaultOrderBy() {
        return "e.fecha DESC, e.id DESC";
    }

    @Override
    public List<Pago> getAll() {
        return findByFiltros(null, null, null);
    }

    @Override
    public PaginaDTO<Pago> getAllPaginado(PageRequest paginacion) {
        return findByFiltrosPaginado(null, null, null, paginacion);
    }

    @Override
    public Pago getById(Pago entidad) {
        if (entidad == null || entidad.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID valido para realizar la busqueda.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            List<Pago> resultados = em.createQuery(
                            SELECT_HYDRATED + " WHERE p.id = :id",
                            Pago.class
                    )
                    .setParameter("id", entidad.getId())
                    .getResultList();
            return resultados.isEmpty() ? null : resultados.getFirst();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al obtener Pago por ID");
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
                throw new RecursoNoEncontradoException("La cuota a pagar es inexistente.");
            }

            // Regla de dominio centralizada en la entidad (valida saldo y actualiza pagoCompleto)
            cuota.registrarNuevoPago(p);

            // persist() rellena el ID real en 'p'; Dirty Checking actualiza cuota.pagoCompleto
            em.persist(p);

            // Garantiza hidratacion de relaciones necesarias para PagoResponseDTO antes de cerrar em
            if (cuota.getInscripcion() != null) {
                if (cuota.getInscripcion().getAlumno() != null) {
                    cuota.getInscripcion().getAlumno().getApellido();
                }
                if (cuota.getInscripcion().getCicloLectivo() != null
                        && cuota.getInscripcion().getCicloLectivo().getAnioLectivo() != null) {
                    cuota.getInscripcion().getCicloLectivo().getAnioLectivo().getAnio();
                }
            }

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

    public List<Pago> findByFiltros(String formaPago, LocalDate fechaDesde, LocalDate fechaHasta) {
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(formaPago, fechaDesde, fechaHasta, condiciones, params);

        String where = condiciones.isEmpty() ? "" : "WHERE " + String.join(" AND ", condiciones) + " ";
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            // Condiciones internas fijas del DAO; todos los valores de usuario viajan por parametros nombrados.
            //noinspection JpaQlInspection,SqlSourceToSinkFlow
            TypedQuery<Pago> query = em.createQuery(
                    SELECT_HYDRATED + " " + where + "ORDER BY " + ORDER_DEFAULT,
                    Pago.class
            );
            params.forEach(query::setParameter);
            return query.getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar pagos");
        }
    }

    /**
     * Paginacion server-side en 2 pasos para evitar paginacion en memoria de Hibernate
     * al hidratar c.pagos (necesario para calcular cuotaSaldoPendiente en PagoResponseDTO).
     */
    public PaginaDTO<Pago> findByFiltrosPaginado(
            String formaPago,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }

        List<String> condiciones = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        construirFiltros(formaPago, fechaDesde, fechaHasta, condiciones, params);

        String where = condiciones.isEmpty() ? "" : "WHERE " + String.join(" AND ", condiciones) + " ";
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            //noinspection JpaQlInspection,SqlSourceToSinkFlow
            TypedQuery<Long> countQuery = em.createQuery(
                    "SELECT COUNT(p) FROM Pago p " + where,
                    Long.class
            );
            params.forEach(countQuery::setParameter);
            Long total = countQuery.getSingleResult();
            if (total == null || total == 0) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), 0);
            }

            //noinspection JpaQlInspection,SqlSourceToSinkFlow
            TypedQuery<Integer> idsQuery = em.createQuery(
                    "SELECT p.id FROM Pago p " + where + "ORDER BY " + ORDER_DEFAULT,
                    Integer.class
            );
            params.forEach(idsQuery::setParameter);
            List<Integer> ids = idsQuery
                    .setFirstResult(paginacion.getOffset())
                    .setMaxResults(paginacion.getSize())
                    .getResultList();

            if (ids.isEmpty()) {
                return new PaginaDTO<>(List.of(), paginacion.getPage(), paginacion.getSize(), total);
            }

            List<Pago> pagosHidratados = em.createQuery(
                            SELECT_HYDRATED + " WHERE p.id IN :ids",
                            Pago.class
                    )
                    .setParameter("ids", ids)
                    .getResultList();

            Map<Integer, Pago> porId = new LinkedHashMap<>();
            for (Pago pago : pagosHidratados) {
                porId.put(pago.getId(), pago);
            }

            List<Pago> ordenados = new ArrayList<>(ids.size());
            for (Integer id : ids) {
                Pago p = porId.get(id);
                if (p != null) {
                    ordenados.add(p);
                }
            }

            return new PaginaDTO<>(ordenados, paginacion.getPage(), paginacion.getSize(), total);
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar pagos paginados");
        }
    }

    private void construirFiltros(
            String formaPago,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            List<String> condiciones,
            Map<String, Object> params
    ) {
        if (formaPago != null && !formaPago.isBlank()) {
            condiciones.add("LOWER(p.formaPago) = LOWER(:formaPago)");
            params.put("formaPago", formaPago.trim());
        }
        if (fechaDesde != null) {
            condiciones.add("p.fecha >= :fechaDesde");
            params.put("fechaDesde", fechaDesde);
        }
        if (fechaHasta != null) {
            condiciones.add("p.fecha <= :fechaHasta");
            params.put("fechaHasta", fechaHasta);
        }
    }

    public List<Pago> getByCuota(Cuota cuota) {
        if (cuota == null || cuota.getId() == null) {
            throw new IllegalArgumentException("Debe indicar una cuota con ID valido.");
        }
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            return em.createQuery(
                            "SELECT p FROM Pago p WHERE p.cuota.id = :cuotaId ORDER BY p.fecha ASC, p.id ASC",
                            Pago.class)
                    .setParameter("cuotaId", cuota.getId())
                    .getResultList();
        } catch (Exception e) {
            throw traducirErrorPersistencia(e, "Error al listar pagos por cuota");
        }
    }
}
