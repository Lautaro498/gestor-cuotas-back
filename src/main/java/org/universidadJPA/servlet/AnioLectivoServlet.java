package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.AnioLectivoController;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.Rol;

@WebServlet("/api/anioslectivos/*")
public class AnioLectivoServlet extends ServletGenerico<AnioLectivo, AnioLectivoController> {

    public AnioLectivoServlet() {
        super(new AnioLectivoController(), AnioLectivo.class);
    }

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR };
    }
}