# Minuta de Relevamiento y Especificación Funcional — Gestor de Cuotas Escolares (`UniversidadJPA`)

> **Documento:** Minuta consolidada de requerimientos y reglas de negocio desarrolladas  
> **Proyecto:** UniversidadJPA (Backend API REST Java + Cliente Web Angular)  
> **Versión:** 3.1 (Cierre de Implementación — incl. Dashboard Administrativo)  
> **Fecha:** 17/12/2026  

---

## 1. Historial de Versiones

| Fecha | Versión | Autor(es) | Descripción de Cambios |
| :--- | :---: | :--- | :--- |
| 27/03/2025 | 0.1 | Lautaro Brancatti | Redacción inicial del relevamiento (*Gestor de cuotas escolares*). |
| 16/05/2025 | 1.0 | Abril Carballo, Lautaro Brancatti, Adrián Meca | Lista de requerimientos y primer modelo de dominio. |
| 11/11/2025 | 2.1 | Lautaro Brancatti | Actualización de dominio y análisis preliminar asistido por IA (DER propuesto). |
| 16/12/2026 | 3.0 | Lautaro Brancatti | Minuta final consolidada: especificación completa de todos los requerimientos funcionales, no funcionales, reglas de negocio implementadas, modelo de dominio definitivo, seguridad RBAC/Anti-IDOR y trazabilidad contra el relevamiento inicial. |
| 17/12/2026 | 3.1 | Lautaro Brancatti | Incorporación del módulo **Dashboard Administrativo** (`GET /api/dashboard/resumen`) y del endpoint de consulta de alumnos vinculados a un usuario (`GET /api/usuarios/{id}/alumnos`), con sus reglas de negocio, seguridad RBAC y tests automatizados. |

---

## 2. Descripción General del Sistema

Una institución educativa secundaria requiere un sistema web para gestionar las cuotas escolares abonadas por sus alumnos, automatizar la emisión mensual, aplicar becas vigentes y habilitar a las familias a consultar sus cuotas, pagos realizados y saldo pendiente de manera segura.

El sistema desarrollado (**UniversidadJPA**) organiza la estructura académica en **Años Lectivos** (con fecha de inicio y fin), **Cursos** (definidos por `nivel` y `division`) y **Ciclos Lectivos** (instancia concreta de un curso en un año lectivo determinado, con `salon`, `preceptor` y conteo automático de alumnos activos).

Los **Alumnos** (identificados por su `DNI`) se vinculan a los ciclos lectivos mediante **Inscripciones** (con historial de bajas lógicas documentadas mediante `motivoBaja` y migración masiva de fin de año) y pueden recibir **Becas** con vigencia temporal controlada (`BecaAlumno`). Las **Cuotas** se generan individual o masivamente sobre inscripciones activas, congelando en ese momento el `importeBase`, el `porcentajeDescuento` de la beca vigente y el `importe` final. Sobre cada cuota pueden imputarse uno o múltiples **Pagos** (parciales o totales) de forma atómica e inmutable, actualizando automáticamente su estado de cancelación.

El acceso se gestiona mediante cuentas de **Usuario** autenticadas por **JWT** con tres roles diferenciados (`DIRECTOR`, `SECRETARIO` y `ALUMNO_PADRE`), donde una cuenta familiar puede estar vinculada a uno o varios alumnos (por ejemplo, hermanos) y solo puede consultar información de sus propios hijos vinculados (**Anti-IDOR**).

---

## 3. Trazabilidad: Relevamiento Inicial vs. Sistema Desarrollado

