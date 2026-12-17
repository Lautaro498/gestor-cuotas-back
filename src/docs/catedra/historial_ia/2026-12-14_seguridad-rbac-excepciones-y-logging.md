# Historial IA — Seguridad (Fases 5 y 6), Unificación de Excepciones y Logging (SLF4J + Logback)

- **Proyecto:** UniversidadJPA
- **Fecha de la sesión:** 13–14 de diciembre de 2026
- **Commits asociados:** `9d62fd9` y `c2794c7`
- **Temas trabajados:**
  1. Implementación de Seguridad Fases 5 y 6: filtro JWT (`AuthFilter`), orden de filtros en `web.xml`, control de acceso por roles (**RBAC**) y protección **Anti-IDOR**.
  2. Auditoría y limpieza de `TODO`s del proyecto y actualización de autenticación en toda la batería de pruebas `.http`.
  3. Diseño e implementación de una jerarquía unificada de excepciones con códigos HTTP estrictos y traducción de errores de PostgreSQL/JPA.
  4. Incorporación de logging de transacciones, seguridad y errores con **SLF4J + Logback**.

---

## 1. Objetivo inicial pedido por el usuario

La conversación abarcó dos grandes objetivos encadenados:

1. **Seguridad Fases 5 y 6 (JWT, RBAC y Anti-IDOR):** Completar las fases finales de seguridad del backend protegiendo los endpoints bajo `/api/*` con validación de JWT en un filtro, restringiendo operaciones según el rol del usuario (`DIRECTOR`, `SECRETARIO`, `ALUMNO_PADRE`), impidiendo accesos indebidos a datos de terceros (Anti-IDOR) y dejando sincronizados la documentación OpenAPI, la guía para Angular y los archivos de prueba `.http`, junto con un detalle claro de lo implementado para poder comprenderlo y defenderlo.
2. **Unificación de excepciones y logging:** Una vez cerrada y depurada la etapa de seguridad (incluyendo revisión de `TODO`s), el usuario pidió auditar todas las excepciones usadas en la aplicación —al detectar inconsistencias entre DAOs, Controllers y Servlets— y elaborar un plan (`/plan`) para unificarlas de forma coherente en toda la arquitectura, sumando posteriormente un sistema de logging para transacciones y errores.

---

## 2. Plan o enfoque propuesto inicialmente por la IA

### Bloque A — Seguridad Fases 5 y 6 (`implementation_plan.md`)
La IA propuso un diseño en dos fases respetando la arquitectura `Filter -> Servlet -> Controller -> DAO`:
- **Fase 5 (`AuthFilter` y `web.xml`):**
  - Crear `AuthFilter` (sin `@WebFilter`) para interceptar `/api/*`, dejar públicos únicamente los preflights `OPTIONS` y `POST /api/auth/login`, validar el header `Authorization: Bearer <token>` con `JwtUtil`, inyectar `usuarioId` y `rol` como atributos del `HttpServletRequest` y responder `401 Unauthorized` en JSON ante token ausente, inválido o expirado.
  - Quitar `@WebFilter` de `CorsFilter` y registrar ambos filtros en `WEB-INF/web.xml` en orden estricto (`CorsFilter` primero, `AuthFilter` después) para asegurar cabeceras CORS válidas incluso en respuestas `401`/`403`.
- **Fase 6 (RBAC y Anti-IDOR centralizados):**
  - Incorporar helpers reutilizables en `ServletGenerico` (`getUsuarioId`, `getRol`, `requerirRoles`, `verificarAccesoAAlumno`, `escribirForbidden`) y *hooks* sobrescribibles (`getRolesLecturaGlobal`, `getRolesLecturaIndividual`, `getRolesEscritura`, `extraerDniPropietario`) para evitar duplicación y cerrar brechas IDOR en consultas `GET /{id}`.
  - En `PagoServlet`, hidratar la cuota mediante `CuotaController` antes de listar pagos por `?cuotaId` para validar la propiedad del alumno.
  - Consultar dos decisiones de negocio antes de escribir código: si `DIRECTOR` debía quedar restringido a solo lectura en entidades operativas (`Alumno`, `Inscripcion`, `Cuota`, `Pago`) como indicaba la guía base, y cómo repartir el alta/gestión de cuentas en `/api/usuarios/*` entre `DIRECTOR` y `SECRETARIO`.

