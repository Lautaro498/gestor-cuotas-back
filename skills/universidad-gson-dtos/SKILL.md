---
name: universidad-gson-dtos
description: Reglas para diseñar, modificar y serializar DTOs de entrada y salida con Gson en UniversidadJPA. Usar como guía principal al transformar respuestas de la API para el frontend Angular.
---

# Transformación de Datos, DTOs y Gson — UniversidadJPA

## 1. Configuración de Gson (Obligatoria)
* `ServletGenerico` inicializa Gson con:
  * `.excludeFieldsWithoutExposeAnnotation()`
  * `.registerTypeAdapter(LocalDate.class, new LocalDateAdapterUtil())`
* **Regla de oro:** Todo atributo que deba aparecer en el JSON (en entidades o DTOs) **DEBE llevar `@Expose`**. Si falta `@Expose`, Gson lo ignora silenciosamente.
* **Fechas (`LocalDate`):** Se serializan siempre como string ISO `"YYYY-MM-DD"`. `LocalDateAdapterUtil` acepta tanto `"yyyy-M-d"` como objeto `{"year", "month", "day"}` en la entrada.
* **Valores `null`:** Por defecto Gson omite campos `null` salvo que se habilite `.serializeNulls()`. Si el frontend necesita recibir la clave explícita en `null` (ej. `fechaHasta: null`), tenerlo en cuenta al diseñar el DTO o el `GsonBuilder`.

## 2. Reglas para DTOs de Salida (Foco Principal)
El objetivo al transformar datos para la salida es **evitar payloads inflados, eliminar datos repetidos y exponer cálculos del dominio** que Gson no serializa automáticamente.

1. **Cuándo crear un DTO de salida:**
   * En **listados filtrados** (ej. cuotas por alumno, inscripciones por ciclo, pagos por cuota) donde devolver la entidad JPA cruda repetiría el objeto padre (`Alumno`, `CicloLectivo`, `Cuota`) en cada elemento debido a `FetchType.EAGER` + `@Expose`.
   * Cuando la vista necesita **campos calculados (`@Transient`)**: Gson **no serializa métodos**, solo atributos. Campos como `Cuota.getTotalPagado()`, `Cuota.getSaldoPendiente()` o `Cuota.getMontoDescuento()` deben copiarse explícitamente a atributos `@Expose` en el DTO.
   * En **resúmenes o KPIs** (ej. `DeudaAlumnoDTO`).
2. **Patrón de diseño de DTOs (Contenedor + Item):**
   * Seguir el estándar existente en `org.universidadJPA.dto`:
     * `PagosPorCuotaDTO` + `PagoItemDTO`
     * `InscripcionesPorCicloDTO` + `InscripcionItemDTO`
     * `CuotaDTO` / `CuotaResumenDTO`
   * Incluir siempre un constructor vacío `public MiDTO() {}` y un constructor de mapeo `public MiDTO(Entidad e)` con guarda `if (e == null) return;` y validaciones de `null` en relaciones anidadas.
3. **Aplanamiento selectivo:**
   * Si el frontend solo necesita mostrar nombre, apellido o DNI en una tabla, aplanar esos campos en el DTO (`dni`, `nombre`, `apellido` o `nombreAlumno`) en lugar de anidar la entidad `Alumno` completa.
   * Mantener los montos financieros como `BigDecimal` (con escala de 2 decimales cuando se calculan) para no perder precisión.
4. **Dónde mapear Entidad -> DTO:**
   * Para endpoints que consultan colecciones de entidades (ej. `CuotaServlet`, `PagoServlet`, `InscripcionServlet`), el **Controller** devuelve las entidades del dominio y el **Servlet** las transforma a DTO justo antes de `gson.toJson(...)`.
   * Excepción: DTOs de cálculo puro/agregado que no corresponden a una entidad (ej. `DeudaAlumnoDTO`) pueden construirse y devolverse directamente desde el Controller.

## 3. Reglas para DTOs de Entrada (Request)
* Para operaciones de negocio (ej. `GenerarCuotasDTO`, `MigrarCicloLectivoDTO`), usar **siempre IDs planos** (`Integer cicloLectivoId`, `List<Integer> alumnosDniPasaron`), nunca entidades anidadas.
* Para CRUD genérico (`ServletGenerico`), respetar la referencia mínima por objeto (`{"id": 1}` o `{"dni": 42150321}`).

## 4. Checklist antes de modificar una salida de la API
* [ ] Todos los campos nuevos del DTO tienen `@Expose`.
* [ ] Ningún campo `@Transient` del modelo quedó afuera por depender de un getter.
* [ ] No hay referencias circulares ni duplicación innecesaria de entidades `EAGER`.
* [ ] Los nombres de campos usan `camelCase` consistente con el resto de la API y con las interfaces TypeScript de Angular.