| Elemento del Relevamiento Inicial (v0.1 – v2.1) | Estado Final | Detalle de la Implementación / Ajuste Realizado |
| :--- | :---: | :--- |
| ABM Alumnos (DNI, fecha nac., dirección, contacto) | **Implementado** | `Alumno` con `dni` como PK manual, más `nombre`, `apellido`, `fechaNacimiento`, `direccion`, `telefono`, `email` y vínculo opcional `usuario_id`. Búsqueda por `?q=` (apellido, nombre o DNI) y `?apellido=`. |
| ABM Cursos y Ciclos Lectivos | **Implementado y refinado** | Separado en tres entidades limpias en 3FN: `AnioLectivo` (`anio`, `fechaInicio`, `fechaFin`), `Curso` (`nivel`, `division` numéricos) y `CicloLectivo` (año + curso + `salon` + `preceptor` + `@Formula cantidadAlumnos`). |
| Inscripciones y cambios / bajas durante el año | **Implementado** | Entidad `Inscripcion` con estado `activo` y `motivoBaja` opcional (baja lógica). Permite historial completo por alumno y cambio de curso/ciclo. |
| Paso de año de alumnos (selección de promovidos / repetidores) | **Implementado** | `POST /api/inscripciones/migracion` transaccional: recibe los DNI de los alumnos que promovieron (los repetidores quedan excluidos), da de baja sus inscripciones anteriores con motivo automático y genera las nuevas en el ciclo destino. |
| Becas especiales (hermanos, resolución particular) | **Implementado** | Catálogo `Beca` (`tipo`, `descuento`, `descripcion`) + asignación temporal `BecaAlumno` (`fechaDesde`, `fechaHasta`, `detalle`, `motivoAutorizado`, `nombreAutorizador`) con control estricto de no solapamiento. |
| Generación de cuotas por curso/ciclo | **Implementado** | Generación individual (`POST /api/cuotas`) y masiva por ciclo (`POST /api/cuotas/generar`) con cálculo automático de beca vigente al vencimiento y snapshot financiero inmutable. |
| Registro de pagos (efectivo, transferencia, tarjeta/digital) | **Implementado y mejorado** | `POST /api/pagos` soporta pagos totales y **pagos parciales acumulativos** (en el DER inicial era 1:1; se evolucionó a 1:N), bloqueo pesimista `PESSIMISTIC_WRITE` e inmutabilidad. |
| Resumen de deuda y pagos del alumno | **Implementado** | Legajo liviano `GET /api/alumnos/{dni}/detalle` con `resumenCuotas` agregado en BD + `GET /api/cuotas?alumnoDni={dni}` paginado + `GET /api/cuotas/resumen` (KPIs) + `GET /api/pagos?cuotaId={id}` bajo demanda. |
| Acceso de alumnos/padres para ver su estado de cuenta | **Implementado** | Rol `ALUMNO_PADRE` con JWT, `GET /api/alumnos/mis-alumnos` y protección Anti-IDOR en legajo, inscripciones, becas, cuotas, resúmenes y pagos. |
| Gestión de usuarios desde secretaría | **Implementado** | `DIRECTOR` gestiona todos los usuarios; `SECRETARIO` gestiona exclusivamente cuentas `ALUMNO_PADRE`, vincula alumnos (`PUT /api/alumnos/{dni}/usuario`) y consulta los alumnos vinculados a un usuario (`GET /api/usuarios/{id}/alumnos`). |
| Tablero de control / métricas ejecutivas de gestión | **Implementado (mejora)** | Endpoint agregado `GET /api/dashboard/resumen?anio=&mes=` exclusivo para `DIRECTOR` y `SECRETARIO`: consolida matrícula activa, cuotas no vencidas pagas, mora real descontando pagos parciales, recaudación mensual vs. vencimientos y semáforo de emisión de cuotas por ciclo abierto. |
| Emisión de ticket PDF por duplicado / impresión | **Alcance futuro** | Los datos estructurados del recibo (`PagoResponse`, `CuotaResponse`) quedan disponibles en la API para impresión desde Angular; la persistencia binaria de PDFs no forma parte de esta entrega. |
| Importación de Excel (cursos/transferencias bancarias) y conciliación CBU | **Alcance opcional (futuro)** | Conservado como evolución futura fuera del núcleo MVP. |
| Envío de notificaciones por email / pasarela externa de pagos | **Alcance opcional (futuro)** | Conservado como evolución futura; el campo `codigoPago` y `formaPago` dejan preparado el modelo. |

---

## 4. Actores y Niveles de Acceso

El sistema define **3 roles** (`org.universidadJPA.entities.Rol`):

