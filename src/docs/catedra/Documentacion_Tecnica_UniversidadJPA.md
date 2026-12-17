# Documentación Técnica — Backend `UniversidadJPA`

> **Audiencia:** Docentes evaluadores, desarrolladores backend y desarrolladores frontend (Angular) que necesiten comprender la arquitectura, las decisiones de diseño, la seguridad y el uso completo de la API sin depender de un agente de IA.  
> **Versión:** 3.1 · **Fecha:** 17/12/2026

---

## 1. Introducción y Stack Tecnológico

**UniversidadJPA** es una API REST escrita en **Java 21** sobre **Jakarta EE 6 (Servlets)** y desplegable como archivo `.war` en **Apache Tomcat 10+**. Fue diseñada deliberadamente **sin frameworks mágicos** (sin Spring Boot, sin Lombok y sin Jackson) para mantener control total y explícito sobre el ciclo de vida HTTP, las transacciones JPA, la serialización JSON y la seguridad.

| Capa / Responsabilidad | Tecnología Elegida | Versión | Motivo de Elección |
| :--- | :--- | :---: | :--- |
| Lenguaje y build | Java + Maven (`packaging: war`) | JDK 21 | Pattern matching, `record`, `switch` expressions y gestión estándar de dependencias. |
| Capa HTTP | Jakarta Servlet API (`jakarta.servlet`) | 6.0.0 | Estándar nativo de Apache Tomcat 10+ sin overhead de frameworks pesados. |
| Persistencia ORM | Hibernate ORM (JPA) | 6.4.4.Final | Mapeo objeto-relacional, JPQL tipado, *Dirty Checking* y bloqueo pesimista. |
| Base de datos productiva | PostgreSQL JDBC Driver | 42.7.15 | Motor relacional robusto con restricciones únicas, integridad referencial y `SQLState` estándar. |
| Serialización JSON | Google Gson | 2.14.0 | Control estricto de atributos expuestos mediante `@Expose` y adaptador propio para `LocalDate`. |
| Autenticación y Hashing | Auth0 `java-jwt` + Favre `bcrypt` | 4.6.2 / 0.10.2 | Tokens stateless firmados con `HMAC256` y contraseñas hasheadas con BCrypt (cost 12). |
| Logging | SLF4J + Logback Classic | 1.6.8 | Registro estructurado por niveles en consola y archivo rotativo diario (sin CVEs). |
| Documentación interactiva | WebJar Swagger UI + OpenAPI 3.0.3 | 5.18.2 | Exploración y prueba visual de la API en `/docs.html`. |
| Pruebas automatizadas | JUnit 5 + SQLite JDBC + Hibernate Community Dialects | 5.13.2 / 3.45.1.0 | Tests unitarios y de integración JPA reales y aislados sin tocar PostgreSQL. |

---

## 2. Arquitectura en Capas y Estructura de Paquetes

El proyecto se organiza por **capas técnicas** bajo `org.universidadJPA`, imponiendo un flujo unidireccional estricto: ninguna capa salta a la siguiente ni mezcla responsabilidades de transporte con persistencia.

```mermaid
flowchart LR
    CLI["Cliente Web<br/>(Angular / HTTP Client)"] --> CORS["CorsFilter<br/>(Cabeceras CORS)"]
    CORS --> AUTH["AuthFilter<br/>(JWT -> usuarioId + rol)"]
    AUTH --> SERV["Capa Servlet<br/>(HTTP, parseo, RBAC,<br/>Anti-IDOR, mapeo DTO)"]
    SERV --> CTRL["Capa Controller<br/>(Validaciones, reglas<br/>de negocio, hidratación)"]
    CTRL --> DAO["Capa Data / DAO<br/>(JPQL, JOIN FETCH,<br/>transacciones manuales)"]
    DAO --> DB[("PostgreSQL<br/>(universidad_jpa)")]

    SERV -.-> ERR["HttpErrorUtil + SLF4J/Logback<br/>(400/401/403/404/409/500)"]
```

### Mapa de paquetes (`src/main/java/org/universidadJPA/`)

