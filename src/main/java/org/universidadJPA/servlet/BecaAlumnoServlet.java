package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.BecaAlumnoController;
import org.universidadJPA.dto.BecaAlumnoResponseDTO;
import org.universidadJPA.entities.BecaAlumno;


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

}