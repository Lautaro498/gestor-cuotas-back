# Guía de Integración API REST — UniversidadJPA (Frontend Angular)

Este documento describe el contrato completo de la API backend (**UniversidadJPA**) para consumirla desde **Angular (`HttpClient`)**. Incluye URL base, convenciones obligatorias, interfaces TypeScript y detalle de cada endpoint.

---

## 1. Configuración y Convenciones Críticas

* **Base URL (desarrollo local):** `http://localhost:8080/universidad`
* **Content-Type:** Todas las peticiones con cuerpo deben enviar `Content-Type: application/json` (UTF-8).
* **Formato de fechas (`LocalDate`):** Usar siempre strings ISO **`"YYYY-MM-DD"`** (ejemplo: `"2026-11-25"`). El backend siempre responde en este formato.
* **Formato unificado de nombres en DTOs:** Todos los DTOs que incluyen `nombreAlumno` (`CuotaResponse`, `PagoResponse`, `InscripcionResponse`, `BecaAlumnoResponse`) utilizan siempre el formato **`"Apellido, Nombre"`** (ejemplo: `"Perez, Juan"`).
* **Omisión de campos `null` en respuestas:** Gson omite del JSON cualquier atributo cuyo valor sea `null` (por ejemplo `fechaHasta` en una beca sin vencimiento, `becaAlumnoId`/`becaTipo` en una cuota sin beca, `pagos` en una cuota sin pagos realizados, `motivoBaja` en inscripciones activas, `usuarioId`/`usuarioEmail` si el alumno no tiene usuario vinculado o si consulta `ALUMNO_PADRE`, o `inscripcionActual`/`becaVigente` en `/detalle` si no existen). Por eso en TypeScript esos campos se tipan como opcionales (`?`).
* **Autenticación JWT (obligatoria en `/api/*`):** Todos los endpoints bajo `/api/*` (salvo `POST /api/auth/login` y las peticiones `OPTIONS` de CORS) exigen el encabezado `Authorization: Bearer <token>` validado por `AuthFilter`. Ver detalle completo, interceptor Angular y matriz de permisos en la **Sección 4**.
* **Formato de errores y códigos HTTP estrictos:** El backend traduce todas las excepciones de negocio, validación, seguridad y base de datos de forma centralizada (`HttpErrorUtil`) sin exponer detalles técnicos crudos en el mensaje principal:
  * **`400 Bad Request`:** Validaciones de entrada, JSON mal formado, fechas inválidas o parámetros numéricos incorrectos.
  * **`401 Unauthorized`:** Token JWT ausente/inválido/expirado o credenciales incorrectas en login.
  * **`403 Forbidden`:** Rol insuficiente (RBAC) o intento de acceso a datos de un alumno no vinculado (Anti-IDOR).
  * **`404 Not Found`:** Recurso o entidad referenciada inexistente (ej. alumno, usuario, cuota o ciclo lectivo inexistente).
  * **`409 Conflict`:** Violación de regla de negocio o conflicto de estado (ej. DNI/email duplicado, solapamiento de becas, cuota ya saldada, inmutabilidad de pagos, ciclo vigente en migración o FK en uso al eliminar).
  * **`500 Internal Server Error`:** Fallo técnico de infraestructura/BD o error inesperado; se registra el stack trace completo en los logs del servidor (`universidad-app.log`) asociado a un código de referencia (`codigoError`).

  Ejemplo de respuesta `4xx`:
  ```json
  { "error": "La cuota ya se encuentra completamente pagada." }
  ```
  Ejemplo de respuesta `500`:
  ```json
  {
    "error": "Ocurrio un error interno al procesar la solicitud. Por favor, contacte a soporte indicando el codigo de referencia.",
    "codigoError": "ERR-A7F3C912",
    "detalleTecnico": "..."
  }
  ```
  *(Nota: `detalleTecnico` es opcional y solo está presente durante desarrollo/cursado; en producción se desactiva comentando una línea en `HttpErrorUtil`.)*
* **Operaciones `DELETE` (¡MUY IMPORTANTE!):** El backend **no** recibe el ID por URL en los `DELETE`, sino en el **body JSON**. En Angular se debe usar `{ body: ... }`:
  ```typescript
  // Para la mayoría de las entidades
  this.http.delete<MensajeResponse>(`${this.apiUrl}/api/cursos`, { body: { id } });

  // Para Alumnos (su clave primaria es dni)
  this.http.delete<MensajeResponse>(`${this.apiUrl}/api/alumnos`, { body: { dni } });
  ```
* **Relaciones en `POST` / `PUT` vs. respuestas DTO planas (¡MUY IMPORTANTE!):**
  * Las entidades raíz (`Alumno`, `AnioLectivo`, `Curso`, `Beca`) se serializan de forma directa.
  * Las entidades con relaciones (`CicloLectivo`, `Inscripcion`, `BecaAlumno`, `Cuota`, `Pago`) **responden siempre con DTOs planos** (`*Response`, con IDs y campos derivados/calculados en lugar de árboles anidados).
  * Sin embargo, el **contrato de entrada de `POST` y `PUT` genéricos** sigue esperando objetos referencia (`{ "id": 1 }` o `{ "dni": 42150321 }`). En Angular **no** se debe enviar directamente el objeto recibido de un `GET` hacia un `PUT`, sino mapearlo a su interfaz `*UpdateRequest`.
  * En los endpoints de negocio con DTO propio (`/api/cuotas/generar`, `/api/inscripciones/migracion`), la entrada usa IDs planos.
