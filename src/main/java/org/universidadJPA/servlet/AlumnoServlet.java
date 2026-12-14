package org.universidadJPA.servlet;

import com.google.gson.JsonSyntaxException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.AlumnoController;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.VincularUsuarioAlumnoDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.entities.Usuario;

import java.io.IOException;
import java.util.List;


//Acepta parametros: apellido

// Mapeamos la ruta que atrapa a este Servlet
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

    // ==========================================
    // GET: ALL / ONE / Filter / mis-alumnos
    // ==========================================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String pathInfo = req.getPathInfo();
        String apellido = req.getParameter("apellido");

        // ESCENARIO 0: GET /api/alumnos/mis-alumnos (usa usuarioId del request autenticado)
        if ("/mis-alumnos".equals(pathInfo)) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                Integer usuarioId = getUsuarioId(req);
                if (usuarioId == null) {
                    resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    resp.getWriter().print("{\"error\": \"Usuario no autenticado\"}");
                    return;
                }

                Usuario usuarioFiltro = new Usuario();
                usuarioFiltro.setId(usuarioId);

                List<Alumno> misAlumnos = controller.getByUsuario(usuarioFiltro);
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(toResponseList(misAlumnos)));
            } catch (IllegalArgumentException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error interno del servidor";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }

        try {
            // ESCENARIO 1: GET BY APELLIDO (/api/alumnos?apellido=pepito[&page=1&size=20])
            if ((pathInfo == null || "/".equals(pathInfo)) && apellido != null && !apellido.trim().isEmpty()) {
                if (!requerirRoles(req, resp, getRolesLecturaGlobal())) {
                    //Si no esta autorizado para listar todos los alumnos por apellido retorna.
                    return;
                }

                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setApellido(apellido);

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<?> pagina = controller.getByApellidoPaginado(alumnoFiltro, paginacion)
                            .map(this::toResponse);
                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    List<Alumno> alumnosEncontrados = controller.getByApellido(alumnoFiltro);
                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(toResponseList(alumnosEncontrados)));
                }

                return;
            }

        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            return;
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error interno del servidor";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            return;
        }

        // ESCENARIOS 2 y 3: GET ALL (DIRECTOR/SECRETARIO) y GET ONE (Anti-IDOR)
        // Genericamente solo autoriza a los definidos como globales. En este caso director/secretario.
        // Ya el Alumno_Padre debería haber resuelto su consulta.
        super.doGet(req, resp);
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

            } catch (NumberFormatException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"El DNI indicado en la ruta debe ser un numero entero valido.\"}");
            } catch (JsonSyntaxException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"Formato JSON invalido.\"}");
            } catch (IllegalArgumentException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error interno al vincular usuario";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }

        super.doPut(req, resp);
    }
}