# Diagrama de Clases — DTOs (`org.universidadJPA.dto`)

Este documento describe todas las clases DTO de entrada y salida de la API **UniversidadJPA**, sus atributos anotados con `@Expose`, sus tipos Java y las relaciones de composición entre ellas.

> **Nota sobre serialización Gson:**
> - Todos los campos listados llevan `@Expose`.
> - Los campos `LocalDate` se serializan como ISO-8601 (`"YYYY-MM-DD"`).
> - Los campos con valor `null` se omiten del JSON de salida (por ejemplo `fechaHasta` en `BecaAlumnoResponseDTO`, `becaAlumnoId` o `pagos` en `CuotaResponseDTO` en listados livianos, `usuarioId`/`usuarioEmail` en `AlumnoResponseDTO` para `ALUMNO_PADRE`, `anioLectivoVigente` en `DashboardResumenDTO` si no hay ninguno cargado).

---

## Diagrama de Clases (Mermaid)

```mermaid
classDiagram
    direction TB

    namespace Salida_Estandar {
        class AlumnoResponseDTO {
            <<Response DTO>>
            -Integer dni
            -String nombre
            -String apellido
            -LocalDate fechaNacimiento
            -String direccion
            -String telefono
            -String email
            -Integer usuarioId
            -String usuarioEmail
        }

        class AlumnoResumenDTO {
            <<Response DTO>>
            -Integer dni
            -String nombre
        }

        class CicloLectivoResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer anioLectivoId
            -Integer anio
            -Integer cursoId
            -Integer nivel
            -Integer division
            -Integer salon
            -Integer cantidadAlumnos
            -String preceptor
        }

        class InscripcionResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer alumnoDni
            -String nombreAlumno
            -Integer cicloLectivoId
            -Integer anio
            -Integer nivel
            -Integer division
            -Integer salon
            -String preceptor
            -LocalDate fechaInscripcion
            -Boolean activo
            -String motivoBaja
        }

        class BecaAlumnoResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer alumnoDni
            -String nombreAlumno
            -Integer becaId
            -String becaTipo
            -BigDecimal becaDescuento
            -String detalle
            -String motivoAutorizado
            -String nombreAutorizador
            -LocalDate fechaDesde
            -LocalDate fechaHasta
        }

        class CuotaResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer inscripcionId
            -Integer alumnoDni
            -String nombreAlumno
            -Integer cicloLectivoId
            -Integer anio
            -Integer nivel
            -Integer division
            -Integer becaAlumnoId
            -String becaTipo
            -Integer mes
            -BigDecimal importeBase
            -BigDecimal porcentajeDescuento
            -BigDecimal montoDescuento
            -BigDecimal importe
            -BigDecimal totalPagado
            -BigDecimal saldoPendiente
            -Integer cantidadPagos
            -String estado
            -LocalDate vencimiento
            -String codigoPago
            -Boolean pagoCompleto
            -List~PagoItemDTO~ pagos
        }

        class EstadoCuota {
            <<enumeration>>
            PAGADA
            PENDIENTE
            VENCIDA
            PARCIAL
            IMPAGA
            +fromParam(String) EstadoCuota
            +calcularEstado(Boolean, LocalDate, BigDecimal) EstadoCuota
        }

        class PagoResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer cuotaId
            -Integer alumnoDni
            -String nombreAlumno
            -String codigoPago
            -Integer mes
            -Integer anio
            -LocalDate fecha
            -String formaPago
            -BigDecimal importe
            -Boolean cuotaPagoCompleto
            -BigDecimal cuotaSaldoPendiente
        }
    }

    namespace Legajo_y_Resumenes {
        class AlumnoDetalleResponseDTO {
            <<Aggregate Response DTO>>
            -AlumnoResponseDTO alumno
            -InscripcionActualDTO inscripcionActual
            -BecaAlumnoResponseDTO becaVigente
            -ResumenCuotasAlumnoDTO resumenCuotas
        }

        class InscripcionActualDTO {
            <<Item DTO>>
            -Integer inscripcionId
            -Integer cicloLectivoId
            -Integer anioLectivo
            -Integer nivel
            -Integer division
            -Integer salon
            -String preceptor
            -LocalDate fechaInscripcion
            -Boolean activo
        }

        class ResumenCuotasAlumnoDTO {
            <<Aggregate Response DTO>>
            -long totalCuotas
            -long cuotasPagas
            -long cuotasImpagas
            -long cuotasVencidas
            -BigDecimal totalAbonado
            -BigDecimal saldoTotalDeudor
        }

        class ResumenCuotasDTO {
            <<Aggregate Response DTO>>
            -long totalCuotas
            -long cuotasPagas
            -BigDecimal totalEmitido
            -BigDecimal totalBonificado
            -BigDecimal totalRecaudado
            -BigDecimal totalPendiente
        }
    }

    namespace Salida_Contenedor_Item {
        class InscripcionesPorCicloDTO {
            <<Container DTO>>
            -CicloLectivoResponseDTO cicloLectivo
            -List~InscripcionItemDTO~ inscripciones
        }

        class InscripcionesPorCicloPaginadoDTO {
            <<Container DTO>>
            -CicloLectivoResponseDTO cicloLectivo
            -PaginaDTO~InscripcionItemDTO~ inscripciones
        }

        class InscripcionItemDTO {
            <<Item DTO>>
            -Integer id
            -LocalDate fechaInscripcion
            -Boolean activo
            -Integer dni
            -String nombre
            -String apellido
        }

        class PagosPorCuotaDTO {
            <<Container DTO>>
            -Integer cuotaId
            -List~PagoItemDTO~ pagos
        }

        class PagoItemDTO {
            <<Item DTO>>
            -Integer id
            -LocalDate fecha
            -String formaPago
            -BigDecimal importe
        }
    }

    namespace Paginacion {
        class PaginaDTO~T~ {
            <<Generic Response DTO>>
            -List~T~ data
            -int page
            -int size
            -long totalElements
            -int totalPages
            +map(Function~T, R~) PaginaDTO~R~
        }

        class PageRequest {
            <<Internal Value Object>>
            +int DEFAULT_PAGE = 1
            +int DEFAULT_SIZE = 20
            +int MAX_SIZE = 100
            -int page
            -int size
            +getOffset() int
        }
    }

    namespace Dashboard {
        class DashboardResumenDTO {
            <<Aggregate Response DTO>>
            -int anioConsultado
            -int mesConsultado
            -AnioLectivo anioLectivoVigente
            -long alumnosActivos
            -long totalAlumnosRegistrados
            -int cursosAbiertos
            -long cuotasNoVencidasTotal
            -long cuotasNoVencidasPagas
            -double porcentajeCuotasNoVencidasPagas
            -BigDecimal importeVencidoPorCobrar
            -long cantidadCuotasVencidas
            -long cantidadAlumnosConMora
            -BigDecimal importeCobradoMes
            -long cantidadPagosMes
            -BigDecimal importeVenceMes
            -double porcentajeCobradoSobreVencimientoMes
            -int ciclosConEmisionPendiente
            -List~EmisionCuotasCicloDTO~ emisionCuotasPorCiclo
        }

        class EmisionCuotasCicloDTO {
            <<Item DTO>>
            -Integer cicloLectivoId
            -Integer anio
            -Integer nivel
            -Integer division
            -String preceptor
            -long alumnosActivos
            -long cuotasGeneradasMes
            -long alumnosSinCuotaMes
            -Integer ultimoMesGenerado
            -EstadoEmisionCiclo estadoEmision
        }

        class EstadoEmisionCiclo {
            <<enumeration>>
            SIN_ALUMNOS
            COMPLETO
            PARCIAL
            PENDIENTE
            +calcularEstado(long, long) EstadoEmisionCiclo
            +esPendienteOParcial() boolean
        }
    }

    namespace Auth_y_Usuarios {
        class LoginDTO {
            <<Request DTO>>
            -String email
            -String password
        }

        class LoginResponseDTO {
            <<Response DTO>>
            -String token
            -String email
            -Rol rol
        }

        class CrearUsuarioDTO {
            <<Request DTO>>
            -String email
            -String password
            -Rol rol
            -Boolean activo
        }

        class VincularUsuarioAlumnoDTO {
            <<Request DTO>>
            -Integer usuarioId
        }
    }

    namespace Entrada_Operaciones {
        class GenerarCuotasDTO {
            <<Request DTO>>
            -Integer cicloLectivoId
            -Integer mesDesde
            -Integer mesHasta
            -BigDecimal importeBase
        }

        class MigrarCicloLectivoDTO {
            <<Request DTO>>
            ~Integer cicloAnteriorId
            ~Integer cicloNuevoId
            ~List~Integer~ alumnosDniPasaron
        }
    }

    AlumnoDetalleResponseDTO "1" *-- "1" AlumnoResponseDTO : alumno
    AlumnoDetalleResponseDTO "1" *-- "0..1" InscripcionActualDTO : inscripcionActual
    AlumnoDetalleResponseDTO "1" *-- "0..1" BecaAlumnoResponseDTO : becaVigente
    AlumnoDetalleResponseDTO "1" *-- "1" ResumenCuotasAlumnoDTO : resumenCuotas
    InscripcionesPorCicloDTO "1" *-- "1" CicloLectivoResponseDTO : cicloLectivo
    InscripcionesPorCicloDTO "1" *-- "0..*" InscripcionItemDTO : inscripciones
    InscripcionesPorCicloPaginadoDTO "1" *-- "1" CicloLectivoResponseDTO : cicloLectivo
    InscripcionesPorCicloPaginadoDTO "1" *-- "1" PaginaDTO : inscripciones
    CuotaResponseDTO "1" *-- "0..*" PagoItemDTO : pagos (si existen)
    PagosPorCuotaDTO "1" *-- "0..*" PagoItemDTO : pagos
    DashboardResumenDTO "1" *-- "0..*" EmisionCuotasCicloDTO : emisionCuotasPorCiclo
    EmisionCuotasCicloDTO "1" --> "1" EstadoEmisionCiclo : estadoEmision
```

