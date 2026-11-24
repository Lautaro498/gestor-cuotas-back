# Guía Completa de Excepciones en Java y JPA/Hibernate

Este documento resume las reglas fundamentales sobre el manejo de excepciones en Java, la diferencia entre excepciones *Checked* y *Unchecked*, el uso de las palabras clave `throw` y `throws`, y la arquitectura recomendada para el manejo centralizado de errores en aplicaciones multicapa con JPA.

---

## 1. Jerarquía de Excepciones en Java

Toda la gestión de errores en Java se basa en la clase base `java.lang.Throwable`. De ella derivan dos ramas principales:

```text
                     java.lang.Throwable
                              │
            ┌─────────────────┴─────────────────┐
            ▼                                   ▼
    java.lang.Error                    java.lang.Exception
   (Fallos de la JVM)                           │
   - OutOfMemoryError           ┌───────────────┴───────────────┐
   - StackOverflowError         ▼                               ▼
                         Excepciones Checked            java.lang.RuntimeException
                         (Heredan de Exception)         (Excepciones Unchecked)
                         - IOException                  - IllegalArgumentException
                         - SQLException                 - IllegalStateException
                         - ParseException               - NullPointerException
                                                        - PersistenceException (JPA)
```

### ¿Qué es `Error`?
Representa fallos críticos e irrecuperables del entorno de ejecución o de la Máquina Virtual de Java (JVM). **Nunca** deben atraparse con `catch` ni declararse con `throws`, ya que el programa no puede recuperarse de ellos (ej. falta de memoria RAM en el servidor).

---

## 2. Diferencia Estructural: Checked vs Unchecked

La diferencia clave radica en **si el compilador de Java exige o no** que manejes la excepción explícitamente.

| Característica | Excepciones Chequeadas (*Checked*) | Excepciones No Chequeadas (*Unchecked*) |
| :--- | :--- | :--- |
| **Clase Padre** | `java.lang.Exception` (sin pasar por `RuntimeException`). | `java.lang.RuntimeException` (y sus hijas). |
| **Control del Compilador** | **Estricto.** Si no la manejas con `try-catch` o la declaras con `throws`, el código **no compila**. | **Ninguno.** Compila normalmente. Si ocurre el error, explota en tiempo de ejecución (*runtime*). |
| **Firma del Método** | Te obliga a colocar `throws NombreExcepcion` en el encabezado si no la capturas localmente. | **No requiere `throws`** en el encabezado. Sube sola por la pila de llamadas (*stack*). |
| **Casos de Uso** | Fallos externos previsibles de los que el programa podría intentar recuperarse (ej. archivo no encontrado, error de socket). | Errores de lógica, datos inválidos, violaciones de estado o fallos técnicos de persistencia. |
| **Ejemplos Típicos** | `IOException`, `SQLException`, `ParseException`. | `NullPointerException`, `IllegalArgumentException`, `IllegalStateException`, `PersistenceException`. |

### ¿Por qué los frameworks modernos (JPA, Hibernate, Spring) usan *Unchecked*?

1. **Evitan la contaminación de firmas (efecto contagio):** Una excepción de base de datos en la capa DAO no puede ser resuelta por el Controller. Con excepciones *checked*, te verías obligado a escribir `throws SQLException` en todas las capas intermedias.
2. **Compatibilidad con Lambdas y Streams:** Las interfaces funcionales de Java (`Function`, `Consumer`, `Predicate`) no soportan excepciones *checked* en sus métodos sin forzar un bloque `try-catch` dentro de la expresión lambda.

---

## 3. Uso Correcto de `throw` vs `throws`

### `throw` (Acción)
Es una sentencia dentro del cuerpo de un método que se utiliza para **disparar o lanzar** una instancia de una excepción.

```java
public void validarImporte(BigDecimal importe) {
    if (importe == null || importe.compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException("El importe debe ser mayor a cero.");
    }
}
```

### `throws` (Declaración)
Es una cláusula en la firma o encabezado del método. Se utiliza **exclusivamente para avisar al compilador** que ese método puede dejar escapar una excepción de tipo *Checked*.

```java
// OBLIGATORIO: Se exige "throws IOException" porque Files.readString lanza una Checked Exception.
public String leerConfiguracion(Path ruta) throws IOException {
    return Files.readString(ruta);
}
```

### Regla Mnemotécnica para `throws`

> **¿Cuándo poner `throws` arriba en la función?**  
> **Únicamente** cuando estés lanzando o llamando a un método que genere una **Checked Exception** y **no** la estés atrapando con `try-catch` ahí mismo. Si la excepción hereda de `RuntimeException` (*Unchecked*), **NUNCA** debes poner `throws` arriba.

---

## 4. Arquitectura de Manejo de Errores por Capas

Para mantener el código limpio y mantenible, las excepciones deben burbujear desde las capas inferiores hasta la capa de presentación (Servlets/Controllers HTTP), centralizando el formateo de respuestas de error.

