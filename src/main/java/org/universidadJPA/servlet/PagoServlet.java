package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.controller.PagoController;
import org.universidadJPA.dto.PagoItemDTO;
import org.universidadJPA.dto.PagoResponseDTO;
import org.universidadJPA.dto.PagosPorCuotaDTO;
import org.universidadJPA.entities.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/pagos/*")
public class PagoServlet extends ServletGenerico<Pago, PagoController> {

    private final CuotaController cuotaController;

    public PagoServlet() {
        super(new PagoController(),
                Pago.class);
        this.cuotaController = new CuotaController();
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
    protected Integer extraerDniPropietario(Pago entidad) {
        return (entidad != null
                && entidad.getCuota() != null
                && entidad.getCuota().getInscripcion() != null
                && entidad.getCuota().getInscripcion().getAlumno() != null)
                ? entidad.getCuota().getInscripcion().getAlumno().getDni()
                : null;
    }

    @Override
    protected Object toResponse(Pago entidad) {
        return entidad != null ? new PagoResponseDTO(entidad) : null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String paramCuotaId = req.getParameter("cuotaId");

        // Caso puntual: GET /api/pagos?cuotaId=1
        // Busca los Pagos de una cuota puntual validando propiedad Anti-IDOR
        if (paramCuotaId != null) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            try {
                int cuotaId = Integer.parseInt(paramCuotaId.trim());

                Cuota cFiltro = new Cuota();
                cFiltro.setId(cuotaId);

                Cuota cuotaEncontrada = cuotaController.findOne(cFiltro);
                if (cuotaEncontrada == null) {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    resp.getWriter().print("{\"error\": \"Cuota no encontrada\"}");
                    return;
                }

                Integer dniAlumno = (cuotaEncontrada.getInscripcion() != null
                        && cuotaEncontrada.getInscripcion().getAlumno() != null)
                        ? cuotaEncontrada.getInscripcion().getAlumno().getDni()
                        : null;

                // Anti-IDOR: ALUMNO_PADRE solo puede ver pagos de cuotas de sus hijos
                if (!verificarAccesoAAlumno(req, resp, dniAlumno)) {
                    return;
                }

                List<Pago> pagos = controller.getPagosByCuota(cFiltro);

                List<PagoItemDTO> pagosDto = new ArrayList<>();

                for (Pago pago : pagos) {
                    pagosDto.add(new PagoItemDTO(pago));
                }

                PagosPorCuotaDTO respuesta = new PagosPorCuotaDTO(cuotaId, pagosDto);
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(respuesta));

            } catch (NumberFormatException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"cuotaId debe ser un numero valido\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error interno del servidor";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return; // Corta la ejecucion para no pasar a super.doGet
        }

        // Para /api/pagos (DIRECTOR/SECRETARIO) y /api/pagos/{id} (Anti-IDOR) reutiliza ServletGenerico
        super.doGet(req, resp);
    }
}