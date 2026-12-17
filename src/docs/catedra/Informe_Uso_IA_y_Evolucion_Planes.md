# Informe de Implementación de Inteligencia Artificial y Evolución de Planes — `UniversidadJPA`

> **Propósito:** Documentar de manera transparente cómo se integró la Inteligencia Artificial (agentes de desarrollo asistido) en el proceso de ingeniería de **UniversidadJPA**, qué mecanismos de control se implementaron para gobernar su comportamiento, qué planes técnicos se formularon en cada etapa y cómo fueron revisados, corregidos y adaptados por el desarrollador humano para cumplir estrictamente con los requerimientos académicos y de negocio.  
> **Fecha:** 17/12/2026

---

## 1. Metodología de Trabajo Humano–IA

La Inteligencia Artificial **no reemplazó el diseño ni la arquitectura base** del proyecto: el núcleo funcional inicial (entidades JPA, genéricos `ServletGenerico`/`ControllerGenerico`/`DataGenerico`, migración a PostgreSQL, lógica de becas, cuotas, pagos e inscripciones — commits `62ef202` a `55e7204`) fue construido y consolidado manualmente. A partir de esa base sólida, la IA se incorporó bajo un flujo disciplinado de **ingeniería asistida por agente**:

```mermaid
flowchart LR
    REQ["1. Requerimiento humano<br/>(objetivo + restricciones)"] --> PLAN["2. Modo /plan<br/>(análisis del código +<br/>plan técnico + preguntas abiertas)"]
    PLAN --> REV["3. Revisión humana<br/>(correcciones de negocio,<br/>estilo y arquitectura)"]
    REV --> IMP["4. Ejecución controlada<br/>(guiada por Skills y AGENTS.md)"]
    IMP --> VER["5. Verificación y auditoría<br/>(Maven, JUnit 5, IDE warnings,<br/>revisión de TODOs y git diff)"]
    VER -->|"Si hay ajustes"| REV
```

### Mecanismos de Gobernanza creados para controlar al Agente

Para evitar que el agente introdujera frameworks prohibidos (como Spring Boot o Lombok), rompiera la arquitectura en capas o sobrecargara el equipo local, se implementaron dos niveles de reglas persistentes versionadas en el propio repositorio:

1. **Skills específicos del proyecto (`skills/universidad-*/SKILL.md`):**
   * **`universidad-arquitectura`:** impone Jakarta EE puro (`jakarta.*`), prohíbe `javax.*`/Spring/Lombok/Jackson, exige pasaje de entidades del modelo (`Servlet → Controller → DAO`) y delegación en `ServletGenerico`.
   * **`universidad-gson-dtos`:** exige `@Expose` obligatorio en todo campo serializado, fechas ISO `"YYYY-MM-DD"`, DTOs planos y mapeo Entidad→DTO en Servlets.
   * **`universidad-jpa-hibernate`:** regula gestión manual de `EntityManager` y transacciones, prohíbe `CascadeType.ALL`/`orphanRemoval` indebidos en colecciones padre, exige evitar N+1, batching cada 50 registros y `LockModeType.PESSIMISTIC_WRITE` en pagos.
   * **`universidad-contrato-api`:** obliga a sincronizar `Guia API_Universidad.md`, `openApi2.yaml` y archivos `.http` en el mismo cambio que modifica cualquier endpoint o DTO.
2. **Regla operativa de máquina (`AGENTS.md` en la raíz):**
   * Creada a pedido del desarrollador tras observar alto consumo de CPU/RAM al ejecutar toda la suite de tests junta: exige ejecutar pruebas **de a una clase por vez** (`mvn -o test -Dtest=<NombreClase>`), evitar `mvn clean` innecesarios y mantener `hibernate.connection.pool_size=1` en SQLite de pruebas.

---

## 2. Línea Temporal de Uso de IA en el Proyecto

