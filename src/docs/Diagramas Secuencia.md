# Diagramas de Secuencia — Operaciones Principales (`UniversidadJPA`)

Este documento detalla la secuencia de ejecución entre capas (`Servlet` → `Controller` → `Data` → `Entity` → `BD`) para tres casos de uso críticos del sistema, asumiendo que el cliente ya se encuentra autenticado (`AuthFilter` validó el JWT e inyectó `usuarioId` y `rol` en `HttpServletRequest`).

---

## 1. Generación Masiva de Cuotas (`POST /api/cuotas/generar`)

```mermaid
sequenceDiagram
    autonumber
    actor Cliente as Cliente (DIRECTOR / SECRETARIO)
    participant Servlet as CuotaServlet
    participant Ctrl as CuotaController
    participant CicloDao as DataGenerico~CicloLectivo~
    participant InscDao as DataInscripcion
    participant BecaDao as DataBecaAlumno
    participant Cuota as Cuota (Entity)
    participant CuotaDao as DataCuota
    participant DB as PostgreSQL

    Cliente->>Servlet: POST /api/cuotas/generar (GenerarCuotasDTO)
    Servlet->>Servlet: requerirRoles(DIRECTOR, SECRETARIO)
    Servlet->>Servlet: gson.fromJson(body, GenerarCuotasDTO)
    Servlet->>Ctrl: generarCuotas(cl, mesDesde, mesHasta, importeBase)

    Ctrl->>Ctrl: Validar importeBase > 0, mesDesde/mesHasta y cl.id
    Ctrl->>CicloDao: getById(cl)
    CicloDao->>DB: SELECT CicloLectivo
    DB-->>CicloDao: CicloLectivo (con AnioLectivo)
    CicloDao-->>Ctrl: cicloLectivo (404 si null)

    Ctrl->>Ctrl: validarIntervaloMeses(mesDesde, mesHasta, anioLectivo)
    Ctrl->>InscDao: getByCicloLectivo(cicloLectivo)
    InscDao->>DB: SELECT Inscripcion WHERE cicloId AND activo = TRUE
    DB-->>InscDao: List~Inscripcion~
    InscDao-->>Ctrl: inscripciones (409 si vacia)

    loop Por cada Inscripcion activa y cada mes m en [mesDesde..mesHasta]
        Ctrl->>Cuota: new Cuota() + vencimiento (dia 25) + codigoPago (dni-m-anio)
        Ctrl->>BecaDao: findByAlumnoAndFecha(insc.getAlumno(), vto)
        BecaDao->>DB: SELECT BecaAlumno vigente a fecha vto
        DB-->>BecaDao: BecaAlumno o null
        BecaDao-->>Ctrl: becaAlumno
        Ctrl->>Cuota: aplicarBeca(becaAlumno) -> recalcularImporte()
    end

    Ctrl->>CuotaDao: generarCuotasDesdeListado(cuotasGenerar)
    activate CuotaDao
    CuotaDao->>DB: BEGIN TRANSACTION
    loop Por cada Cuota (flush/clear cada 50)
        CuotaDao->>DB: INSERT INTO cuotas
    end
    alt Sin duplicados
        CuotaDao->>DB: COMMIT
        CuotaDao-->>Ctrl: List~Cuota~ persistidas
    else Clave unica violada (SQLState 23505)
        CuotaDao->>DB: ROLLBACK
        CuotaDao-->>Ctrl: throw ReglaNegocioException (409)
    end
    deactivate CuotaDao

    Ctrl-->>Servlet: List~Cuota~
    Servlet->>Servlet: toResponseList(...) -> List~CuotaResponseDTO~
    Servlet-->>Cliente: 201 Created (JSON CuotaResponseDTO[])
```

---

## 2. Migración de Cursos (`POST /api/inscripciones/migracion`)

