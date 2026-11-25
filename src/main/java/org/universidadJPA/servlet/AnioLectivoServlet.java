package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.AnioLectivoController;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.AnioLectivo;

@WebServlet("/api/anioslectivos/*")
public class AnioLectivoServlet extends ServletGenerico<AnioLectivo, ControllerGenerico<AnioLectivo, DataGenerico<AnioLectivo>>> {

    public AnioLectivoServlet() {
        // Instanciamos el DAO y el Controller genéricos en cascada directamente en el constructor
        super(
                new AnioLectivoController(),
                AnioLectivo.class
        );
    }
}