| Etapa | Fecha | Foco Principal | Evidencia / Artefacto |
| :---: | :---: | :--- | :--- |
| **Etapa 0** | Nov 2025 | Revisión preliminar del Modelo de Dominio / DER (X.IA) | `INT_ART_MIN - Relevamiento inicial.docx` |
| **Etapa 1** | 02/12/2026 | DTOs planos de salida, creación de Skills y Guía Angular | Commits `f879518`, `032fb16`, `skills/universidad-*` |
| **Etapa 2** | 03/12/2026 | Paginación opcional retrocompatible en filtros y contrato OpenAPI | `historial_ia/2026-12-03_paginacion-filtros-y-documentacion-api.md`, `ebaa9bd` |
| **Etapa 3** | 13–14/12/2026 | Seguridad (JWT, RBAC, Anti-IDOR), Unificación de Excepciones y Logging SLF4J/Logback | `historial_ia/2026-12-14_seguridad-rbac-excepciones-y-logging.md`, `9d62fd9`, `c2794c7` |
| **Etapa 4** | 14–16/12/2026 | Auditoría de 48 warnings del IDE, CVE Logback, seguridad JPQL y `GET /api/auth/check-status` | `historial_ia/2026-12-15_warnings_ide_y_check_status.md`, `6e7be92` |
| **Etapa 5A** | 16/12/2026 | Enriquecimiento de DTOs, filtros combinables, legajo consolidado, `motivoBaja` y suite JUnit 5 | `implementation_plan.md`, commit `1c22547` |
| **Etapa 5B** | 16/12/2026 | Optimización de legajo liviano (`resumenCuotas`), `Cuota.pagos` `LAZY`, `GET /api/cuotas/resumen`, limpieza de warnings/TODOs y `AGENTS.md` | `implementation_plan_optimizacion_cuotas_legajo.md`, `walkthrough.md`, `AGENTS.md` |
| **Etapa 6** | 16–17/12/2026 | Consulta `GET /api/usuarios/{id}/alumnos` (solo `dni` y `nombre`) y módulo **Dashboard Administrativo** (`GET /api/dashboard/resumen`) con agregaciones JPQL y suite dedicada | Commit `e0bb586`, `DashboardServlet`/`Controller`/`DataDashboard`, `DashboardIntegracionYSeguridadTest` |

---

## 3. Detalle de Planes Propuestos y Cómo se Modificaron por Intervención Humana

### Etapa 0 — Análisis Preliminar del Dominio (Noviembre 2025)
* **Plan / propuesta inicial de la IA (X.IA):** Propuso un DER preliminar con 10 tablas donde `Cuota ↔ Pago` era una relación **1:1**, `Inscripcion` guardaba `Mes` y `Año` en lugar de una entidad `CicloLectivo`, y existía una entidad `Recibo` con PDFs binarios y `Cuenta_Bancaria`.
* **Modificación humana:** Al pasar al diseño real en JPA (`UniversidadJPA`), se descartó la relación 1:1 para permitir **pagos parciales acumulativos (`Cuota 1:N Pago`)**, se normalizó la estructura escolar en `AnioLectivo + Curso → CicloLectivo → Inscripcion`, se separó el catálogo `Beca` de la asignación temporal `BecaAlumno`, y se consolidó la identidad en una única tabla `Usuario` con `Rol` en vez de duplicar tablas `Alumno` y `Administrativo` con credenciales separadas.

---

### Etapa 1 — DTOs Planos y Estandarización con Skills (2 de diciembre de 2026)
* **Problema detectado:** Al integrar con Angular, serializar entidades JPA con `FetchType.EAGER` producía árboles JSON inflados y repetitivos, además de omitir campos calculados `@Transient` de `Cuota`.
* **Plan ejecutado (commit `f879518` — *"Todo hecho con Agente IA - Verificado por humano"*):** Se introdujeron los DTOs planos `*ResponseDTO` y contenedores `*PorCicloDTO` / `PagosPorCuotaDTO`, separando la lógica de dominio del contrato JSON. Como resultado de esta iteración se redactaron las 4 skills en `skills/universidad-*` para que cualquier intervención futura de IA respetara exactamente esta arquitectura.

---