### Bloque B — Unificación de Excepciones y Logging (`plan_unificacion_excepciones.md`)
Tras auditar todas las capas, la IA propuso:
- Eliminar la clase `entities/AppException.java` (checked y en desuso) y crear una jerarquía plana de excepciones *unchecked* (`RuntimeException`) en `org.universidadJPA.exceptions` (proponiendo inicialmente `ConflictoNegocioException` junto a `RecursoNoEncontradoException`, `AutenticacionException` y `AppException`).
- Eliminar todas las cláusulas `throws Exception` de `ControllerInterface`, `ControllerGenerico`, los Controllers específicos y los DAOs.
- Centralizar toda la traducción `Exception -> HTTP JSON` en una nueva clase `HttpErrorUtil`, evitando bloques `catch` repetidos en los Servlets y evitando la doble envoltura de excepciones en `DataGenerico`.
- Consultar al usuario si prefería códigos HTTP estrictos (`400`, `401`, `403`, `404`, `409`, `500`) y la traducción completa de códigos SQLState de PostgreSQL.

---

## 3. Problemas detectados, correcciones y cambios de rumbo pedidos por el usuario durante la iteración

A lo largo de la iteración, el usuario realizó definiciones funcionales, revisiones críticas de código y correcciones puntuales que moldearon el diseño final:

1. **Ajustes a la matriz de permisos RBAC (Bloque A):**
   - **Permisos del `DIRECTOR`:** En contra de la guía inicial que limitaba al director a consulta en entidades operativas, el usuario definió que **`DIRECTOR` puede ejecutar todos los métodos** en todos los recursos (acceso total).
   - **Jerarquía en `/api/usuarios/*`:** Definió que **solo `DIRECTOR` puede crear, modificar o eliminar cuentas de `DIRECTOR` y `SECRETARIO`**, mientras que **`SECRETARIO` únicamente puede gestionar cuentas `ALUMNO_PADRE`** (bloqueando cualquier intento de escalación de privilegios con `403 Forbidden`).
2. **Auditoría y limpieza dirigida de `TODO`s:**
   - El usuario solicitó revisar todos los `TODO`s pendientes y resolvió caso por caso: renombrar `AUTH_ALUMNO_DAO` a `alumnoDao` (camelCase coherente con el proyecto), reutilizar `getRolesEscritura()` / `getRolesLecturaGlobal()` en sub-endpoints, corregir `DataCuota.getDefaultOrderBy()` para ordenar correctamente por año lectivo, mes e ID, conservar notas/comentarios personales de diseño en `ServletGenerico`, `CuotaServlet` y `CuotaController`, y eliminar los `TODO`s ya verificados.
3. **Cobertura de autenticación en archivos `.http`:**
   - Al consultar si la etapa de seguridad estaba cerrada, se detectó que 7 archivos `.http` heredados todavía no enviaban JWT. El usuario pidió actualizarlos todos agregando el login inicial de `DIRECTOR` y `Authorization: Bearer {{director_token}}`.
4. **Decisiones de diseño sobre excepciones y logging (Bloque B):**
   - **Códigos HTTP estrictos y cero filtración técnica:** Confirmó mantener códigos estrictos (`400`, `401`, `403`, `404`, `409`, `500`), traducir todos los errores de PostgreSQL (`23505`, `23503`, `23502`) y no exponer mensajes técnicos crudos como mensaje principal al usuario, devolviendo en errores `500` una explicación amigable más un **código de correlación** (`codigoError`, ej. `ERR-A7F3C912`) para localizar la traza en el log.
   - **Renombre de excepción de negocio:** Solicitó cambiar `ConflictoNegocioException` por **`ReglaNegocioException`**.
   - **Logging con SLF4J + Logback:** Propuso e incorporó al plan **SLF4J + Logback (`logback-classic`)** para registrar transacciones (`TX COMMIT`/`TX ROLLBACK`), eventos de autenticación/seguridad y errores.
   - **Campo temporal `detalleTecnico` para la cursada:** Pidió agregar un campo opcional `detalleTecnico` en las respuestas HTTP `500` para facilitar la depuración durante la materia, implementado en **una única línea claramente comentada** en `HttpErrorUtil` para poder desactivarlo al pasar a producción comentando solo esa línea.