| Paquete | Clases Clave | Responsabilidad Principal |
| :--- | :--- | :--- |
| `filter/` | `CorsFilter`, `AuthFilter` | Filtros HTTP registrados en `WEB-INF/web.xml` en orden estricto (`CorsFilter` primero, `AuthFilter` segundo). |
| `servlet/` | `ServletGenerico<T,C>`, `AuthServlet`, `DashboardServlet`, 10 servlets de recurso, `LocalDateAdapterUtil` | Enrutamiento HTTP, parseo estricto de query params y JSON, guardas RBAC/Anti-IDOR y transformación a DTOs de salida. |
| `controller/` | `ControllerInterface`, `ControllerGenerico<T,D>`, `DashboardController`, 10 controllers | Reglas de negocio, validaciones de dominio, hidratación de entidades referenciadas, cálculo de KPIs y orquestación de operaciones complejas. |
| `data/` | `EntityManagerUtil`, `DataGenerico<T>`, `DataDashboard`, `DataAlumno`, `DataCuota`, `DataPago`, `DataInscripcion`, `DataBecaAlumno`, `DataUsuario`, `DataCurso` | Acceso a datos con JPA/Hibernate, manejo manual de transacciones (`begin`/`commit`/`rollback`), consultas JPQL optimizadas, agregaciones de solo lectura y traducción de `SQLState`. |
| `entities/` | `EntityInterface`, `Rol` y las 10 entidades JPA | Modelo de dominio y mapeo a tablas de PostgreSQL, incluyendo lógica financiera cohesionada (`Cuota.aplicarBeca`, `Cuota.registrarNuevoPago`). |
| `dto/` | `*ResponseDTO`, `AlumnoResumenDTO`, `PaginaDTO<T>`, `PageRequest`, `ResumenCuotas*DTO`, `EstadoCuota`, `DashboardResumenDTO`, `EmisionCuotasCicloDTO`, `EstadoEmisionCiclo`, DTOs de entrada | Contratos planos de entrada y salida desacoplados del grafo JPA. |
| `exceptions/` | `AutenticacionException`, `RecursoNoEncontradoException`, `ReglaNegocioException`, `AppException` | Jerarquía *unchecked* de excepciones de dominio e infraestructura. |
| `util/` | `HttpErrorUtil`, `JwtUtil`, `PasswordUtil` | Traducción centralizada de excepciones a HTTP JSON, emisión/validación de JWT y hashing BCrypt. |

### Regla de oro de comunicación entre capas
Entre `Servlet → Controller → DAO` siempre circulan **entidades del dominio** (o value objects como `PageRequest` y `EstadoCuota`), nunca `HttpServletRequest` hacia abajo ni DTOs de entrada crudos en los DAOs. Además, las 3 clases genéricas (`ServletGenerico`, `ControllerGenerico`, `DataGenerico`) resuelven todo el CRUD estándar y los *hooks* de autorización (`getRolesLecturaGlobal`, `getRolesEscritura`, `extraerDniPropietario`, `toResponse`), eliminando código repetitivo en las 10 entidades.

---

## 3. Decisiones Clave de Diseño y Rendimiento

### 3.1. DTOs Planos con `@Expose` (por qué no serializar entidades JPA crudas)
Las entidades JPA con relaciones `@ManyToOne(fetch = FetchType.EAGER)` generan tres problemas si se serializan directamente a JSON:
1. **Payloads inflados y redundantes:** cada cuota repetiría el árbol completo de `Inscripcion → Alumno + CicloLectivo → AnioLectivo + Curso`.
2. **Omisión de campos calculados:** Gson serializa atributos, no métodos `@Transient` (como `totalPagado`, `saldoPendiente` o `montoDescuento`).
3. **Riesgo de filtración de datos sensibles:** un descuido podría exponer `Usuario.passwordHash` o vínculos internos.

Por eso `ServletGenerico` configura Gson con `.excludeFieldsWithoutExposeAnnotation()` y todos los recursos compuestos (`CicloLectivo`, `Inscripcion`, `BecaAlumno`, `Cuota`, `Pago` y detalle de `Alumno`) se proyectan a **DTOs planos** con nombres unificados (`"Apellido, Nombre"` vía `DtoFormatUtil`) y fechas ISO `"YYYY-MM-DD"`. Los campos en `null` se omiten automáticamente para mantener respuestas compactas.

