package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.UsuarioController;
import org.universidadJPA.dto.AlumnoResumenDTO;
import org.universidadJPA.dto.CrearUsuarioDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;
import java.util.List;

@WebServlet("/api/usuarios/*")
public class UsuarioServlet extends ServletGenerico<Usuario, UsuarioController> {

    public UsuarioServlet() {
        super(new UsuarioController(), Usuario.class);
    }

    @Override
    protected Rol[] getRolesLecturaGlobal() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Rol[] getRolesLecturaIndividual() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();

        // GET /api/usuarios/{id}/alumnos -> solo DIRECTOR o SECRETARIO
        if (pathInfo != null && (pathInfo.endsWith("/alumnos") || pathInfo.endsWith("/alumnos/"))) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            if (!requerirRoles(req, resp, Rol.DIRECTOR, Rol.SECRETARIO)) {
                return;
            }

            try {
                String normalizado = pathInfo.endsWith("/")
                        ? pathInfo.substring(0, pathInfo.length() - 1)
                        : pathInfo;
                String[] partes = normalizado.split("/");
                if (partes.length != 3 || !"alumnos".equals(partes[2])) {
                    throw new IllegalArgumentException("Ruta invalida. Use GET /api/usuarios/{id}/alumnos");
                }

                int usuarioId = Integer.parseInt(partes[1]);
                Usuario usuarioFiltro = new Usuario();
                usuarioFiltro.setId(usuarioId);

                List<Alumno> alumnos = controller.getAlumnosVinculados(usuarioFiltro);
                List<AlumnoResumenDTO> respuesta = alumnos.stream()
                        .map(AlumnoResumenDTO::new)
                        .toList();

                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(respuesta));
            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        super.doGet(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        if (!requerirRoles(req, resp, getRolesEscritura())) {
            return;
        }

        try {
            CrearUsuarioDTO dto = gson.fromJson(req.getReader(), CrearUsuarioDTO.class);
            if (dto == null) {
                throw new IllegalArgumentException("El cuerpo de la solicitud no puede estar vacio.");
            }

            // Regla jerarquica: SECRETARIO solo puede crear cuentas ALUMNO_PADRE
            if (getRol(req) == Rol.SECRETARIO && dto.getRol() != Rol.ALUMNO_PADRE) {
                escribirForbidden(req, resp, "Solo un DIRECTOR puede crear cuentas de DIRECTOR o SECRETARIO");
                return;
            }

            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setEmail(dto.getEmail());
            nuevoUsuario.setRol(dto.getRol());
            nuevoUsuario.setActivo(dto.getActivo() == null || dto.getActivo());

            Usuario guardado = controller.crearUsuario(nuevoUsuario, dto.getPassword());

            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().print(gson.toJson(toResponse(guardado)));

        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        if (!requerirRoles(req, resp, getRolesEscritura())) {
            return;
        }

        try {
            Usuario entidadModificada = gson.fromJson(req.getReader(), Usuario.class);
            if (entidadModificada == null || entidadModificada.getId() == null) {
                throw new IllegalArgumentException("Debe indicar el ID del usuario a actualizar.");
            }

            if (getRol(req) == Rol.SECRETARIO) {
                Usuario existente = controller.findOne(entidadModificada);
                if (existente != null && existente.getRol() != Rol.ALUMNO_PADRE) {
                    escribirForbidden(req, resp, "Solo un DIRECTOR puede modificar cuentas de DIRECTOR o SECRETARIO");
                    return;
                }
                if (entidadModificada.getRol() != null && entidadModificada.getRol() != Rol.ALUMNO_PADRE) {
                    escribirForbidden(req, resp, "Solo un DIRECTOR puede asignar roles de DIRECTOR o SECRETARIO");
                    return;
                }
            }

            Usuario actualizado = controller.update(entidadModificada);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print(gson.toJson(toResponse(actualizado)));

        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        if (!requerirRoles(req, resp, getRolesEscritura())) {
            return;
        }

        try {
            Usuario entidadABorrar = gson.fromJson(req.getReader(), Usuario.class);
            if (entidadABorrar == null || entidadABorrar.getId() == null) {
                throw new IllegalArgumentException("Debe indicar el ID del usuario a eliminar.");
            }

            if (getRol(req) == Rol.SECRETARIO) {
                Usuario existente = controller.findOne(entidadABorrar);
                if (existente != null && existente.getRol() != Rol.ALUMNO_PADRE) {
                    escribirForbidden(req, resp, "Solo un DIRECTOR puede eliminar cuentas de DIRECTOR o SECRETARIO");
                    return;
                }
            }

            controller.delete(entidadABorrar);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print("{\"mensaje\": \"Registro eliminado exitosamente\"}");

        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }
}
