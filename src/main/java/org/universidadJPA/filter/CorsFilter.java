package org.universidadJPA.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.util.EnvConfig;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Filtro CORS registrado en WEB-INF/web.xml antes de AuthFilter.
 */
public class CorsFilter implements Filter {

    private static final Set<String> ORIGENES = construirOrigenesPermitidos();

    private static Set<String> construirOrigenesPermitidos() {
        Set<String> origenes = new LinkedHashSet<>();
        String frontendUrl = EnvConfig.get("FRONTEND_URL");
        if (frontendUrl != null) {
            for (String item : frontendUrl.split(",")) {
                String limpio = item.trim();
                if (!limpio.isEmpty()) {
                    origenes.add(limpio);
                }
            }
        }
        if (origenes.isEmpty()) {
            origenes.add("http://localhost:4200");
            origenes.add("http://127.0.0.1:4200");
        }
        return Set.copyOf(origenes);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String origin = req.getHeader("Origin");
        if (origin != null && ORIGENES.contains(origin)) {
            resp.setHeader("Access-Control-Allow-Origin", origin);
            resp.setHeader("Vary", "Origin");
            resp.setHeader("Access-Control-Allow-Credentials", "true");
        }

        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");

        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            resp.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        chain.doFilter(request, response);
    }
}