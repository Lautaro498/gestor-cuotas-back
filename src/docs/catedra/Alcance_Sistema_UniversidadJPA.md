# Lenguaje de Programación Java - TP Desarrollo: UniversidadJPA (Gestor de Cuotas Escolares)

> Documento de alcance y mapeo integral del sistema desarrollado, siguiendo estrictamente la estructura de [Enunciado_Aprobacion.md](./Enunciado_Aprobacion.md).

---

## 1 - Enunciado

Se desarrolló el backend cliente-servidor **UniversidadJPA** (*Gestor de Cuotas Escolares*), una aplicación web REST en **Java 21 (Jakarta EE 6 Servlets + JPA/Hibernate 6 + PostgreSQL)** diseñada para administrar la gestión académica y financiera de una institución educativa secundaria.

El sistema permite administrar alumnos, años lectivos, cursos, ciclos lectivos, inscripciones, becas, asignaciones de becas a alumnos, generación individual y masiva de cuotas con cálculo automático de descuentos, registro transaccional de pagos (totales y parciales) con control de concurrencia, migración masiva de alumnos entre ciclos lectivos, consultas paginadas con filtros combinables, legajo consolidado liviano, un **dashboard administrativo con KPIs en tiempo real** y un esquema completo de autenticación **JWT**, autorización por roles (**RBAC**) y protección **Anti-IDOR**. La interfaz web se consume desde un cliente SPA desarrollado en **Angular** que se comunica con esta API REST sobre Apache Tomcat.

---

## 2 - Requerimientos

A continuación se detalla cómo cada requerimiento de la cátedra fue cubierto e implementado en el sistema **UniversidadJPA**.

### 2.1 - Alcance Funcional

#### 2.1.1 - Regularidad

* ***ABMC*** *(Alta, Baja, Modificación y Consulta)*:
  * **ABMC de entidades simples** *(sin dependencia de otras entidades)* — **5 implementados**:
    1. **ABMC de Alumnos** (`/api/alumnos/*` — `Alumno`, `DataAlumno`, `AlumnoController`, `AlumnoServlet`): clave primaria manual `dni`, validación de DNI único y fecha de nacimiento no futura.
    2. **ABMC de Años Lectivos** (`/api/anioslectivos/*` — `AnioLectivo`, `DataGenerico<AnioLectivo>`, `AnioLectivoController`, `AnioLectivoServlet`): `anio` único e inmutable, validación `fechaInicio <= fechaFin`.
    3. **ABMC de Cursos** (`/api/cursos/*` — `Curso`, `DataCurso`, `CursoController`, `CursoServlet`): par único `(nivel, division)`.
    4. **ABMC de Becas** (`/api/becas/*` — `Beca`, `DataGenerico<Beca>`, `BecaController`, `BecaServlet`): validación de `tipo` obligatorio y `descuento` en `(0, 100]`.
    5. **ABMC de Usuarios** (`/api/usuarios/*` — `Usuario`, `DataUsuario`, `UsuarioController`, `UsuarioServlet`): email único normalizado, contraseña hasheada con **BCrypt** (cost 12) nunca expuesta en JSON, preservación de `passwordHash` en `PUT`, control jerárquico de roles y consulta de alumnos vinculados (`GET /api/usuarios/{id}/alumnos`, solo `dni` y `nombre` para `DIRECTOR`/`SECRETARIO`).

  * **ABMC de entidades dependientes** *(requieren entidades previas existentes)* — **5 implementados**:
    1. **ABMC de Ciclos Lectivos** (`/api/ciclos/*` — `CicloLectivo`, `CicloLectivoController`, `CicloLectivoServlet`): depende de `AnioLectivo` y `Curso`; par único `(anioLectivo, curso)`; calcula automáticamente `cantidadAlumnos` activos vía `@Formula`.
    2. **ABMC de Inscripciones** (`/api/inscripciones/*` — `Inscripcion`, `DataInscripcion`, `InscripcionController`, `InscripcionServlet`): depende de `Alumno` y `CicloLectivo`; par único `(alumno, cicloLectivo)`; soporta baja lógica (`activo = false`) con `motivoBaja` opcional (limpiado automáticamente si se reactiva).
    3. **ABMC de Asignaciones de Beca a Alumno** (`/api/becaalumno/*` — `BecaAlumno`, `DataBecaAlumno`, `BecaAlumnoController`, `BecaAlumnoServlet`): depende de `Alumno` y `Beca`; controla regla de no solapamiento de vigencias por alumno.
    4. **ABMC de Cuotas** (`/api/cuotas/*` — `Cuota`, `DataCuota`, `CuotaController`, `CuotaServlet`): depende de `Inscripcion` (y opcionalmente `BecaAlumno`); par único `(inscripcion, mes)`; calcula snapshot financiero (`importeBase`, `porcentajeDescuento`, `importe`).
    5. **Alta y Consulta de Pagos** (`/api/pagos/*` — `Pago`, `DataPago`, `PagoController`, `PagoServlet`): depende de `Cuota`; los pagos son inmutables (`PUT` y `DELETE` bloqueados con `409 Conflict` por integridad financiera).

