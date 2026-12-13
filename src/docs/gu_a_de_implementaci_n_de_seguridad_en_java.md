# Guía de Implementación de Seguridad en Java — UniversidadJPA

Esta guía detalla el orden recomendado para implementar autenticación con **JWT**, control de roles (**RBAC**) y validación de propiedad (**Anti-IDOR**) de adentro hacia afuera en **6 fases incrementales**, compilando y probando en cada paso antes de activar el bloqueo global del filtro.

---

## Fase 1: Dependencias y secreto (`pom.xml`)

Sumar dos librerías livianas al proyecto (sin Spring Security):

* **Hashing de contraseñas:** `org.mindrot:jbcrypt` (una sola clase, cero configuración).
* **Firma y validación de JWT:** `com.auth0:java-jwt` (API directa para firmar y verificar tokens).
* **Clave secreta del JWT:** Leerla desde una variable de entorno (`System.getenv("JWT_SECRET")`) con un valor por defecto largo únicamente para desarrollo local, evitando dejar claves productivas hardcodeadas en el repositorio.

---

## Fase 2: Modelo de datos y DAOs

Dejar lista la estructura de base de datos y las consultas mínimas antes de modificar Servlets:

1. **Enum `Rol`:** Crear `org.universidadJPA.entities.Rol` con los valores `DIRECTOR`, `SECRETARIO` y `ALUMNO_PADRE`.
2. **Entidad `Usuario`:**
   * Atributos: `id` (`@Id`), `email` (`unique = true`), `passwordHash` (**sin `@Expose`**), `rol` (`@Enumerated(EnumType.STRING)`) y `activo` (`boolean`).
   * Si `persistence.xml` declara entidades explícitamente con `<class>`, registrar `Usuario`.
3. **Relación en `Alumno`:**
   * Agregar `@ManyToOne @JoinColumn(name = "usuario_id")` apuntando a `Usuario`, **nullable** y **sin `@Expose`** para no filtrar datos de acceso al serializar alumnos.
4. **Nuevas consultas en DAOs:**
   * En `DataUsuario` (extiende `DataGenerico<Usuario>`): `findByEmail(String email)`.
   * En `DataAlumno`:
     * `getByUsuarioId(Integer usuarioId)` para listar los hijos asociados a una cuenta familiar.
     * `perteneceAUsuario(Integer dni, Integer usuarioId)` retornando `boolean` mediante `SELECT COUNT(a)` para validar propiedad sin hidratar la entidad `Usuario` completa.
5. **Usuario semilla inicial:** Insertar al menos un `DIRECTOR` de prueba en PostgreSQL (con su contraseña hasheada con BCrypt) para poder ejecutar el primer login.

---

## Fase 3: Utilidades de criptografía (`util/`)

Aislar toda la lógica criptográfica en dos clases estáticas:

* **`PasswordUtil`:**
  * `hash(String textoPlano)` → genera el hash BCrypt con *salt* automático.
  * `verificar(String textoPlano, String hashGuardado)` → devuelve `boolean`.
* **`JwtUtil`:**
  * `generarToken(Usuario u)` → firma un JWT con `subject = usuario.getId()`, claim `rol = usuario.getRol().name()` y expiración (ej. 8 a 12 horas).
  * `validarYObtenerClaims(String token)` → verifica firma y vencimiento; si es válido retorna los claims decodificados y si falla lanza una excepción que captura `AuthFilter`.

---

## Fase 4: Login y gestión de usuarios (antes de activar el filtro)

Implementar y probar los endpoints de identidad antes de cerrar la API:

* **`AuthServlet` (`/api/auth/*`):** Hereda directamente de `HttpServlet` (no usa `ServletGenerico`). Expone `POST /api/auth/login`:
  1. Lee un `LoginRequestDTO` (`email`, `password`).
  2. Delega en `UsuarioController.autenticar(email, password)`: busca por email, valida `activo == true` y verifica con `PasswordUtil.verificar(...)`. Ante cualquier falla responde un mensaje genérico (*"Credenciales inválidas"*).
  3. Devuelve un `LoginResponseDTO` con `token`, `email` y `rol`.
* **`UsuarioServlet` (`/api/usuarios/*`):** Permite a `DIRECTOR` o `SECRETARIO` dar de alta cuentas nuevas. En `UsuarioController.add(...)` se hashea la contraseña con `PasswordUtil.hash(...)` antes de persistir y se valida unicidad de email.
* **Asociación y consulta familiar en `AlumnoServlet`:**
  * Endpoint para vincular/desvincular cuenta (`PUT /api/alumnos/{dni}/usuario` recibiendo `{ "usuarioId": 5 }` o `null`).
  * `GET /api/alumnos/mis-alumnos`: toma el `usuarioId` desde el request autenticado (no desde la URL) y devuelve los alumnos asociados a esa cuenta.