### Etapa 2 — Paginación Retrocompatible en Filtros y Sincronización de Contrato (3 de diciembre de 2026)
* **Plan inicial propuesto por la IA:** Mantener 100% retrocompatibilidad agregando métodos `*Paginado` paralelos (`T[]` sin `?page=&size=` vs `PaginaDTO<T>` con paginación), crear `InscripcionesPorCicloPaginadoDTO` para no romper `InscripcionesPorCicloDTO` y actualizar `Guia API_Universidad.md`, `openApi2.yaml` y `Diagrama DTOs.md`.
* **Problemas detectados y correcciones aplicadas durante la iteración:**
  1. Se detectó un `ORDER BY` inválido en `DataInscripcion.getDefaultOrderBy()` que referenciaba `e.apellido` (inexistente en `Inscripcion`), corregido a `e.fechaInscripcion DESC, e.id DESC`.
  2. Se detectó que `DataAlumno` heredaba `e.id ASC` cuando su clave primaria es `dni`; se corrigió a `e.apellido ASC, e.nombre ASC, e.dni ASC`.
  3. Se agregaron criterios de desempate (`e.id ASC`) para paginación determinística y se corrigió el manejo de `IllegalArgumentException` en `ServletGenerico` y `AlumnoServlet` para devolver `400 Bad Request` en lugar de `500`.

---

### Etapa 3 — Seguridad (Fases 5 y 6), Unificación de Excepciones y Logging (13–14 de diciembre de 2026)

Esta etapa comprendió dos planes formales (`/plan`) con fuerte dirección del desarrollador humano:

#### Plan 3A — Seguridad JWT, RBAC y Anti-IDOR (`9d62fd9`)
* **Propuesta inicial de la IA:** Implementar `AuthFilter` detrás de `CorsFilter` en `WEB-INF/web.xml`, centralizar helpers RBAC/Anti-IDOR en `ServletGenerico` y consultar al usuario las reglas de permisos de `DIRECTOR` y `/api/usuarios` (la guía preliminar limitaba al `DIRECTOR` a lectura en entidades operativas).
* **Modificaciones pedidas por el usuario:**
  1. **Rechazo de la restricción al `DIRECTOR`:** el usuario definió que `DIRECTOR` debe tener **acceso total** sobre todos los recursos y verbos HTTP.
  2. **Regla jerárquica en `/api/usuarios`:** el usuario estableció que `SECRETARIO` solo puede gestionar cuentas `ALUMNO_PADRE` sin posibilidad de crear, editar, borrar ni escalar roles hacia `DIRECTOR` o `SECRETARIO`.
  3. **Auditoría de `TODO`s y pruebas `.http`:** a pedido del usuario se revisaron todos los `TODO`s pendientes, se renombró `AUTH_ALUMNO_DAO` a `alumnoDao`, se corrigió `DataCuota.getDefaultOrderBy()` y se actualizaron los 7 archivos `.http` heredados para incluir login JWT automático.

#### Plan 3B — Unificación de Excepciones y Logging (`c2794c7`)
* **Propuesta inicial de la IA:** Eliminar `entities/AppException` (checked), quitar todos los `throws Exception` de Controllers/DAOs, centralizar respuestas en `HttpErrorUtil` y crear `ConflictoNegocioException`, `RecursoNoEncontradoException`, `AutenticacionException` y `AppException`.
* **Modificaciones y correcciones pedidas por el usuario:**
  1. **Renombre semántico:** cambió `ConflictoNegocioException` por **`ReglaNegocioException`** para mayor claridad de dominio.
  2. **Incorporación de Logging SLF4J + Logback:** el usuario amplió el plan sumando auditoría en archivo rotativo diario (`universidad-app.log`) para transacciones (`TX COMMIT`/`ROLLBACK`), seguridad y errores `500` con código de correlación `ERR-XXXXXXXX`.
  3. **Campo `detalleTecnico` configurable en una línea:** pidió incluirlo en respuestas `500` solo para depuración durante la cursada, aislado en una única línea comentada en `HttpErrorUtil` para apagarlo en producción.
  4. **Corrección crítica tras revisión humana de `TODO`s:** el usuario cuestionó que `DataCuota` y `DataInscripcion` atraparan `PersistenceException` genérica como `409 Conflict` (lo que habría enmascarado caídas de BD o errores `NOT NULL`). Se corrigió dejando estrictamente `"23505".equals(extraerSqlState(e))` y se documentó el recorrido `while` de causas `Throwable`.

---

### Etapa 4 — Auditoría de 48 Warnings del IDE y `GET /api/auth/check-status` (14–16 de diciembre de 2026)

