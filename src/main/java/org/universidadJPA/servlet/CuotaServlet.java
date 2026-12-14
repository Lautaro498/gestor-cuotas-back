package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.dto.CuotaResponseDTO;
import org.universidadJPA.dto.GenerarCuotasDTO;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/cuotas/*")
public class CuotaServlet extends ServletGenerico<Cuota, CuotaController> {

    public CuotaServlet() {
        super(new CuotaController(),
                Cuota.class);
    }

    //Podría usarse un SET? Para evitar repetidos...
    @Override
    protected Rol[] getRolesLecturaGlobal() {


        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
        //Equivalente a poner
        //roles = new Rol[2]; roles[0] = Rol.DIRECTOR; roles[1]=Rol.SECRETARIO
    }

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Integer extraerDniPropietario(Cuota entidad) {
        return (entidad != null && entidad.getInscripcion() != null && entidad.getInscripcion().getAlumno() != null)
                ? entidad.getInscripcion().getAlumno().getDni()
                : null;
    }

    @Override
    protected Object toResponse(Cuota entidad) {
        return entidad != null ? new CuotaResponseDTO(entidad) : null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        String dniParam = req.getParameter("alumnoDni");

        // Escenario especifico: GET /api/cuotas?alumnoDni=42150321[&page=1&size=20]
        if ((pathInfo == null || "/".equals(pathInfo)) && dniParam != null) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                if (dniParam.isBlank()) {
                    throw new IllegalArgumentException("Debe ingresar el DNI del alumno.");
                }

                Integer dni = Integer.parseInt(dniParam.trim());

                // Anti-IDOR: ALUMNO_PADRE solo puede ver cuotas de sus hijos vinculados
                if (!verificarAccesoAAlumno(req, resp, dni)) {
                    return;
                }

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<?> pagina = controller.getCuotasByAlumnoPaginado(alumnoFiltro, paginacion)
                            .map(this::toResponse);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    List<Cuota> cuotas = controller.getCuotasByAlumno(alumnoFiltro);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(toResponseList(cuotas)));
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

        // Escenarios estandar: GET /api/cuotas (DIRECTOR/SECRETARIO) o GET /api/cuotas/{id} (Anti-IDOR)
        super.doGet(req, resp);
    }


    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String pathInfo = req.getPathInfo();

        if ("/generar".equals(pathInfo) || "/generar/".equals(pathInfo)) {
            if (!requerirRoles(req, resp, getRolesEscritura())) {
                return;
            }

            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                GenerarCuotasDTO dto = gson.fromJson(req.getReader(), GenerarCuotasDTO.class);
                if (dto == null) {
                    throw new IllegalArgumentException("Debe ingresar el cuerpo de la petición");
                }

                CicloLectivo cl = new CicloLectivo();
                cl.setId(dto.getCicloLectivoId());

                List<Cuota> cuotasGeneradas = controller.generarCuotas(cl, dto.getMesDesde(), dto.getMesHasta(), dto.getImporteBase());

                resp.setStatus(HttpServletResponse.SC_CREATED);
                resp.getWriter().print(gson.toJson(toResponseList(cuotasGeneradas)));
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }
        super.doPost(req, resp);
    }
}
