package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.BecaAlumnoController;
import org.universidadJPA.dto.BecaAlumnoResponseDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;

import java.io.IOException;
import java.util.List;


@WebServlet("/api/becaalumno/*")
public class BecaAlumnoServlet extends ServletGenerico<BecaAlumno, BecaAlumnoController>{
    public BecaAlumnoServlet() {
        super(
                new BecaAlumnoController(),
                BecaAlumno.class
        );
    }

    @Override
    protected Object toResponse(BecaAlumno entidad) {
        return entidad != null ? new BecaAlumnoResponseDTO(entidad) : null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        String dniParam = req.getParameter("alumnoDni");

        // Escenario especifico: GET /api/becaalumno?alumnoDni=42150321
        if ((pathInfo == null || "/".equals(pathInfo)) && dniParam != null) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                if (dniParam.isBlank()) {
                    throw new IllegalArgumentException("Debe ingresar el DNI del alumno.");
                }

                Integer dni = Integer.parseInt(dniParam.trim());

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);

                List<BecaAlumno> becas = controller.getBecasByAlumno(alumnoFiltro);

                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(toResponseList(becas)));

            } catch (NumberFormatException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"El parametro alumnoDni debe ser un numero entero valido.\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }

        super.doGet(req, resp);
    }

}