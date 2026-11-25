package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.controller.InscripcionController;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.data.DataInscripcion;
import org.universidadJPA.entities.Inscripcion;

@WebServlet("/api/inscripciones/*")
public class InscripcionServlet extends ServletGenerico<Inscripcion, ControllerGenerico<Inscripcion, DataInscripcion>> {

    public InscripcionServlet() {
        // Armamos la cascada de genéricos pasando la clase Inscripcion
        super(
                new InscripcionController(),
                Inscripcion.class
        );
    }
}