* ***Casos de Uso NO-ABMC*** *(con reglas de negocio restrictivas)* — **4 implementados**:
  1. **Asignación de Beca con Control de Solapamiento** (`POST /api/becaalumno`): verifica en base de datos que el alumno no posea otra beca vigente en ningún punto del rango `[fechaDesde, fechaHasta]` (incluyendo becas sin fecha de fin) y rechaza con `409 Conflict` ante superposición.
  2. **Generación Masiva de Cuotas por Ciclo Lectivo** (`POST /api/cuotas/generar`): valida rango `1 <= mesDesde <= mesHasta <= 12` dentro del rango `[fechaInicio, fechaFin]` del `AnioLectivo`, toma todas las inscripciones activas del ciclo, aplica automáticamente la beca vigente de cada alumno a la fecha de vencimiento (día 25 de cada mes), genera el código `{dni}-{mes}-{anio}` y persiste el lote en una transacción atómica con batching cada 50 registros (rollback total ante duplicados).
  3. **Registro de Pago con Bloqueo Pesimista y Control de Saldo** (`POST /api/pagos`): bloquea la fila de la `Cuota` con `LockModeType.PESSIMISTIC_WRITE` para prevenir condiciones de carrera, valida que la cuota no esté saldada (`409`), valida que el importe sea positivo y no exceda el saldo pendiente (`400`), valida fecha no futura y actualiza automáticamente `pagoCompleto = true` por *Dirty Checking* al saldar el total.
  4. **Migración Masiva de Alumnos entre Ciclos Lectivos** (`POST /api/inscripciones/migracion`): valida que el ciclo origen haya finalizado (`fechaFin <= hoy`), que todos los DNI seleccionados tengan inscripción activa en el ciclo origen y ejecuta en una única transacción las bajas en el ciclo anterior (registrando automáticamente `motivoBaja = "Promovido por migración al ciclo {anio} {nivel}° {division}ª"`) y las altas en el ciclo destino.

