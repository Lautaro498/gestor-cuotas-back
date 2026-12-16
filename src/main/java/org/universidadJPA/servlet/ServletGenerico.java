package org.universidadJPA.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.controller.AlumnoController;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.EntityInterface;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;

// T = Entidad (Ej. Alumno) | C = Controller Específico
public abstract class ServletGenerico<T extends EntityInterface, C extends ControllerGenerico<T, ?>> extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(ServletGenerico.class);
    private static final AlumnoController alumnoController = new AlumnoController();

    protected C controller;
    protected Gson gson;
    private final Class<T> claseEntidad; // Para que Gson sepa a qué clase convertir el JSON entrante

    // El hijo nos pasará su Controller específico y su clase
    public ServletGenerico(C controller, Class<T> claseEntidad) {
        this.controller = controller;
        this.claseEntidad = claseEntidad;
        this.gson = new GsonBuilder()
                .excludeFieldsWithoutExposeAnnotation()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapterUtil())
                .create();
    }

    // ==========================================
    // SEGURIDAD: HELPERS DE ROLES (RBAC) Y ANTI-IDOR
    // ==========================================
    protected Integer getUsuarioId(HttpServletRequest req) {
        return (Integer) req.getAttribute("usuarioId");
    }

    protected Rol getRol(HttpServletRequest req) {
        return (Rol) req.getAttribute("rol");
    }

    /*
     * Codigo en desuso: reemplazado por la sobrecarga escribirForbidden(HttpServletRequest, HttpServletResponse, String)
     * para poder registrar en el log de auditoria el metodo HTTP, la URI, el usuarioId y el rol autenticado.
     *
     * protected void escribirForbidden(HttpServletResponse resp, String mensaje) throws IOException {
     *     escribirForbidden(null, resp, mensaje);
     * }
     */

    protected void escribirForbidden(HttpServletRequest req, HttpServletResponse resp, String mensaje) throws IOException {
        String limpio = (mensaje != null && !mensaje.isBlank()) ? mensaje : "Acceso denegado";
        if (req != null) {
            logger.warn("HTTP 403 [Forbidden] {} {} (usuarioId={}, rol={}): {}",
                    req.getMethod(), req.getRequestURI(), getUsuarioId(req), getRol(req), limpio);
        } else {
            logger.warn("HTTP 403 [Forbidden]: {}", limpio);
        }
        HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_FORBIDDEN, limpio);
    }

    //TODO: Esta practico que se implemente asi, pero no representa como yo lo haría. Por costumbre hubiese definido un arreglo de roles.

    /**
     * Verifica el rol de la request ya autenticado. Si el rol esta entre los permitidos devuelve true, sino false.
     * @param req - Request con rol autenticado
     * @param resp - Response para escribir en caso de error al autorizar
     * @param permitidos - Listado separado por comas de roles permitidos
     * @return boolean - True si esta autorizado, false caso contrario.
     * @throws IOException si falla la escritura de la respuesta 403
     */
    // Nota: Es seguro ignorar el warning "always inverted": se mantiene el nombre positivo
    // (requerirRoles devuelve true si esta autorizado) por claridad semantica en las guardas de seguridad.
    protected boolean requerirRoles(HttpServletRequest req, HttpServletResponse resp, Rol... permitidos) throws IOException {
        Rol rolActual = getRol(req);
        if (rolActual != null && permitidos != null) {
            for (Rol permitido : permitidos) {
                if (rolActual == permitido) {
                    return true;
                }
            }
        }
        escribirForbidden(req, resp, "No tiene permisos para realizar esta accion");
        return false;
    }

    /**
     * Devuelve true si el ROL es Director o Secretario. Si el rol es AlumnoPadre, verifica que el usuario este relacionado con el alumno con DNI
     * pasado por parametros. Si no lo cumple devuelve false.
     * @param req - Request con credenciales y rol verificados
     * @param resp - Para la salida en caso de acceso denegado
     * @param dni - DNI de la Request.
     * @return boolean
     * @throws IOException si falla la escritura de la respuesta 403
     */
    // Nota: Es seguro ignorar el warning "always inverted": se mantiene el nombre positivo
    // (verificarAccesoAAlumno devuelve true si el acceso es valido) por claridad semantica en los servlets.
    protected boolean verificarAccesoAAlumno(HttpServletRequest req, HttpServletResponse resp, Integer dni) throws IOException {
        Rol rolActual = getRol(req);
        if (rolActual == Rol.DIRECTOR || rolActual == Rol.SECRETARIO) {
            return true;
        }
        if (rolActual == Rol.ALUMNO_PADRE) {
            Integer usuarioId = getUsuarioId(req);
            if (usuarioId != null && dni != null) {
                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);
                Usuario usuarioFiltro = new Usuario();
                usuarioFiltro.setId(usuarioId);
                if (alumnoController.perteneceAUsuario(alumnoFiltro, usuarioFiltro)) {
                    return true;
                }
            }
        }
        escribirForbidden(req, resp, "No tiene permisos para acceder a la informacion de este alumno");
        return false;
    }

    // ==========================================
    // HOOKS DE AUTORIZACION (Sobrescribibles por cada Servlet)
    // ==========================================
    /** Roles permitidos para GET global (/api/recurso). Null = cualquier usuario autenticado. */
    protected Rol[] getRolesLecturaGlobal() {
        return null;
    }

    /** Roles permitidos para GET individual (/api/recurso/{id}). Null = cualquier usuario autenticado. */
    protected Rol[] getRolesLecturaIndividual() {
        return null;
    }

    /** Roles permitidos para POST/PUT/DELETE genericos. Por defecto solo DIRECTOR. */
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR };
    }

    /** Si el recurso pertenece a un alumno, devuelve su DNI para aplicar Anti-IDOR en GET /{id}. */
    protected Integer extraerDniPropietario(T entidad) {
        return null;
    }

    // ==========================================
    // HOOKS DE SERIALIZACIÓN DE SALIDA (Por defecto devuelven la entidad directa)
    // ==========================================
    protected Object toResponse(T entidad) {
        return entidad;
    }

    protected List<?> toResponseList(List<T> entidades) {
        if (entidades == null) {
            return Collections.emptyList();
        }
        return entidades.stream()
                .map(this::toResponse)
                .toList();
    }

    // Helpers reutilizables en ServletGenerico.java (te sirven tambien en servlets con filtros)
    protected boolean tienePaginacion(HttpServletRequest req) {
        return req.getParameter("page") != null || req.getParameter("size") != null;
    }

    protected int parseParamInt(HttpServletRequest req, String nombre, int valorPorDefecto) {
        String valor = req.getParameter(nombre);
        if (valor == null || valor.isBlank()) {
            return valorPorDefecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El parametro '" + nombre + "' debe ser un numero entero valido.");
        }
    }

    protected PageRequest extraerPaginacion(HttpServletRequest req) {
        if (req.getParameter("page") == null && req.getParameter("size") == null) {
            return null;
        }
        int page = parseParamInt(req, "page", PageRequest.DEFAULT_PAGE);
        int size = parseParamInt(req, "size", PageRequest.DEFAULT_SIZE);
        return new PageRequest(page, size);
    }

    protected Integer parseParamIntOpcional(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El parametro '" + nombre + "' no puede estar vacio.");
        }
        try {
            return Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El parametro '" + nombre + "' debe ser un numero entero valido.");
        }
    }

    protected Boolean parseParamBooleanOpcional(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim().toLowerCase();
        if ("true".equals(limpio)) {
            return Boolean.TRUE;
        }
        if ("false".equals(limpio)) {
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException("El parametro '" + nombre + "' debe ser 'true' o 'false'.");
    }

    protected LocalDate parseParamLocalDateOpcional(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El parametro '" + nombre + "' no puede estar vacio. Use formato YYYY-MM-DD.");
        }
        try {
            return LocalDate.parse(limpio, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "El parametro '" + nombre + "' tiene formato de fecha invalido ('" + limpio + "'). Use YYYY-MM-DD."
            );
        }
    }


    // ==========================================
    // GET: Diferenciar ALL de ONE
    // ==========================================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo(); // Extrae lo que sigue de /api/alumnos

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                // ESCENARIO 1: GET ALL (/api/alumnos)
                Rol[] rolesGlobales = getRolesLecturaGlobal();
                if (rolesGlobales != null && !requerirRoles(req, resp, rolesGlobales)) {
                    return;
                }

                if (tienePaginacion(req)) {
                    int page = parseParamInt(req, "page", PageRequest.DEFAULT_PAGE);
                    int size = parseParamInt(req, "size", PageRequest.DEFAULT_SIZE);
                    PaginaDTO<?> pagina = controller.getAllPaginado(page, size).map(this::toResponse);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    resp.getWriter().print(gson.toJson(toResponseList(controller.getAll())));
                }
            } else {
                // ESCENARIO 2: GET ONE (/api/alumnos/123)
                Rol[] rolesIndividuales = getRolesLecturaIndividual();
                if (rolesIndividuales != null && !requerirRoles(req, resp, rolesIndividuales)) {
                    return;
                }

                // pathInfo trae "/123", el substring(1) quita la barra para que quede "123"
                String idString = pathInfo.substring(1);

                // 1. Instanciamos un objeto vacío de la Entidad (Equivale a hacer "new Alumno()")
                T entidadFiltro = claseEntidad.getDeclaredConstructor().newInstance();

                // 2. Usamos el poder de tu Interfaz para setearle el ID sin saber qué tabla es
                entidadFiltro.setId(Integer.parseInt(idString));

                T encontrado = controller.findOne(entidadFiltro);

                if (encontrado == null) {
                    throw new RecursoNoEncontradoException("Registro no encontrado");
                }

                Integer dniPropietario = extraerDniPropietario(encontrado);
                if (dniPropietario != null && !verificarAccesoAAlumno(req, resp, dniPropietario)) {
                    return;
                }
                resp.getWriter().print(gson.toJson(toResponse(encontrado)));
            }
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    // ==========================================
    // POST (Crea un nuevo registro)
    // ==========================================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Rol[] rolesEscritura = getRolesEscritura();
        if (rolesEscritura != null && !requerirRoles(req, resp, rolesEscritura)) {
            return;
        }

        try {
            // 1. Gson lee el JSON y fabrica el objeto del tipo T (Ej. Alumno)
            T nuevo = gson.fromJson(req.getReader(), claseEntidad);

            // 2. Se lo pasamos al controller (Que aplicará sus validaciones antes de guardar)
            T guardado = controller.add(nuevo);

            resp.setStatus(HttpServletResponse.SC_CREATED); // 201 Created
            resp.getWriter().print(gson.toJson(toResponse(guardado)));
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    // ==========================================
    // PUT: Actualizar registro
    // ==========================================
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Rol[] rolesEscritura = getRolesEscritura();
        if (rolesEscritura != null && !requerirRoles(req, resp, rolesEscritura)) {
            return;
        }

        try {
            // Leemos el JSON entrante con los datos modificados
            T entidadModificada = gson.fromJson(req.getReader(), claseEntidad);

            // Lo enviamos al Controller
            T actualizado = controller.update(entidadModificada);

            resp.setStatus(HttpServletResponse.SC_OK); // 200 OK
            resp.getWriter().print(gson.toJson(toResponse(actualizado)));
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }


    // ==========================================
    // DELETE: Borrar registro
    // ==========================================
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Rol[] rolesEscritura = getRolesEscritura();
        if (rolesEscritura != null && !requerirRoles(req, resp, rolesEscritura)) {
            return;
        }

        try {
            // Como tu delete(T entidad) espera un objeto, el cliente web debe enviar un JSON
            // en el body con al menos el ID, ej: {"dni": 123}
            T entidadABorrar = gson.fromJson(req.getReader(), claseEntidad);

            controller.delete(entidadABorrar);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print("{\"mensaje\": \"Registro eliminado exitosamente\"}");
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }
}