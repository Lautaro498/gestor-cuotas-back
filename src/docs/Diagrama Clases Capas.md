# Diagrama de Clases por Capas (`UniversidadJPA`)

Este documento presenta el diagrama de clases completo del backend **UniversidadJPA** organizado según su arquitectura en capas, incluyendo las clases base genéricas, sus especializaciones, dependencias y métodos principales.

> Para el detalle completo de los DTOs de entrada/salida (`org.universidadJPA.dto`), consultar [Diagrama DTOs.md](Diagrama%20DTOs.md).

---

## 1. Visión General entre Capas

```mermaid
flowchart TB
    HTTP["Cliente HTTP / Angular"] --> Filtros["Filtros (CorsFilter -> AuthFilter)"]
    Filtros --> Servlets["Capa Web / Transporte (org.universidadJPA.servlet)"]
    Servlets --> Controllers["Capa de Negocio (org.universidadJPA.controller)"]
    Controllers --> Data["Capa de Acceso a Datos (org.universidadJPA.data)"]
    Data --> Entities["Modelo de Dominio (org.universidadJPA.entities)"]
    Servlets -.-> Util["Transversal (util / exceptions)"]
    Controllers -.-> Util
    Data -.-> Util
```

---

## 2. Capa Web, Filtros y Transporte (`filter` y `servlet`)

```mermaid
classDiagram
    direction TB

    class CorsFilter {
        -Set~String~ ORIGENES$
        +doFilter(ServletRequest, ServletResponse, FilterChain) void
        -construirOrigenesPermitidos()$ Set~String~
    }

    class AuthFilter {
        +doFilter(ServletRequest, ServletResponse, FilterChain) void
        -escribirUnauthorized(HttpServletRequest, HttpServletResponse, String) void
    }

    class ServletGenerico~T, C~ {
        <<abstract>>
        #C controller
        #Gson gson
        -Class~T~ claseEntidad
        #getUsuarioId(HttpServletRequest) Integer
        #getRol(HttpServletRequest) Rol
        #requerirRoles(HttpServletRequest, HttpServletResponse, Rol...) boolean
        #verificarAccesoAAlumno(HttpServletRequest, HttpServletResponse, Integer) boolean
        #getRolesLecturaGlobal() Rol[]
        #getRolesLecturaIndividual() Rol[]
        #getRolesEscritura() Rol[]
        #extraerDniPropietario(T) Integer
        #toResponse(T) Object
        #toResponseList(List~T~) List~Object~
        #tienePaginacion(HttpServletRequest) boolean
        #extraerPaginacion(HttpServletRequest) PageRequest
        #parseParamIntOpcional(HttpServletRequest, String) Integer
        #parseParamBooleanOpcional(HttpServletRequest, String) Boolean
        #parseParamLocalDateOpcional(HttpServletRequest, String) LocalDate
        #doGet(HttpServletRequest, HttpServletResponse) void
        #doPost(HttpServletRequest, HttpServletResponse) void
        #doPut(HttpServletRequest, HttpServletResponse) void
        #doDelete(HttpServletRequest, HttpServletResponse) void
    }

    class AlumnoServlet {
        #getRolesLecturaGlobal() Rol[]
        #getRolesEscritura() Rol[]
        #extraerDniPropietario(Alumno) Integer
        #doGet(HttpServletRequest, HttpServletResponse) void
        #doPut(HttpServletRequest, HttpServletResponse) void
    }

    class AnioLectivoServlet {
        #getRolesEscritura() Rol[]
    }

    class CursoServlet {
        #getRolesEscritura() Rol[]
    }

    class BecaServlet {
        #getRolesEscritura() Rol[]
    }

    class CicloLectivoServlet {
        #getRolesEscritura() Rol[]
        #toResponse(CicloLectivo) Object
    }

    class InscripcionServlet {
        -CicloLectivoController cicloLectivoController
        #getRolesLecturaGlobal() Rol[]
        #getRolesEscritura() Rol[]
        #extraerDniPropietario(Inscripcion) Integer
        #toResponse(Inscripcion) Object
        #doGet(HttpServletRequest, HttpServletResponse) void
        #doPost(HttpServletRequest, HttpServletResponse) void
    }

    class BecaAlumnoServlet {
        #getRolesLecturaGlobal() Rol[]
        #getRolesEscritura() Rol[]
        #extraerDniPropietario(BecaAlumno) Integer
        #toResponse(BecaAlumno) Object
        #doGet(HttpServletRequest, HttpServletResponse) void
    }

    class CuotaServlet {
        #getRolesLecturaGlobal() Rol[]
        #getRolesEscritura() Rol[]
        #extraerDniPropietario(Cuota) Integer
        #toResponse(Cuota) Object
        -toListadoResponse(CuotaConResumenPagos) CuotaResponseDTO
        #doGet(HttpServletRequest, HttpServletResponse) void
        #doPost(HttpServletRequest, HttpServletResponse) void
    }

    class PagoServlet {
        #getRolesLecturaGlobal() Rol[]
        #getRolesEscritura() Rol[]
        #extraerDniPropietario(Pago) Integer
        #toResponse(Pago) Object
        #doGet(HttpServletRequest, HttpServletResponse) void
    }

    class UsuarioServlet {
        #getRolesLecturaGlobal() Rol[]
        #getRolesLecturaIndividual() Rol[]
        #getRolesEscritura() Rol[]
        #doGet(HttpServletRequest, HttpServletResponse) void
        #doPost(HttpServletRequest, HttpServletResponse) void
        #doPut(HttpServletRequest, HttpServletResponse) void
        #doDelete(HttpServletRequest, HttpServletResponse) void
    }

    class AuthServlet {
        -UsuarioController usuarioController
        -Gson gson
        #doGet(HttpServletRequest, HttpServletResponse) void
        #doPost(HttpServletRequest, HttpServletResponse) void
    }

    class DashboardServlet {
        -DashboardController dashboardController
        -Gson gson
        #doGet(HttpServletRequest, HttpServletResponse) void
        -parseParamIntOpcional(HttpServletRequest, String)$ Integer
    }

    ServletGenerico <|-- AlumnoServlet
    ServletGenerico <|-- AnioLectivoServlet
    ServletGenerico <|-- CursoServlet
    ServletGenerico <|-- BecaServlet
    ServletGenerico <|-- CicloLectivoServlet
    ServletGenerico <|-- InscripcionServlet
    ServletGenerico <|-- BecaAlumnoServlet
    ServletGenerico <|-- CuotaServlet
    ServletGenerico <|-- PagoServlet
    ServletGenerico <|-- UsuarioServlet
```