* **Paginación opcional (retrocompatible):**
  * Todos los `GET` de colección —incluidos los filtros combinables (`?q`, `?apellido`, `?cicloId`, `?alumnoDni`, `?mes`, `?estado`, `?formaPago`, `?fechaDesde`, `?fechaHasta`, `?anio`, `?activo`)— admiten los query params opcionales `page` (base 1, por defecto `1`) y `size` (por defecto `20`, máximo `100`).
  * **Sin `page` ni `size`:** se devuelve el formato clásico (`T[]`, o `InscripcionesPorCicloDTO` cuando se filtra por `cicloId`).
  * **Con `page` y/o `size`:** se devuelve `PaginaDTO<T>` (`data`, `page`, `size`, `totalElements`, `totalPages`). En `GET /api/inscripciones?cicloId={id}&page=...` se devuelve `InscripcionesPorCicloPaginadoDTO` (`cicloLectivo` + `inscripciones: PaginaDTO<InscripcionItemDTO>`).
  * **Excepción:** `GET /api/pagos?cuotaId={id}` devuelve siempre `PagosPorCuotaDTO` sin paginación.
  * **Errores de validación:** `page < 1`, `size < 1`, `size > 100`, enteros/booleanos/fechas ISO inválidos, `mes` fuera de `1..12`, `estado` desconocido o `fechaDesde > fechaHasta` devuelven `400 Bad Request` (`ErrorResponse`).
  * **Ordenamiento determinístico por defecto:** `Alumno` (`apellido, nombre, dni ASC`), `Inscripcion` general / `?alumnoDni` / `?anio` / `?activo` (`fechaInscripcion, id DESC`), `Inscripcion?cicloId` (`alumno.apellido, alumno.nombre, id ASC`), `BecaAlumno` (`fechaDesde, id DESC`), `Cuota` general (`anioLectivo.anio, mes, id DESC`), `Cuota?alumnoDni` (`vencimiento, id DESC` — de más recientes a más antiguas), `Pago` (`fecha, id DESC`), resto (`id ASC`).

---

## 2. Interfaces TypeScript (Modelos y DTOs)