| Rol | Descripción | Alcance de Permisos |
| :--- | :--- | :--- |
| **`DIRECTOR`** | Dirección / Administrador general | Acceso completo (`GET`, `POST`, `PUT`, `DELETE`) sobre todos los catálogos, recursos operativos y cuentas de usuario de cualquier rol. Visualiza vínculo familiar (`usuarioId`, `usuarioEmail`) en el detalle de alumno, alumnos por usuario (`GET /api/usuarios/{id}/alumnos`) y el Dashboard Administrativo (`GET /api/dashboard/resumen`). |
| **`SECRETARIO`** | Personal administrativo / secretaría | Lectura de catálogos (`AnioLectivo`, `Curso`, `CicloLectivo`, `Beca`). Gestión completa sobre alumnos, inscripciones, migraciones, becas de alumnos, cuotas y pagos. Acceso al Dashboard Administrativo (`GET /api/dashboard/resumen`) y consulta de alumnos por usuario (`GET /api/usuarios/{id}/alumnos`). Gestión de cuentas en `/api/usuarios` **restringida únicamente a cuentas `ALUMNO_PADRE`** (sin poder crear, editar, borrar ni escalar roles a `DIRECTOR` o `SECRETARIO`). |
| **`ALUMNO_PADRE`** | Familia / Tutor / Alumno | Lectura de catálogos. Consulta de sus alumnos vinculados (`GET /api/alumnos/mis-alumnos`) y lectura de legajo, inscripciones, becas, cuotas, resumen de KPIs y pagos **exclusivamente de los alumnos vinculados a su usuario** (Anti-IDOR). Sin acceso a listados globales, Dashboard Administrativo, `/api/usuarios` ni operaciones de escritura (`403 Forbidden`). No visualiza `usuarioId`/`usuarioEmail`. |

---

## 5. Catálogo de Requerimientos Funcionales Implementados

