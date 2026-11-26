package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.CicloLectivoController;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.dto.MigrarCicloLectivoDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.servlet.ServletGenerico;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/ciclos/*")
public class CicloLectivoServlet extends ServletGenerico<CicloLectivo, CicloLectivoController> {

    public CicloLectivoServlet() {
        // En lugar de pasar un controlador específico, instanciamos los genéricos en cascada
        super(
                new CicloLectivoController(),
                CicloLectivo.class
        );
    }


}