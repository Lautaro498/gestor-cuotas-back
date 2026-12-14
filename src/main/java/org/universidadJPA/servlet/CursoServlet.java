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

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR };
    }
}
