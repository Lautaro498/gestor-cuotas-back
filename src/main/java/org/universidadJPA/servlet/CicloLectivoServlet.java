package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.CicloLectivoController;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.servlet.ServletGenerico;

@WebServlet("/api/ciclos/*")
public class CicloLectivoServlet extends ServletGenerico<CicloLectivo, ControllerGenerico<CicloLectivo, DataGenerico<CicloLectivo>>> {

    public CicloLectivoServlet() {
        // En lugar de pasar un controlador específico, instanciamos los genéricos en cascada
        super(
                new CicloLectivoController(),
                CicloLectivo.class
        );
    }
}