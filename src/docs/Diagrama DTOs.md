# Diagrama de Clases — DTOs (`org.universidadJPA.dto`)

Este documento describe todas las clases DTO de entrada y salida de la API **UniversidadJPA**, sus atributos anotados con `@Expose`, sus tipos Java y las relaciones de composición entre ellas.

> **Nota sobre serialización Gson:**
> - Todos los campos listados llevan `@Expose`.
> - Los campos `LocalDate` se serializan como ISO-8601 (`"YYYY-MM-DD"`).
> - Los campos con valor `null` se omiten del JSON de salida (por ejemplo `fechaHasta` en `BecaAlumnoResponseDTO`, `becaAlumnoId` o `pagos` en `CuotaResponseDTO` cuando no hay pagos realizados).

---

## Diagrama de Clases (Mermaid)

```mermaid
classDiagram
    direction TB

    namespace Salida_Estandar {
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
            -Integer cicloLectivoId
            -LocalDate fechaInscripcion
            -Boolean activo
        }

        class BecaAlumnoResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer alumnoDni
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
            -Integer becaAlumnoId
            -Integer mes
            -BigDecimal importeBase
            -BigDecimal porcentajeDescuento
            -BigDecimal montoDescuento
            -BigDecimal importe
            -BigDecimal totalPagado
            -BigDecimal saldoPendiente
            -LocalDate vencimiento
            -String codigoPago
            -Boolean pagoCompleto
            -List~PagoItemDTO~ pagos
        }

        class PagoResponseDTO {
            <<Response DTO>>
            -Integer id
            -Integer cuotaId
            -LocalDate fecha
            -String formaPago
            -BigDecimal importe
            -Boolean cuotaPagoCompleto
            -BigDecimal cuotaSaldoPendiente
        }
    }

    namespace Salida_Contenedor_Item {
        class InscripcionesPorCicloDTO {
            <<Container DTO>>
            -CicloLectivoResponseDTO cicloLectivo
            -List~InscripcionItemDTO~ inscripciones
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

    InscripcionesPorCicloDTO "1" *-- "1" CicloLectivoResponseDTO : cicloLectivo
    InscripcionesPorCicloDTO "1" *-- "0..*" InscripcionItemDTO : inscripciones
    CuotaResponseDTO "1" *-- "0..*" PagoItemDTO : pagos (si existen)
    PagosPorCuotaDTO "1" *-- "0..*" PagoItemDTO : pagos
```

---

## Mapa de uso por Endpoint

| DTO | Rol | Endpoints donde se utiliza |
| :--- | :--- | :--- |
| `CicloLectivoResponseDTO` | Salida | `GET /api/ciclos`, `GET /api/ciclos/{id}`, `POST /api/ciclos`, `PUT /api/ciclos`, cabecera en `InscripcionesPorCicloDTO` |
| `InscripcionResponseDTO` | Salida | `GET /api/inscripciones`, `GET /api/inscripciones/{id}`, `GET /api/inscripciones?alumnoDni={dni}`, `POST /api/inscripciones`, `PUT /api/inscripciones`, `POST /api/inscripciones/migracion` |
| `InscripcionesPorCicloDTO` + `InscripcionItemDTO` | Salida (agrupada) | `GET /api/inscripciones?cicloId={id}` |
| `BecaAlumnoResponseDTO` | Salida | `GET /api/becaalumno`, `GET /api/becaalumno/{id}`, `GET /api/becaalumno?alumnoDni={dni}`, `POST /api/becaalumno`, `PUT /api/becaalumno` |
| `CuotaResponseDTO` | Salida | `GET /api/cuotas`, `GET /api/cuotas/{id}`, `GET /api/cuotas?alumnoDni={dni}`, `POST /api/cuotas`, `PUT /api/cuotas`, `POST /api/cuotas/generar` |
| `PagoResponseDTO` | Salida | `GET /api/pagos`, `GET /api/pagos/{id}`, `POST /api/pagos` |
| `PagosPorCuotaDTO` + `PagoItemDTO` | Salida (agrupada) | `GET /api/pagos?cuotaId={id}` (`PagoItemDTO` también se reutiliza dentro de `CuotaResponseDTO.pagos`) |
| `GenerarCuotasDTO` | Entrada | `POST /api/cuotas/generar` |
| `MigrarCicloLectivoDTO` | Entrada | `POST /api/inscripciones/migracion` |

---

## Referencia rápida de tipos Java -> JSON / TypeScript

| Tipo Java | JSON | TypeScript (Angular) |
| :--- | :--- | :--- |
| `Integer`, `BigDecimal` | `number` | `number` |
| `String` | `string` | `string` |
| `Boolean` | `boolean` | `boolean` |
| `LocalDate` | `string` (`"YYYY-MM-DD"`) | `string` |
| `List<T>` | `array` | `T[]` |