---

## 3. Capa de Negocio (`org.universidadJPA.controller`)

```mermaid
classDiagram
    direction TB

    class ControllerInterface~T~ {
        <<interface>>
        +add(T) T
        +getAll() List~T~
        +findOne(T) T
        +delete(T) void
        +update(T) T
    }

    class ControllerGenerico~T, D~ {
        #DataGenerico~T~ dao
        +validarEntidad(T) void
        +add(T) T
        +getAll() List~T~
        +findOne(T) T
        +delete(T) void
        +update(T) T
        +getAllPaginado(int, int) PaginaDTO~T~
    }

    class AlumnoController {
        -DataUsuario usuarioDao
        -DataInscripcion inscripcionDao
        -DataBecaAlumno becaAlumnoDao
        -DataCuota cuotaDao
        +add(Alumno) Alumno
        +update(Alumno) Alumno
        +findOneConUsuario(Alumno) Alumno
        +getDetalleLegajo(Alumno, boolean) AlumnoDetalleResponseDTO
        +asignarUsuario(Alumno, Usuario) Alumno
        +getByUsuario(Usuario) List~Alumno~
        +perteneceAUsuario(Alumno, Usuario) boolean
        +findByFiltros(String, String) List~Alumno~
        +findByFiltrosPaginado(String, String, PageRequest) PaginaDTO~Alumno~
    }

    class AnioLectivoController {
        +add(AnioLectivo) AnioLectivo
    }

    class CursoController {
        +add(Curso) Curso
    }

    class BecaController {
        +add(Beca) Beca
    }

    class CicloLectivoController {
        ~DataCurso cursoDao
        ~DataGenerico~AnioLectivo~ anioLectivoDao
        +add(CicloLectivo) CicloLectivo
    }

    class InscripcionController {
        ~DataGenerico~CicloLectivo~ cicloLectivoDao
        ~DataAlumno alumnoDao
        +add(Inscripcion) Inscripcion
        +update(Inscripcion) Inscripcion
        +migrarAlumnos(CicloLectivo, CicloLectivo, List~Alumno~) List~Inscripcion~
        +findByFiltros(Integer, Integer, Boolean) List~Inscripcion~
        +findByFiltrosPaginado(Integer, Integer, Boolean, PageRequest) PaginaDTO~Inscripcion~
        +getInscripcionesByCicloLectivo(CicloLectivo) List~Inscripcion~
        +getInscripcionesByCicloLectivoPaginado(CicloLectivo, PageRequest) PaginaDTO~Inscripcion~
    }

    class BecaAlumnoController {
        ~DataGenerico~Beca~ becaDao
        ~DataAlumno alumnoDao
        +add(BecaAlumno) BecaAlumno
        +update(BecaAlumno) BecaAlumno
        +getBecasByAlumno(Alumno) List~BecaAlumno~
        +getBecasByAlumnoPaginado(Alumno, PageRequest) PaginaDTO~BecaAlumno~
    }

    class CuotaController {
        ~DataAlumno alumnoDao
        ~DataGenerico~CicloLectivo~ cicloDao
        ~DataBecaAlumno becaAlumnoDao
        ~DataInscripcion inscripcionDao
        +add(Cuota) Cuota
        +update(Cuota) Cuota
        +findConResumenByFiltros(Integer, Integer, Integer, EstadoCuota) List~CuotaConResumenPagos~
        +findConResumenByFiltrosPaginado(Integer, Integer, Integer, EstadoCuota, PageRequest) PaginaDTO~CuotaConResumenPagos~
        +getResumenCuotas(Integer, Integer, Integer, EstadoCuota) ResumenCuotasDTO
        +generarCuotas(CicloLectivo, Integer, Integer, BigDecimal) List~Cuota~
    }

    class PagoController {
        ~DataCuota cuotaDao
        +add(Pago) Pago
        +findByFiltros(String, LocalDate, LocalDate) List~Pago~
        +findByFiltrosPaginado(String, LocalDate, LocalDate, PageRequest) PaginaDTO~Pago~
        +getPagosByCuota(Cuota) List~Pago~
    }

    class UsuarioController {
        -DataAlumno alumnoDao
        +crearUsuario(Usuario, String) Usuario
        +add(Usuario) Usuario
        +update(Usuario) Usuario
        +autenticar(Usuario, String) Usuario
        +verificarUsuarioActivo(Usuario) Usuario
        +getAlumnosVinculados(Usuario) List~Alumno~
    }

    class DashboardController {
        -DataDashboard dataDashboard
        +obtenerResumen(Integer, Integer) DashboardResumenDTO
        +obtenerResumen(Integer, Integer, LocalDate) DashboardResumenDTO
        -validarPeriodo(int, int)$ void
        -calcularPorcentaje(long, long)$ double
        -calcularPorcentaje(BigDecimal, BigDecimal)$ double
    }

    ControllerInterface <|.. ControllerGenerico
    ControllerGenerico <|-- AlumnoController
    ControllerGenerico <|-- AnioLectivoController
    ControllerGenerico <|-- CursoController
    ControllerGenerico <|-- BecaController
    ControllerGenerico <|-- CicloLectivoController
    ControllerGenerico <|-- InscripcionController
    ControllerGenerico <|-- BecaAlumnoController
    ControllerGenerico <|-- CuotaController
    ControllerGenerico <|-- PagoController
    ControllerGenerico <|-- UsuarioController
```