---

## Mapa de uso por Endpoint

| DTO | Rol | Endpoints donde se utiliza |
| :--- | :--- | :--- |
| `PaginaDTO<T>` | Salida (paginada) | Todos los `GET` de colección cuando se envía `?page` y/o `?size`, incluyendo `?q`, `?apellido` (`/api/alumnos`), `?alumnoDni`, `?cicloId`, `?mes`, `?estado`, `?formaPago`, `?fechaDesde`, `?fechaHasta`, `?anio`, `?activo` |
| `PageRequest` | Interno (no serializado) | Validación y transporte de `page`/`size` (`1..100`) desde `ServletGenerico.extraerPaginacion` hacia Controllers y DAOs |
| `AlumnoResponseDTO` | Salida | `GET /api/alumnos/{dni}` y campo `alumno` dentro de `AlumnoDetalleResponseDTO` (incluye `usuarioId`/`usuarioEmail` solo para `DIRECTOR`/`SECRETARIO`) |
| `AlumnoDetalleResponseDTO` + `InscripcionActualDTO` + `ResumenCuotasAlumnoDTO` | Salida (legajo) | `GET /api/alumnos/{dni}/detalle` |
| `AlumnoResumenDTO` | Salida | `GET /api/usuarios/{id}/alumnos` (solo `DIRECTOR`/`SECRETARIO`) |
| `CicloLectivoResponseDTO` | Salida | `GET /api/ciclos`, `GET /api/ciclos/{id}`, `POST /api/ciclos`, `PUT /api/ciclos`, cabecera en `InscripcionesPorCicloDTO` e `InscripcionesPorCicloPaginadoDTO` |
| `InscripcionResponseDTO` | Salida | `GET /api/inscripciones`, `GET /api/inscripciones/{id}`, `GET /api/inscripciones?alumnoDni={dni}`, `POST /api/inscripciones`, `PUT /api/inscripciones`, `POST /api/inscripciones/migracion` |
| `InscripcionesPorCicloDTO` + `InscripcionItemDTO` | Salida (agrupada) | `GET /api/inscripciones?cicloId={id}` (sin paginación) |
| `InscripcionesPorCicloPaginadoDTO` + `InscripcionItemDTO` | Salida (agrupada paginada) | `GET /api/inscripciones?cicloId={id}&page={p}&size={s}` |
| `BecaAlumnoResponseDTO` | Salida | `GET /api/becaalumno`, `GET /api/becaalumno/{id}`, `GET /api/becaalumno?alumnoDni={dni}`, `POST /api/becaalumno`, `PUT /api/becaalumno`, y `becaVigente` en `AlumnoDetalleResponseDTO` |
| `CuotaResponseDTO` + `EstadoCuota` | Salida | `GET /api/cuotas`, `GET /api/cuotas/{id}`, `GET /api/cuotas?alumnoDni={dni}`, `POST /api/cuotas`, `PUT /api/cuotas`, `POST /api/cuotas/generar` |
| `ResumenCuotasDTO` | Salida (agregada en BD) | `GET /api/cuotas/resumen[?alumnoDni=&cicloId=&mes=&estado=]` |
| `PagoResponseDTO` | Salida | `GET /api/pagos`, `GET /api/pagos/{id}`, `POST /api/pagos` |
| `PagosPorCuotaDTO` + `PagoItemDTO` | Salida (agrupada) | `GET /api/pagos?cuotaId={id}` (`PagoItemDTO` también se reutiliza dentro de `CuotaResponseDTO.pagos`) |
| `DashboardResumenDTO` + `EmisionCuotasCicloDTO` + `EstadoEmisionCiclo` | Salida (agregada en BD) | `GET /api/dashboard/resumen[?mes=&anio=]` (solo `DIRECTOR`/`SECRETARIO`). `anioLectivoVigente` reutiliza la entidad `AnioLectivo` (`id`, `anio`, `fechaInicio`, `fechaFin`) y se omite si es `null`; `preceptor` y `ultimoMesGenerado` se omiten si son `null`. |
| `LoginDTO` / `LoginResponseDTO` | Entrada / Salida | `POST /api/auth/login` (`LoginResponseDTO` también en `GET /api/auth/check-status`) |
| `CrearUsuarioDTO` | Entrada | `POST /api/usuarios` |
| `VincularUsuarioAlumnoDTO` | Entrada | `PUT /api/alumnos/{dni}/usuario` |
| `GenerarCuotasDTO` | Entrada | `POST /api/cuotas/generar` |
| `MigrarCicloLectivoDTO` | Entrada | `POST /api/inscripciones/migracion` |

---

## Referencia rápida de tipos Java -> JSON / TypeScript

| Tipo Java | JSON | TypeScript (Angular) |
| :--- | :--- | :--- |
| `Integer`, `int`, `long`, `double`, `BigDecimal` | `number` | `number` |
| `String` | `string` | `string` |
| `Boolean` | `boolean` | `boolean` |
| `LocalDate` | `string` (`"YYYY-MM-DD"`) | `string` |
| `enum` (ej. `Rol`, `EstadoCuota`, `EstadoEmisionCiclo`) | `string` | Union type (ej. `'SIN_ALUMNOS' \| 'COMPLETO' \| 'PARCIAL' \| 'PENDIENTE'`) |
| `List<T>` | `array` | `T[]` |
| `PaginaDTO<T>` | `object` (`data`, `page`, `size`, `totalElements`, `totalPages`) | `PaginaDTO<T>` |
