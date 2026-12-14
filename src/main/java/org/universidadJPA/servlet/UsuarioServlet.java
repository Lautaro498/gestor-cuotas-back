package org.universidadJPA.servlet;

import com.google.gson.JsonSyntaxException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.UsuarioController;
import org.universidadJPA.dto.CrearUsuarioDTO;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.entities.Usuario;

import java.io.IOException;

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
                escribirForbidden(resp, "Solo un DIRECTOR puede crear cuentas de DIRECTOR o SECRETARIO");
                return;
            }

            Usuario nuevoUsuario = new Usuario();
            nuevoUsuario.setEmail(dto.getEmail());
            nuevoUsuario.setRol(dto.getRol());
            nuevoUsuario.setActivo(dto.getActivo() == null || dto.getActivo());

            Usuario guardado = controller.crearUsuario(nuevoUsuario, dto.getPassword());

            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.getWriter().print(gson.toJson(toResponse(guardado)));

        } catch (JsonSyntaxException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"Formato JSON invalido\"}");
        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error interno al crear usuario";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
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
                    escribirForbidden(resp, "Solo un DIRECTOR puede modificar cuentas de DIRECTOR o SECRETARIO");
                    return;
                }
                if (entidadModificada.getRol() != null && entidadModificada.getRol() != Rol.ALUMNO_PADRE) {
                    escribirForbidden(resp, "Solo un DIRECTOR puede asignar roles de DIRECTOR o SECRETARIO");
                    return;
                }
            }

            Usuario actualizado = controller.update(entidadModificada);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print(gson.toJson(toResponse(actualizado)));

        } catch (JsonSyntaxException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"Formato JSON invalido\"}");
        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error interno al actualizar usuario";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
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
                    escribirForbidden(resp, "Solo un DIRECTOR puede eliminar cuentas de DIRECTOR o SECRETARIO");
                    return;
                }
            }

            controller.delete(entidadABorrar);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print("{\"mensaje\": \"Registro eliminado exitosamente\"}");

        } catch (JsonSyntaxException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"Formato JSON invalido\"}");
        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error al eliminar usuario";
            resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
        }
    }
}