### 3.2. Eliminación de Consultas N+1 y Paginación sin Carga en Memoria
En Hibernate, las consultas JPQL ignoran la estrategia de *join* de `@ManyToOne(fetch = EAGER)` y disparan consultas secundarias por cada fila (problema **N+1**). Además, combinar `JOIN FETCH` de una colección `@OneToMany` con `setFirstResult`/`setMaxResults` obliga a Hibernate a paginar en memoria (`HHH90003004`).

En el proyecto se resolvieron ambos problemas con **tres patrones complementarios**:

1. **Relaciones `@ManyToOne` (`Inscripcion`, `BecaAlumno`):** `SELECT ... JOIN FETCH` directo + `COUNT` separado, permitiendo `LIMIT/OFFSET` nativo en SQL.
2. **Listados de Cuotas (`Cuota.pagos` como `FetchType.LAZY`):**
   - `Cuota.pagos` se configuró como `FetchType.LAZY` para que listar cuotas **nunca** cargue entidades `Pago` en memoria.
   - `GET /api/cuotas` ejecuta la paginación SQL directa sobre `Cuota` + sus `@ManyToOne`, y luego una **única consulta agregada** `SELECT p.cuota.id, COALESCE(SUM(p.importe), 0), COUNT(p.id) FROM Pago p WHERE p.cuota.id IN :ids GROUP BY p.cuota.id` para calcular `totalPagado`, `saldoPendiente`, `cantidadPagos` y `estado`.
   - Cuando el usuario abre el detalle de pagos de una cuota puntual, Angular consulta bajo demanda `GET /api/pagos?cuotaId={id}`.
3. **Paginación en 2 pasos (`DataPago`):** como `PagoResponseDTO` necesita el saldo pendiente actualizado de la cuota (`cuota.pagos`), la paginación ejecuta: (1) `COUNT`, (2) `SELECT p.id ... LIMIT/OFFSET`, (3) `SELECT DISTINCT p JOIN FETCH ... LEFT JOIN FETCH c.pagos WHERE p.id IN :ids` y (4) reordenamiento en memoria según la lista de IDs paginados.
4. **KPIs agregados en BD (`resumenCuotas`, `GET /api/cuotas/resumen` y `GET /api/dashboard/resumen`):** se ejecutan **consultas agregadas separadas** (sobre `Cuota` y sobre `Pago`) en lugar de un `LEFT JOIN` único, evitando cualquier **doble conteo** cuando una cuota tiene múltiples pagos parciales y sin instanciar colecciones completas en memoria. En particular, `DataDashboard.obtenerMetricas(...)` ejecuta todas las agregaciones y proyecciones del tablero administrativo dentro de un único `EntityManager`, resuelve el año lectivo de referencia mediante fallback determinístico (`vigente hoy → anioConsultado → más reciente → null`) y usa una subconsulta `EXISTS` para contabilizar alumnos con cuota emitida en el año lectivo incluso si cambiaron de división.

### 3.3. Integridad Financiera y Concurrencia en Pagos
El registro de un pago (`DataPago.add`) utiliza `em.find(Cuota.class, id, LockModeType.PESSIMISTIC_WRITE)` dentro de la transacción. Esto coloca un bloqueo de fila (`SELECT ... FOR UPDATE` en PostgreSQL) hasta el `commit`, impidiendo que dos solicitudes simultáneas superen el saldo pendiente. La regla de negocio vive dentro de `Cuota.registrarNuevoPago(p)`, que valida saldo y marca `pagoCompleto = true` aprovechando *Dirty Checking* de Hibernate. Además, `Pago` es inmutable (`PUT` y `DELETE` devuelven `409 Conflict`).

### 3.4. Prevención de Inyección SQL / JPQL
Todas las consultas en todos los DAOs utilizan **parámetros nombrados (`:param`)** compilados por Hibernate a `PreparedStatement` de JDBC. Los fragmentos dinámicos de `WHERE` y `ORDER BY` son estrictamente literales internos del DAO (nunca entrada del usuario), y `DataGenerico.ejecutarPaginado` refuerza esto con validación por lista blanca (regex allowlist) para entidad, `WHERE` y `ORDER BY`.

---

## 4. Seguridad: JWT, RBAC y Protección Anti-IDOR

### 4.1. Flujo de Autenticación y Orden de Filtros

