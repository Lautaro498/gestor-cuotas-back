package org.universidadJPA.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.ControllerGenerico;
import org.universidadJPA.entities.EntityInterface;
import org.universidadJPA.servlet.LocalDateAdapterUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

// T = Entidad (Ej. Alumno) | C = Controller Específico
public abstract class ServletGenerico<T extends EntityInterface, C extends ControllerGenerico<T, ?>> extends HttpServlet {


    protected C controller;
    protected Gson gson;
    private final Class<T> claseEntidad; // Para que Gson sepa a qué clase convertir el JSON entrante

    // El hijo nos pasará su Controller específico y su clase
    public ServletGenerico(C controller, Class<T> claseEntidad) {
        this.controller = controller;
        this.claseEntidad = claseEntidad;
        this.gson = new GsonBuilder()
                .excludeFieldsWithoutExposeAnnotation()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapterUtil())
                .create(); // Puedes configurar el parser de fechas de Gson aquí si usas LocalDate
    }

    // ==========================================
    // HOOKS DE SERIALIZACIÓN DE SALIDA (Por defecto devuelven la entidad directa)
    // ==========================================
    protected Object toResponse(T entidad) {
        return entidad;
    }

    protected List<?> toResponseList(List<T> entidades) {
        if (entidades == null) {
            return Collections.emptyList();
        }
        return entidades.stream()
                .map(this::toResponse)
                .toList();
    }


    // ==========================================
    // GET: Diferenciar ALL de ONE
    // ==========================================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo(); // Extrae lo que sigue de /api/alumnos

        try {
            if (pathInfo == null || pathInfo.equals("/")) {
                // ESCENARIO 1: GET ALL (/api/alumnos)
                resp.getWriter().print(gson.toJson(toResponseList(controller.getAll())));
            } else {
                // ESCENARIO 2: GET ONE (/api/alumnos/123)
                // pathInfo trae "/123", el substring(1) quita la barra para que quede "123"
                String idString = pathInfo.substring(1);

                // 1. Instanciamos un objeto vacío de la Entidad (Equivale a hacer "new Alumno()")
                // Usamos el constructor vacío que JPA exige obligatoriamente en todas las entidades
                T entidadFiltro = claseEntidad.getDeclaredConstructor().newInstance();

                //2. Usamos el poder de tu Interfaz para setearle el ID sin saber qué tabla es
                entidadFiltro.setId(Integer.parseInt(idString));

                T encontrado = controller.findOne(entidadFiltro);

                if (encontrado != null) {
                    resp.getWriter().print(gson.toJson(toResponse(encontrado)));
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND); // 404
                    resp.getWriter().print("{\"error\": \"Registro no encontrado\"}");
                }
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    // ==========================================
    // POST (Crea un nuevo registro)
    // ==========================================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            // 1. Gson lee el JSON y fabrica el objeto del tipo T (Ej. Alumno)
            T nuevo = gson.fromJson(req.getReader(), claseEntidad);

            // 2. Se lo pasamos al controller (Que aplicará sus validaciones antes de guardar)
            T guardado = controller.add(nuevo);

            resp.setStatus(HttpServletResponse.SC_CREATED); // 201 Created
            resp.getWriter().print(gson.toJson(toResponse(guardado)));
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400 Bad Request
            resp.getWriter().print("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    // ==========================================
    // PUT: Actualizar registro
    // ==========================================
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            // Leemos el JSON entrante con los datos modificados
            T entidadModificada = gson.fromJson(req.getReader(), claseEntidad);

            // Lo enviamos al Controller
            T actualizado = controller.update(entidadModificada);

            resp.setStatus(HttpServletResponse.SC_OK); // 200 OK
            resp.getWriter().print(gson.toJson(toResponse(actualizado)));
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }


    // ==========================================
    // DELETE: Borrar registro
    // ==========================================
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            // Como tu delete(T entidad) espera un objeto, el cliente web debe enviar un JSON
            // en el body con al menos el ID, ej: {"dni": 123}
            T entidadABorrar = gson.fromJson(req.getReader(), claseEntidad);

            controller.delete(entidadABorrar);

            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().print("{\"mensaje\": \"Registro eliminado exitosamente\"}");
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }



}