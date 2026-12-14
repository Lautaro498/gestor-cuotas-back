package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.BecaAlumnoController;
import org.universidadJPA.dto.BecaAlumnoResponseDTO;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.Rol;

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
    protected Rol[] getRolesLecturaGlobal() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Integer extraerDniPropietario(BecaAlumno entidad) {
        return (entidad != null && entidad.getAlumno() != null) ? entidad.getAlumno().getDni() : null;
    }

    @Override
    protected Object toResponse(BecaAlumno entidad) {
        return entidad != null ? new BecaAlumnoResponseDTO(entidad) : null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        String dniParam = req.getParameter("alumnoDni");

        // Escenario especifico: GET /api/becaalumno?alumnoDni=42150321[&page=1&size=20]
        if ((pathInfo == null || "/".equals(pathInfo)) && dniParam != null) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                if (dniParam.isBlank()) {
                    throw new IllegalArgumentException("Debe ingresar el DNI del alumno.");
                }

                Integer dni = Integer.parseInt(dniParam.trim());

                // Anti-IDOR: ALUMNO_PADRE solo puede ver becas de sus hijos vinculados
                //Si soy padre solo puedo buscar por URL los datos de beca de mi hijo.
                if (!verificarAccesoAAlumno(req, resp, dni)) {
                    return;
                }

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<?> pagina = controller.getBecasByAlumnoPaginado(alumnoFiltro, paginacion)
                            .map(this::toResponse);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    List<BecaAlumno> becas = controller.getBecasByAlumno(alumnoFiltro);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(toResponseList(becas)));
                }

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