| Código | Módulo | Requerimiento Funcional | Endpoints Asociados |
| :--- | :--- | :--- | :--- |
| **RF-01** | Autenticación | Iniciar sesión con email y contraseña (BCrypt) obteniendo un JWT de 8 horas, y validar/renovar la sesión activa contra la base de datos. | `POST /api/auth/login`, `GET /api/auth/check-status` |
| **RF-02** | Usuarios | Administrar cuentas de usuario (alta con hash BCrypt, consulta paginada, modificación preservando contraseña y baja) respetando la jerarquía de roles, y listar `dni` y `nombre` de los alumnos vinculados a un usuario (solo `DIRECTOR`/`SECRETARIO`). | `GET/POST/PUT/DELETE /api/usuarios`, `GET /api/usuarios/{id}/alumnos` |
| **RF-03** | Alumnos | Administrar el padrón de alumnos por DNI, buscar por texto libre (`?q=`: apellido, nombre o DNI) o `?apellido=`, vincular/desvincular una cuenta familiar y listar los alumnos propios del usuario autenticado. | `GET/POST/PUT/DELETE /api/alumnos`, `PUT /api/alumnos/{dni}/usuario`, `GET /api/alumnos/mis-alumnos` |
| **RF-04** | Legajo | Consultar la vista consolidada liviana de un alumno: datos personales (y vínculo familiar para staff), inscripción activa más reciente, beca vigente a la fecha actual y resumen agregado de cuotas (`resumenCuotas`). | `GET /api/alumnos/{dni}/detalle`, `GET /api/alumnos/{dni}` |
| **RF-05** | Años Lectivos | Administrar años lectivos con rango de vigencia (`fechaInicio`, `fechaFin`) y año único e inmutable. | `GET/POST/PUT/DELETE /api/anioslectivos` |
| **RF-06** | Cursos | Administrar el catálogo de cursos identificados por nivel y división únicos. | `GET/POST/PUT/DELETE /api/cursos` |
| **RF-07** | Ciclos Lectivos | Administrar ciclos lectivos asociando un año lectivo y un curso, con salón, preceptor y conteo automático de alumnos activos. | `GET/POST/PUT/DELETE /api/ciclos` |
| **RF-08** | Inscripciones | Inscribir alumnos en ciclos lectivos, listar por ciclo (agrupado), por alumno o filtrando por `anio` y `activo`, y actualizar inscripciones permitiendo baja lógica con `motivoBaja`. | `GET/POST/PUT/DELETE /api/inscripciones` |
| **RF-09** | Migración Anual | Promover en lote a los alumnos seleccionados de un ciclo lectivo finalizado a un ciclo destino en una única transacción atómica, registrando el motivo de baja automático. | `POST /api/inscripciones/migracion` |
| **RF-10** | Becas | Administrar el catálogo de tipos de beca con su porcentaje de descuento y descripción. | `GET/POST/PUT/DELETE /api/becas` |
| **RF-11** | Becas de Alumnos | Asignar, consultar (global y por alumno), modificar (ej. fecha de fin) y eliminar becas de alumnos impidiendo solapamiento de vigencias. | `GET/POST/PUT/DELETE /api/becaalumno` |
| **RF-12** | Cuotas Individuales | Crear, consultar, modificar y eliminar cuotas de una inscripción aplicando automáticamente la beca vigente al vencimiento. | `GET/POST/PUT/DELETE /api/cuotas` |
| **RF-13** | Generación Masiva | Generar en lote las cuotas de un rango de meses para todas las inscripciones activas de un ciclo lectivo en una transacción atómica. | `POST /api/cuotas/generar` |
| **RF-14** | Gestión y KPIs de Cuotas | Consultar cuotas con filtros combinables (`alumnoDni`, `cicloId`, `mes`, `estado` incluyendo `IMPAGA`), estado derivado server-side, `cantidadPagos` sin cargar el detalle de pagos en listados, y consultar KPIs financieros agregados. | `GET /api/cuotas`, `GET /api/cuotas/resumen` |
| **RF-15** | Pagos | Registrar pagos parciales o totales sobre una cuota con control de saldo y concurrencia, consultar pagos filtrados por `formaPago` y rango de fechas, y cargar pagos bajo demanda de una cuota específica. | `GET/POST /api/pagos`, `GET /api/pagos?cuotaId={id}` |
| **RF-16** | Dashboard Administrativo | Consultar un tablero consolidado de solo lectura con KPIs de matrícula, cumplimiento de cuotas no vencidas, mora real, recaudación mensual vs. vencimientos y control de emisión de cuotas por cada ciclo abierto (exclusivo `DIRECTOR`/`SECRETARIO`). | `GET /api/dashboard/resumen[?anio=&mes=]` |

---

## 6. Catálogo Completo de Reglas de Negocio Desarrolladas

### 6.1. Alumnos y Vínculo Familiar
* **RN-01 (DNI único y positivo):** El DNI es la clave primaria manual del alumno, obligatorio, entero positivo (`> 0`) y único en el sistema (`409 Conflict` si ya existe).
* **RN-02 (Datos mínimos y fecha válida):** `nombre` y `apellido` son obligatorios (no vacíos); `fechaNacimiento`, si se informa, no puede ser posterior a la fecha actual (`400 Bad Request`).
* **RN-03 (Preservación de relaciones en modificación):** Al actualizar datos personales de un alumno (`PUT /api/alumnos`), se conservan intactas sus inscripciones, becas asignadas y vínculo con `Usuario`.
* **RN-04 (Visibilidad del vínculo familiar):** `usuarioId` y `usuarioEmail` solo se exponen en `GET /api/alumnos/{dni}` y `GET /api/alumnos/{dni}/detalle` cuando consulta un `DIRECTOR` o `SECRETARIO`; nunca se exponen en listados masivos ni al rol `ALUMNO_PADRE`, y `passwordHash` jamás se serializa.
* **RN-05 (Formato unificado de nombre en DTOs):** En todas las vistas tabulares (`CuotaResponse`, `PagoResponse`, `InscripcionResponse`, `BecaAlumnoResponse`), el nombre completo del alumno se formatea como `"Apellido, Nombre"`.