* **Plan inicial propuesto por la IA:** Actualizar `logback-classic` a `1.6.8` (mitigación de CVEs), arreglar `$ref + nullable` en `openApi2.yaml`, usar `@SuppressWarnings` en métodos de `ServletGenerico`, eliminar código muerto y los 4 `@Override getRolesEscritura()`, y suprimir el warning de SQL inseguro en `DataGenerico.ejecutarPaginado`.
* **Modificaciones y reglas estrictas impuestas por el usuario:**
  1. **Prohibición de silenciar warnings sin justificación:** el usuario frenó el uso de `@SuppressWarnings` y exigió revertirlos, dejando en su lugar **comentarios explicativos** de por qué es seguro ignorarlos.
  2. **Conservar código muerto comentado:** en lugar de borrar métodos reemplazados (`generarInscripcionesDesdeListado`, `updateFromList`, `getTotalPagadoPorCuota`, `MAX_PAGE_SIZE`), exigió comentarlos explicando el motivo de su reemplazo (valor didáctico para la defensa).
  3. **Sincronizar relaciones bidireccionales JPA:** en vez de eliminar `addInscripcion`, `addBecaAsignada` y `addAlumno`, pidió corregirlos para mantener sincronizados ambos lados de la relación.
  4. **Endurecimiento real de `DataGenerico.ejecutarPaginado`:** en lugar de suprimir el warning de SQLi o reescribir a `CriteriaBuilder`, solicitó validaciones por **lista blanca (regex allowlist)** para entidad, `WHERE` y `ORDER BY`, verificadas luego con 8 payloads maliciosos vía `jshell`.
  5. **Separación estricta de capas:** confirmó refactorizar `ServletGenerico` para usar `AlumnoController` en lugar de `DataAlumno` directo y conservar `getRolesEscritura()` explícito en cada servlet.
  6. **Plan 4B (`GET /api/auth/check-status`):** el usuario eligió renovar el JWT en cada chequeo de sesión y reutilizar `LoginResponseDTO` (`{ token, email, rol }`), verificando siempre `activo = true` en PostgreSQL.

---

### Etapa 5 — Optimización de Contrato REST, Legajo Liviano, KPIs y Tests Automatizados (16 de diciembre de 2026)

Esta etapa evolucionó a través de **dos planes consecutivos (`/plan`)** y un ciclo de revisión humana de calidad:

#### Plan 5A — Enriquecimiento de DTOs, Filtros Combinables, Legajo y `motivoBaja` (`implementation_plan.md`)
* **Propuesta y puntos consultados por la IA:**
  * Unificar `nombreAlumno` a `"Apellido, Nombre"` en los 4 DTOs de respuesta (incluyendo el cambio en `CuotaResponseDTO` que antes devolvía `"Nombre Apellido"`).
  * Agregar filtros combinables en `Cuota`, `Pago`, `Inscripcion` y `Alumno` (`?q=`), legajo consolidado `GET /api/alumnos/{dni}/detalle`, vínculo familiar por rol en `GET /api/alumnos/{dni}`, campo `motivoBaja` (entidad + script SQL + limpieza automática si `activo == true` + motivo automático en migración).
  * Eliminar N+1 mediante `JOIN FETCH` y resolver paginación con colecciones en 2 pasos (`COUNT` → IDs paginados → `JOIN FETCH WHERE id IN :ids`).
  * Incorporar **JUnit 5 (`5.13.2`)** + `persistence.xml` de test con SQLite para verificar automáticamente DTOs, JPQL y seguridad RBAC/Anti-IDOR.
* **Hallazgo corregido durante la ejecución:** la primera corrida de tests en SQLite demoró varios minutos por contención del pool por defecto de Hibernate (20 conexiones contra un único escritor SQLite); se fijó `hibernate.connection.pool_size=1`, bajando la suite completa de >3 minutos a ~8 segundos.