```mermaid
sequenceDiagram
    autonumber
    actor Cliente as Cliente (DIRECTOR / SECRETARIO)
    participant Servlet as InscripcionServlet
    participant Ctrl as InscripcionController
    participant CicloDao as DataGenerico~CicloLectivo~
    participant InscDao as DataInscripcion
    participant DB as PostgreSQL

    Cliente->>Servlet: POST /api/inscripciones/migracion (MigrarCicloLectivoDTO)
    Servlet->>Servlet: requerirRoles(DIRECTOR, SECRETARIO)
    Servlet->>Servlet: gson.fromJson(body, MigrarCicloLectivoDTO)
    Servlet->>Ctrl: migrarAlumnos(clAnterior, clNuevo, alumnosLista)

    Ctrl->>Ctrl: Validar IDs distintos, lista no vacia y DNIs unicos
    Ctrl->>CicloDao: getById(clAnterior)
    CicloDao->>DB: SELECT CicloLectivo origen
    DB-->>CicloDao: cicloAnterior (404 si null)
    Ctrl->>Ctrl: Validar anioLectivo.fechaFin <= hoy (409 si sigue vigente)

    Ctrl->>CicloDao: getById(clNuevo)
    CicloDao->>DB: SELECT CicloLectivo destino
    DB-->>CicloDao: cicloNuevo (404 si null)

    Ctrl->>InscDao: getByCicloLectivo(cicloAnterior)
    InscDao->>DB: SELECT Inscripcion WHERE cicloId = anterior AND activo = TRUE
    DB-->>InscDao: inscripcionesCicloAnterior

    Ctrl->>Ctrl: Verificar que todos los DNIs tengan inscripcion activa en origen (409 si falta)
    Ctrl->>Ctrl: construirMotivoMigracion(cicloNuevo)
    Ctrl->>Ctrl: Armar inscripcionesDarBaja e inscripcionesNuevas (activo=true, hoy)

    Ctrl->>InscDao: migrarInscripcionesTransaccional(inscripcionesNuevas, inscripcionesDarBaja, motivoBaja)
    activate InscDao
    InscDao->>DB: BEGIN TRANSACTION
    loop Por cada inscripcion nueva (flush/clear cada 50)
        InscDao->>DB: INSERT INTO inscripciones
    end
    InscDao->>DB: UPDATE inscripciones SET activo = FALSE, motivo_baja = :motivo WHERE id IN :idsBaja
    alt Exito
        InscDao->>DB: COMMIT
        InscDao-->>Ctrl: inscripcionesNuevas
    else Alumno ya inscripto en ciclo destino (SQLState 23505)
        InscDao->>DB: ROLLBACK
        InscDao-->>Ctrl: throw ReglaNegocioException (409)
    end
    deactivate InscDao

    Ctrl-->>Servlet: List~Inscripcion~
    Servlet->>Servlet: toResponseList(...) -> List~InscripcionResponseDTO~
    Servlet-->>Cliente: 201 Created (JSON InscripcionResponseDTO[])
```

---

## 3. Asociar Beca a Alumno (`POST /api/becaalumno`)

```mermaid
sequenceDiagram
    autonumber
    actor Cliente as Cliente (DIRECTOR / SECRETARIO)
    participant Servlet as BecaAlumnoServlet / ServletGenerico
    participant Ctrl as BecaAlumnoController
    participant BecaDao as DataGenerico~Beca~
    participant AlumnoDao as DataAlumno
    participant Dao as DataBecaAlumno
    participant DB as PostgreSQL

    Cliente->>Servlet: POST /api/becaalumno (BecaAlumno JSON)
    Servlet->>Servlet: requerirRoles(DIRECTOR, SECRETARIO)
    Servlet->>Servlet: gson.fromJson(body, BecaAlumno.class)
    Servlet->>Ctrl: add(becaAlumno)

    Ctrl->>Ctrl: validarEntidad(becaAlumno)
    Ctrl->>Ctrl: Si fechaDesde == null o < hoy -> asignar LocalDate.now()
    Ctrl->>Ctrl: Validar fechaHasta >= fechaDesde (400 si es anterior)

    Ctrl->>BecaDao: getById(becaAlumno.getBeca())
    BecaDao->>DB: SELECT Beca por ID
    DB-->>BecaDao: Beca (404 si null)

    Ctrl->>AlumnoDao: getById(becaAlumno.getAlumno())
    AlumnoDao->>DB: SELECT Alumno por DNI
    DB-->>AlumnoDao: Alumno (404 si null)

    Ctrl->>Dao: existeSolapamiento(alumno, fechaDesde, fechaHasta)
    Dao->>DB: SELECT COUNT(ba) FROM BecaAlumno WHERE dni = :dni AND rango solapado
    DB-->>Dao: count
    alt count > 0 (hay solapamiento)
        Dao-->>Ctrl: true
        Ctrl-->>Servlet: throw ReglaNegocioException (409)
        Servlet-->>Cliente: 409 Conflict (ErrorResponse)
    else count == 0 (sin solapamiento)
        Dao-->>Ctrl: false
        Ctrl->>Ctrl: Hidratar alumno y beca en becaAlumno
        Ctrl->>Dao: add(becaAlumno)
        Dao->>DB: BEGIN -> INSERT INTO becas_alumnos -> COMMIT
        DB-->>Dao: BecaAlumno con ID
        Dao-->>Ctrl: BecaAlumno
        Ctrl-->>Servlet: BecaAlumno
        Servlet->>Servlet: toResponse(guardado) -> BecaAlumnoResponseDTO
        Servlet-->>Cliente: 201 Created (JSON BecaAlumnoResponseDTO)
    end
```