---

## 4. Capa de Acceso a Datos (`org.universidadJPA.data`)

```mermaid
classDiagram
    direction TB

    class EntityManagerUtil {
        -EntityManagerFactory emf$
        +getEntityManager()$ EntityManager
        +resetPersistenceUnit(String)$ void
        +close()$ void
        -construirOverridesEntorno(String)$ Map~String, String~
    }

    class DataGenerico~T~ {
        -Class~T~ claseEntidad
        #traducirErrorPersistencia(Exception, String) RuntimeException
        #extraerSqlState(Throwable)$ String
        #getDefaultOrderBy() String
        #ejecutarPaginado(String, String, Map, PageRequest) PaginaDTO~T~
        +add(T) T
        +getAll() List~T~
        +getById(T) T
        +update(T) T
        +delete(T) void
        +getAllPaginado(PageRequest) PaginaDTO~T~
    }

    class DataAlumno {
        #getDefaultOrderBy() String
        +getByDniConUsuario(Alumno) Alumno
        +findByFiltros(String, String) List~Alumno~
        +findByFiltrosPaginado(String, String, PageRequest) PaginaDTO~Alumno~
        +getByUsuarioId(Usuario) List~Alumno~
        +perteneceAUsuario(Alumno, Usuario) boolean
    }

    class DataCurso {
        #getDefaultOrderBy() String
    }

    class DataInscripcion {
        #getDefaultOrderBy() String
        +getAll() List~Inscripcion~
        +getAllPaginado(PageRequest) PaginaDTO~Inscripcion~
        +getById(Inscripcion) Inscripcion
        +findByFiltros(Integer, Integer, Boolean) List~Inscripcion~
        +findByFiltrosPaginado(Integer, Integer, Boolean, PageRequest) PaginaDTO~Inscripcion~
        +findActivaMasRecienteByAlumno(Alumno) Inscripcion
        +getByCicloLectivo(CicloLectivo) List~Inscripcion~
        +getByCicloLectivoPaginado(CicloLectivo, PageRequest) PaginaDTO~Inscripcion~
        +migrarInscripcionesTransaccional(List, List, String) List~Inscripcion~
    }

    class DataBecaAlumno {
        #getDefaultOrderBy() String
        +getAll() List~BecaAlumno~
        +getById(BecaAlumno) BecaAlumno
        +getAllPaginado(PageRequest) PaginaDTO~BecaAlumno~
        +findByAlumnoAndFecha(Alumno, LocalDate) BecaAlumno
        +existeSolapamiento(Alumno, LocalDate, LocalDate) boolean
        +getByAlumno(Alumno) List~BecaAlumno~
        +getByAlumnoPaginado(Alumno, PageRequest) PaginaDTO~BecaAlumno~
    }

    class DataCuota {
        #getDefaultOrderBy() String
        +getAll() List~Cuota~
        +getAllPaginado(PageRequest) PaginaDTO~Cuota~
        +getById(Cuota) Cuota
        +generarCuotasDesdeListado(List~Cuota~) List~Cuota~
        +findConResumenByFiltros(Integer, Integer, Integer, EstadoCuota) List~CuotaConResumenPagos~
        +findConResumenByFiltrosPaginado(Integer, Integer, Integer, EstadoCuota, PageRequest) PaginaDTO~CuotaConResumenPagos~
        +getResumenByAlumno(Alumno) ResumenCuotasAlumnoDTO
        +getResumenGeneral(Integer, Integer, Integer, EstadoCuota) ResumenCuotasDTO
        +findByFiltros(Integer, Integer, Integer, EstadoCuota) List~Cuota~
        +findByFiltrosPaginado(Integer, Integer, Integer, EstadoCuota, PageRequest) PaginaDTO~Cuota~
    }

    class DataPago {
        #getDefaultOrderBy() String
        +getAll() List~Pago~
        +getAllPaginado(PageRequest) PaginaDTO~Pago~
        +getById(Pago) Pago
        +add(Pago) Pago
        +update(Pago) Pago
        +delete(Pago) void
        +findByFiltros(String, LocalDate, LocalDate) List~Pago~
        +findByFiltrosPaginado(String, LocalDate, LocalDate, PageRequest) PaginaDTO~Pago~
        +getByCuota(Cuota) List~Pago~
    }

    class DataUsuario {
        #getDefaultOrderBy() String
        +getByEmail(Usuario) Usuario
    }

    class DataDashboard {
        +obtenerMetricas(LocalDate, int, int) DashboardMetricasRaw
        -buscarAnioLectivoReferencia(EntityManager, LocalDate, int) AnioLectivo
        -obtenerEmisionPorCiclo(EntityManager, Integer, int) List~CicloEmisionRaw~
    }

    DataGenerico <|-- DataAlumno
    DataGenerico <|-- DataCurso
    DataGenerico <|-- DataInscripcion
    DataGenerico <|-- DataBecaAlumno
    DataGenerico <|-- DataCuota
    DataGenerico <|-- DataPago
    DataGenerico <|-- DataUsuario
    DataGenerico ..> EntityManagerUtil : usa
    DataDashboard ..> EntityManagerUtil : usa
```