```mermaid
sequenceDiagram
    participant U as Frontend Angular
    participant CF as CorsFilter
    participant AF as AuthFilter
    participant AS as AuthServlet
    participant S as Servlet de Recurso

    U->>CF: POST /api/auth/login {email, password}
    CF->>AF: Cabeceras CORS agregadas
    AF->>AS: Ruta pública permitida
    AS-->>U: 200 OK {token (8h), email, rol}

    U->>CF: GET /api/alumnos/40111222/detalle (Bearer token)
    CF->>AF: Cabeceras CORS agregadas
    AF->>AF: Valida firma HMAC256 + expiración
    AF->>S: req.setAttribute("usuarioId", id) y ("rol", rol)
    S->>S: Verifica RBAC / Anti-IDOR (perteneceAUsuario)
    S-->>U: 200 OK (o 403 Forbidden si no le pertenece)
```

En `WEB-INF/web.xml`, **`CorsFilter` se declara antes que `AuthFilter`**: de esta forma, incluso si el token está vencido y `AuthFilter` responde `401 Unauthorized`, el navegador recibe cabeceras CORS válidas y Angular puede interceptar el `401` para redirigir al login.

El endpoint **`GET /api/auth/check-status`** (protegido por `AuthFilter`) valida en PostgreSQL que la cuenta siga existiendo y con `activo = true`, y emite un JWT renovado de 8 horas.

### 4.2. Matriz de Permisos por Rol

| Recurso / Operación | `DIRECTOR` | `SECRETARIO` | `ALUMNO_PADRE` |
| :--- | :---: | :---: | :---: |
| `POST /api/auth/login` | Público | Público | Público |
| `GET /api/auth/check-status` | Permitido | Permitido | Permitido |
| **Catálogos** (`/api/cursos`, `/api/anioslectivos`, `/api/ciclos`, `/api/becas`) | `GET/POST/PUT/DELETE` | Solo `GET` | Solo `GET` |
| **Usuarios** (`/api/usuarios`, `/{id}`, `/{id}/alumnos`) | Gestión total (todos los roles) | `GET` todos (incl. `/{id}/alumnos`); `POST/PUT/DELETE` **solo `ALUMNO_PADRE`** | Denegado (`403`) |
| `GET /api/alumnos`, `?q=`, `?apellido=`, `POST/PUT/DELETE`, `PUT /{dni}/usuario` | Permitido | Permitido | Denegado (`403`) |
| `GET /api/alumnos/mis-alumnos` | Propios | Propios | **Sus hijos vinculados** |
| `GET /api/alumnos/{dni}` y `GET /api/alumnos/{dni}/detalle` | Permitido *(con `usuarioId`/`usuarioEmail`)* | Permitido *(con `usuarioId`/`usuarioEmail`)* | **Anti-IDOR** *(sin `usuarioId`/`usuarioEmail`)* |
| **Inscripciones** global, `?cicloId`, `?anio`, `?activo`, `POST`, `/migracion`, `PUT/DELETE` | Permitido | Permitido | Denegado (`403`) |
| `GET /api/inscripciones?alumnoDni={dni}` y `/{id}` | Permitido | Permitido | **Anti-IDOR** |
| **BecaAlumno** global, `POST/PUT/DELETE` | Permitido | Permitido | Denegado (`403`) |
| `GET /api/becaalumno?alumnoDni={dni}` y `/{id}` | Permitido | Permitido | **Anti-IDOR** |
| **Cuotas** global, `/resumen` global, `POST`, `/generar`, `PUT/DELETE` | Permitido | Permitido | Denegado (`403`) |
| `GET /api/cuotas?alumnoDni={dni}`, `/resumen?alumnoDni={dni}` y `/{id}` | Permitido | Permitido | **Anti-IDOR** |
| **Pagos** global, `?formaPago`, `?fechaDesde`/`Hasta`, `POST` | Permitido | Permitido | Denegado (`403`) |
| `GET /api/pagos?cuotaId={id}` y `/{id}` | Permitido | Permitido | **Anti-IDOR** |
| **Dashboard** (`GET /api/dashboard/resumen`) | Permitido | Permitido | Denegado (`403`) |

---

## 5. Manejo de Errores, Códigos HTTP y Logging