* ***Listados***:
  * **Listados simples** *(información combinada de 2 o más entidades)*:
    * Listado de Ciclos Lectivos (`GET /api/ciclos`): combina `CicloLectivo` + `AnioLectivo` + `Curso` + conteo activo de `Inscripcion`.
    * Listado de Becas Asignadas (`GET /api/becaalumno`): combina `BecaAlumno` + `Alumno` (`"Apellido, Nombre"`) + `Beca` (`tipo`, `descuento`).
    * Listado de Pagos por Cuota (`GET /api/pagos?cuotaId={id}`): devuelve `PagosPorCuotaDTO` con los pagos ordenados cronológicamente.
    * Listado de Alumnos Vinculados a un Usuario (`GET /api/usuarios/{id}/alumnos`): devuelve `AlumnoResumenDTO[]` únicamente con `dni` y `nombre` (`"Apellido, Nombre"`), restringido a `DIRECTOR` y `SECRETARIO`.
  * **Listados complejos** *(con filtros combinables, búsqueda parcial, agregaciones en BD y paginación server-side opcional `?page=&size=`)*:
    * **Listado y Búsqueda de Alumnos** (`GET /api/alumnos?q=...&apellido=...`): búsqueda parcial case-insensitive sobre `apellido`, `nombre` o `dni` (`CAST(dni AS string)`).
    * **Listado de Inscripciones con Filtros** (`GET /api/inscripciones?anio=&activo=&alumnoDni=` y `?cicloId=`): filtros combinables por año lectivo, estado activo/inactivo, alumno o vista agrupada por ciclo (`InscripcionesPorCicloDTO` / `InscripcionesPorCicloPaginadoDTO`).
    * **Listado Liviano de Cuotas con Filtros Combinables y Estado Derivado** (`GET /api/cuotas?alumnoDni=&cicloId=&mes=&estado=`): soporta `PAGADA`, `PENDIENTE`, `VENCIDA`, `PARCIAL` e `IMPAGA`; ordena por vencimiento descendente para alumno; calcula `totalPagado`, `saldoPendiente`, `cantidadPagos` y `estado` mediante agregación SQL `SUM`/`COUNT` sin cargar la colección `pagos` (`FetchType.LAZY`).
    * **Listado de Pagos con Filtros Combinables** (`GET /api/pagos?formaPago=&fechaDesde=&fechaHasta=`): filtro case-insensitive por medio de pago y rango de fechas validado (`fechaDesde <= fechaHasta`), con datos enriquecidos del alumno y la cuota y paginación en 2 pasos.
    * **KPIs Agregados de Cuotas** (`GET /api/cuotas/resumen?alumnoDni=&cicloId=&mes=&estado=`): métricas financieras calculadas en BD (`totalCuotas`, `cuotasPagas`, `totalEmitido`, `totalBonificado`, `totalRecaudado`, `totalPendiente`).
    * **Legajo Consolidado Liviano** (`GET /api/alumnos/{dni}/detalle`): consolida alumno (con vínculo familiar según rol), inscripción activa más reciente, beca vigente a hoy y `resumenCuotas` agregado en BD.
    * **Dashboard Administrativo Consolidado** (`GET /api/dashboard/resumen?anio=&mes=`): tablero de control exclusivo para `DIRECTOR` y `SECRETARIO`, calculado íntegramente por consultas JPQL agregadas en un único `EntityManager` (`DataDashboard` → `DashboardController` → `DashboardServlet`). Entrega año lectivo de referencia (con fallback automático), matrícula activa vs. registrada, cursos abiertos, porcentaje de cuotas no vencidas pagas, mora real (descontando pagos parciales sin doble conteo), recaudación mensual vs. vencimientos del período y el estado de emisión de cuotas por cada ciclo abierto (`COMPLETO`, `PARCIAL`, `PENDIENTE`, `SIN_ALUMNOS`).

#### 2.1.2 - Aprobación directa

* ***ABMC***: **TODOS** los ABMC del sistema están implementados por API REST (las 10 entidades del dominio).
* ***Casos de Uso "complejos" (nivel resumen en múltiples eventos y actores)*** — **2 flujos completos implementados**:
  1. **Ciclo de Vida Financiero del Alumno (Inscripción → Beca → Generación de Cuotas → Pagos Parciales/Totales → Consulta de Legajo y KPIs):**
     * *Evento 1 (`DIRECTOR`/`SECRETARIO`):* Inscribe al alumno en un `CicloLectivo` (`POST /api/inscripciones`) y opcionalmente le asigna una beca vigente (`POST /api/becaalumno`).
     * *Evento 2 (`DIRECTOR`/`SECRETARIO`):* Genera masivamente las cuotas del período (`POST /api/cuotas/generar`), congelando el descuento vigente en cada cuota.
     * *Evento 3 (`DIRECTOR`/`SECRETARIO`):* Registra uno o más pagos parciales o totales (`POST /api/pagos`) hasta saldar la cuota (`pagoCompleto = true`).
     * *Evento 4 (`DIRECTOR`/`SECRETARIO`/`ALUMNO_PADRE`):* Consulta el legajo consolidado (`GET /api/alumnos/{dni}/detalle`), las cuotas paginadas (`GET /api/cuotas?alumnoDni={dni}&page=1&size=10`), el resumen de KPIs (`GET /api/cuotas/resumen`) y el detalle de pagos bajo demanda (`GET /api/pagos?cuotaId={id}`).
  2. **Promoción Anual de Cohorte (Inscripción en Ciclo Origen → Finalización del Año Lectivo → Migración Transaccional a Ciclo Destino → Nueva Generación de Cuotas):**
     * *Evento 1 (`DIRECTOR`):* Define el nuevo `AnioLectivo`, `Curso` y `CicloLectivo` destino.
     * *Evento 2 (`DIRECTOR`/`SECRETARIO`):* Una vez vencida `fechaFin` del ciclo anterior, ejecuta `POST /api/inscripciones/migracion` seleccionando los alumnos promovidos; el sistema da de baja lógica las inscripciones anteriores con motivo descriptivo y crea las nuevas inscripciones activas en una única transacción atómica.