### 6.2. Años Lectivos, Cursos y Ciclos Lectivos
* **RN-06 (Vigencia de Año Lectivo):** Todo año lectivo requiere `fechaInicio` y `fechaFin` obligatorias cumpliendo `fechaInicio <= fechaFin`. El campo `anio` es único e inmutable tras su creación (`updatable = false`).
* **RN-07 (Unicidad de Curso y Ciclo Lectivo):** No pueden existir dos cursos con igual par `(nivel, division)` ni dos ciclos lectivos con igual par `(anioLectivo, curso)` (`409 Conflict`).
* **RN-08 (Conteo de matrícula activa):** `CicloLectivo.cantidadAlumnos` se calcula automáticamente en base de datos (`@Formula`) contando únicamente las inscripciones con `activo = true`.

### 6.3. Inscripciones y Migración Masiva
* **RN-09 (Alta de inscripción):** Al crear una inscripción se exige existencia previa de `Alumno` y `CicloLectivo` (`404` si no existen), no se permite duplicar `(alumno, cicloLectivo)` (`409`), y el sistema asigna automáticamente `activo = true`, `motivoBaja = null` y `fechaInscripcion = hoy`.
* **RN-10 (Baja lógica y `motivoBaja`):** Al modificar una inscripción (`PUT /api/inscripciones`), `motivoBaja` es opcional con un máximo de `255` caracteres (espacios recortados; cadena vacía normalizada a `null`). Si la inscripción queda activa (`activo = true`), el sistema **limpia automáticamente `motivoBaja = null`**.
* **RN-11 (Ciclo origen finalizado para migración):** No se permite migrar inscripciones mientras el año lectivo del ciclo origen siga vigente (`cicloAnterior.anioLectivo.fechaFin > hoy` → `409 Conflict`).
* **RN-12 (Validación de cohorte en migración):** `cicloAnteriorId` y `cicloNuevoId` deben existir y ser distintos; la lista de DNIs promovidos no puede estar vacía (se deduplican automáticamente) y **todos** los DNIs enviados deben tener inscripción `activo = true` en el ciclo origen (`409 Conflict` detallando los DNIs inválidos).
* **RN-13 (Atomicidad y trazabilidad de migración):** Las bajas en el ciclo origen y las altas en el ciclo destino se ejecutan en una única transacción atómica (rollback completo ante cualquier fallo o duplicado). Las inscripciones dadas de baja registran automáticamente `motivoBaja = "Promovido por migración al ciclo {anio} {nivel}° {division}ª"`.
* **RN-14 (Inscripción actual del legajo):** La `inscripcionActual` devuelta en el legajo del alumno corresponde a su inscripción con `activo = true` más reciente, priorizando `anioLectivo.anio DESC, fechaInscripcion DESC, id DESC`.

### 6.4. Becas y Asignaciones de Beca (`BecaAlumno`)
* **RN-15 (Rango de descuento):** Toda beca debe tener `tipo` no vacío y un porcentaje de `descuento` estrictamente mayor a `0` y menor o igual a `100` (`0 < descuento <= 100`).
* **RN-16 (Fechas de vigencia de beca asignada):** En el alta (`POST /api/becaalumno`), si `fechaDesde` se omite o es anterior a hoy, se asigna la fecha actual. Si se indica `fechaHasta`, no puede ser anterior a `fechaDesde` (`400 Bad Request`).
* **RN-17 (Unicidad temporal — sin solapamiento):** Un alumno solo puede tener **una única beca vigente en un momento dado**. El sistema valida en base de datos que el rango `[fechaDesde, fechaHasta]` (considerando `fechaHasta = null` como vigencia abierta) no se solape con ninguna otra asignación del mismo alumno (`409 Conflict`).
* **RN-18 (Beca vigente en legajo y cuotas):** Una beca se considera vigente para una fecha `F` si cumple `fechaDesde <= F` y `(fechaHasta IS NULL OR fechaHasta >= F)`.

