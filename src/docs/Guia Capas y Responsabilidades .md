# Arquitectura y Responsabilidades por Capa (`UniversidadJPA`)

## Respuesta directa: ¿Dónde va el cálculo de la cuota y la beca?

**Sí, la orquestación le corresponde al `Controller` (`CuotaController`)**, mientras que **la fórmula matemática puntual puede vivir dentro de la propia entidad `Cuota`**.

En tu proyecto, los nombres de paquetes equivalen a una arquitectura clásica de 3 capas más modelo y transferencia:

```text
[ Cliente HTTP / Front ]
         │  JSON
         ▼
┌─────────────────────┐
│      SERVLET        │ ──► Capa Web / Transporte (HTTP, JSON, Status Codes)
└────────┬────────────┘
         │  Objetos Java / DTOs
         ▼
┌─────────────────────┐
│     CONTROLLER      │ ──► Capa de Negocio / Servicio (Reglas, cálculos, validaciones)
└────────┬────────────┘
         │  Entidades
         ▼
┌─────────────────────┐
│        DATA         │ ──► Capa de Acceso a Datos / DAO (JPQL, EntityManager, Transacciones)
└────────┬────────────┘
         │  SQL / JDBC
         ▼
┌─────────────────────┐
│     POSTGRESQL      │
└─────────────────────┘
```

El `Servlet` **nunca** debe calcular descuentos ni consultar si un alumno tiene beca, y la capa `Data` **nunca** debe decidir reglas de negocio (solo guarda o consulta lo que le piden).

---

## 1. Detalle de responsabilidades por paquete

### A. `org.universidadJPA.servlet` (Capa de Transporte / Frontera HTTP)
Es el único punto de contacto con el protocolo HTTP. Su trabajo empieza cuando llega una petición y termina cuando escribe la respuesta.

* **Qué SÍ hace:**
  * Leer parámetros de URL (`request.getParameter("...")`) y rutas (`getPathInfo()`).
  * Deserializar el cuerpo JSON de entrada usando `Gson` hacia una entidad o un DTO.
  * Invocar al método correspondiente del `Controller`.
  * Traducir el resultado o las excepciones del `Controller` a códigos de estado HTTP adecuados:
    * `200 OK` (consultas y actualizaciones exitosas)
    * `201 Created` (altas exitosas)
    * `400 Bad Request` (datos faltantes, formato inválido o regla de negocio incumplida)
    * `404 Not Found` (recurso inexistente)
    * `409 Conflict` (duplicado de clave única, ej. cuota ya generada para ese mes)
    * `500 Internal Server Error` (fallo técnico inesperado)
  * Serializar la respuesta a JSON con `Content-Type: application/json; charset=UTF-8`.
* **Qué NO hace:**
  * No abre ni cierra un `EntityManager`.
  * No contiene `if` de reglas de negocio (como verificar si una inscripción está activa o calcular porcentajes).
  * No escribe consultas JPQL ni SQL.

---

### B. `org.universidadJPA.controller` (Capa de Negocio / Servicio)
Es el cerebro de la aplicación. Orquesta los casos de uso combinando múltiples repositorios (`Data`) antes de persistir cambios.

* **Qué SÍ hace:**
  * **Validaciones de negocio:** Verificar que la `Inscripcion` exista y tenga `activo == true`, que el `mes` esté entre `1` y `12`, o que el importe sea mayor a cero.
  * **Orquestación entre entidades:** Para crear una `Cuota`, consulta la `Inscripcion` en `DataInscripcion`, busca si el alumno tiene una `BecaAlumno` vigente en `DataBecaAlumno` y arma el objeto `Cuota` completo.
  * **Efectos secundarios de negocio:** Al registrar un `Pago` en `PagoController`, suma los pagos acumulados de la `Cuota` y, si cubren el total, marca `cuota.setPagoCompleto(true)` y la actualiza.
  * **Generación de datos derivados:** Generar códigos de pago (`CUO-2026-03-0001`), fechas de vencimiento por defecto o estados iniciales.
  * Lanzar excepciones descriptivas (`IllegalArgumentException`, `IllegalStateException` o excepciones propias de negocio) cuando una regla falla.
* **Qué NO hace:**
  * No importa clases de `jakarta.servlet.*` (`HttpServletRequest`, `HttpServletResponse`).
  * No manipula texto JSON crudo.
  * No ejecuta consultas JPQL directamente (delega todas las consultas a `Data...`).