* ***Listados complejos***: 6 listados/vistas complejas con filtros combinables, ordenamiento determinístico, agregaciones SQL (incluyendo el Dashboard Administrativo `GET /api/dashboard/resumen`) y paginación opcional retrocompatible (`?page=&size=`) detallados en 2.1.1.
* ***Niveles de acceso***: **3 niveles de acceso** implementados con autenticación **JWT** (`POST /api/auth/login`, `GET /api/auth/check-status`), filtro global (`AuthFilter`), control **RBAC** y protección **Anti-IDOR**:
  * **`DIRECTOR`**: acceso total a todos los recursos, catálogos y administración de cualquier cuenta de usuario.
  * **`SECRETARIO`**: lectura de catálogos, gestión completa operativa (alumnos, inscripciones, becas de alumnos, cuotas, pagos) y gestión de usuarios restringida exclusivamente a cuentas `ALUMNO_PADRE` (sin escalación de privilegios).
  * **`ALUMNO_PADRE`**: acceso de solo lectura a catálogos y consulta de sus hijos vinculados (`GET /api/alumnos/mis-alumnos`), legajo, inscripciones, becas, cuotas, resúmenes y pagos **exclusivamente de sus alumnos vinculados** (cualquier intento sobre terceros devuelve `403 Forbidden`).
* ***Manejo de errores***: Implementado de forma integral en todas las capas mediante `try/catch/finally` (y `try-with-resources`), traducción de códigos `SQLState` de PostgreSQL (`23505`, `23503`, `23502`), excepciones personalizadas y el traductor único `HttpErrorUtil` que responde siempre JSON estructurado con códigos HTTP estrictos (`400`, `401`, `403`, `404`, `409`, `500` con código de correlación `ERR-XXXXXXXX`).
* ***Publicar la aplicación***: Preparada para empaquetado `.war` (`mvn package` → `target/UniversidadJPA-1.0-SNAPSHOT.war`) y configuración externa de secretos mediante variables de entorno (`JWT_SECRET`, ver `environment.env.example`). *(Pendiente únicamente el despliegue en hosting público si aplica a la instancia final de defensa).*

#### 2.1.3 - Requerimientos Extra - Aprobación Directa

* ***Uso de custom exceptions*** — **IMPLEMENTADO COMPLETO**:
  * Jerarquía de excepciones *unchecked* en el paquete `org.universidadJPA.exceptions`:
    * `AutenticacionException` → `401 Unauthorized`
    * `RecursoNoEncontradoException` → `404 Not Found`
    * `ReglaNegocioException` → `409 Conflict`
    * `AppException` → `500 Internal Server Error`
  * Complementadas con `IllegalArgumentException` (`400 Bad Request`) y traducción centralizada en `HttpErrorUtil`.
* ***Log de errores*** — **IMPLEMENTADO COMPLETO**:
  * Implementado con **SLF4J + Logback (`logback-classic 1.6.8`)** configurado en `src/main/resources/logback.xml`.
  * Doble appender: consola (`STDOUT`) y archivo rotativo diario (`RollingFileAppender`) en `${catalina.base:-.}/logs/universidad-app.log` con retención de 30 días.
  * Registra transacciones (`TX COMMIT` / `TX ROLLBACK`), eventos de seguridad (`LOGIN OK`, `LOGIN FAIL`, `CHECK-STATUS OK`, rechazos `401`/`403` con método, URI, `usuarioId` y `rol`) y errores `500` con stack trace completo correlacionado mediante `codigoError`.
* ***Manejo de archivos***: No implementado en esta versión (no requerido para grupo individual/dúo; cubierto con creces mediante Custom Exceptions + Log de errores).
* ***Envío de emails***: No implementado en esta versión (registrado como alcance futuro en la minuta).

