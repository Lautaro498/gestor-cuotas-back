package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.controller.CursoController;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;

@WebServlet("/api/cuotas/*")
public class CuotaServlet extends ServletGenerico<Cuota, ControllerGenerico<Cuota, DataGenerico<Cuota>>> {

    public CuotaServlet() {
        super(new ControllerGenerico<>(new DataGenerico<>(Cuota.class)),
                Cuota.class);
    }


}
