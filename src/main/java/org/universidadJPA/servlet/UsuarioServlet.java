package org.universidadJPA.servlet;

import com.google.gson.JsonSyntaxException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.UsuarioController;
import org.universidadJPA.dto.CrearUsuarioDTO;
import org.universidadJPA.entities.Usuario;

import java.io.IOException;

@WebServlet("/api/usuarios/*")
public class UsuarioServlet extends ServletGenerico<Usuario, UsuarioController> {

    public UsuarioServlet() {
        super(new UsuarioController(), Usuario.class);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            CrearUsuarioDTO dto = gson.fromJson(req.getReader(), CrearUsuarioDTO.class);
            if (dto == null) {
                throw new IllegalArgumentException("El cuerpo de la solicitud no puede estar vacio.");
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
}
