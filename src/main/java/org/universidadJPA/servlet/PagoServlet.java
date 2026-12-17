package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.controller.PagoController;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.PagoItemDTO;
import org.universidadJPA.dto.PagoResponseDTO;
import org.universidadJPA.dto.PagosPorCuotaDTO;
import org.universidadJPA.entities.*;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;
import java.time.LocalDate;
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
        String pathInfo = req.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            String paramCuotaId = req.getParameter("cuotaId");

            // Caso puntual intacto: GET /api/pagos?cuotaId=1 -> PagosPorCuotaDTO sin paginacion (con Anti-IDOR)
            if (paramCuotaId != null) {
                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");
                try {
                    int cuotaId = Integer.parseInt(paramCuotaId.trim());

                    Cuota cFiltro = new Cuota();
                    cFiltro.setId(cuotaId);

                    Cuota cuotaEncontrada = cuotaController.findOne(cFiltro);
                    if (cuotaEncontrada == null) {
                        throw new RecursoNoEncontradoException("Cuota no encontrada");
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

                } catch (Exception e) {
                    HttpErrorUtil.manejarExcepcion(req, resp, e);
                }
                return;
            }

            // Consulta global (DIRECTOR / SECRETARIO) con filtros combinables: formaPago, fechaDesde, fechaHasta y page/size
            if (!requerirRoles(req, resp, getRolesLecturaGlobal())) {
                return;
            }

            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                String formaPagoParam = req.getParameter("formaPago");
                String formaPago = (formaPagoParam != null && !formaPagoParam.isBlank())
                        ? formaPagoParam.trim()
                        : null;
                LocalDate fechaDesde = parseParamLocalDateOpcional(req, "fechaDesde");
                LocalDate fechaHasta = parseParamLocalDateOpcional(req, "fechaHasta");

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<?> pagina = controller
                            .findByFiltrosPaginado(formaPago, fechaDesde, fechaHasta, paginacion)
                            .map(this::toResponse);
                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    List<Pago> pagos = controller.findByFiltros(formaPago, fechaDesde, fechaHasta);
                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(toResponseList(pagos)));
                }
            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        // Para /api/pagos/{id} (Anti-IDOR + 404) reutiliza ServletGenerico
        super.doGet(req, resp);
    }
}
