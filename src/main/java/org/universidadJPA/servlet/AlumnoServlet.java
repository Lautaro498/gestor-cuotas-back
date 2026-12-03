package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.AlumnoController;
import org.universidadJPA.entities.Alumno;

import java.io.IOException;
import java.util.List;


//Acepta parametros: apellido

// Mapeamos la ruta que atrapa a este Servlet
@WebServlet("/api/alumnos/*")
public class AlumnoServlet extends ServletGenerico<Alumno, AlumnoController> {

    public AlumnoServlet() {
        super(new AlumnoController(), Alumno.class);
    }

    // ==========================================
    // GET: ALL / ONE / Filter
    // ==========================================
    //TODO: No me gusta el hecho de poner return. Ver si lo sacamos.
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String apellido = req.getParameter("apellido");

        try {
            // ESCENARIO 1: GET BY APELLIDO (/api/alumnos?apellido=pepito)
            // Solo intervenimos si el filtro específico existe
            if (apellido != null && !apellido.trim().isEmpty()) {

                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setApellido(apellido);

                List<Alumno> alumnosEncontrados = controller.getByApellido(alumnoFiltro);

                resp.getWriter().print(gson.toJson(toResponseList(alumnosEncontrados)));

                // IMPORTANTE: El return corta la ejecución aquí.
                // El padre nunca se entera de que hubo una petición.
                return;
            }

            // Si quieres agregar más filtros exclusivos de alumnos (ej: por curso, por DNI),
            // los agregas aquí como "else if".

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"" + e.getMessage() + "\"}");
            return; // Cortamos también si hubo un error en la parte específica
        }

        // ESCENARIOS 2 y 3: GET ALL y GET ONE
        // Si no vino ningún filtro de los de arriba, le pasamos la pelota al ServletGenerico
        super.doGet(req, resp);
    }

}