### 6.5. Cuotas y Generación Masiva
* **RN-19 (Snapshot financiero inmutable):** Al crear o generar una cuota, el sistema ignora cualquier porcentaje de descuento enviado externamente, consulta la beca vigente del alumno a la fecha de vencimiento de la cuota, congela `porcentajeDescuento` y calcula `importe = importeBase - (importeBase * porcentajeDescuento / 100)` redondeado a 2 decimales (`RoundingMode.HALF_UP`). Cambios futuros en becas no alteran cuotas ya emitidas.
* **RN-20 (Validaciones de cuota individual):** `inscripcion` debe existir (`404`), `mes` debe estar en `1..12`, `importeBase > 0`, `vencimiento >= hoy` (`400`), `pagoCompleto` nace en `false` y el par `(inscripcion, mes)` es único (`409`).
* **RN-21 (Generación masiva por ciclo):** Exige `importeBase > 0`, `1 <= mesDesde <= mesHasta <= 12`, que el rango `[mesDesde, mesHasta]` no exceda los meses de `fechaInicio..fechaFin` del `AnioLectivo`, y que el ciclo tenga inscripciones activas (`409` si está vacío). Asigna vencimiento el **día 25** de cada mes y código de pago `{dni}-{mes}-{anio}`. Si alguna cuota ya existiera, se hace rollback completo del lote (`409 Conflict`).
* **RN-22 (Preservación de pagos en modificación de cuota):** `PUT /api/cuotas` actualiza los atributos editables hidratando referencias y preservando intacta la colección de `pagos` ya imputados.
* **RN-23 (Estado derivado de cuota y filtro `IMPAGA`):** El estado de toda cuota se calcula server-side con precedencia estricta y mutuamente excluyente:
  1. `PAGADA`: `pagoCompleto == true`
  2. `VENCIDA`: `pagoCompleto == false && vencimiento < hoy`
  3. `PARCIAL`: `pagoCompleto == false && vencimiento >= hoy && totalPagado > 0`
  4. `PENDIENTE`: `pagoCompleto == false && vencimiento >= hoy && totalPagado == 0`
  Además, el filtro de consulta `estado=IMPAGA` agrupa todas las cuotas con `pagoCompleto = false` (`VENCIDA`, `PARCIAL` y `PENDIENTE`).
* **RN-24 (Orden y KPIs de cuotas):** Las cuotas filtradas por alumno se ordenan de más recientes a más antiguas (`vencimiento DESC, id DESC`); el listado global se ordena por `anioLectivo.anio DESC, mes DESC, id DESC`. En los resúmenes agregados: `totalEmitido = SUM(importe)`, `totalBonificado = SUM(importeBase - importe)`, `totalRecaudado = SUM(pagos.importe)` y `totalPendiente = totalEmitido - totalRecaudado`.

### 6.6. Pagos y Concurrencia
* **RN-25 (Validaciones de pago):** Todo pago exige `cuota.id` existente (`404`), `formaPago` no vacía, `importe > 0` y `fecha <= hoy` (si se omite, se asigna la fecha actual).
* **RN-26 (Pagos parciales, control de saldo y bloqueo pesimista):** Para impedir sobrepagos ante concurrencia (ej. dos cobros simultáneos), `DataPago.add` bloquea la fila de la cuota con `LockModeType.PESSIMISTIC_WRITE`. Si `pagoCompleto == true` rechaza con `409 Conflict`; si `totalPagado + nuevoImporte > importe` rechaza con `400 Bad Request` indicando el saldo pendiente; si `totalPagado + nuevoImporte == importe`, marca automáticamente `pagoCompleto = true`.
* **RN-27 (Inmutabilidad contable):** Los pagos registrados son **inmutables**: cualquier `PUT` o `DELETE` sobre `/api/pagos` es rechazado con `409 Conflict`.
* **RN-28 (Rango de fechas en consulta de pagos):** En `GET /api/pagos`, `formaPago` compara de forma case-insensitive y, si se envían `fechaDesde` y `fechaHasta`, debe cumplirse `fechaDesde <= fechaHasta` (`400 Bad Request`).