Toda excepción lanzada en cualquier capa confluye en `HttpErrorUtil.manejarExcepcion(req, resp, e)` y en `DataGenerico.traducirErrorPersistencia(...)`:

| Código HTTP | Excepción Java / Causa | Ejemplo Típico | Nivel de Log |
| :---: | :--- | :--- | :---: |
| **`400`** | `IllegalArgumentException`, `NumberFormatException`, `JsonSyntaxException`, `JsonParseException`, `SQLState 23502` | `mes=13`, `estado=INVALIDO`, `fechaDesde > fechaHasta`, sobrepago, JSON mal formado. | `WARN` |
| **`401`** | `AutenticacionException` o fallo JWT en `AuthFilter` | Token ausente/expirado, credenciales incorrectas o usuario inactivo. | `WARN` |
| **`403`** | `requerirRoles(...)` / `verificarAccesoAAlumno(...)` | `SECRETARIO` intentando editar `DIRECTOR`, o `ALUMNO_PADRE` consultando un DNI ajeno. | `WARN` |
| **`404`** | `RecursoNoEncontradoException` | `GET /api/alumnos/99999999/detalle` o cuota/ciclo inexistente. | `WARN` |
| **`409`** | `ReglaNegocioException`, `IllegalStateException`, `SQLState 23505` (unique), `SQLState 23503` (FK) | DNI/email duplicado, solapamiento de becas, pago sobre cuota saldada, `DELETE` de pago, migración de ciclo vigente. | `WARN` |
| **`500`** | `AppException` o cualquier fallo inesperado | Caída de conexión con PostgreSQL o bug imprevisto; devuelve `codigoError: "ERR-XXXXXXXX"` para correlación en `universidad-app.log`. | `ERROR` *(con stack trace)* |

**Configuración de logs (`src/main/resources/logback.xml`):** escribe en consola (`STDOUT`) y en archivo rotativo diario `${catalina.base:-.}/logs/universidad-app.log` con 30 días de retención. Audita commits/rollbacks de transacciones, logins y rechazos de seguridad sin registrar jamás contraseñas ni tokens.

---

## 6. Guía de Uso de la API REST

### Convenciones generales
* **URL base local:** `http://localhost:8080/universidad`
* **Formato de fechas:** siempre `"YYYY-MM-DD"` (ISO-8601).
* **Cabeceras:** `Authorization: Bearer <token>` en todo `/api/*` (salvo `/api/auth/login`) y `Content-Type: application/json` en `POST`/`PUT`/`DELETE`.
* **Operaciones `DELETE`:** el identificador se envía en el **cuerpo JSON** (`{"id": 1}`, o `{"dni": 40111222}` en `/api/alumnos`), no en la URL.
* **Paginación opcional retrocompatible:** si no se envía `page` ni `size`, el endpoint devuelve el arreglo clásico `T[]`. Si se envía `page` (base 1, default `1`) y/o `size` (`1..100`, default `20`), devuelve `PaginaDTO<T>` (`data`, `page`, `size`, `totalElements`, `totalPages`). Única excepción: `GET /api/pagos?cuotaId={id}` devuelve siempre `PagosPorCuotaDTO` sin paginación.

### Resumen de Endpoints Principales

