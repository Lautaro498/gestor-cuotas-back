package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.controller.CursoController;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.dto.CuotaDTO;
import org.universidadJPA.dto.GenerarCuotasDTO;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.math.BigDecimal;
import java.util.List;

@WebServlet("/api/cuotas/*")
public class CuotaServlet extends ServletGenerico<Cuota, CuotaController> {

    public CuotaServlet() {
        super(new CuotaController(),
                Cuota.class);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String pathInfo = req.getPathInfo();

        if("/generar".equals(pathInfo) || "/generar/".equals(pathInfo)) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                GenerarCuotasDTO dto = gson.fromJson(req.getReader(), GenerarCuotasDTO.class);
                if(dto==null) {
                    throw new IllegalArgumentException("Debe ingresar el cuerpo de la petición");
                }


                CicloLectivo cl = new CicloLectivo();
                cl.setId(dto.getCicloLectivoId());

                List<Cuota> cuotasGeneradas = controller.generarCuotas(cl, dto.getMesDesde(), dto.getMesHasta(), dto.getImporteBase());

                List<CuotaDTO> respuesta = cuotasGeneradas.stream().map(CuotaDTO::new).toList();
                resp.setStatus(HttpServletResponse.SC_CREATED);
                resp.getWriter().print(gson.toJson(respuesta));
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400 Bad Request
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }
        super.doPost(req,resp);

    }
}