---

### 2.2 - Requerimientos Técnicos

| Requerimiento de Cátedra | Implementación en UniversidadJPA |
| :--- | :--- |
| Cliente-servidor utilizable en browser | API REST JSON sobre HTTP consumida desde cliente web SPA en Angular (CORS habilitado en `CorsFilter`). |
| Servidor de aplicaciones Java | **Apache Tomcat 10+** (Jakarta EE 6, empaquetado `.war` con Maven y Java 21). |
| Servlets | **12 Servlets Jakarta (`jakarta.servlet.*`)** bajo `/api/*`, reutilizando la clase abstracta `ServletGenerico<T, C>`, junto con `AuthServlet` y `DashboardServlet`. *(Nota: la capa de presentación se acordó/evolucionó como SPA Angular consumiendo API REST JSON en lugar de JSP/JSTL).* |
| Base de datos persistente mediante driver | **PostgreSQL** (`org.postgresql:postgresql:42.7.15`) a través de **JPA / Hibernate ORM 6.4.4.Final** (`EntityManagerUtil` + `persistence.xml`). Además se configuró **SQLite** (`sqlite-jdbc`) únicamente para pruebas automatizadas de integración. |
| Arquitectura en capas | Separación estricta: `filter/` → `servlet/` → `controller/` → `data/` → `entities/`, apoyada por `dto/`, `exceptions/` y `util/`. |
| Niveles de acceso y control de acceso | Autenticación **JWT** (`java-jwt`), hashing **BCrypt** (`at.favre.lib:bcrypt`), filtro `AuthFilter` + `CorsFilter` ordenados en `WEB-INF/web.xml`, **RBAC** de 3 roles y **Anti-IDOR**. |
| Manejo de errores | `HttpErrorUtil` + excepciones propias + traducción de SQLState + logs con SLF4J/Logback. |
| Pruebas y documentación de contrato | **26 tests automatizados con JUnit 5** (4 suites: DTOs, integración JPA/filtros/legajo, contratos/seguridad HTTP y dashboard administrativo), especificación **OpenAPI 3.0.3** (`openApi2.yaml` + Swagger UI en `docs.html`), guía REST y batería de archivos `.http`. |

---

## 3 - Alcance y Entregas

### 3.1 - Definición de Alcance

El proyecto evolucionó desde la minuta inicial de marzo de 2025 (con contribuciones de diseño de dominio en mayo y noviembre de 2025) hasta consolidar un backend REST completo, seguro y optimizado para la integración con un frontend Angular. Todos los cambios de alcance respecto del relevamiento inicial están trazados en [Minuta_Relevamiento_Final.md](./Minuta_Relevamiento_Final.md).

### 3.2 - Entrega Inicial (Actualizada al Estado Final)

* **Integrante / Autor principal:** Lautaro Brancatti *(relevamiento inicial v1.0 junto a Abril Carballo y Adrián Meca)*.
* **Enunciado general del TP:** Sistema web cliente-servidor para la gestión académica y de cobranza de cuotas escolares en una institución secundaria. Permite administrar la estructura escolar (años lectivos, cursos y ciclos lectivos), el legajo de alumnos y sus vínculos familiares, becas con control de vigencias, emisión individual y masiva de cuotas con congelamiento de descuentos, cobranza de pagos parciales y totales con control de concurrencia, promoción anual de alumnos entre ciclos, y consulta segura diferenciada para Directivos, Secretarios y Familias (`ALUMNO_PADRE`).

* **Modelo de Dominio / Modelo de Datos implementado:**