---

### C. `org.universidadJPA.data` (Capa de Acceso a Datos / DAO)
Abstrae la persistencia con JPA/Hibernate. Para el resto del sistema, funciona como una colección en memoria de objetos persistentes.

* **Qué SÍ hace:**
  * Gestionar el ciclo de vida del `EntityManager` (`EntityManagerUtil.getEntityManager()` y cierre garantizado en bloque `finally`).
  * Controlar transacciones locales (`tx.begin()`, `tx.commit()`, `tx.rollback()` ante errores).
  * Proveer operaciones CRUD estándar (`findById`, `getAll`, `save`, `update`, `delete`).
  * Encapsular consultas específicas en JPQL:
    * `DataInscripcion.findById(id)`
    * `DataBecaAlumno.findBecaVigente(Integer dniAlumno, LocalDate fechaReferencia)`
    * `DataCuota.existsByInscripcionYMes(Integer inscripcionId, Integer mes)`
  * Convertir `NoResultException` en `Optional.empty()` o `null` controlado.
* **Qué NO hace:**
  * No decide qué descuento aplicar ni valida si un alumno está habilitado para cursar.
  * No conoce nada sobre HTTP ni sobre cómo se formatea el JSON de salida.

---

### D. `org.universidadJPA.entities` (Modelo de Dominio)
Representan las tablas relacionales y el estado del negocio. Un buen diseño evita entidades "anémicas" (solo getters y setters) colocando dentro de la entidad los cálculos que dependen exclusivamente de sus propios atributos.

* **Qué SÍ hace:**
  * Definir el mapeo JPA (`@Entity`, `@Table`, `@Id`, `@ManyToOne`, `@JoinColumn`, `@UniqueConstraint`).
  * Definir qué campos viajan en la serialización por defecto mediante `@Expose`.
  * Implementar `equals()` y `hashCode()` consistentes con la clave de negocio o entidad.
  * **Encapsular reglas propias de su estado:** Por ejemplo, que la clase `Cuota` sepa calcular su propio `importe` final a partir de su `importeBase` y una `BecaAlumno`.
* **Qué NO hace:**
  * **Nunca** invoca a una clase `Data...` ni a `EntityManager` desde adentro de una entidad. Una entidad debe seguir siendo un objeto Java puro (POJO).

---

### E. `org.universidadJPA.dto` (Objetos de Transferencia de Datos)
Desacoplan el contrato de la API REST de la estructura interna de la base de datos.

* **Cuándo usarlos:**
  * **De salida (Response DTO):** Cuando una entidad tiene relaciones profundas o bidireccionales que generarían JSON gigantes o bucles infinitos (ej. `PagoItemDTO` para listar pagos sin arrastrar todo el árbol de `Cuota -> Inscripcion -> CicloLectivo -> Curso`).
  * **De entrada (Request DTO):** Cuando el cliente envía parámetros simplificados para ejecutar una acción en lugar de la entidad completa (ej. `GenerarCuotaRequestDTO` con `{ "inscripcionId": 1, "mes": 4, "importeBase": 60000 }`).

---

### F. `org.universidadJPA.config` y `utils` (Infraestructura Transversal)
* `EntityManagerUtil`: Inicializa el `EntityManagerFactory` leyendo credenciales externas (`db.properties` / variables de entorno).
* `GsonUtil`: Configura la instancia única de `Gson` con `excludeFieldsWithoutExposeAnnotation()` y los `TypeAdapter` para `LocalDate` / `LocalDateTime`.
* `AppStartupListener` / `DataSeeder`: Inicialización de datos base al arrancar el contexto web.

---

## 2. Ejemplo práctico: Flujo completo para guardar una `Cuota`

Así se reparte el trabajo entre **Entidad**, **Data**, **Controller** y **Servlet** al dar de alta una cuota:

### Paso 1: La Entidad `Cuota` encapsula el cálculo matemático puro
```java
// Dentro de org.universidadJPA.entities.Cuota
public void aplicarCalculoDeImporte(BecaAlumno becaVigente) {
    if (this.importeBase == null || this.importeBase.compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException("El importe base debe ser mayor a cero.");
    }

    if (becaVigente != null && becaVigente.getBeca() != null) {
        this.becaAlumno = becaVigente;
        BigDecimal porcentaje = BigDecimal.valueOf(becaVigente.getBeca().getDescuento());
        this.porcentajeDescuento = porcentaje;

        BigDecimal factorDescuento = porcentaje.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal montoDescontado = this.importeBase.multiply(factorDescuento);
        this.importe = this.importeBase.subtract(montoDescontado).setScale(2, RoundingMode.HALF_UP);
    } else {
        this.becaAlumno = null;
        this.porcentajeDescuento = BigDecimal.ZERO;
        this.importe = this.importeBase.setScale(2, RoundingMode.HALF_UP);
    }
}
```

