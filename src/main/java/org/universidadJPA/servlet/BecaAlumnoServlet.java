package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.BecaAlumnoController;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.data.DataBecaAlumno;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.BecaAlumno;


@WebServlet("/api/becaalumno/*")
public class BecaAlumnoServlet extends ServletGenerico<BecaAlumno, ControllerGenerico<BecaAlumno, DataBecaAlumno>>{
    public BecaAlumnoServlet() {
        // Instanciamos el DAO y el Controller genéricos en cascada directamente en el constructor
        super(
                new BecaAlumnoController() ,
                BecaAlumno.class
        );
    }
}