#### Plan 5B — Evolución a Legajo Liviano, `Cuota.pagos` `LAZY` y `GET /api/cuotas/resumen` (`implementation_plan_optimizacion_cuotas_legajo.md`)
* **Cambio de arquitectura impulsado por el usuario (para escalabilidad real en Angular):**
  * Al evaluar el consumo real desde el frontend, el usuario detectó que devolver el arreglo `cuotas[]` completo (con todos sus pagos) dentro de `GET /api/alumnos/{dni}/detalle` y el arreglo `pagos[]` dentro de cada cuota de `GET /api/cuotas` no escalaba para historiales largos.
  * Pidió un nuevo `/plan` para: (1) reemplazar `cuotas[]` por `resumenCuotas` agregado en BD; (2) quitar `pagos` de los listados de cuotas calculando `totalPagado`, `saldoPendiente`, `cantidadPagos` y `estado` por agregación `SUM`/`COUNT` por página; (3) invertir el orden por alumno a `vencimiento DESC, id DESC`; (4) agregar el filtro `estado=IMPAGA` y hacer mutuamente excluyentes los 4 estados concretos (`PAGADA > VENCIDA > PARCIAL > PENDIENTE`); y (5) crear `GET /api/cuotas/resumen`.
* **Decisiones técnicas clave y verificaciones:**
  * La IA identificó que mantener `Cuota.pagos` como `FetchType.EAGER` anularía la optimización (dispararía N+1 implícito); se migró a **`FetchType.LAZY`**, habilitando paginación SQL directa y verificando explícitamente en los tests `Persistence.getPersistenceUtil().isLoaded(cuota, "pagos") == false`.
  * Los KPIs de `resumenCuotas` y `GET /api/cuotas/resumen` se diseñaron con **dos consultas agregadas separadas** (`Cuota` y `Pago`) para evitar doble conteo ante múltiples pagos parciales.
* **Correcciones humanas posteriores al Plan 5B:**
  1. **Cuidado de recursos de la PC (`AGENTS.md`):** el usuario solicitó registrar como regla permanente ejecutar los tests de a una clase por vez (`-Dtest=...`) para no tildar el equipo.
  2. **Revisión de warnings del IDE y errores JPQL:** el usuario reportó los warnings/errores de inspección de IntelliJ sobre el nuevo código; se corrigió el espacio tras el alias `c ` en JPQL dinámico (eliminando los falsos errores `Cannot resolve symbol 'c'`), se limpiaron constructores/getters/setters sin uso en DTOs de solo salida, se aplicó `try-with-resources`, pattern variables y `switch` de Java 21.
  3. **Revisión de `//todo` de diseño y nombres:** el usuario dejó tres `//todo` cuestionando nombres genéricos como `buscar(...)` y preguntando si `AlumnoController.buscar` solo filtraba por apellido. Se aclaró en Javadoc que `?q=` busca por apellido, nombre o DNI, y se unificó toda la capa DAO/Controller bajo la convención explícita **`findByFiltros` / `findByFiltrosPaginado`** y **`findConResumenByFiltros` / `findConResumenByFiltrosPaginado`**, eliminando métodos legacy sin uso.
  4. **Validación explícita de seguridad y robustez:** el usuario auditó expresamente si existía riesgo de **inyección SQL** en el JPQL dinámico y si existía riesgo de **`NullPointerException`** al emitir DTOs con campos opcionales o consultas agregadas sin filas, confirmando parámetros nombrados en el 100% de las queries, guardas `!= null` y `COALESCE` en todos los agregados.

---

### Etapa 6 — Vínculo Inverso Usuario→Alumnos y Dashboard Administrativo (16–17 de diciembre de 2026)

* **Consulta de alumnos por usuario (`GET /api/usuarios/{id}/alumnos` — commit `e0bb586`):**
  * **Requerimiento humano:** habilitar un endpoint minimalista que devuelva únicamente `dni` y `nombre` de los alumnos vinculados a un usuario, exigiendo verificar rigurosamente que **solo `DIRECTOR` y `SECRETARIO`** puedan acceder.
  * **Implementación verificada:** se creó `AlumnoResumenDTO` (únicamente `@Expose dni` y `@Expose nombre` en formato `"Apellido, Nombre"`), se agregó `UsuarioController.getAlumnosVinculados(Usuario)` validando existencia (`404`) sin N+1, y en `UsuarioServlet.doGet` se colocó la guarda `requerirRoles(req, resp, Rol.DIRECTOR, Rol.SECRETARIO)` **antes** de parsear el ID o consultar la base de datos (bloqueando con `403` incluso si `ALUMNO_PADRE` consulta su propio ID o un ID inexistente).
