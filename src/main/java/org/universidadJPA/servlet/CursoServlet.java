package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.CursoController;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Rol;

@WebServlet("/api/cursos/*")
public class CursoServlet extends ServletGenerico<Curso, CursoController> {

    public CursoServlet() {
        super(new CursoController(), Curso.class);
    }

    // Es seguro ignorar el warning de sobrescritura identica: se deja explicito para documentar la politica RBAC de este servlet.
    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR };
    }
}