```text
[ Entidad / Dominio ]   --->  Valida invariantes (Lanza IllegalArgumentException / IllegalStateException)
         │
         ▼
[ DAO (Persistencia) ]  --->  Abre/cierra transacciones. Atrapa PersistenceException de SQLite
         │                    y la re-lanza como AppException (RuntimeException). CERO "throws Exception".
         ▼
[ Controller ]          --->  Orquesta el caso de uso. No usa try-catch ni throws. Deja fluir las excepciones.
         │
         ▼
[ Servlet / API REST ]  --->  ÚNICO PUNTO DE CATCH. Captura RuntimeException y mapea a HTTP 400, 404, 409 o 500.
```

### 1. La Entidad (Dominio)
Valida las reglas de negocio sobre su propio estado.

```java
public void registrarNuevoPago(Pago nuevoPago) {
    if (Boolean.TRUE.equals(this.pagoCompleto)) {
        throw new IllegalStateException("La cuota ya se encuentra completamente pagada.");
    }
    if (nuevoPago.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException("El importe del pago debe ser mayor a cero.");
    }
    // ...
}
```

### 2. Excepción Personalizada de la Aplicación
Debe heredar siempre de `RuntimeException` para no ensuciar las firmas con `throws`.

```java
package org.universidadJPA.exceptions;

public class AppException extends RuntimeException {
    
    public AppException(String message) {
        super(message);
    }

    // Constructor que preserva la causa original (stack trace)
    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

### 3. Capa DAO (`DataGenerico`)
Mantiene la gestión limpia del `EntityManager` y sus transacciones sin propagar `throws Exception`.

```java
public T add(T entidad) {
    EntityManager em = EntityManagerUtil.getEntityManager();
    try {
        em.getTransaction().begin();
        em.persist(entidad);
        em.getTransaction().commit();
        return entidad;
    } catch (Exception e) {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
        // Preserva el stack trace pasando "e" como causa
        throw new AppException("Error al guardar en la base de datos: " + e.getMessage(), e);
    } finally {
        em.close();
    }
}
```

### 4. Capa Controller
Queda 100% limpia sin `try-catch` innecesarios y sin `throws` en sus firmas.

```java
public Cuota registrarPago(Integer cuotaId, Pago nuevoPago) {
    Cuota cuota = cuotaDao.getById(cuotaId);
    if (cuota == null) {
        throw new IllegalArgumentException("La cuota no existe.");
    }

    cuota.registrarNuevoPago(nuevoPago);
    return cuotaDao.update(cuota);
}
```

### 5. Capa Servlet (Filtro Final Centralizado)
Es el único lugar que atrapa los errores y traduce excepciones de Java a códigos de respuesta HTTP en formato JSON.

```java
@Override
protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    resp.setContentType("application/json");
    resp.setCharacterEncoding("UTF-8");

    try {
        T entidad = gson.fromJson(req.getReader(), claseEntidad);
        T guardada = controller.add(entidad);

        resp.setStatus(HttpServletResponse.SC_CREATED); // 201
        resp.getWriter().print(gson.toJson(guardada));

    } catch (IllegalArgumentException e) {
        // Datos de entrada invalidos o faltantes
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400
        resp.getWriter().print(gson.toJson(Map.of("error", e.getMessage())));

    } catch (IllegalStateException e) {
        // Conflicto con el estado actual del recurso (ej: cuota ya pagada)
        resp.setStatus(HttpServletResponse.SC_CONFLICT); // 409
        resp.getWriter().print(gson.toJson(Map.of("error", e.getMessage())));

    } catch (AppException e) {
        // Error controlado de persistencia o infraestructura
        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500
        resp.getWriter().print(gson.toJson(Map.of("error", e.getMessage())));

    } catch (Exception e) {
        // Errores no previstos (NullPointerException inesperado, etc.)
        e.printStackTrace(); // Log en consola del servidor
        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500
        resp.getWriter().print(gson.toJson(Map.of("error", "Error interno del servidor.")));
    }
}
```

---

## 5. Resumen de Buenas Prácticas

1. **Heredar de `RuntimeException`:** Crea tus excepciones personalizadas (`AppException`, `NegocioException`) extendiendo `RuntimeException`.
2. **Eliminar `throws Exception`:** Elimina la declaración `throws Exception` de las interfaces y clases de tus DAOs y Controladores.
3. **Preservar la Causa:** Al hacer `catch` de un error técnico (ej. `PersistenceException`) para relanzar tu propia excepción, pasa siempre el objeto `e` original al constructor (`new AppException("mensaje", e)`).
4. **No Atrapar Silenciosamente:** Evita bloques `catch` vacíos o que solo impriman en consola sin relanzar ni manejar la excepción.
5. **Centralizar en la Capa Superior:** Deja que los errores fluyan libremente hasta los Servlets o la capa API HTTP para convertirlos en respuestas formateadas.