---

## 5. Modelo de Dominio (`org.universidadJPA.entities`)

```mermaid
classDiagram
    direction TB

    class EntityInterface {
        <<interface>>
        +getId() Integer
        +setId(Integer) void
    }

    class Rol {
        <<enumeration>>
        DIRECTOR
        SECRETARIO
        ALUMNO_PADRE
    }

    class Usuario {
        -Integer id
        -String email
        -String passwordHash
        -Rol rol
        -boolean activo
        -Set~Alumno~ alumnos
        +addAlumno(Alumno) void
    }

    class Alumno {
        -Integer dni
        -String nombre
        -String apellido
        -LocalDate fechaNacimiento
        -String direccion
        -String telefono
        -String email
        -Usuario usuario
        -Set~Inscripcion~ inscripciones
        -Set~BecaAlumno~ becasAsignadas
        +addInscripcion(Inscripcion) void
        +addBecaAsignada(BecaAlumno) void
    }

    class AnioLectivo {
        -Integer id
        -Integer anio
        -LocalDate fechaInicio
        -LocalDate fechaFin
    }

    class Curso {
        -Integer id
        -Integer nivel
        -Integer division
    }

    class CicloLectivo {
        -Integer id
        -AnioLectivo anioLectivo
        -Curso curso
        -int salon
        -Integer cantidadAlumnos
        -String preceptor
        -Set~Inscripcion~ inscripciones
        +addInscripcion(Inscripcion) void
    }

    class Inscripcion {
        -Integer id
        -Alumno alumno
        -CicloLectivo cicloLectivo
        -LocalDate fechaInscripcion
        -Boolean activo
        -String motivoBaja
    }

    class Beca {
        -Integer id
        -String tipo
        -BigDecimal descuento
        -String descripcion
        -Set~BecaAlumno~ asignaciones
    }

    class BecaAlumno {
        -Integer id
        -Alumno alumno
        -Beca beca
        -String detalle
        -String motivoAutorizado
        -String nombreAutorizador
        -LocalDate fechaDesde
        -LocalDate fechaHasta
    }

    class Cuota {
        -Integer id
        -Inscripcion inscripcion
        -BecaAlumno becaAlumno
        -Integer mes
        -BigDecimal importeBase
        -BigDecimal porcentajeDescuento
        -BigDecimal importe
        -LocalDate vencimiento
        -String codigoPago
        -Boolean pagoCompleto
        -Set~Pago~ pagos
        +aplicarBeca(BecaAlumno) void
        +recalcularImporte() void
        +addPago(Pago) void
        +getTotalPagado() BigDecimal
        +getSaldoPendiente() BigDecimal
        +registrarNuevoPago(Pago) void
        +getMontoDescuento() BigDecimal
    }

    class Pago {
        -Integer id
        -Cuota cuota
        -LocalDate fecha
        -String formaPago
        -BigDecimal importe
    }

    EntityInterface <|.. Usuario
    EntityInterface <|.. Alumno
    EntityInterface <|.. AnioLectivo
    EntityInterface <|.. Curso
    EntityInterface <|.. CicloLectivo
    EntityInterface <|.. Inscripcion
    EntityInterface <|.. Beca
    EntityInterface <|.. BecaAlumno
    EntityInterface <|.. Cuota
    EntityInterface <|.. Pago

    Usuario "1" --> "1" Rol : rol
    Usuario "0..1" <-- "0..*" Alumno : usuario
    AnioLectivo "1" <-- "0..*" CicloLectivo : anioLectivo
    Curso "1" <-- "0..*" CicloLectivo : curso
    Alumno "1" o-- "0..*" Inscripcion : inscripciones
    CicloLectivo "1" o-- "0..*" Inscripcion : inscripciones
    Alumno "1" o-- "0..*" BecaAlumno : becasAsignadas
    Beca "1" o-- "0..*" BecaAlumno : asignaciones
    Inscripcion "1" <-- "0..*" Cuota : inscripcion
    BecaAlumno "0..1" <-- "0..*" Cuota : becaAlumno
    Cuota "1" *-- "0..*" Pago : pagos
```