---

## Fase 5: `AuthFilter` y orden de filtros en `web.xml`

Una vez validado `POST /api/auth/login`, colocar la aduana delante de toda la API:

1. **Implementar `AuthFilter`** (`jakarta.servlet.Filter`) con 4 pasos secuenciales en `doFilter`:
   * **Paso 1 (Excepciones):** Si el verbo es `OPTIONS` o la ruta es `/api/auth/login`, ejecutar `chain.doFilter(req, resp)` y retornar.
   * **Paso 2 (Extracción):** Leer la cabecera `Authorization`. Si falta o no comienza con `"Bearer "`, responder `401 Unauthorized` con `{"error": "Token requerido"}` y retornar.
   * **Paso 3 (Validación):** Validar el token con `JwtUtil`. Si está vencido o adulterado, responder `401 Unauthorized` en JSON y retornar.
   * **Paso 4 (Propagación):** Guardar la identidad verificada en el `HttpServletRequest` y continuar la cadena:
     ```java
     req.setAttribute("usuarioId", usuarioId);
     req.setAttribute("rol", Rol.valueOf(rolString));
     ```
2. **Fijar orden en `WEB-INF/web.xml`:**
   * Quitar `@WebFilter` de `CorsFilter` y `AuthFilter` para evitar doble registro.
   * Declarar ambos filtros mapeados a `/api/*` en `web.xml` colocando **`CorsFilter` primero y `AuthFilter` segundo**, garantizando que las respuestas `401` incluyan cabeceras CORS válidas para Angular.

---

## Fase 6: Control de roles y Anti-IDOR en los Servlets

Centralizar las validaciones en **3 helpers `protected` en `ServletGenerico`**:

| Helper en `ServletGenerico` | Responsabilidad |
| :--- | :--- |
| `getUsuarioId(req)` / `getRol(req)` | Leen los atributos inyectados por `AuthFilter`. |
| `requerirRoles(req, resp, Rol... permitidos)` | Verifica si el rol actual está habilitado; si no, escribe `403 Forbidden` en JSON y devuelve `false` para cortar con `return;`. |
| `verificarAccesoAAlumno(req, resp, Integer dni)` | Si el rol no es `ALUMNO_PADRE`, devuelve `true`. Si es `ALUMNO_PADRE`, consulta `perteneceAUsuario(dni, usuarioId)`; si da `false`, escribe `403 Forbidden` y devuelve `false`. |

### Aplicación por recurso

* **Operaciones de escritura (`POST`, `PUT`, `DELETE`):**
  * `CursoServlet`, `CicloLectivoServlet`, `AnioLectivoServlet`, `BecaServlet` → `if (!requerirRoles(req, resp, Rol.DIRECTOR)) return;`
  * `BecaAlumnoServlet` (`POST` / `PUT`) → `if (!requerirRoles(req, resp, Rol.DIRECTOR, Rol.SECRETARIO)) return;`
  * `AlumnoServlet`, `InscripcionServlet`, `CuotaServlet`, `PagoServlet` (`POST` / `PUT`) → `if (!requerirRoles(req, resp, Rol.SECRETARIO)) return;`
* **Operaciones de lectura (`GET`) con Anti-IDOR:**
  * En listados globales (`GET /api/alumnos`, `GET /api/cuotas` sin filtro, `GET /api/pagos` sin filtro): restringir con `requerirRoles(..., Rol.DIRECTOR, Rol.SECRETARIO)`.
  * En consultas de un alumno específico (`GET /api/alumnos/{dni}/deuda`, `GET /api/cuotas?alumnoDni=X`, `GET /api/becaalumno/actual?alumnoDni=X`, `GET /api/pagos?cuotaId=X`): validar con `verificarAccesoAAlumno(req, resp, dni)`. *(En `pagos?cuotaId=X`, obtener el DNI desde la cuota recuperada antes de serializar).*

---

## Checklist de Pruebas Finales (`.http`)

Validar estos 6 escenarios en orden al finalizar la Fase 6:

1. `GET /api/cursos` **sin token** → `401 Unauthorized`.
2. `POST /api/auth/login` con el `DIRECTOR` semilla → `200 OK` + `token`.
3. `POST /api/cursos` con token de `SECRETARIO` → `403 Forbidden`.
4. `POST /api/becas` con token de `DIRECTOR` (`201`) y `POST /api/becaalumno` con token de `SECRETARIO` (`201`).
5. `GET /api/alumnos/mis-alumnos` con token de `ALUMNO_PADRE` → devuelve solo sus hijos asociados.
6. `GET /api/alumnos/{dniAjeno}/deuda` con token de `ALUMNO_PADRE` → `403 Forbidden`.