```mermaid
erDiagram
    USUARIO ||--o{ ALUMNO : "vincula (0..N)"
    ALUMNO ||--o{ INSCRIPCION : "se inscribe"
    ANIO_LECTIVO ||--o{ CICLO_LECTIVO : "contiene"
    CURSO ||--o{ CICLO_LECTIVO : "se dicta en"
    CICLO_LECTIVO ||--o{ INSCRIPCION : "agrupa"
    ALUMNO ||--o{ BECA_ALUMNO : "recibe"
    BECA ||--o{ BECA_ALUMNO : "define"
    INSCRIPCION ||--o{ CUOTA : "genera"
    BECA_ALUMNO ||--o{ CUOTA : "aplica snapshot (0..N)"
    CUOTA ||--o{ PAGO : "imputa (LAZY)"

    USUARIO {
        int id PK
        string email UK
        string password_hash
        enum rol "DIRECTOR | SECRETARIO | ALUMNO_PADRE"
        boolean activo
    }
    ALUMNO {
        int dni PK
        string nombre
        string apellido
        date fechaNacimiento
        string direccion
        string telefono
        string email
        int usuario_id FK
    }
    ANIO_LECTIVO {
        int id PK
        int anio UK
        date fechaInicio
        date fechaFin
    }
    CURSO {
        int id PK
        int nivel
        int division
    }
    CICLO_LECTIVO {
        int id PK
        int anioLectivo_id FK
        int curso_id FK
        int salon
        string preceptor
    }
    INSCRIPCION {
        int id PK
        int alumno_id FK
        int cicloLectivo_id FK
        date fecha_inscripcion
        boolean activo
        string motivo_baja
    }
    BECA {
        int id PK
        string tipo
        decimal descuento
        string descripcion
    }
    BECA_ALUMNO {
        int id PK
        int alumno_id FK
        int beca_id FK
        string detalle
        string motivo_autorizado
        string nombre_autorizador
        date fecha_desde
        date fecha_hasta
    }
    CUOTA {
        int id PK
        int inscripcion_id FK
        int beca_alumno_id FK
        int mes
        decimal importe_base
        decimal porcentaje_descuento
        decimal importe
        date vencimiento
        string codigoPago UK
        boolean pago_completo
    }
    PAGO {
        int id PK
        int cuota_id FK
        date fecha
        string forma_pago
        decimal importe
    }
```

#### 3.2.1 Checklist Completo

##### Regularidad

| Requerimiento | Cant. mín.<br>1 o 2 integ | Cant. máx.<br>3 o 4 integ | Detalle / Listado de casos incluidos (Implementado) |
| :--- | ---: | ---: | :--- |
| ABMC simple | 1 x integ | 1 x integ | **5 implementados:** ABMC Alumnos (`/api/alumnos`), ABMC Años Lectivos (`/api/anioslectivos`), ABMC Cursos (`/api/cursos`), ABMC Becas (`/api/becas`), ABMC Usuarios (`/api/usuarios`). |
| ABMC dependiente | 1 | 2 | **5 implementados:** ABMC Ciclos Lectivos (`/api/ciclos`), ABMC Inscripciones (`/api/inscripciones`), ABMC Becas de Alumnos (`/api/becaalumno`), ABMC Cuotas (`/api/cuotas`), Alta/Consulta Pagos (`/api/pagos`). |
| CU NO-ABMC | 1 | 2 | **4 implementados:** Asignación de beca sin solapamiento (`POST /api/becaalumno`), Generación masiva de cuotas con descuento vigente (`POST /api/cuotas/generar`), Registro de pago con lock pesimista y control de saldo (`POST /api/pagos`), Migración masiva de alumnos entre ciclos (`POST /api/inscripciones/migracion`). |
| Listado simple | 1 | 3(*) | **4 implementados:** Ciclos con año/curso/cantidad de alumnos (`GET /api/ciclos`), Becas asignadas con alumno/beca (`GET /api/becaalumno`), Pagos de una cuota (`GET /api/pagos?cuotaId={id}`), Alumnos vinculados a un usuario (`GET /api/usuarios/{id}/alumnos`). |
| Listado complejo | 0 | 1(*) | **6 implementados:** Alumnos por `?q=` / `?apellido=`, Inscripciones por `?cicloId=` / `?alumnoDni=` / `?anio=` / `?activo=`, Cuotas por `?alumnoDni=` / `?cicloId=` / `?mes=` / `?estado=` (incl. `IMPAGA`), Pagos por `?formaPago=` / `?fechaDesde=` / `?fechaHasta=`, KPIs `GET /api/cuotas/resumen` + Legajo `GET /api/alumnos/{dni}/detalle`, y Dashboard Administrativo `GET /api/dashboard/resumen?anio=&mes=` (todos los listados con paginación server-side opcional). |

##### Aprobación Directa

