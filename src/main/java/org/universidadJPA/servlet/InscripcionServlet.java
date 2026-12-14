package org.universidadJPA.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.universidadJPA.controller.CicloLectivoController;
import org.universidadJPA.controller.InscripcionController;
import org.universidadJPA.dto.InscripcionResponseDTO;
import org.universidadJPA.dto.InscripcionesPorCicloDTO;
import org.universidadJPA.dto.InscripcionesPorCicloPaginadoDTO;
import org.universidadJPA.dto.MigrarCicloLectivoDTO;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.entities.Rol;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/api/inscripciones/*")
public class InscripcionServlet extends ServletGenerico<Inscripcion, InscripcionController> {

    private final CicloLectivoController cicloLectivoController;
    public InscripcionServlet() {
        // Armamos la cascada de genéricos pasando la clase Inscripcion
        super(
                new InscripcionController(),
                Inscripcion.class
        );
        cicloLectivoController = new CicloLectivoController();
    }

    @Override
    protected Rol[] getRolesLecturaGlobal() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Rol[] getRolesEscritura() {
        return new Rol[]{ Rol.DIRECTOR, Rol.SECRETARIO };
    }

    @Override
    protected Integer extraerDniPropietario(Inscripcion entidad) {
        return (entidad != null && entidad.getAlumno() != null) ? entidad.getAlumno().getDni() : null;
    }

    @Override
    protected Object toResponse(Inscripcion entidad) {
        return entidad != null ? new InscripcionResponseDTO(entidad) : null;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();

        if ("/migracion".equals(pathInfo) || "/migracion/".equals(pathInfo)) {
            if (!requerirRoles(req, resp, getRolesEscritura())) {
                return;
            }

            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                MigrarCicloLectivoDTO migracion = gson.fromJson(req.getReader(), MigrarCicloLectivoDTO.class);
                if (migracion == null) {
                    throw new IllegalArgumentException("Debe ingresar los parametros solicitados para migrar");
                }
                CicloLectivo clNuevo = new CicloLectivo();
                clNuevo.setId(migracion.getCicloNuevoId());
                CicloLectivo clAnterior = new CicloLectivo();
                clAnterior.setId(migracion.getCicloAnteriorId());
                List<Alumno> alumnosLista = new ArrayList<>();

                if (migracion.getAlumnosDniPasaron() != null) {
                    for (Integer dni : migracion.getAlumnosDniPasaron()) {
                        Alumno a = new Alumno();
                        a.setDni(dni);
                        alumnosLista.add(a);
                    }
                }

                List<Inscripcion> nuevasInscripciones = controller.migrarAlumnos(clAnterior, clNuevo, alumnosLista);

                resp.setStatus(HttpServletResponse.SC_CREATED);
                resp.getWriter().print(gson.toJson(toResponseList(nuevasInscripciones)));
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }

        // Escenario estándar: POST /api/inscripciones
        super.doPost(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        String cicloIdParam = req.getParameter("cicloId");
        String alumnoDniParam = req.getParameter("alumnoDni");

        // Escenario específico 1: GET /api/inscripciones?cicloId=1[&page=1&size=20]
        if ((pathInfo == null || "/".equals(pathInfo)) && cicloIdParam != null) {
            if (!requerirRoles(req, resp, getRolesLecturaGlobal())) {
                return;
            }

            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                if (cicloIdParam.isBlank()) {
                    throw new IllegalArgumentException("Debe ingresar el ID del ciclo lectivo solicitado.");
                }

                Integer id = Integer.parseInt(cicloIdParam.trim());

                CicloLectivo cl = new CicloLectivo();
                cl.setId(id);

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<Inscripcion> pagina = controller.getInscripcionesByCicloLectivoPaginado(cl, paginacion);

                    CicloLectivo cicloHidratado = cicloLectivoController.findOne(cl);
                    if (cicloHidratado == null) {
                        throw new IllegalArgumentException("El ciclo lectivo solicitado no existe.");
                    }

                    InscripcionesPorCicloPaginadoDTO respuesta = new InscripcionesPorCicloPaginadoDTO(cicloHidratado, pagina);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(respuesta));
                } else {
                    List<Inscripcion> inscripciones = controller.getInscripcionesByCicloLectivo(cl);

                    CicloLectivo cicloHidratado = cicloLectivoController.findOne(cl);
                    if (cicloHidratado == null) {
                        throw new IllegalArgumentException("El ciclo lectivo solicitado no existe.");
                    }

                    InscripcionesPorCicloDTO respuesta = new InscripcionesPorCicloDTO(cicloHidratado, inscripciones);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(respuesta));
                }

            } catch (NumberFormatException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"El parametro cicloId debe ser un numero entero valido.\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }

        // Escenario específico 2: GET /api/inscripciones?alumnoDni=42150321[&page=1&size=20]
        if ((pathInfo == null || "/".equals(pathInfo)) && alumnoDniParam != null) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");

            try {
                if (alumnoDniParam.isBlank()) {
                    throw new IllegalArgumentException("Debe ingresar el DNI del alumno.");
                }

                Integer dni = Integer.parseInt(alumnoDniParam.trim());

                // Anti-IDOR: ALUMNO_PADRE solo puede ver inscripciones de sus hijos vinculados
                if (!verificarAccesoAAlumno(req, resp, dni)) {
                    return;
                }

                Alumno alumnoFiltro = new Alumno();
                alumnoFiltro.setDni(dni);

                PageRequest paginacion = extraerPaginacion(req);
                if (paginacion != null) {
                    PaginaDTO<?> pagina = controller.getInscripcionesByAlumnoPaginado(alumnoFiltro, paginacion)
                            .map(this::toResponse);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(pagina));
                } else {
                    List<Inscripcion> inscripciones = controller.getInscripcionesByAlumno(alumnoFiltro);

                    resp.setStatus(HttpServletResponse.SC_OK);
                    resp.getWriter().print(gson.toJson(toResponseList(inscripciones)));
                }

            } catch (NumberFormatException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().print("{\"error\": \"El parametro alumnoDni debe ser un numero entero valido.\"}");
            } catch (Exception e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                String mensaje = (e.getMessage() != null) ? e.getMessage().replace("\"", "'") : "Error en la solicitud";
                resp.getWriter().print("{\"error\": \"" + mensaje + "\"}");
            }
            return;
        }

        super.doGet(req, resp);
    }
}