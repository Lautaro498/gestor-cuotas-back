package org.universidadJPA.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.controller.DashboardController;
import org.universidadJPA.dto.DashboardResumenDTO;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;
import java.time.LocalDate;

@WebServlet("/api/dashboard/*")
public class DashboardServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(DashboardServlet.class);

    private final DashboardController dashboardController;
    private final Gson gson;

    public DashboardServlet() {
        this(new DashboardController());
    }

    public DashboardServlet(DashboardController dashboardController) {
        this.dashboardController = dashboardController;
        this.gson = new GsonBuilder()
                .excludeFieldsWithoutExposeAnnotation()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapterUtil())
                .create();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        if (!"/resumen".equals(pathInfo) && !"/resumen/".equals(pathInfo)) {
            HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_NOT_FOUND, "Ruta de dashboard no encontrada.");
            return;
        }

        Rol rol = (Rol) req.getAttribute("rol");
        if (rol != Rol.DIRECTOR && rol != Rol.SECRETARIO) {
            logger.warn("HTTP 403 [Forbidden] {} {} (usuarioId={}, rol={}): No tiene permisos para realizar esta accion",
                    req.getMethod(), req.getRequestURI(), req.getAttribute("usuarioId"), rol);
            HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_FORBIDDEN,
                    "No tiene permisos para realizar esta accion");
            return;
        }

        try {
            Integer mes = parseParamIntOpcional(req, "mes");
            Integer anio = parseParamIntOpcional(req, "anio");

            DashboardResumenDTO resumen = dashboardController.obtenerResumen(anio, mes);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print(gson.toJson(resumen));
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    private static Integer parseParamIntOpcional(HttpServletRequest req, String nombre) {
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
}
