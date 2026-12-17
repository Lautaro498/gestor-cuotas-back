package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.AlumnoController;
import org.universidadJPA.dto.AlumnoDetalleResponseDTO;
import org.universidadJPA.dto.AlumnoResponseDTO;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.VincularUsuarioAlumnoDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;
import java.util.List;

// Acepta parametros: q, apellido, page, size
@WebServlet("/api/alumnos/*")
public class AlumnoServlet extends ServletGenerico<Alumno, AlumnoController> {

    public AlumnoServlet() {
        super(new AlumnoController(), Alumno.class);
    }

    @Override
    protected Rol[] getRolesLecturaGlobal() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Integer extraerDniPropietario(Alumno entidad) {
        return (entidad != null) ? entidad.getDni() : null;
    }

    private boolean puedeVerVinculoUsuario(HttpServletRequest req) {
        Rol rol = getRol(req);
        return rol == Rol.DIRECTOR || rol == Rol.SECRETARIO;
    }

    // ==========================================
    // GET: mis-alumnos / {dni}/detalle / {dni} / Filter (q, apellido) / ALL
    // ==========================================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String pathInfo = req.getPathInfo();

        // ESCENARIO 0: GET /api/alumnos/mis-alumnos (usa usuarioId del request autenticado)
        if ("/mis-alumnos".equals(pathInfo) || "/mis-alumnos/".equals(pathInfo)) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                Integer usuarioId = getUsuarioId(req);
                if (usuarioId == null) {
                    HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Usuario no autenticado");
                    return;
                }

                Usuario usuarioFiltro = new Usuario();
                usuarioFiltro.setId(usuarioId);

                List<Alumno> misAlumnos = controller.getByUsuario(usuarioFiltro);
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(toResponseList(misAlumnos)));
            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        // ESCENARIO 1: GET /api/alumnos/{dni}/detalle (Legajo consolidado)
        if (pathInfo != null && (pathInfo.endsWith("/detalle") || pathInfo.endsWith("/detalle/"))) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                String normalizado = pathInfo.endsWith("/")
                        ? pathInfo.substring(0, pathInfo.length() - 1)
                        : pathInfo;
                String[] partes = normalizado.split("/");
                if (partes.length != 3 || !"detalle".equals(partes[2])) {
                    throw new IllegalArgumentException("Ruta invalida. Use GET /api/alumnos/{dni}/detalle");
                }

                int dni = Integer.parseInt(partes[1]);

                // Anti-IDOR antes de consultar existencia para evitar enumeracion de DNIs por ALUMNO_PADRE
                if (!verificarAccesoAAlumno(req, resp, dni)) {
                    return;
                }

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);

                AlumnoDetalleResponseDTO detalle = controller.getDetalleLegajo(alumnoFiltro, puedeVerVinculoUsuario(req));

                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(detalle));
            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        // ESCENARIO 2: GET /api/alumnos (con filtros opcionales ?q= y/o ?apellido=, compatibles con ?page=&size=)
        if (pathInfo == null || "/".equals(pathInfo)) {
            String q = req.getParameter("q");
            String apellido = req.getParameter("apellido");
            boolean tieneQ = q != null && !q.isBlank();
            boolean tieneApellido = apellido != null && !apellido.isBlank();

            if (tieneQ || tieneApellido) {
                if (!requerirRoles(req, resp, getRolesLecturaGlobal())) {
                    return;
                }

                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");

                try {
                    PageRequest paginacion = extraerPaginacion(req);
                    if (paginacion != null) {
                        PaginaDTO<?> pagina = controller.findByFiltrosPaginado(q, apellido, paginacion)
                                .map(this::toResponse);
                        resp.setStatus(HttpServletResponse.SC_OK);
                        resp.getWriter().print(gson.toJson(pagina));
                    } else {
                        List<Alumno> alumnosEncontrados = controller.findByFiltros(q, apellido);
                        resp.setStatus(HttpServletResponse.SC_OK);
                        resp.getWriter().print(gson.toJson(toResponseList(alumnosEncontrados)));
                    }
                } catch (Exception e) {
                    HttpErrorUtil.manejarExcepcion(req, resp, e);
                }
                return;
            }

            // Sin filtros de texto -> GET ALL estandar (DIRECTOR/SECRETARIO, sin objeto Usuario)
            super.doGet(req, resp);
            return;
        }

        // ESCENARIO 3: GET /api/alumnos/{dni} (con usuarioId y usuarioEmail opcionales para DIRECTOR/SECRETARIO)
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            String normalizado = pathInfo.endsWith("/")
                    ? pathInfo.substring(0, pathInfo.length() - 1)
                    : pathInfo;
            String idString = normalizado.substring(1);
            if (idString.contains("/")) {
                throw new IllegalArgumentException("Ruta invalida. Use GET /api/alumnos/{dni} o GET /api/alumnos/{dni}/detalle");
            }

            int dni = Integer.parseInt(idString);

            if (!verificarAccesoAAlumno(req, resp, dni)) {
                return;
            }

            Alumno alumnoFiltro = new Alumno();
            alumnoFiltro.setDni(dni);

            Alumno encontrado = controller.findOneConUsuario(alumnoFiltro);
            if (encontrado == null) {
                throw new RecursoNoEncontradoException("Registro no encontrado");
            }

            AlumnoResponseDTO respuesta = new AlumnoResponseDTO(encontrado, puedeVerVinculoUsuario(req));
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print(gson.toJson(respuesta));
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    // ==========================================
    // PUT: Vincular/desvincular usuario o actualizar alumno
    // ==========================================
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();

        // Escenario específico: PUT /api/alumnos/{dni}/usuario
        if (pathInfo != null && pathInfo.endsWith("/usuario")) {
            if (!requerirRoles(req, resp, getRolesEscritura())) {
                return;
            }

            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                // pathInfo esperado: "/{dni}/usuario"
                String[] partes = pathInfo.split("/");
                if (partes.length != 3 || !"usuario".equals(partes[2])) {
                    throw new IllegalArgumentException("Ruta invalida. Use PUT /api/alumnos/{dni}/usuario");
                }

                int dni = Integer.parseInt(partes[1]);
                VincularUsuarioAlumnoDTO dto = gson.fromJson(req.getReader(), VincularUsuarioAlumnoDTO.class);
                if (dto == null) {
                    throw new IllegalArgumentException("Debe enviar un cuerpo JSON valido (ej: {\"usuarioId\": 1} o {\"usuarioId\": null}).");
                }

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);

                Usuario usuarioFiltro = null;
                if (dto.getUsuarioId() != null) {
                    usuarioFiltro = new Usuario();
                    usuarioFiltro.setId(dto.getUsuarioId());
                }

                Alumno actualizado = controller.asignarUsuario(alumnoFiltro, usuarioFiltro);

                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(toResponse(actualizado)));

            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        super.doPut(req, resp);
    }
}
