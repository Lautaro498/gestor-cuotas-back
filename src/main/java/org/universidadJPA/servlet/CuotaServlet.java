package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.dto.CuotaConResumenPagos;
import org.universidadJPA.dto.CuotaResponseDTO;
import org.universidadJPA.dto.EstadoCuota;
import org.universidadJPA.dto.GenerarCuotasDTO;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.ResumenCuotasDTO;
import org.universidadJPA.entities.*;
import org.universidadJPA.util.HttpErrorUtil;

import java.io.IOException;
import java.util.List;

@WebServlet("/api/cuotas/*")
public class CuotaServlet extends ServletGenerico<Cuota, CuotaController> {

    public CuotaServlet() {
        super(new CuotaController(),
                Cuota.class);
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
    protected Integer extraerDniPropietario(Cuota entidad) {
        return (entidad != null && entidad.getInscripcion() != null && entidad.getInscripcion().getAlumno() != null)
                ? entidad.getInscripcion().getAlumno().getDni()
                : null;
    }

    @Override
    protected Object toResponse(Cuota entidad) {
        return entidad != null ? new CuotaResponseDTO(entidad) : null;
    }

    private CuotaResponseDTO toListadoResponse(CuotaConResumenPagos item) {
        if (item == null || item.cuota() == null) {
            return null;
        }
        return new CuotaResponseDTO(item.cuota(), item.totalPagado(), item.cantidadPagos());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();

        // Escenario KPIs agregados: GET /api/cuotas/resumen[?alumnoDni=&cicloId=&mes=&estado=]
        if ("/resumen".equals(pathInfo) || "/resumen/".equals(pathInfo)) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            String dniParam = req.getParameter("alumnoDni");
            if (dniParam == null) {
                if (!requerirRoles(req, resp, getRolesLecturaGlobal())) {
                    return;
                }
            }

            try {
                Integer alumnoDni = parseParamIntOpcional(req, "alumnoDni");
                if (alumnoDni != null) {
                    if (!verificarAccesoAAlumno(req, resp, alumnoDni)) {
                        return;
                    }
                }

                Integer cicloId = parseParamIntOpcional(req, "cicloId");
                Integer mes = parseParamIntOpcional(req, "mes");
                String estadoParam = req.getParameter("estado");
                EstadoCuota estado = (estadoParam != null) ? EstadoCuota.fromParam(estadoParam) : null;

                ResumenCuotasDTO resumen = controller.getResumenCuotas(alumnoDni, cicloId, mes, estado);

                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().print(gson.toJson(resumen));
            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        // Escenario de coleccion liviana (sin array pagos): GET /api/cuotas[?alumnoDni=&cicloId=&mes=&estado=&page=&size=]
        if (pathInfo == null || "/".equals(pathInfo)) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            String dniParam = req.getParameter("alumnoDni");

            // Cualquier consulta global sin alumnoDni requiere DIRECTOR o SECRETARIO
            if (dniParam == null) {
                if (!requerirRoles(req, resp, getRolesLecturaGlobal())) {
                    return;
                }
            }

            try {
                Integer alumnoDni = parseParamIntOpcional(req, "alumnoDni");
                if (alumnoDni != null) {
                    // Anti-IDOR: ALUMNO_PADRE solo puede ver cuotas de sus hijos vinculados
                    if (!verificarAccesoAAlumno(req, resp, alumnoDni)) {
                        return;
                    }
                }

                Integer cicloId = parseParamIntOpcional(req, "cicloId");
                Integer mes = parseParamIntOpcional(req, "mes");
                String estadoParam = req.getParameter("estado");
                EstadoCuota estado = (estadoParam != null) ? EstadoCuota.fromParam(estadoParam) : null;

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<?> pagina = controller
                            .findConResumenByFiltrosPaginado(alumnoDni, cicloId, mes, estado, paginacion)
                            .map(this::toListadoResponse);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    List<CuotaResponseDTO> cuotas = controller
                            .findConResumenByFiltros(alumnoDni, cicloId, mes, estado)
                            .stream()
                            .map(this::toListadoResponse)
                            .toList();

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(cuotas));
                }
            } catch (Exception e) {
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }

        // Escenario individual: GET /api/cuotas/{id} (Anti-IDOR + 404 + mantiene pagos, estado y cantidadPagos)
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
                HttpErrorUtil.manejarExcepcion(req, resp, e);
            }
            return;
        }
        super.doPost(req, resp);
    }
}
