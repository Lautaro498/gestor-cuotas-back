---
name: universidad-arquitectura
description: Reglas de arquitectura en capas, Jakarta EE, Servlets genéricos y manejo de errores para el proyecto UniversidadJPA. Usar siempre que se cree o modifique un Servlet, Controller o flujo de negocio.
---

# Arquitectura del Proyecto — UniversidadJPA

## 1. Stack Tecnológico (Estricto)
* **Framework:** Jakarta EE puro sobre Apache Tomcat (`jakarta.servlet.*`, `jakarta.persistence.*`).
* **Prohibido:** No usar `javax.*`, Spring Boot (`@RestController`, `@Service`, `@Autowired`, `@Transactional`), Lombok ni Jackson.
* **Serialización:** Exclusivamente **Gson** configurado en `ServletGenerico`.
* **Base de datos:** PostgreSQL mediante JPA/Hibernate (`EntityManagerUtil`).

## 2. Estructura de Paquetes (`org.universidadJPA`)
* `entities`: Entidades JPA que implementan `EntityInterface` (`getId()`, `setId()`).
* `dto`: Objetos de transferencia para entrada (acciones de negocio) y salida (respuestas livianas).
* `data`: DAOs que extienden `DataGenerico<T>`.
* `controller`: Lógica de negocio y validaciones que extienden `ControllerGenerico<T, D>`.
* `servlet`: Endpoints HTTP que extienden `ServletGenerico<T, C>` con `@WebServlet("/api/<recurso>/*")`.
* `filter`: Filtros HTTP (ej. `CorsFilter` en `/*`).

## 3. Reglas de Comunicación entre Capas
1. **Pasaje de entidades del modelo:** Entre `Servlet -> Controller -> DAO` se pasan **objetos del modelo** (`Alumno`, `CicloLectivo`, `Cuota`, etc.), no IDs sueltos ni DTOs de entrada.
   * El **Servlet** lee el JSON/query param, instancia el objeto filtro con su ID/DNI (o desempaca el DTO de entrada) y llama al Controller.
   * El **Controller** valida `null`, IDs, reglas de negocio e hidrata las entidades desde los DAOs.
   * El **DAO** ejecuta persistencia y consultas JPQL.
2. **Validaciones `null`:**
   * En el **Servlet**: solo guardas técnicas de transporte HTTP (`dto == null`, `pathInfo`, `Integer.parseInt`).
   * En el **Controller**: todas las validaciones de negocio (entidad nula, IDs nulos, existencia en BD, rangos, fechas).
3. **Delegación a `ServletGenerico`:**
   * Al sobrescribir `doGet` o `doPost` para rutas o query params específicos (ej. `?alumnoDni=...`, `/generar`, `/migracion`), terminar el bloque con `return;` y delegar el resto a `super.doGet(req, resp)` o `super.doPost(req, resp)`.
   * Usar siempre `"ruta".equals(pathInfo)` para evitar `NullPointerException`.

## 4. Convenciones HTTP y Respuestas de Error
* `Content-Type: application/json` y `UTF-8` en toda respuesta.
* Códigos de estado:
  * `200 OK`: Consultas (`GET`), actualizaciones (`PUT`) y eliminaciones (`DELETE`).
  * `201 Created`: Altas (`POST`) y procesos de generación/migración.
  * `400 Bad Request`: Errores de validación de negocio (`IllegalArgumentException`, `IllegalStateException`, `NumberFormatException`).
  * `404 Not Found`: Registro inexistente en `GET /{id}`.
* **Formato de error obligatorio:**
  ```java
  String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
  resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
  ```
* **Eliminación (`DELETE`):** Recibe el identificador en el body JSON (`{"id": 1}` o `{"dni": 42150321}`), no en la URL.