5. **Problemas detectados y corregidos durante la implementación y revisión posterior:**
   - **Error de compilación en `DataPago`:** Al compilar con Maven (usando el binario embebido de IntelliJ `/opt/IDEA-IntelliJ/plugins/maven-plugin/lib/maven3/bin/mvn`), falló la llamada `cuota.isPagoCompleto()` porque `Cuota.pagoCompleto` es `Boolean` y su getter es `getPagoCompleto()`. Se corrigió y se verificó `BUILD SUCCESS`.
   - **Detección de `PersistenceException` demasiado amplia tras revisión del usuario:** Al revisar las 5 dudas que el usuario dejó en `TODO`s luego de la implementación (`getClass()` en `DataGenerico`, uso de `while` sobre `Throwable`, uso de `StringBuilder` y posible exposición de `e.getCause()` en `ReglaNegocioException`), se detectó que `DataCuota` y `DataInscripcion` atrapaban `e instanceof PersistenceException` como duplicado `409`, lo cual ocultaría errores de conexión o `NOT NULL` en lotes. El usuario pidió corregirlo dejando estrictamente `"23505".equals(extraerSqlState(e))`, documentar con comentarios el uso de `StringBuilder` y el recorrido `while` sobre la cadena de causas `Throwable`, y borrar los `TODO`s de dudas.

---

## 4. Resultado final implementado (archivos y decisiones clave)

### Seguridad: Filtro JWT, RBAC y Anti-IDOR
- `src/main/java/org/universidadJPA/filter/AuthFilter.java` *(nuevo)*: Validación de JWT en `/api/*` (excepto `OPTIONS` y `POST /api/auth/login`), propagación de `usuarioId`/`rol` y registro `WARN` ante rechazos `401`.
- `src/main/java/org/universidadJPA/filter/CorsFilter.java` y `src/main/webapp/WEB-INF/web.xml`: Orden explícito `CorsFilter -> AuthFilter` sobre `/api/*`.
- `src/main/java/org/universidadJPA/servlet/ServletGenerico.java`: Helpers `getUsuarioId`, `getRol`, `requerirRoles`, `verificarAccesoAAlumno`, `escribirForbidden` (con log `WARN` de auditoría) y *hooks* `getRolesLecturaGlobal`, `getRolesLecturaIndividual`, `getRolesEscritura` y `extraerDniPropietario`.
- Servlets protegidos: `AlumnoServlet`, `AnioLectivoServlet`, `BecaServlet`, `BecaAlumnoServlet`, `CicloLectivoServlet`, `CuotaServlet`, `CursoServlet`, `InscripcionServlet`, `PagoServlet` y `UsuarioServlet` (incluyendo la regla jerárquica de `SECRETARIO` solo sobre `ALUMNO_PADRE` y protección Anti-IDOR en todos los recursos vinculados a alumnos).

### Jerarquía de Excepciones, Traducción HTTP y Logging
- `pom.xml`: Agregada dependencia `ch.qos.logback:logback-classic:1.5.12`.
- `src/main/resources/logback.xml` *(nuevo)*: Appenders `STDOUT` y `RollingFileAppender` diario en `${catalina.base:-.}/logs/universidad-app.log` (retención 30 días), nivel `INFO` para `org.universidadJPA` y `WARN` para `org.hibernate`.
- `src/main/java/org/universidadJPA/entities/AppException.java` *(eliminado)*.
- `src/main/java/org/universidadJPA/exceptions/` *(nuevas excepciones unchecked)*:
  - `AppException.java` (`500` — fallos técnicos/infraestructura/BD).
  - `AutenticacionException.java` (`401` — credenciales inválidas o cuenta inactiva).
  - `RecursoNoEncontradoException.java` (`404` — entidad o referencia inexistente).
  - `ReglaNegocioException.java` (`409` — duplicados, solapamiento de becas, inmutabilidad de pagos, ciclo vigente/sin inscripciones, FK en uso).