```typescript
// --- Utilitarios ---
export interface IdRef {
  id: number;
}

export interface AlumnoRef {
  dni: number;
}

export interface ErrorResponse {
  error: string;
  codigoError?: string;    // Presente en errores 500 para correlacionar con el log (ej. "ERR-A7F3C912")
  detalleTecnico?: string; // Opcional (solo entorno desarrollo/académico en errores 500)
}

export interface MensajeResponse {
  mensaje: string;
}

export interface PaginaDTO<T> {
  data: T[];
  page: number;          // >= 1 (default: 1)
  size: number;          // 1..100 (default: 20)
  totalElements: number; // Total de registros que cumplen el filtro
  totalPages: number;    // ceil(totalElements / size)
}

// --- Alumnos ---
export interface Alumno {
  dni: number;
  nombre: string;
  apellido: string;
  fechaNacimiento?: string; // "YYYY-MM-DD"
  direccion?: string;
  telefono?: string;
  email?: string;
}

// Respuesta de GET /api/alumnos/{dni} y campo alumno en GET /api/alumnos/{dni}/detalle
export interface AlumnoResponse extends Alumno {
  usuarioId?: number;    // Solo para DIRECTOR/SECRETARIO si tiene usuario vinculado
  usuarioEmail?: string; // Solo para DIRECTOR/SECRETARIO si tiene usuario vinculado (nunca passwordHash)
}

export interface InscripcionActualDTO {
  inscripcionId: number;
  cicloLectivoId: number;
  anioLectivo: number;
  nivel: number;
  division: number;
  salon?: number;
  preceptor?: string;
  fechaInscripcion: string; // "YYYY-MM-DD"
  activo: boolean;
}

export interface ResumenCuotasAlumnoDTO {
  totalCuotas: number;
  cuotasPagas: number;
  cuotasImpagas: number;
  cuotasVencidas: number;
  totalAbonado: number;
  saldoTotalDeudor: number;
}

export interface AlumnoDetalleResponse {
  alumno: AlumnoResponse;
  inscripcionActual?: InscripcionActualDTO; // Omitido si no tiene inscripcion activa
  becaVigente?: BecaAlumnoResponse;         // Omitido si no tiene beca vigente hoy
  resumenCuotas: ResumenCuotasAlumnoDTO;    // KPIs agregados en BD (las cuotas se paginan vía GET /api/cuotas?alumnoDni={dni}&page=1&size=10)
}

// --- Años Lectivos ---
export interface AnioLectivoRequest {
  anio: number;
  fechaInicio: string; // "YYYY-MM-DD"
  fechaFin: string;    // "YYYY-MM-DD"
}

export interface AnioLectivo extends AnioLectivoRequest {
  id: number;
}

// --- Cursos ---
export interface CursoRequest {
  nivel: number;
  division: number;
}

export interface Curso extends CursoRequest {
  id: number;
}

// --- Ciclos Lectivos ---
export interface CicloLectivoRequest {
  anioLectivo: IdRef;
  curso: IdRef;
  salon?: number;
  preceptor?: string;
}

export interface CicloLectivoUpdateRequest extends CicloLectivoRequest {
  id: number;
}

export interface CicloLectivoResponse {
  id: number;
  anioLectivoId: number;
  anio?: number;
  cursoId: number;
  nivel?: number;
  division?: number;
  salon?: number;
  cantidadAlumnos?: number; // Solo lectura (@Formula en BD; omitido en POST inmediato)
  preceptor?: string;
}

// --- Inscripciones ---
export interface InscripcionRequest {
  alumno: AlumnoRef;
  cicloLectivo: IdRef;
}

export interface InscripcionUpdateRequest {
  id: number;
  alumno: AlumnoRef;
  cicloLectivo: IdRef;
  fechaInscripcion?: string;   // "YYYY-MM-DD"
  activo?: boolean;
  motivoBaja?: string | null;  // Opcional (max 255 chars). Si activo == true, el backend limpia motivoBaja = null
}

export interface InscripcionResponse {
  id: number;
  alumnoDni: number;
  nombreAlumno?: string;       // "Apellido, Nombre"
  cicloLectivoId: number;
  anio?: number;
  nivel?: number;
  division?: number;
  salon?: number;
  preceptor?: string;
  fechaInscripcion: string;    // "YYYY-MM-DD"
  activo: boolean;
  motivoBaja?: string;         // Omitido si es null
}

export interface InscripcionItemDTO {
  id: number;
  fechaInscripcion: string;
  activo: boolean;
  dni: number;
  nombre: string;
  apellido: string;
}

export interface InscripcionesPorCicloDTO {
  cicloLectivo: CicloLectivoResponse;
  inscripciones: InscripcionItemDTO[];
}

export interface InscripcionesPorCicloPaginadoDTO {
  cicloLectivo: CicloLectivoResponse;
  inscripciones: PaginaDTO<InscripcionItemDTO>;
}

export interface MigrarCicloLectivoDTO {
  cicloAnteriorId: number;
  cicloNuevoId: number;
  alumnosDniPasaron: number[];
}

// --- Becas y BecaAlumno ---
export interface BecaRequest {
  tipo: string;
  descuento: number; // > 0 y <= 100
  descripcion?: string;
}

export interface Beca extends BecaRequest {
  id: number;
}

export interface BecaAlumnoRequest {
  alumno: AlumnoRef;
  beca: IdRef;
  detalle?: string;
  motivoAutorizado?: string;
  nombreAutorizador?: string;
  fechaDesde?: string;        // Si se omite o es pasada, el backend asigna hoy
  fechaHasta?: string | null; // Opcional
}

export interface BecaAlumnoUpdateRequest extends BecaAlumnoRequest {
  id: number;
}

export interface BecaAlumnoResponse {
  id: number;
  alumnoDni: number;
  nombreAlumno?: string; // "Apellido, Nombre"
  becaId: number;
  becaTipo?: string;
  becaDescuento?: number;
  detalle?: string;
  motivoAutorizado?: string;
  nombreAutorizador?: string;
  fechaDesde: string;
  fechaHasta?: string; // Omitido si no tiene fecha de fin definida
}

// --- Pagos (Items y Respuestas) ---
export interface PagoItemDTO {
  id: number;
  fecha: string;     // "YYYY-MM-DD"
  formaPago: string;
  importe: number;
}

export interface PagoRequest {
  cuota: IdRef;
  fecha?: string;    // Opcional (si se omite, el backend asigna hoy; no puede ser futura)
  formaPago: string; // Ej: "EFECTIVO", "TRANSFERENCIA", "MERCADO_PAGO"
  importe: number;   // > 0 y <= saldo pendiente
}

export interface PagoResponse {
  id: number;
  cuotaId: number;
  alumnoDni?: number;
  nombreAlumno?: string;        // "Apellido, Nombre"
  codigoPago?: string;          // Omitido si la cuota no posee codigoPago
  mes?: number;
  anio?: number;
  fecha: string;
  formaPago: string;
  importe: number;
  cuotaPagoCompleto?: boolean;  // Estado actual de cancelación de la cuota
  cuotaSaldoPendiente?: number; // Saldo pendiente actual de la cuota
}

export interface PagosPorCuotaDTO {
  cuotaId: number;
  pagos: PagoItemDTO[];
}

// --- Cuotas ---
export interface CuotaRequest {
  inscripcion: IdRef;
  mes: number;         // 1 a 12
  importeBase: number; // > 0
  vencimiento: string; // "YYYY-MM-DD" (>= hoy)
  codigoPago?: string;
}

export interface CuotaUpdateRequest {
  id: number;
  inscripcion: IdRef;
  becaAlumno?: IdRef | null;
  mes: number;
  importeBase: number;
  porcentajeDescuento?: number;
  importe: number;
  vencimiento: string;
  codigoPago?: string;
  pagoCompleto?: boolean;
}

export type EstadoCuota = 'PAGADA' | 'PENDIENTE' | 'VENCIDA' | 'PARCIAL';
export type FiltroEstadoCuota = EstadoCuota | 'IMPAGA';

export interface ResumenCuotasDTO {
  totalCuotas: number;
  cuotasPagas: number;
  totalEmitido: number;    // Suma de importes finales emitidos (con descuento aplicado)
  totalBonificado: number; // Suma de descuentos aplicados (importeBase - importe)
  totalRecaudado: number;  // Suma de pagos imputados
  totalPendiente: number;  // totalEmitido - totalRecaudado
}

export interface CuotaResponse {
  id: number;
  inscripcionId: number;
  alumnoDni?: number;
  nombreAlumno?: string;       // "Apellido, Nombre"
  cicloLectivoId?: number;
  anio?: number;
  nivel?: number;
  division?: number;
  becaAlumnoId?: number;       // Omitido si la cuota no tiene beca aplicada
  becaTipo?: string;           // Omitido si la cuota no tiene beca aplicada
  mes: number;
  importeBase: number;
  porcentajeDescuento: number;
  montoDescuento: number;      // Calculado: importeBase - importe
  importe: number;             // Importe final con descuento aplicado
  totalPagado: number;         // Calculado: suma de pagos imputados
  saldoPendiente: number;      // Calculado: importe - totalPagado
  cantidadPagos: number;       // Cantidad de pagos registrados para la cuota
  estado: EstadoCuota;         // Derivado server-side: PAGADA | VENCIDA | PARCIAL | PENDIENTE
  vencimiento: string;         // "YYYY-MM-DD"
  codigoPago?: string;
  pagoCompleto: boolean;
  pagos?: PagoItemDTO[];       // Omitido en listados (GET /api/cuotas); presente en GET /api/cuotas/{id} si tiene pagos. Cargar bajo demanda con GET /api/pagos?cuotaId={id}
}

export interface GenerarCuotasDTO {
  cicloLectivoId: number;
  mesDesde: number;    // 1 a 12
  mesHasta: number;    // 1 a 12
  importeBase: number; // > 0
}

// --- Autenticación y Usuarios ---
export type Rol = 'DIRECTOR' | 'SECRETARIO' | 'ALUMNO_PADRE';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  email: string;
  rol: Rol;
}

export interface Usuario {
  id: number;
  email: string;
  rol: Rol;
  activo: boolean;
}

export interface AlumnoResumen {
  dni: number;
  nombre: string; // "Apellido, Nombre"
}

export interface CrearUsuarioRequest {
  email: string;
  password: string;
  rol: Rol;
  activo?: boolean; // Opcional (por defecto true)
}

export interface VincularUsuarioAlumnoRequest {
  usuarioId: number | null; // null para desvincular
}

// --- Dashboard Administrativo ---
export type EstadoEmisionCiclo = 'SIN_ALUMNOS' | 'COMPLETO' | 'PARCIAL' | 'PENDIENTE';

export interface EmisionCuotasCicloDTO {
  cicloLectivoId: number;
  anio: number;
  nivel: number;
  division: number;
  preceptor?: string;         // Omitido si es null
  alumnosActivos: number;
  cuotasGeneradasMes: number;
  alumnosSinCuotaMes: number;
  ultimoMesGenerado?: number; // Omitido si aún no tiene cuotas generadas
  estadoEmision: EstadoEmisionCiclo;
}

export interface DashboardResumenDTO {
  anioConsultado: number;
  mesConsultado: number;
  anioLectivoVigente?: AnioLectivo; // Vigente hoy, o fallback al anioConsultado / más reciente; omitido si no hay ninguno
  alumnosActivos: number;
  totalAlumnosRegistrados: number;
  cursosAbiertos: number;
  cuotasNoVencidasTotal: number;
  cuotasNoVencidasPagas: number;
  porcentajeCuotasNoVencidasPagas: number;      // 0..100 redondeado a 2 decimales (0.0 si total == 0)
  importeVencidoPorCobrar: number;              // Saldo pendiente real de cuotas vencidas impagas
  cantidadCuotasVencidas: number;
  cantidadAlumnosConMora: number;
  importeCobradoMes: number;                    // Suma de pagos con fecha en (anio, mes)
  cantidadPagosMes: number;
  importeVenceMes: number;                      // Suma de cuotas con vencimiento en (anio, mes)
  porcentajeCobradoSobreVencimientoMes: number; // Redondeado a 2 decimales (0.0 si importeVenceMes == 0)
  ciclosConEmisionPendiente: number;            // Cantidad de ciclos en estado PENDIENTE o PARCIAL
  emisionCuotasPorCiclo: EmisionCuotasCicloDTO[];
}
```