### Paso 2: El `Controller` orquesta las consultas y reglas de negocio
```java
// Dentro de org.universidadJPA.controller.CuotaController
public Cuota crearCuota(Integer inscripcionId, Integer mes, BigDecimal importeBase, LocalDate vencimiento) {
    // 1. Validar datos básicos
    if (inscripcionId == null || mes == null || mes < 1 || mes > 12) {
        throw new IllegalArgumentException("Inscripcion o mes invalido.");
    }

    // 2. Buscar y validar la inscripcion
    Inscripcion inscripcion = dataInscripcion.findById(inscripcionId);
    if (inscripcion == null || !Boolean.TRUE.equals(inscripcion.getActivo())) {
        throw new IllegalStateException("La inscripcion no existe o no se encuentra activa.");
    }

    // 3. Evitar duplicados antes de llegar a la excepcion SQL
    if (dataCuota.existeCuota(inscripcionId, mes)) {
        throw new IllegalStateException("Ya existe una cuota generada para esa inscripcion en el mes " + mes);
    }

    // 4. Buscar si el alumno tiene beca vigente para el mes de la cuota
    int anio = inscripcion.getCicloLectivo().getAnioLectivo().getAnio();
    LocalDate fechaCuota = LocalDate.of(anio, mes, 1);
    BecaAlumno becaVigente = dataBecaAlumno.findVigentePorAlumnoYFecha(
            inscripcion.getAlumno().getDni(),
            fechaCuota
    );

    // 5. Armar la entidad y delegarle el calculo matematico
    Cuota nuevaCuota = new Cuota();
    nuevaCuota.setInscripcion(inscripcion);
    nuevaCuota.setMes(mes);
    nuevaCuota.setImporteBase(importeBase);
    nuevaCuota.setVencimiento(vencimiento != null ? vencimiento : LocalDate.of(anio, mes, 10));
    nuevaCuota.setPagoCompleto(false);
    nuevaCuota.setCodigoPago(String.format("CUO-%d-%02d-%d", anio, mes, inscripcionId));
    nuevaCuota.aplicarCalculoDeImporte(becaVigente);

    // 6. Persistir a traves de Data
    return dataCuota.save(nuevaCuota);
}
```

### Paso 3: El `Servlet` solo traduce HTTP $\leftrightarrow$ Java
```java
// Dentro de CuotaServlet.doPost(...)
try {
    GenerarCuotaDTO reqDto = gson.fromJson(request.getReader(), GenerarCuotaDTO.class);
    Cuota creada = cuotaController.crearCuota(
            reqDto.getInscripcionId(),
            reqDto.getMes(),
            reqDto.getImporteBase(),
            reqDto.getVencimiento()
    );
    response.setStatus(HttpServletResponse.SC_CREATED);
    response.getWriter().write(gson.toJson(creada));
} catch (IllegalArgumentException e) {
    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
    response.getWriter().write("{\"error\": \"" + e.getMessage() + "\"}");
} catch (IllegalStateException e) {
    response.setStatus(HttpServletResponse.SC_CONFLICT);
    response.getWriter().write("{\"error\": \"" + e.getMessage() + "\"}");
}
```

---

## 3. Regla rápida de verificación (Checklist)

| Si estás escribiendo... | Y necesitás usar... | Estás en la capa equivocada |
| :--- | :--- | :--- |
| Un `Servlet` | `EntityManager`, `BigDecimal.multiply()`, `DataCuota` | Mover al `Controller` |
| Un `Controller` | `HttpServletRequest`, `response.setStatus()`, `createQuery("SELECT...")` | Mover al `Servlet` (HTTP) o a `Data` (JPQL) |
| Una clase `Data` | Lógica de becas, cálculo de intereses o validación de estado activo | Mover al `Controller` |
| Una `Entity` | `new DataBecaAlumno()` o `EntityManagerUtil` | Mover al `Controller` y pasar el dato por parámetro |