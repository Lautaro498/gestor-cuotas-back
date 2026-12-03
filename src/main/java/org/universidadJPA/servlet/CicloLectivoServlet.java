package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.CicloLectivoController;
import org.universidadJPA.dto.CicloLectivoResponseDTO;
import org.universidadJPA.entities.CicloLectivo;

@WebServlet("/api/ciclos/*")
public class CicloLectivoServlet extends ServletGenerico<CicloLectivo, CicloLectivoController> {

    public CicloLectivoServlet() {
        super(
                new CicloLectivoController(),
                CicloLectivo.class
        );
    }

    @Override
    protected Object toResponse(CicloLectivo entidad) {
        return entidad != null ? new CicloLectivoResponseDTO(entidad) : null;
    }

}