---

## 3. Catálogo de Endpoints

> **Nota sobre paginación en las tablas:** En cualquier endpoint marcado con `page`, `size`, si ambos parámetros se omiten se devuelve el arreglo/objeto clásico; si se envía al menos uno (`page` o `size`), se devuelve la versión `PaginaDTO<...>` (o `InscripcionesPorCicloPaginadoDTO` en `GET /api/inscripciones?cicloId={id}`).

### 3.1. Alumnos (`/api/alumnos`)
*Clave primaria manual: `dni`.*

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/alumnos` | Query opcional: `?q=4012&apellido=Fer&page=1&size=20` | `200` `Alumno[]` \| `PaginaDTO<Alumno>` | `?q=` busca parcialmente (case-insensitive) por `apellido`, `nombre` o `dni`. `?apellido=` se mantiene retrocompatible. Nunca incluye `Usuario` en listados masivos. |
| `GET` | `/api/alumnos/{dni}` | — | `200` `AlumnoResponse` / `403` / `404` | Busca por DNI. Para `DIRECTOR` y `SECRETARIO`, incluye `usuarioId` y `usuarioEmail` si está vinculado (omite si `null`, nunca expone `passwordHash`). |
| `GET` | `/api/alumnos/{dni}/detalle` | — | `200` `AlumnoDetalleResponse` / `403` / `404` | **Legajo consolidado liviano:** devuelve `alumno` (con vínculo familiar para `DIRECTOR`/`SECRETARIO`), `inscripcionActual`, `becaVigente` a hoy y `resumenCuotas` agregado en BD (sin traer la lista completa de cuotas ni pagos; consultar cuotas paginadas vía `GET /api/cuotas?alumnoDni={dni}&page=1&size=10`). |
| `GET` | `/api/alumnos/mis-alumnos` | — | `200` `Alumno[]` / `401` | Devuelve los alumnos vinculados al usuario autenticado (`usuarioId` inyectado por `AuthFilter`). |
| `POST` | `/api/alumnos` | `Alumno` | `201` `Alumno` | Valida DNI único. |
| `PUT` | `/api/alumnos` | `Alumno` | `200` `Alumno` | Actualiza por DNI (preserva vínculo de usuario). |
| `PUT` | `/api/alumnos/{dni}/usuario` | `VincularUsuarioAlumnoRequest` | `200` `Alumno` | Vincula (`{ "usuarioId": 5 }`) o desvincula (`{ "usuarioId": null }`) una cuenta al alumno. |
| `DELETE` | `/api/alumnos` | `{ "dni": number }` | `200` `MensajeResponse` | Enviar DNI en el body. |

#### Ejemplo de respuesta `GET /api/alumnos/{dni}/detalle` (`200 OK`)
```json
{
  "alumno": {
    "dni": 40111222,
    "nombre": "Lucas",
    "apellido": "Gomez",
    "fechaNacimiento": "2008-05-10",
    "direccion": "Av. Pellegrini 1200",
    "telefono": "341-5551234",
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
    "preceptor": "Carlos Mendoza",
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

---

### 3.2. Años Lectivos (`/api/anioslectivos`)

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/anioslectivos` | Query opcional: `?page=1&size=20` | `200` `AnioLectivo[]` \| `PaginaDTO<AnioLectivo>` | Lista todos los años lectivos (paginado por `id ASC`). |
| `GET` | `/api/anioslectivos/{id}` | — | `200` `AnioLectivo` / `404` | Obtiene por ID. |
| `POST` | `/api/anioslectivos` | `AnioLectivoRequest` | `201` `AnioLectivo` | `fechaInicio` y `fechaFin` definen el rango válido de meses para cuotas. |
| `PUT` | `/api/anioslectivos` | `AnioLectivo` | `200` `AnioLectivo` | El campo `anio` es inmutable en base de datos. |
| `DELETE` | `/api/anioslectivos` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |

---

### 3.3. Cursos (`/api/cursos`)

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/cursos` | Query opcional: `?page=1&size=20` | `200` `Curso[]` \| `PaginaDTO<Curso>` | Lista todos los cursos (paginado por `id ASC`). |
| `GET` | `/api/cursos/{id}` | — | `200` `Curso` / `404` | Obtiene por ID. |
| `POST` | `/api/cursos` | `CursoRequest` | `201` `Curso` | Par `(nivel, division)` único. |
| `PUT` | `/api/cursos` | `Curso` | `200` `Curso` | Actualiza curso. |
| `DELETE` | `/api/cursos` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |

---

### 3.4. Ciclos Lectivos (`/api/ciclos`)

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/ciclos` | Query opcional: `?page=1&size=20` | `200` `CicloLectivoResponse[]` \| `PaginaDTO<CicloLectivoResponse>` | Plano: incluye `anioLectivoId`, `anio`, `cursoId`, `nivel`, `division` y `cantidadAlumnos` (paginado por `id ASC`). |
| `GET` | `/api/ciclos/{id}` | — | `200` `CicloLectivoResponse` / `404` | Obtiene por ID. |
| `POST` | `/api/ciclos` | `CicloLectivoRequest` | `201` `CicloLectivoResponse` | Par `(anioLectivo, curso)` único. |
| `PUT` | `/api/ciclos` | `CicloLectivoUpdateRequest` | `200` `CicloLectivoResponse` | Enviar `anioLectivo: { id }` y `curso: { id }` junto con el `id` del ciclo. |
| `DELETE` | `/api/ciclos` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |

---

### 3.5. Inscripciones (`/api/inscripciones`)

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/inscripciones` | Query opcional combinable: `?anio=2026&activo=true&page=1&size=20` | `200` `InscripcionResponse[]` \| `PaginaDTO<InscripcionResponse>` | Plano enriquecido (`nombreAlumno`, `anio`, `nivel`, `division`, `salon`, `preceptor`, `motivoBaja`). `anio` (entero) y `activo` (`true`/`false`) son combinables y validan `400` si son inválidos. Paginado por `fechaInscripcion DESC, id DESC`. |
| `GET` | `/api/inscripciones?cicloId={id}` | Query `cicloId`, opcional `?page=1&size=20` | `200` `InscripcionesPorCicloDTO` \| `InscripcionesPorCicloPaginadoDTO` | Devuelve `cicloLectivo` (`CicloLectivoResponse`) + alumnos inscriptos activos (paginado por `alumno.apellido, alumno.nombre, id ASC`). |
| `GET` | `/api/inscripciones?alumnoDni={dni}` | Query `alumnoDni`, opcional `?anio=&activo=&page=1&size=20` | `200` `InscripcionResponse[]` \| `PaginaDTO<InscripcionResponse>` | Inscripciones (activas e históricas) de un alumno (con Anti-IDOR para `ALUMNO_PADRE`), ordenadas por `fechaInscripcion DESC, id DESC`. |
| `GET` | `/api/inscripciones/{id}` | — | `200` `InscripcionResponse` / `404` | Obtiene por ID. |
| `POST` | `/api/inscripciones` | `InscripcionRequest` | `201` `InscripcionResponse` | Asigna `activo = true`, `motivoBaja = null` y `fechaInscripcion = hoy`. |
| `POST` | `/api/inscripciones/migracion` | `MigrarCicloLectivoDTO` | `201` `InscripcionResponse[]` | **Migración masiva transaccional** (ver detalle abajo). |
| `PUT` | `/api/inscripciones` | `InscripcionUpdateRequest` | `200` `InscripcionResponse` | Acepta `motivoBaja` opcional (máx. 255 caracteres) para bajas (`activo: false`). Si `activo == true`, limpia automáticamente `motivoBaja = null`. |
| `DELETE` | `/api/inscripciones` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |

#### Reglas de `POST /api/inscripciones/migracion`
* `cicloAnteriorId` y `cicloNuevoId` deben existir y ser distintos.
* El ciclo anterior debe haber finalizado (`anioLectivo.fechaFin <= hoy`).
* Todos los DNIs en `alumnosDniPasaron` deben tener inscripción `activo = true` en `cicloAnteriorId`.
* En una única transacción: da de baja (`activo = false`) las inscripciones de esos alumnos en el ciclo anterior registrando automáticamente `motivoBaja = "Promovido por migración al ciclo {anio} {nivel}° {division}ª"` y crea las nuevas (`activo = true`, `fechaInscripcion = hoy`) en el ciclo nuevo.

---

### 3.6. Becas (`/api/becas`) y Asignaciones (`/api/becaalumno`)

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/becas` | Query opcional: `?page=1&size=20` | `200` `Beca[]` \| `PaginaDTO<Beca>` | Catálogo de becas (paginado por `id ASC`). |
| `GET` | `/api/becas/{id}` | — | `200` `Beca` / `404` | Obtiene por ID. |
| `POST` | `/api/becas` | `BecaRequest` | `201` `Beca` | `descuento` debe estar en `(0, 100]`. |
| `PUT` | `/api/becas` | `Beca` | `200` `Beca` | Actualiza beca. |
| `DELETE` | `/api/becas` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |
| `GET` | `/api/becaalumno` | Query opcional: `?page=1&size=20` | `200` `BecaAlumnoResponse[]` \| `PaginaDTO<BecaAlumnoResponse>` | Plano: incluye `alumnoDni`, `nombreAlumno` (`"Apellido, Nombre"`), `becaId`, `becaTipo` y `becaDescuento` (paginado por `fechaDesde DESC, id DESC`). |
| `GET` | `/api/becaalumno?alumnoDni={dni}` | Query `alumnoDni`, opcional `?page=1&size=20` | `200` `BecaAlumnoResponse[]` \| `PaginaDTO<BecaAlumnoResponse>` | Becas asignadas a un alumno ordenadas por `fechaDesde DESC, id DESC`. |
| `GET` | `/api/becaalumno/{id}` | — | `200` `BecaAlumnoResponse` / `404` | Obtiene por ID. |
| `POST` | `/api/becaalumno` | `BecaAlumnoRequest` | `201` `BecaAlumnoResponse` | Impide superposición de becas activas en el rango de fechas. |
| `PUT` | `/api/becaalumno` | `BecaAlumnoUpdateRequest` | `200` `BecaAlumnoResponse` | Útil para establecer `fechaHasta`. |
| `DELETE` | `/api/becaalumno` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |

---

### 3.7. Cuotas (`/api/cuotas`)

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/cuotas` | Query opcional combinable: `?cicloId=1&mes=3&estado=IMPAGA&page=1&size=20` | `200` `CuotaResponse[]` \| `PaginaDTO<CuotaResponse>` | Listado liviano enriquecido (`anio`, `nivel`, `division`, `becaTipo`, `nombreAlumno`, `estado`, `cantidadPagos`, `totalPagado`, `saldoPendiente`) **sin array `pagos`** (consultar pagos bajo demanda con `GET /api/pagos?cuotaId={id}`). Filtros combinables: `cicloId`, `mes` (`1..12`), `estado` (`PAGADA` \| `PENDIENTE` \| `VENCIDA` \| `PARCIAL` \| `IMPAGA`). Orden: `anioLectivo.anio DESC, mes DESC, id DESC`. |
| `GET` | `/api/cuotas?alumnoDni={dni}` | Query `alumnoDni`, combinable con `?cicloId=&mes=&estado=&page=1&size=20` | `200` `CuotaResponse[]` \| `PaginaDTO<CuotaResponse>` | Cuotas de un alumno (con Anti-IDOR para `ALUMNO_PADRE`), ordenadas por **`vencimiento DESC, id DESC`** (más recientes primero), sin array `pagos`. |
| `GET` | `/api/cuotas/resumen` | Query opcional combinable: `?alumnoDni=&cicloId=&mes=&estado=` | `200` `ResumenCuotasDTO` | **KPIs agregados en BD** (`totalCuotas`, `cuotasPagas`, `totalEmitido`, `totalBonificado`, `totalRecaudado`, `totalPendiente`) sin cargar entidades en memoria. Mismas reglas RBAC + Anti-IDOR que `GET /api/cuotas`. |
| `GET` | `/api/cuotas/{id}` | — | `200` `CuotaResponse` / `404` | Obtiene detalle puntual por ID (incluye `estado`, `cantidadPagos` y `pagos` si existen). |
| `POST` | `/api/cuotas` | `CuotaRequest` | `201` `CuotaResponse` | Calcula automáticamente beca vigente e importe final. |
| `POST` | `/api/cuotas/generar` | `GenerarCuotasDTO` | `201` `CuotaResponse[]` | **Generación masiva transaccional** (unificada con `CuotaResponse`, ver detalle abajo). |
| `PUT` | `/api/cuotas` | `CuotaUpdateRequest` | `200` `CuotaResponse` | Actualiza cuota preservando pagos existentes. |
| `DELETE` | `/api/cuotas` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body. |

#### Reglas de `estado` en `CuotaResponse` y filtros `?estado=` en `GET /api/cuotas` y `GET /api/cuotas/resumen`
* `PAGADA`: `pagoCompleto = true`.
* `VENCIDA`: `pagoCompleto = false` y `vencimiento < hoy` (tiene precedencia sobre `PARCIAL`).
* `PARCIAL`: `pagoCompleto = false`, `vencimiento >= hoy` y `totalPagado > 0`.
* `PENDIENTE`: `pagoCompleto = false`, `vencimiento >= hoy` y `totalPagado = 0`.
* `IMPAGA` *(solo filtro de consulta)*: `pagoCompleto = false` (incluye `PENDIENTE`, `PARCIAL` y `VENCIDA`).
* Cualquier otro valor de `estado` o `mes` fuera de `1..12` devuelve `400 Bad Request`.

#### Reglas de `POST /api/cuotas/generar`
* Valida `1 <= mesDesde <= mesHasta <= 12` y que el rango no exceda `fechaInicio..fechaFin` del `AnioLectivo`.
* Genera cuotas para todas las inscripciones activas del `cicloLectivoId`, con vencimiento el **día 25** de cada mes y código `{dni}-{mes}-{anio}`.
* Aplica automáticamente la beca vigente de cada alumno a la fecha de vencimiento.
* Es atómico: si ya existe alguna cuota para alguno de los alumnos en ese rango, hace rollback completo y devuelve `400`.

---

### 3.8. Pagos (`/api/pagos`)
*Los pagos son **inmutables**: `PUT` y `DELETE` están bloqueados y devuelven `400`.*

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/pagos` | Query opcional combinable: `?formaPago=TRANSFERENCIA&fechaDesde=2026-01-01&fechaHasta=2026-12-31&page=1&size=20` | `200` `PagoResponse[]` \| `PaginaDTO<PagoResponse>` | Plano enriquecido (`alumnoDni`, `nombreAlumno`, `codigoPago`, `mes`, `anio`, `cuotaPagoCompleto`, `cuotaSaldoPendiente`). `formaPago` es case-insensitive; `fechaDesde`/`fechaHasta` validan ISO `YYYY-MM-DD` y `fechaDesde <= fechaHasta` (`400` si inválido). Paginado por `fecha DESC, id DESC`. |
| `GET` | `/api/pagos?cuotaId={id}` | Query `cuotaId` | `200` `PagosPorCuotaDTO` | Pagos de una cuota ordenados por fecha ascendente (sin paginación, con Anti-IDOR para `ALUMNO_PADRE`). |
| `GET` | `/api/pagos/{id}` | — | `200` `PagoResponse` / `404` | Obtiene por ID. |
| `POST` | `/api/pagos` | `PagoRequest` | `201` `PagoResponse` | Valida saldo pendiente; devuelve `PagoResponse` enriquecido con `cuotaPagoCompleto` y `cuotaSaldoPendiente` actualizados. |

---

### 3.9. Autenticación (`/api/auth`) y Usuarios (`/api/usuarios`)
*Las contraseñas se almacenan hasheadas con **BCrypt** y nunca se exponen en las respuestas JSON.*

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | `LoginRequest` | `200` `LoginResponse` / `401` | Valida credenciales y `activo = true`; emite JWT firmado (expira en 8 horas). |
| `GET` | `/api/usuarios` | Query opcional: `?page=1&size=20` | `200` `Usuario[]` \| `PaginaDTO<Usuario>` | Lista cuentas de usuario (paginado por `email ASC, id ASC`). |
| `GET` | `/api/usuarios/{id}` | — | `200` `Usuario` / `404` | Obtiene un usuario por ID. |
| `GET` | `/api/usuarios/{id}/alumnos` | — | `200` `AlumnoResumen[]` / `403` / `404` | Lista **solo `dni` y `nombre`** (`"Apellido, Nombre"`) de los alumnos vinculados a ese usuario, ordenados por apellido, nombre y DNI. Exclusivo para `DIRECTOR` y `SECRETARIO` (`403` para `ALUMNO_PADRE`). |
| `POST` | `/api/usuarios` | `CrearUsuarioRequest` | `201` `Usuario` | Valida email único, hashea la contraseña y asigna `activo = true` por defecto. |
| `PUT` | `/api/usuarios` | `Usuario` | `200` `Usuario` | Actualiza `email`, `rol` y `activo` preservando el `passwordHash` existente (`DIRECTOR` cualquier cuenta; `SECRETARIO` solo cuentas `ALUMNO_PADRE` sin escalar rol). |
| `DELETE` | `/api/usuarios` | `{ "id": number }` | `200` `MensajeResponse` | Enviar ID en el body (`DIRECTOR` cualquier cuenta; `SECRETARIO` solo cuentas `ALUMNO_PADRE`; se recomienda desactivar con `PUT` `activo: false` si tiene alumnos asociados). |

---

### 3.10. Dashboard Administrativo (`/api/dashboard`)
*Endpoint agregado de solo lectura calculado íntegramente mediante consultas agregadas en BD (sin traer colecciones completas a memoria). Exclusivo para `DIRECTOR` y `SECRETARIO` (`403` para `ALUMNO_PADRE`).*

| Método | Ruta | Body / Query | Respuesta | Notas |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/dashboard/resumen` | Query opcional: `?mes=12&anio=2026` | `200` `DashboardResumenDTO` / `400` / `403` | `mes` (`1..12`, por defecto mes actual del servidor) y `anio` (entero positivo, por defecto año actual del servidor). Devuelve `400 Bad Request` si algún parámetro es inválido. Calcula KPIs de matrícula, cuotas no vencidas, mora real (descontando pagos parciales), recaudación del período y estado de emisión de cuotas por ciclo abierto ordenado por `nivel ASC, division ASC, id ASC`. |

#### Ejemplo de respuesta `GET /api/dashboard/resumen?anio=2026&mes=12` (`200 OK`)
```json
{
  "anioConsultado": 2026,
  "mesConsultado": 12,
  "anioLectivoVigente": {
    "id": 1,
    "anio": 2026,
    "fechaInicio": "2026-03-01",
    "fechaFin": "2026-12-20"
  },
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
    },
    {
      "cicloLectivoId": 11,
      "anio": 2026,
      "nivel": 1,
      "division": 2,
      "alumnosActivos": 24,
      "cuotasGeneradasMes": 0,
      "alumnosSinCuotaMes": 24,
      "ultimoMesGenerado": 11,
      "estadoEmision": "PENDIENTE"
    }
  ]
}
```

---

## 4. Seguridad: Autenticación JWT, Roles (RBAC) y Anti-IDOR

### 4.1. Interceptor Angular y manejo de `401` / `403`
El backend exige el header `Authorization: Bearer <token>` en todas las rutas bajo `/api/*` excepto `POST /api/auth/login` (y las solicitudes `OPTIONS` de preflight CORS, procesadas primero por `CorsFilter` en `web.xml`).

```typescript
// auth.interceptor.ts (Angular HttpInterceptorFn)
import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const token = localStorage.getItem('token');

  const authReq = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(authReq).pipe(
    catchError((err) => {
      if (err.status === 401) {
        localStorage.removeItem('token');
        router.navigate(['/login']);
      }
      // 403 Forbidden: el usuario está autenticado pero no tiene permiso o intenta ver datos ajenos
      return throwError(() => err);
    })
  );
};
```

* **`401 Unauthorized`:** Token ausente, mal formado, firma inválida o expirado (8 horas). Limpiar sesión y redirigir a `/login`.
* **`403 Forbidden`:** Sesión válida, pero el rol no tiene permiso para esa operación o `ALUMNO_PADRE` intentó acceder a datos de un alumno que no está vinculado a su cuenta (**Anti-IDOR**). Mostrar alerta sin cerrar sesión.

### 4.2. Matriz de Permisos por Rol (RBAC + Anti-IDOR)

| Recurso / Endpoint | `DIRECTOR` | `SECRETARIO` | `ALUMNO_PADRE` |
| :--- | :--- | :--- | :--- |
| `POST /api/auth/login` | Público | Público | Público |
| **Catálogos** (`/api/cursos`, `/api/anioslectivos`, `/api/ciclos`, `/api/becas`) | `GET`, `POST`, `PUT`, `DELETE` | Solo `GET` | Solo `GET` |
| **Usuarios** (`/api/usuarios`, `/api/usuarios/{id}`, `/api/usuarios/{id}/alumnos`) | `GET`, `POST`, `PUT`, `DELETE` (todos los roles) | `GET` (todos, incluido `/{id}/alumnos`); `POST`/`PUT`/`DELETE` **solo sobre `ALUMNO_PADRE`** (sin escalar rol) | Denegado (`403`) |
| **Alumnos** (`GET /api/alumnos`, `?q`, `?apellido`, `POST`, `PUT`, `DELETE`, `PUT /{dni}/usuario`) | Permitido | Permitido | Denegado (`403`) |
| `GET /api/alumnos/mis-alumnos` | Permitido (propios) | Permitido (propios) | Permitido (**sus hijos vinculados**) |
| `GET /api/alumnos/{dni}` y `GET /api/alumnos/{dni}/detalle` | Permitido (con `usuarioId`/`usuarioEmail`) | Permitido (con `usuarioId`/`usuarioEmail`) | Solo si el `dni` le pertenece (**Anti-IDOR**, sin `usuarioId`/`usuarioEmail`) |
| **Inscripciones** (`GET` global, `?cicloId`, `?anio`, `?activo`, `POST`, `POST /migracion`, `PUT`, `DELETE`) | Permitido | Permitido | Denegado (`403`) |
| `GET /api/inscripciones?alumnoDni={dni}` (con `?anio`/`?activo` opcionales) y `GET /api/inscripciones/{id}` | Permitido | Permitido | Solo si el alumno le pertenece (**Anti-IDOR**) |
| **BecaAlumno** (`GET` global, `POST`, `PUT`, `DELETE`) | Permitido | Permitido | Denegado (`403`) |
| `GET /api/becaalumno?alumnoDni={dni}` y `GET /api/becaalumno/{id}` | Permitido | Permitido | Solo si el alumno le pertenece (**Anti-IDOR**) |
| **Cuotas** (`GET` global, `GET /api/cuotas/resumen` global, `?cicloId`, `?mes`, `?estado`, `POST`, `POST /generar`, `PUT`, `DELETE`) | Permitido | Permitido | Denegado (`403`) |
| `GET /api/cuotas?alumnoDni={dni}`, `GET /api/cuotas/resumen?alumnoDni={dni}` (con `?cicloId`/`?mes`/`?estado` opcionales) y `GET /api/cuotas/{id}` | Permitido | Permitido | Solo si el alumno le pertenece (**Anti-IDOR**) |
| **Pagos** (`GET` global, `?formaPago`, `?fechaDesde`, `?fechaHasta`, `POST`; `PUT`/`DELETE` bloqueados) | Permitido | Permitido | Denegado (`403`) |
| `GET /api/pagos?cuotaId={id}` y `GET /api/pagos/{id}` | Permitido | Permitido | Solo si la cuota pertenece a un hijo vinculado (**Anti-IDOR**) |
| **Dashboard** (`GET /api/dashboard/resumen`) | Permitido | Permitido | Denegado (`403`) |