* **Dashboard Administrativo (`GET /api/dashboard/resumen`):**
  * **Requerimiento y diseño:** para evitar múltiples peticiones pesadas desde la pantalla principal de Angular, se implementó un módulo de solo lectura (`DashboardServlet` → `DashboardController` → `DataDashboard`) respaldado por `DashboardResumenDTO`, `EmisionCuotasCicloDTO` y el enum `EstadoEmisionCiclo` (`SIN_ALUMNOS`, `COMPLETO`, `PARCIAL`, `PENDIENTE`).
  * **Decisiones técnicas y de calidad aplicadas:**
    1. **Agregaciones puras en un único `EntityManager`:** sin cargar colecciones de entidades en memoria, respetando los patrones aprendidos en la Etapa 5B (dos consultas agregadas separadas para descontar pagos parciales de cuotas vencidas sin doble conteo).
    2. **Robustez ante casos borde:** fallback jerárquico para el año lectivo de referencia (`vigente hoy → anioConsultado → más reciente → null`), subconsulta `EXISTS` para contemplar alumnos que cambiaron de división dentro del mismo año lectivo, y cálculos con `BigDecimal` (`RoundingMode.HALF_UP`) que evitan `NPE` y divisiones por cero incluso con la base de datos completamente vacía.
    3. **Seguridad y pruebas automatizadas:** `DashboardServlet` aplica RBAC estricto (`DIRECTOR`/`SECRETARIO`, `403` para `ALUMNO_PADRE` incluso ante parámetros inválidos), valida `mes` (`1..12`) y `anio` (`1..9999`) con `400`, y responde `404` ante subrutas desconocidas. Todo quedó verificado en `DashboardIntegracionYSeguridadTest` (4 tests integrales), llevando la cobertura automatizada del backend a **26 tests JUnit 5** en verde y actualizando tanto `Guia API_Universidad.md` como la documentación de cátedra.

---

## 4. Balance del Trabajo Humano–IA y Lecciones Aprendidas

| Dimensión | Aporte de la IA | Dirección y Control del Desarrollador Humano |
| :--- | :--- | :--- |
| **Arquitectura y Negocio** | Propuestas rápidas de DTOs, JPQL `JOIN FETCH`, paginación en 2 pasos, `HttpErrorUtil`, agregaciones SQL sin doble conteo y módulo de Dashboard Administrativo. | Definió el dominio real, corrigió permisos RBAC (`DIRECTOR` total, `SECRETARIO` jerárquico, exclusividad en `/usuarios/{id}/alumnos` y `/dashboard/resumen`), impuso el cambio a legajo liviano y pagos bajo demanda, y nombró convenciones coherentes (`ReglaNegocioException`, `findByFiltros`). |
| **Calidad y Seguridad** | Generación de 26 tests JUnit 5 (en 4 suites), validación allowlist en `DataGenerico`, sincronización de OpenAPI/Guía Angular/`.http`/docs de cátedra. | Auditó warnings del IDE, frenó `@SuppressWarnings` indiscriminados, detectó captura excesiva de `PersistenceException`, cuestionó riesgos de SQL Injection y null-safety, y exigió preservar trazabilidad del código. |
| **Productividad Operativa** | Iteración estructurada vía `/plan` antes de tocar código y trazabilidad en artefactos (`implementation_plan.md`, `walkthrough.md`). | Creó reglas persistentes (`skills/universidad-*` y `AGENTS.md`) para evitar regresiones arquitectónicas y cuidar recursos de hardware al testear. |

### Conclusión
La combinación de **planificación previa obligatoria (`/plan`)**, **reglas explícitas versionadas (`skills/` y `AGENTS.md`)**, **revisión crítica humana de cada entrega** (warnings del IDE, `TODO`s, `git diff`, seguridad) y **verificación automatizada (26 tests JUnit 5 + compilación Maven + pruebas `.http`)** permitió aprovechar la velocidad de la IA sin sacrificar control arquitectónico, calidad de código ni comprensión profunda del sistema para su defensa ante la cátedra.
