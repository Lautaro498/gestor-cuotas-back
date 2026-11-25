package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.controller.PagoController;
import org.universidadJPA.data.DataPago;
import org.universidadJPA.dto.PagoItemDTO;
import org.universidadJPA.dto.PagosPorCuotaDTO;
import org.universidadJPA.entities.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/pagos/*")
public class PagoServlet extends ServletGenerico<Pago, ControllerGenerico<Pago, DataPago>> {
    private CuotaController cuotaController;

    public PagoServlet() {
        super(new PagoController(),
                Pago.class);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String paramCuotaId = req.getParameter("cuotaId");

        // Caso puntual: GET /api/pagos?cuotaId=1
        // Busca los Pagos de una cuota puntual
        if (paramCuotaId != null) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            try {
                int cuotaId = Integer.parseInt(paramCuotaId);

                Cuota cFiltro = new Cuota();
                cFiltro.setId(cuotaId);

                List<Pago> pagos = ((PagoController) controller).getPagosByCuota(cFiltro);

//                List<PagoItemDTO> pagosDto = pagos.stream()
//                        .map(PagoItemDTO::new)
//                        .toList();
                List<PagoItemDTO> pagosDto = new ArrayList<>();
                for (Pago pago : pagos) {
                    PagoItemDTO dto = new PagoItemDTO(pago);
                    pagosDto.add(dto);
                }

                PagosPorCuotaDTO respuesta = new PagosPorCuotaDTO(cuotaId, pagosDto);
                resp.getWriter().print(gson.toJson(respuesta));

            } catch (NumberFormatException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"cuotaId debe ser un numero valido\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                resp.getWriter().print("{\"error\": \"" + e.getMessage() + "\"}");
            }
            return; // Corta la ejecucion para no pasar a super.doGet
        }

        // Para /api/pagos y /api/pagos/{id} reutiliza ServletGenerico
        super.doGet(req, resp);
    }
}