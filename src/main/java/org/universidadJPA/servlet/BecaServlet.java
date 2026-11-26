package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.BecaController;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.Beca;


@WebServlet("/api/becas/*")
public class BecaServlet extends ServletGenerico<Beca, BecaController>{
    public BecaServlet() {
        // Instanciamos el DAO y el Controller genéricos en cascada directamente en el constructor
        super(
                new BecaController(),
                Beca.class
        );
    }
}


