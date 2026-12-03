---
name: universidad-jpa-hibernate
description: Reglas de persistencia JPA/Hibernate, transacciones manuales, consultas JPQL y prevención de bugs de cascada o concurrencia en UniversidadJPA. Usar al editar entidades o DAOs.
---

# Persistencia JPA / Hibernate — UniversidadJPA

## 1. Gestión de `EntityManager` y Transacciones
* Obtener siempre la instancia mediante `EntityManagerUtil.getEntityManager()`.
* Cerrar siempre el `EntityManager` en un bloque `finally` (`if (em.isOpen()) em.close();`).
* En toda operación de escritura (`persist`, `merge`, `remove`, `executeUpdate`), abrir transacción manual y hacer `rollback()` en el `catch` si `em.getTransaction().isActive()`.
* **Regla de excepciones en DAO:** Si se captura una excepción de negocio (`IllegalArgumentException`, `IllegalStateException`), hacer rollback y **relanzarla tal cual** sin envolverla en `RuntimeException` para que el Servlet devuelva `400 Bad Request` con el mensaje limpio.

## 2. Entidades y Relaciones
* **Colecciones `@OneToMany`:** Usar `Set<T>` (`HashSet<>`) con `hashCode()` constante (`return getClass().hashCode();`) y `equals()` basado en clave natural o ID no nulo.
* **Prohibido `cascade = CascadeType.ALL` y `orphanRemoval = true` en colecciones padre** (`Alumno`, `Beca`, `CicloLectivo`, `Cuota`): como las colecciones hacia abajo no llevan `@Expose`, al deserializar un `PUT` con Gson llegan vacías y `em.merge()` puede borrar registros hijos en PostgreSQL.
* **`em.persist()` vs `em.merge()`:**
  * `em.persist(entidad)` modifica por referencia la instancia en memoria e inyecta el `id` autogenerado (`GenerationType.IDENTITY`).
  * Antes de hacer `em.merge(entidad)`, verificar que el `id` no sea `null` para no insertar duplicados por error.

## 3. Rendimiento, Lotes y Concurrencia
* **Evitar N+1:** Nunca consultar la base dentro de un bucle `for` para validar listas de IDs/DNIs; usar consultas JPQL con `IN :ids` o indexar en memoria con `Set` / `Map`.
* **Operaciones en lote (Batch):** En inserciones masivas (`generarCuotasDesdeListado`, `migrarInscripcionesTransaccional`), hacer `em.flush(); em.clear();` cada 50 registros. Para bajas masivas de estado, preferir un único `UPDATE ... WHERE i.id IN :ids`.
* **Operaciones financieras (`Pago`):** Usar `em.find(Cuota.class, id, LockModeType.PESSIMISTIC_WRITE)` dentro de la transacción de `DataPago.add`, delegar la validación a `cuota.registrarNuevoPago(p)` y guardar con `em.persist(p)` aprovechando *Dirty Checking* para actualizar `cuota.pagoCompleto`.