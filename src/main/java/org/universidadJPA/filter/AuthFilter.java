package org.universidadJPA.filter;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.util.HttpErrorUtil;
import org.universidadJPA.util.JwtUtil;

import java.io.IOException;

/**
 * Filtro de autenticacion JWT para todas las rutas /api/*.
 * Registrado en WEB-INF/web.xml DESPUES de CorsFilter para garantizar
 * que las respuestas 401 incluyan cabeceras CORS validas para Angular.
 */
public class AuthFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(AuthFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        // Paso 1: Excepciones publicas (preflight CORS y endpoint de login)
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String contextPath = req.getContextPath();
        String requestUri = req.getRequestURI();
        String path = requestUri.substring(contextPath.length());

        if ("/api/auth/login".equals(path) || "/api/auth/login/".equals(path)
                || "/api/seed".equals(path) || "/api/seed/".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Paso 2: Extraccion del token Bearer
        String authHeader = req.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            escribirUnauthorized(req, resp, "Token requerido");
            return;
        }

        String token = authHeader.substring("Bearer ".length()).trim();
        if (token.isEmpty()) {
            escribirUnauthorized(req, resp, "Token requerido");
            return;
        }

        // Paso 3: Validacion de firma, emisor, expiracion y claims
        try {
            DecodedJWT jwt = JwtUtil.validarToken(token);
            Integer usuarioId = JwtUtil.extraerUsuarioId(jwt);
            String rolStr = JwtUtil.extraerRol(jwt);

            if (rolStr == null || rolStr.isBlank()) {
                escribirUnauthorized(req, resp, "Token invalido o incompleto");
                return;
            }

            Rol rol = Rol.valueOf(rolStr);

            // Paso 4: Propagacion de identidad verificada hacia los Servlets
            req.setAttribute("usuarioId", usuarioId);
            req.setAttribute("rol", rol);

            chain.doFilter(request, response);

        } catch (JWTVerificationException | IllegalArgumentException e) {
            escribirUnauthorized(req, resp, "Token invalido o expirado");
        }
    }

    private void escribirUnauthorized(HttpServletRequest req, HttpServletResponse resp, String mensaje) throws IOException {
        logger.warn("HTTP 401 [AuthFilter] {} {}: {}", req.getMethod(), req.getRequestURI(), mensaje);
        HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_UNAUTHORIZED, mensaje);
    }
}