| Módulo | Endpoints Clave | Particularidades |
| :--- | :--- | :--- |
| **Auth** | `POST /api/auth/login`, `GET /api/auth/check-status` | Login público; `check-status` valida usuario activo y renueva JWT. |
| **Usuarios** | `GET/POST/PUT/DELETE /api/usuarios`, `GET /api/usuarios/{id}`, `GET /api/usuarios/{id}/alumnos` | Nunca expone `passwordHash`; `PUT` preserva la contraseña actual; `/{id}/alumnos` devuelve solo `dni` y `nombre` (`DIRECTOR`/`SECRETARIO`). |
| **Alumnos** | `GET /api/alumnos[?q=&apellido=&page=&size=]`, `GET /api/alumnos/{dni}`, **`GET /api/alumnos/{dni}/detalle`**, `GET /api/alumnos/mis-alumnos`, `POST/PUT/DELETE /api/alumnos`, `PUT /api/alumnos/{dni}/usuario` | `?q=` busca por apellido, nombre o DNI. `/detalle` entrega legajo liviano con `resumenCuotas` (sin `cuotas[]`). |
| **Catálogos** | `/api/anioslectivos`, `/api/cursos`, `/api/ciclos`, `/api/becas` | CRUD completo (`DIRECTOR`); lectura para todos los roles. `/api/ciclos` devuelve `CicloLectivoResponseDTO` con `cantidadAlumnos`. |
| **Inscripciones** | `GET /api/inscripciones[?cicloId=\|alumnoDni=&anio=&activo=&page=&size=]`, `GET /{id}`, `POST`, `PUT`, **`POST /api/inscripciones/migracion`**, `DELETE` | DTO plano enriquecido (`nombreAlumno`, `anio`, `nivel`, `division`, `salon`, `preceptor`, `motivoBaja`). Reactivar (`activo: true`) limpia `motivoBaja`. |
| **Becas de Alumnos** | `GET /api/becaalumno[?alumnoDni=&page=&size=]`, `GET /{id}`, `POST`, `PUT`, `DELETE` | Incluye `nombreAlumno`, `becaTipo`, `becaDescuento`. Impide solapamiento de fechas. |
| **Cuotas** | `GET /api/cuotas[?alumnoDni=&cicloId=&mes=&estado=&page=&size=]`, **`GET /api/cuotas/resumen`**, `GET /{id}`, `POST`, **`POST /api/cuotas/generar`**, `PUT`, `DELETE` | Listado liviano sin `pagos`, con `estado` (`PAGADA`/`VENCIDA`/`PARCIAL`/`PENDIENTE`) y `cantidadPagos`; filtro `estado=IMPAGA`; orden `vencimiento DESC, id DESC` por alumno. |
| **Pagos** | `GET /api/pagos[?formaPago=&fechaDesde=&fechaHasta=&page=&size=]`, `GET /api/pagos?cuotaId={id}`, `GET /{id}`, `POST` | Enriquecido con `alumnoDni`, `nombreAlumno`, `codigoPago`, `mes`, `anio`, `cuotaPagoCompleto`, `cuotaSaldoPendiente`. `PUT`/`DELETE` bloqueados (`409`). |
| **Dashboard** | **`GET /api/dashboard/resumen[?anio=&mes=]`** | Solo lectura y exclusivo `DIRECTOR`/`SECRETARIO`. Consolida matrícula activa, cuotas no vencidas pagas, mora real (descontando pagos parciales), recaudación mensual vs. vencimientos y semáforo de emisión por ciclo (`COMPLETO`/`PARCIAL`/`PENDIENTE`/`SIN_ALUMNOS`). |

### Ejemplos de Respuestas Clave

#### Legajo liviano — `GET /api/alumnos/40111222/detalle`
```json
{
  "alumno": {
    "dni": 40111222,
    "nombre": "Lucas",
    "apellido": "Gomez",
    "fechaNacimiento": "2008-05-10",
    "email": "lucas@test.edu",
    "usuarioId": 7,
    "usuarioEmail": "familia.gomez@test.edu"
  },
  "inscripcionActual": {
    "inscripcionId": 12,
    "cicloLectivoId": 2,
    "anioLectivo": 2026,
    "nivel": 2,
    "division": 1,
    "salon": 202,
    "preceptor": "Preceptor Dos",
    "fechaInscripcion": "2026-02-15",
    "activo": true
  },
  "becaVigente": {
    "id": 4,
    "alumnoDni": 40111222,
    "nombreAlumno": "Gomez, Lucas",
    "becaId": 1,
    "becaTipo": "Merito Academico",
    "becaDescuento": 25.00,
    "fechaDesde": "2026-03-01",
    "fechaHasta": "2026-12-31"
  },
  "resumenCuotas": {
    "totalCuotas": 12,
    "cuotasPagas": 8,
    "cuotasImpagas": 4,
    "cuotasVencidas": 1,
    "totalAbonado": 240000.00,
    "saldoTotalDeudor": 120000.00
  }
}
```

#### KPIs agregados — `GET /api/cuotas/resumen?cicloId=2&estado=IMPAGA`
```json
{
  "totalCuotas": 4,
  "cuotasPagas": 0,
  "totalEmitido": 160000.00,
  "totalBonificado": 10000.00,
  "totalRecaudado": 40000.00,
  "totalPendiente": 120000.00
}
```