- `src/main/java/org/universidadJPA/util/HttpErrorUtil.java` *(nuevo)*: Traducción centralizada de excepciones a HTTP (`400`/`401`/`403`/`404`/`409`/`500`), generación de `codigoError` (`ERR-XXXXXXXX`), línea única comentable para `detalleTecnico` en `500` y registro en SLF4J (`WARN` para `4xx`, `ERROR` con stack trace completo para `500`).

### Refactorización por capas (`data/`, `controller/`, `servlet/`)
- **Capa DAO:** `DataGenerico.java` incorpora `Logger` polimórfico (`LoggerFactory.getLogger(getClass())`), `traducirErrorPersistencia(...)` (sin doble envoltura; mapea SQLState PostgreSQL `23505`, `23503`, `23502`), `extraerSqlState(...)` recorriendo `getCause()` y logs `TX COMMIT`/`TX ROLLBACK`. Actualizados `DataAlumno`, `DataBecaAlumno`, `DataCuota` (con orden por defecto corregido y chequeo estricto de `23505`), `DataInscripcion` (chequeo estricto de `23505` en lotes y migración), `DataPago` (inmutabilidad `409`, cuota inexistente `404` y logs de pago) y `DataUsuario`.
- **Capa Controller:** Eliminados todos los `throws Exception` en `ControllerInterface`, `ControllerGenerico` y los 10 Controllers (`AlumnoController`, `AnioLectivoController`, `BecaController`, `BecaAlumnoController`, `CicloLectivoController`, `CuotaController`, `CursoController`, `InscripcionController`, `PagoController`, `UsuarioController`), reclasificando cada `throw` según la nueva jerarquía.
- **Capa Servlet:** Todos los `catch` de `ServletGenerico` y los 7 Servlets específicos (`AlumnoServlet`, `AuthServlet`, `BecaAlumnoServlet`, `CuotaServlet`, `InscripcionServlet`, `PagoServlet`, `UsuarioServlet`) delegados en `HttpErrorUtil.manejarExcepcion(req, resp, e)`. `AuthServlet` registra `LOGIN OK` (`INFO`) y `LOGIN FAIL` (`WARN`, sin contraseñas). `LocalDateAdapterUtil` depurado para no exponer nombres internos de clases Java.

### Documentación, Contrato API y Pruebas HTTP
- `src/main/webapp/openApi2.yaml`: Esquema `bearerAuth`, respuestas reutilizables `UnauthorizedError` (`401`), `ForbiddenError` (`403`), `NotFoundError` (`404`) y `ConflictError` (`409`), campos opcionales `codigoError` y `detalleTecnico` en `ErrorResponse`, y rutas sincronizadas (validado con `yaml.safe_load`).
- `src/docs/Guia API_Universidad.md`: Documentados el flujo JWT/interceptor Angular, la matriz de permisos por rol, la tabla de códigos HTTP estrictos y la interfaz TypeScript `ErrorResponse` actualizada.
- `src/test/*.http` (`authTest.http`, `apiTest.http`, `cicloLectivoTest.http`, `constructorFile.http`, `cuotasPagos.http`, `cursoTest.http`, `inscripcionTest.http`, `test-validaciones.http`): Todos autenticados con JWT y actualizados con los códigos esperados (`401`, `403`, `404`, `409`).
- **Verificación:** Compilación limpia (`mvn compile` → `BUILD SUCCESS`, 73 clases con Java 21), cero `throws Exception` en `controller/` y `data/`, y validación sintáctica de `openApi2.yaml`.
