package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.CicloLectivoController;
import org.universidadJPA.dto.CicloLectivoResponseDTO;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Rol;

@WebServlet("/api/ciclos/*")
public class CicloLectivoServlet extends ServletGenerico<CicloLectivo, CicloLectivoController> {

    public CicloLectivoServlet() {
        super(
                new CicloLectivoController(),
                CicloLectivo.class
        );
    }

    // Es seguro ignorar el warning de sobrescritura identica: se deja explicito para documentar la politica RBAC de este servlet.
    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR };
    }

    @Override
    protected Object toResponse(CicloLectivo entidad) {
        return entidad != null ? new CicloLectivoResponseDTO(entidad) : null;
    }
}