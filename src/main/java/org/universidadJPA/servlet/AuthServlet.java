package org.universidadJPA.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.UsuarioController;
import org.universidadJPA.dto.LoginDTO;
import org.universidadJPA.dto.LoginResponseDTO;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.util.JwtUtil;

import java.io.IOException;
import java.util.Map;

@WebServlet("/api/auth/login")
public class AuthServlet extends HttpServlet {

    private final UsuarioController usuarioController = new UsuarioController();
    private final Gson gson = new GsonBuilder()
            .excludeFieldsWithoutExposeAnnotation()
            .create();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            // 1. Leer credenciales del body
            LoginDTO loginReq = gson.fromJson(req.getReader(), LoginDTO.class);

            if (loginReq == null
                    || loginReq.getEmail() == null || loginReq.getEmail().isBlank()
                    || loginReq.getPassword() == null || loginReq.getPassword().isBlank()) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print(gson.toJson(Map.of("error", "Email y contraseña requeridos")));
                return;
            }

            // 2. Verificar usuario y contraseña con BCrypt
            Usuario usuarioFiltro = new Usuario();
            usuarioFiltro.setEmail(loginReq.getEmail().trim());

            Usuario usuario = usuarioController.autenticar(usuarioFiltro, loginReq.getPassword());

            // 3. Generar JWT y responder 200
            String token = JwtUtil.generarToken(usuario);
            LoginResponseDTO respuesta = new LoginResponseDTO(token, usuario.getEmail(), usuario.getRol());

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print(gson.toJson(respuesta));

        } catch (JsonSyntaxException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print(gson.toJson(Map.of("error", "Formato JSON inválido")));
        } catch (IllegalArgumentException e) {
            // Credenciales incorrectas o usuario inactivo
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().print(gson.toJson(Map.of("error", "Credenciales inválidas")));
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print(gson.toJson(Map.of("error", "Error interno al iniciar sesión")));
        }
    }
}