package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.CursoController;
import org.universidadJPA.entities.Curso;

@WebServlet("/api/cursos/*")
public class CursoServlet extends ServletGenerico<Curso, CursoController> {

    public CursoServlet() {
        super(new CursoController(), Curso.class);
    }
}
