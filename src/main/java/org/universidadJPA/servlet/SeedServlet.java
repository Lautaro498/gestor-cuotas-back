package org.universidadJPA.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.SeedController;
import org.universidadJPA.dto.SeedResponseDTO;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;

@WebServlet(urlPatterns = { "/seed", "/api/seed" })
public class SeedServlet extends HttpServlet {

    private final SeedController seedController;
    private final Gson gson;

    public SeedServlet() {
        this(new SeedController());
    }

    public SeedServlet(SeedController seedController) {
        this.seedController = seedController;
        this.gson = new GsonBuilder()
                .excludeFieldsWithoutExposeAnnotation()
                .create();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            SeedResponseDTO resultado = seedController.ejecutarSeed();
            int status = (resultado.getTotalCreados() > 0)
                    ? HttpServletResponse.SC_CREATED
                    : HttpServletResponse.SC_OK;

            resp.setStatus(status);
            resp.getWriter().print(gson.toJson(resultado));
        } catch (Exception e) {
            HttpErrorUtil.manejarExcepcion(req, resp, e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpErrorUtil.escribirError(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                "Use POST /seed (o POST /api/seed) para cargar los datos iniciales.");
    }
}
