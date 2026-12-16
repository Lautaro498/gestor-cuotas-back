package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.BecaController;
import org.universidadJPA.entities.Beca;
import org.universidadJPA.entities.Rol;

@WebServlet("/api/becas/*")
public class BecaServlet extends ServletGenerico<Beca, BecaController> {

    public BecaServlet() {
        super(new BecaController(), Beca.class);
    }

    // Es seguro ignorar el warning de sobrescritura identica: se deja explicito para documentar la politica RBAC de este servlet.
    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR };
    }
}


