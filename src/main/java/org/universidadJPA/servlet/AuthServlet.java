package org.universidadJPA.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.controller.UsuarioController;
import org.universidadJPA.dto.LoginDTO;
import org.universidadJPA.dto.LoginResponseDTO;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.exceptions.AutenticacionException;
import org.universidadJPA.util.HttpErrorUtil;
import org.universidadJPA.util.JwtUtil;

import java.io.IOException;

@WebServlet("/api/auth/login")
public class AuthServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(AuthServlet.class);

    private final UsuarioController usuarioController = new UsuarioController();
    private final Gson gson = new GsonBuilder()
            .excludeFieldsWithoutExposeAnnotation()
            .create();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String emailIntentado = "<desconocido>";

        try {
            // 1. Leer credenciales del body
            LoginDTO loginReq = gson.fromJson(req.getReader(), LoginDTO.class);

            if (loginReq == null
                    || loginReq.getEmail() == null || loginReq.getEmail().isBlank()
                    || loginReq.getPassword() == null || loginReq.getPassword().isBlank()) {
                throw new IllegalArgumentException("Email y contraseña requeridos");
            }

            emailIntentado = loginReq.getEmail().trim().toLowerCase();

            // 2. Verificar usuario y contraseña con BCrypt
            Usuario usuarioFiltro = new Usuario();
            usuarioFiltro.setEmail(emailIntentado);

            Usuario usuario = usuarioController.autenticar(usuarioFiltro, loginReq.getPassword());

            // 3. Generar JWT y responder 200
            String token = JwtUtil.generarToken(usuario);
            LoginResponseDTO respuesta = new LoginResponseDTO(token, usuario.getEmail(), usuario.getRol());

            logger.info("LOGIN OK email={} rol={}", usuario.getEmail(), usuario.getRol());

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print(gson.toJson(respuesta));

        } catch (AutenticacionException e) {
            logger.warn("LOGIN FAIL email={} motivo={}", emailIntentado, e.getMessage());
            HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_UNAUTHORIZED, e.getMessage());
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }
}