### 6.7. Usuarios, Seguridad y Contrato HTTP
* **RN-29 (Cuentas y autenticación):** El email se normaliza a minúsculas (`trim().toLowerCase()`) y es único (`409`). Las contraseñas se almacenan hasheadas con **BCrypt** (cost 12). Un usuario inactivo (`activo = false`) no puede autenticarse ni renovar sesión (`401 Unauthorized`). Ante credenciales inválidas siempre se devuelve un mensaje genérico para evitar enumeración de cuentas.
* **RN-30 (Jerarquía en gestión de usuarios):** `SECRETARIO` solo puede crear, modificar o eliminar usuarios con rol `ALUMNO_PADRE` y no puede cambiar el rol de una cuenta hacia `DIRECTOR` o `SECRETARIO` (`403 Forbidden`). Tanto `DIRECTOR` como `SECRETARIO` pueden consultar `GET /api/usuarios/{id}/alumnos` (que devuelve únicamente `dni` y `nombre` en formato `"Apellido, Nombre"`), mientras que `ALUMNO_PADRE` recibe `403 Forbidden` incluso consultando su propio ID.
* **RN-31 (Anti-IDOR):** El rol `ALUMNO_PADRE` nunca puede acceder a listados globales (`403`), y al consultar cualquier recurso asociado a un alumno (`/{dni}`, `/{dni}/detalle`, `?alumnoDni=`, `?cuotaId=`, `/{id}`) el backend verifica en base de datos que el alumno pertenezca al `usuarioId` extraído del JWT antes de exponer datos (`403 Forbidden`, evitando incluso la enumeración de DNIs inexistentes).
* **RN-32 (Integridad referencial):** Intentar eliminar un registro que posee registros hijos asociados en PostgreSQL (`SQLState 23503`) devuelve `409 Conflict` con un mensaje claro (en cuentas de usuario con alumnos asociados se recomienda desactivar con `activo = false`).

### 6.8. Dashboard Administrativo
* **RN-33 (Período consultado y fallback de año lectivo de referencia):** En `GET /api/dashboard/resumen`, `mes` (`1..12`) y `anio` (`1..9999`) son opcionales (por defecto, mes y año actuales del servidor; cualquier valor fuera de rango o no numérico devuelve `400 Bad Request`). El `anioLectivoVigente` de referencia se resuelve por orden de precedencia: (1) año lectivo vigente a la fecha actual (`fechaInicio <= hoy <= fechaFin`), (2) año lectivo coincidente con `anioConsultado`, (3) año lectivo más reciente (`anio DESC, id DESC`), o (4) `null` (omitido en JSON) si no existen años lectivos cargados.
* **RN-34 (Mora real, recaudación mensual y porcentajes seguros):** La mora (`importeVencidoPorCobrar`) calcula el saldo pendiente real de todas las cuotas impagas con `vencimiento < hoy` descontando sus pagos parciales mediante dos consultas agregadas separadas (sin doble conteo y truncado a un mínimo de `0.00`), e informa también `cantidadCuotasVencidas` y `cantidadAlumnosConMora` (`COUNT(DISTINCT alumno.dni)`). La recaudación del período (`importeCobradoMes`, `cantidadPagosMes`) suma pagos cuya `fecha` cae dentro de `[1..finDeMes]` del `(anio, mes)` consultado, y se compara contra `importeVenceMes` (cuotas cuyo vencimiento cae en ese mes). Todos los porcentajes se calculan con `BigDecimal` (`RoundingMode.HALF_UP`, 2 decimales) y devuelven `0.0` cuando el denominador es `0` (inmune a divisiones por cero y BD vacía).
* **RN-35 (Estado de emisión de cuotas por ciclo abierto):** Para cada ciclo lectivo del año lectivo de referencia (ordenado por `nivel ASC, division ASC, id ASC`), se determina cuántos alumnos activos ya tienen cuota emitida para `mesConsultado` en ese año lectivo (usando subconsulta `EXISTS` por alumno y año lectivo para contemplar cambios de división dentro del mismo año), junto con `alumnosSinCuotaMes`, `ultimoMesGenerado` y el estado `EstadoEmisionCiclo`:
  * `SIN_ALUMNOS`: `alumnosActivos == 0`
  * `COMPLETO`: `alumnosActivos > 0 && alumnosSinCuotaMes == 0`
  * `PARCIAL`: `cuotasGeneradasMes > 0 && alumnosSinCuotaMes > 0`
  * `PENDIENTE`: `alumnosActivos > 0 && cuotasGeneradasMes == 0`
  El contador `ciclosConEmisionPendiente` totaliza los ciclos en estado `PENDIENTE` o `PARCIAL`.