---

## 6. Capa Transversal (`util` y `exceptions`)

```mermaid
classDiagram
    direction TB

    class JwtUtil {
        +generarToken(Usuario)$ String
        +validarToken(String)$ DecodedJWT
        +extraerUsuarioId(DecodedJWT)$ Integer
        +extraerRol(DecodedJWT)$ String
    }

    class PasswordUtil {
        +hash(String)$ String
        +verificar(String, String)$ boolean
    }

    class HttpErrorUtil {
        +escribirError(HttpServletResponse, int, String)$ void
        +escribirErrorInterno(HttpServletResponse, String, String)$ void
        +manejarExcepcion(HttpServletRequest, HttpServletResponse, Exception)$ void
    }

    class RuntimeException
    class AppException
    class AutenticacionException
    class RecursoNoEncontradoException
    class ReglaNegocioException

    RuntimeException <|-- AppException
    RuntimeException <|-- AutenticacionException
    RuntimeException <|-- RecursoNoEncontradoException
    RuntimeException <|-- ReglaNegocioException
    HttpErrorUtil ..> AppException : traduce a 500
    HttpErrorUtil ..> AutenticacionException : traduce a 401
    HttpErrorUtil ..> RecursoNoEncontradoException : traduce a 404
    HttpErrorUtil ..> ReglaNegocioException : traduce a 409
```