#### Dashboard administrativo — `GET /api/dashboard/resumen?anio=2026&mes=12`
```json
{
  "anioConsultado": 2026,
  "mesConsultado": 12,
  "anioLectivoVigente": { "id": 1, "anio": 2026, "fechaInicio": "2026-03-01", "fechaFin": "2026-12-20" },
  "alumnosActivos": 142,
  "totalAlumnosRegistrados": 165,
  "cursosAbiertos": 8,
  "cuotasNoVencidasTotal": 284,
  "cuotasNoVencidasPagas": 210,
  "porcentajeCuotasNoVencidasPagas": 73.94,
  "importeVencidoPorCobrar": 485000.00,
  "cantidadCuotasVencidas": 18,
  "cantidadAlumnosConMora": 12,
  "importeCobradoMes": 3250000.00,
  "cantidadPagosMes": 98,
  "importeVenceMes": 4100000.00,
  "porcentajeCobradoSobreVencimientoMes": 79.27,
  "ciclosConEmisionPendiente": 2,
  "emisionCuotasPorCiclo": [
    {
      "cicloLectivoId": 10,
      "anio": 2026,
      "nivel": 1,
      "division": 1,
      "preceptor": "Laura Benítez",
      "alumnosActivos": 28,
      "cuotasGeneradasMes": 28,
      "alumnosSinCuotaMes": 0,
      "ultimoMesGenerado": 12,
      "estadoEmision": "COMPLETO"
    }
  ]
}
```

*(Para la referencia exhaustiva de interfaces TypeScript para Angular consultar [Guia API_Universidad.md](../Guia%20API_Universidad.md), y para el esquema formal OpenAPI 3.0.3 consultar `src/main/webapp/openApi2.yaml` o `/docs.html` con Tomcat encendido).*

---

## 7. Puesta en Marcha, Despliegue y Pruebas

### 7.1. Requisitos de Entorno
1. **JDK 21** y **Apache Tomcat 10+** (Jakarta EE 6).
2. **PostgreSQL** con base `universidad_jpa` (configurada en `src/main/resources/META-INF/persistence.xml`).
3. Ejecutar la migración SQL incremental si se actualiza una base existente:
   ```sql
   -- Archivo: src/docs/sql/migracion_motivo_baja.sql
   ALTER TABLE inscripciones ADD COLUMN IF NOT EXISTS motivo_baja VARCHAR(255);
   ```
4. Configurar la variable de entorno `JWT_SECRET` (mínimo 32 caracteres) en producción (ver `environment.env.example`).

### 7.2. Compilación y Empaquetado `.war`
```bash
mvn -o test-compile
mvn -o package -DskipTests
# Genera: target/UniversidadJPA-1.0-SNAPSHOT.war
```

### 7.3. Ejecución de Pruebas Automatizadas (JUnit 5 + SQLite)
Los tests utilizan una unidad de persistencia aislada (`UniversidadTestPU` en `src/test/resources/META-INF/persistence.xml`, SQLite en `target/test-universidad.db` con `pool_size=1`), por lo que no modifican PostgreSQL. Para cuidar CPU/RAM en equipos locales, se recomienda ejecutarlas de a una clase por vez:

```bash
mvn -o test -Dtest=DtoEnriquecimientoTest               # 8 tests unitarios de DTOs y formato
mvn -o test -Dtest=FiltrosYLegajoIntegracionTest        # 7 tests de integración JPA/JPQL/KPIs/migración
mvn -o test -Dtest=ServletSeguridadYContratoTest        # 7 tests HTTP de RBAC, Anti-IDOR y contratos
mvn -o test -Dtest=DashboardIntegracionYSeguridadTest   # 4 tests integrales de KPIs, fallback, mora y RBAC del Dashboard
```

Adicionalmente, la carpeta `src/test/` cuenta con 8 archivos `.http` autenticados con JWT (`authTest.http`, `apiTest.http`, `cuotasPagos.http`, `inscripcionTest.http`, `cicloLectivoTest.http`, `cursoTest.http`, `test-validaciones.http`, `constructorFile.http`) ejecutables directamente desde el HTTP Client de IntelliJ IDEA contra Tomcat local.