* **RN-36 (Acceso exclusivo al Dashboard):** `GET /api/dashboard/resumen` es accesible exclusivamente para `DIRECTOR` y `SECRETARIO`; `ALUMNO_PADRE` (o cualquier request sin rol) recibe `403 Forbidden` antes de validar parámetros o consultar la base de datos. Cualquier subruta desconocida bajo `/api/dashboard/*` responde `404 Not Found`.

---

## 7. Requerimientos No Funcionales Implementados

| Código | Categoría | Especificación Implementada |
| :--- | :--- | :--- |
| **RNF-01** | Rendimiento / Sin N+1 | Uso sistemático de `JOIN FETCH` en relaciones `@ManyToOne`, cambio de `Cuota.pagos` a `FetchType.LAZY`, agregaciones SQL `SUM`/`COUNT` por página en listados de cuotas, paginación en 2 pasos en `DataPago` (evitando `HHH90003004`) y consultas agregadas directas en BD (sin cargar colecciones en memoria) para `resumenCuotas`, `GET /api/cuotas/resumen` y `GET /api/dashboard/resumen` (`DataDashboard`). |
| **RNF-02** | Escalabilidad de Payloads | Paginación server-side opcional y retrocompatible (`?page=&size=`, límite `MAX_SIZE = 100`), legajo liviano sin historial embebido y carga de pagos bajo demanda (`GET /api/pagos?cuotaId={id}`). |
| **RNF-03** | Seguridad | Autenticación stateless JWT (`HMAC256`, expiración 8 h, secreto vía `JWT_SECRET`), BCrypt cost 12, orden estricto `CorsFilter -> AuthFilter`, consultas JPQL 100% parametrizadas (inmune a SQL Injection) y validación allowlist en `DataGenerico.ejecutarPaginado`. |
| **RNF-04** | Observabilidad | Logging estructurado con SLF4J + Logback 1.6.8 en consola y archivo rotativo diario (30 días), auditando transacciones, logins, rechazos `401`/`403` y errores `500` correlacionados por `codigoError`. |
| **RNF-05** | Consistencia de API | Respuestas JSON UTF-8 con fechas ISO `"YYYY-MM-DD"`, omisión de campos `null`, códigos HTTP estrictos (`200`, `201`, `400`, `401`, `403`, `404`, `409`, `500`) y contrato sincronizado en OpenAPI 3.0.3 + Guía Angular. |
| **RNF-06** | Calidad y Verificabilidad | Suite automatizada de **26 tests JUnit 5** (4 clases: unitarios de DTOs, integración Hibernate/SQLite de filtros/legajo, pruebas HTTP de seguridad RBAC/Anti-IDOR y pruebas integrales del Dashboard Administrativo) + colección de pruebas `.http`. |

---

## 8. Alcance Opcional / Evoluciones Futuras

Se mantienen documentados como posibles extensiones futuras (fuera del alcance de la presente entrega):
1. **Conciliación bancaria por transferencias:** Carga de cuentas bancarias/CBU asociadas a alumnos e importación semanal de extractos Excel para conciliación automática.
2. **Emisión y archivo de comprobantes PDF:** Generación de recibos imprimibles por duplicado (escuela / familia) a partir de los datos ya expuestos por `PagoResponse` y `CuotaResponse`.
3. **Notificaciones automáticas por email:** Envío de avisos de vencimiento y confirmación de pagos registrados.
4. **Agrupación por niveles educativos o turnos:** Categorías superiores (Primaria, Secundaria, Terciario) y múltiples turnos (Mañana, Tarde).
5. **Integración con pasarelas de pago externas** (ej. webhooks de Mercado Pago aprovechando el bloqueo `PESSIMISTIC_WRITE` ya implementado en `DataPago.add`).