| Requerimiento | Cant. mín.<br>1 o 2 integ | Cant. máx.<br>3 o 4 integ | Detalle / Listado de casos incluidos (Implementado) |
| :--- | ---: | ---: | :--- |
| ABMC | todos | todos | **Completos (10/10 entidades del modelo).** |
| CU "Complejo" (nivel resumen) | 1 | 2 | **2 implementados:** (1) Ciclo financiero completo (Inscripción → Beca → Generación masiva de cuotas → Pagos parciales/totales → Legajo y KPIs); (2) Promoción anual de cohorte (Inscripción origen → Cierre de año lectivo → Migración masiva transaccional con `motivoBaja` → Cuotas nuevo ciclo). |
| Listado complejo | 1 | 2 | **6 listados/vistas complejas** con filtros combinables, validación `400`, agregaciones SQL (incl. Dashboard Administrativo), paginación server-side y cero N+1. |
| Nivel de acceso | 2 | 2 | **3 niveles implementados:** `DIRECTOR`, `SECRETARIO` y `ALUMNO_PADRE` con JWT (`login` + `check-status`), `AuthFilter`, RBAC y Anti-IDOR. |
| Manejo de errores | obligatorio | obligatorio | Implementado en todas las capas (`HttpErrorUtil`, `SQLState` PostgreSQL, códigos HTTP estrictos `400/401/403/404/409/500`). |
| Requerimiento extra obligatorio (**) | 0 | 1 | **2 implementados** (ver tabla siguiente). |
| Publicar el sitio | obligatorio | obligatorio | Empaquetado `.war` verificado y configuración por variables de entorno lista para despliegue. |

###### Requerimientos extra - AD

| Requerimiento | Estado | Detalle / Listado de casos incluidos |
| :--- | :---: | :--- |
| Manejo de archivos | No aplica | Fuera del alcance definido para esta versión. |
| Custom exceptions | **Implementado** | `AutenticacionException` (`401`), `RecursoNoEncontradoException` (`404`), `ReglaNegocioException` (`409`), `AppException` (`500`) en `org.universidadJPA.exceptions` + `HttpErrorUtil`. |
| Log de errores | **Implementado** | **SLF4J + Logback 1.6.8** (`logback.xml`) con archivo rotativo diario `universidad-app.log` (30 días), auditoría de transacciones (`TX COMMIT`/`ROLLBACK`), seguridad (`401`/`403`/`LOGIN`) y trazas `500` con `codigoError`. |
| Envío de emails | No aplica | Documentado como mejora futura en la minuta final. |

---

### 3.3 y 3.4 - Checklist de Entregables del Repositorio

* Código fuente completo versionado en Git (`src/main/java`, `src/main/resources`, `src/main/webapp`).
* Suite de pruebas automatizadas JUnit 5 (`src/test/java`) y pruebas HTTP (`src/test/*.http`).
* Script SQL incremental de migración (`src/docs/sql/migracion_motivo_baja.sql`). *(Recordar exportar el dump `.sql` completo de PostgreSQL en `db/` y crear el tag Git al momento de la entrega final).*
* Documentación completa de cátedra y técnica en `src/docs/` y `src/docs/catedra/`.
* Especificación OpenAPI 3.0.3 interactiva (`src/main/webapp/openApi2.yaml` y `docs.html`).

---

## 4 - Criterio de Corrección (Autoevaluación de Cumplimiento)

* **Código y Arquitectura:** Separación estricta en capas (`filter`, `servlet`, `controller`, `data`, `entities`, `dto`, `exceptions`, `util`), uso de genéricos (`ServletGenerico`, `ControllerGenerico`, `DataGenerico`), manejo seguro de transacciones y concurrencia (`PESSIMISTIC_WRITE`), eliminación de N+1 (`JOIN FETCH` + `FetchType.LAZY` + agregaciones SQL en cuotas y dashboard) y **26 tests automatizados en verde**.
* **Repositorio Git:** Historial incremental y trazable de commits desde la estructura inicial hasta las mejoras de seguridad, excepciones, logging, optimización REST y pruebas.
* **Defensa:** Toda la arquitectura, reglas de negocio, medidas de seguridad y evolución asistida por IA se encuentran documentadas para su defensa técnica ante la cátedra.
