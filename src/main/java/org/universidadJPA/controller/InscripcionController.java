package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.data.DataInscripcion;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.exceptions.AppException;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.util.*;

public class InscripcionController extends ControllerGenerico<Inscripcion, DataInscripcion>{
    private static final int MAX_MOTIVO_BAJA = 255;

    DataGenerico<CicloLectivo> cicloLectivoDao;
    DataAlumno alumnoDao;

    public InscripcionController() {
        super(new DataInscripcion());
        cicloLectivoDao = new DataGenerico<>(CicloLectivo.class);
        alumnoDao = new DataAlumno();
    }

    /**
     * Verifica que existan Alumno y Ciclo Lectivo. Asigna por defecto activo en True y la fecha de Inscripción la actual.
     *
     * @param inscripcion - Inscripcion a registrar
     * @return Inscripcion - registrada e hidratada
     */
    @Override
    public Inscripcion add(Inscripcion inscripcion) {
        super.validarEntidad(inscripcion);

        if (inscripcion.getAlumno() == null) {
            throw new IllegalArgumentException("La inscripción debe contener el ID de un Alumno");
        }
        if (inscripcion.getCicloLectivo() == null) {
            throw new IllegalArgumentException("La inscripción debe contener el ID de un Ciclo Lectivo");
        }

        Alumno alumno = alumnoDao.getById(inscripcion.getAlumno());
        if (alumno == null) {
            throw new RecursoNoEncontradoException("Alumno ingresado inexistente");
        }

        CicloLectivo cicloLectivo = cicloLectivoDao.getById(inscripcion.getCicloLectivo());
        if (cicloLectivo == null) {
            throw new RecursoNoEncontradoException("Ciclo Lectivo ingresado inexistente");
        }

        inscripcion.setAlumno(alumno);
        inscripcion.setCicloLectivo(cicloLectivo);
        inscripcion.setActivo(true);
        inscripcion.setMotivoBaja(null);
        inscripcion.setFechaInscripcion(LocalDate.now());

        return super.add(inscripcion);
    }

    @Override
    public Inscripcion update(Inscripcion inscripcion) {
        super.validarEntidad(inscripcion);

        if (inscripcion.getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID de la inscripcion a actualizar.");
        }

        Inscripcion existente = dao.getById(inscripcion);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe una inscripcion con el ID " + inscripcion.getId());
        }

        if (inscripcion.getAlumno() != null && inscripcion.getAlumno().getDni() != null) {
            Alumno alumno = alumnoDao.getById(inscripcion.getAlumno());
            if (alumno == null) {
                throw new RecursoNoEncontradoException("Alumno ingresado inexistente");
            }
            existente.setAlumno(alumno);
        }

        if (inscripcion.getCicloLectivo() != null && inscripcion.getCicloLectivo().getId() != null) {
            CicloLectivo cicloLectivo = cicloLectivoDao.getById(inscripcion.getCicloLectivo());
            if (cicloLectivo == null) {
                throw new RecursoNoEncontradoException("Ciclo Lectivo ingresado inexistente");
            }
            existente.setCicloLectivo(cicloLectivo);
        }

        if (inscripcion.getFechaInscripcion() != null) {
            existente.setFechaInscripcion(inscripcion.getFechaInscripcion());
        }

        if (inscripcion.getActivo() != null) {
            existente.setActivo(inscripcion.getActivo());
        }

        String motivoNormalizado = normalizarMotivoBaja(inscripcion.getMotivoBaja());
        if (Boolean.TRUE.equals(existente.getActivo())) {
            existente.setMotivoBaja(null);
        } else {
            existente.setMotivoBaja(motivoNormalizado);
        }

        super.update(existente);
        return existente;
    }

    private String normalizarMotivoBaja(String motivo) {
        if (motivo == null) {
            return null;
        }
        String limpio = motivo.trim();
        if (limpio.isEmpty()) {
            return null;
        }
        if (limpio.length() > MAX_MOTIVO_BAJA) {
            throw new IllegalArgumentException("El motivo de baja no puede superar los " + MAX_MOTIVO_BAJA + " caracteres.");
        }
        return limpio;
    }

    public List<Inscripcion> migrarAlumnos(CicloLectivo clAnterior, CicloLectivo clNuevo, List<Alumno> alumnosLista) {
        if (clAnterior == null || clAnterior.getId() == null) {
            throw new IllegalArgumentException("Debe incluir un Ciclo Lectivo Anterior valido.");
        }
        if (clNuevo == null || clNuevo.getId() == null) {
            throw new IllegalArgumentException("Debe incluir un Ciclo Lectivo Nuevo valido.");
        }
        if (clAnterior.getId().equals(clNuevo.getId())) {
            throw new IllegalArgumentException("El Ciclo Lectivo Anterior y el Nuevo no pueden ser el mismo.");
        }
        if (alumnosLista == null || alumnosLista.isEmpty()) {
            throw new IllegalArgumentException("Debe incluir al menos un alumno para migrar.");
        }

        // Valida que ningun alumno venga null o sin DNI y elimina repetidos
        Set<Integer> dnisSolicitados = new LinkedHashSet<>();
        for (Alumno a : alumnosLista) {
            if (a == null || a.getDni() == null) {
                throw new IllegalArgumentException("Todos los alumnos enviados deben contener un DNI valido.");
            }
            dnisSolicitados.add(a.getDni());
        }

        CicloLectivo cicloAnterior = cicloLectivoDao.getById(clAnterior);
        if (cicloAnterior == null) {
            throw new RecursoNoEncontradoException("Ciclo Lectivo Anterior inexistente.");
        }
        if (cicloAnterior.getAnioLectivo() == null || cicloAnterior.getAnioLectivo().getFechaFin() == null) {
            throw new AppException("Deben las entidades de Anio Lectivo estar populadas en CicloLectivo y tener fecha de fin");
        }
        if (cicloAnterior.getAnioLectivo().getFechaFin().isAfter(LocalDate.now())) {
            throw new ReglaNegocioException("No se pueden migrar inscripciones mientras el Ciclo Lectivo está vigente");
        }

        CicloLectivo cicloNuevo = cicloLectivoDao.getById(clNuevo);
        if (cicloNuevo == null) {
            throw new RecursoNoEncontradoException("Ciclo Lectivo Nuevo inexistente.");
        }

        List<Inscripcion> inscripcionesCicloAnterior = ((DataInscripcion) dao).getByCicloLectivo(cicloAnterior);

        Map<Integer, Alumno> alumnosActivosPorDni = new HashMap<>();
        for (Inscripcion inscripcion : inscripcionesCicloAnterior) {
            Alumno a = inscripcion.getAlumno();
            alumnosActivosPorDni.put(a.getDni(), a);
        }

        List<Integer> dnisInvalidos = dnisSolicitados.stream()
                .filter(dni -> !alumnosActivosPorDni.containsKey(dni))
                .toList();

        if (!dnisInvalidos.isEmpty()) {
            throw new ReglaNegocioException(
                    "Los siguientes DNI no tienen inscripcion activa en el ciclo lectivo origen: " + dnisInvalidos
            );
        }

        String motivoBaja = construirMotivoMigracion(cicloNuevo);

        List<Inscripcion> inscripcionesDarBaja = new ArrayList<>();
        for (Inscripcion insc : inscripcionesCicloAnterior) {
            if (dnisSolicitados.contains(insc.getAlumno().getDni())) {
                insc.setActivo(false);
                insc.setMotivoBaja(motivoBaja);
                inscripcionesDarBaja.add(insc);
            }
        }

        List<Inscripcion> inscripcionesNuevas = new ArrayList<>();
        LocalDate hoy = LocalDate.now();

        for (Integer dni : dnisSolicitados) {
            Inscripcion insc = new Inscripcion();
            insc.setFechaInscripcion(hoy);
            insc.setActivo(true);
            insc.setMotivoBaja(null);
            insc.setCicloLectivo(cicloNuevo);                  // Hidratado
            insc.setAlumno(alumnosActivosPorDni.get(dni));     // Hidratado

            inscripcionesNuevas.add(insc);
        }

        return ((DataInscripcion) dao).migrarInscripcionesTransaccional(inscripcionesNuevas, inscripcionesDarBaja, motivoBaja);
    }

    private String construirMotivoMigracion(CicloLectivo cicloNuevo) {
        AnioLectivo al = cicloNuevo.getAnioLectivo();
        Curso curso = cicloNuevo.getCurso();
        if (al != null && al.getAnio() != null && curso != null && curso.getNivel() != null && curso.getDivision() != null) {
            return "Promovido por migración al ciclo " + al.getAnio() + " " + curso.getNivel() + "° " + curso.getDivision() + "ª";
        }
        return "Promovido por migración al ciclo lectivo #" + cicloNuevo.getId();
    }

    public List<Inscripcion> buscarInscripciones(Integer alumnoDni, Integer anio, Boolean activo) {
        validarFiltroAlumno(alumnoDni);
        return ((DataInscripcion) dao).buscar(alumnoDni, anio, activo);
    }

    public PaginaDTO<Inscripcion> buscarInscripcionesPaginado(
            Integer alumnoDni,
            Integer anio,
            Boolean activo,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        validarFiltroAlumno(alumnoDni);
        return ((DataInscripcion) dao).buscarPaginado(alumnoDni, anio, activo, paginacion);
    }

    private void validarFiltroAlumno(Integer alumnoDni) {
        if (alumnoDni != null) {
            Alumno alumnoFiltro = new Alumno();
            alumnoFiltro.setDni(alumnoDni);
            if (alumnoDao.getById(alumnoFiltro) == null) {
                throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + alumnoDni);
            }
        }
    }

    public List<Inscripcion> getInscripcionesByCicloLectivo(CicloLectivo cl) {
        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("Debe incluir un ciclo lectivo con ID valido");
        }
        CicloLectivo cicloLectivo = cicloLectivoDao.getById(cl);
        if (cicloLectivo == null) {
            throw new RecursoNoEncontradoException("Ciclo Lectivo inexistente.");
        }

        return ((DataInscripcion) dao).getByCicloLectivo(cicloLectivo);
    }

    public PaginaDTO<Inscripcion> getInscripcionesByCicloLectivoPaginado(CicloLectivo cl, PageRequest paginacion) {
        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("Debe incluir un ciclo lectivo con ID valido");
        }
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        CicloLectivo cicloLectivo = cicloLectivoDao.getById(cl);
        if (cicloLectivo == null) {
            throw new RecursoNoEncontradoException("Ciclo Lectivo inexistente.");
        }

        return ((DataInscripcion) dao).getByCicloLectivoPaginado(cicloLectivo, paginacion);
    }

    public List<Inscripcion> getInscripcionesByAlumno(Alumno a) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar un alumno con DNI valido.");
        }

        Alumno alumnoExistente = alumnoDao.getById(a);
        if (alumnoExistente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + a.getDni());
        }

        return ((DataInscripcion) dao).getByAlumno(alumnoExistente);
    }

    public PaginaDTO<Inscripcion> getInscripcionesByAlumnoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar un alumno con DNI valido.");
        }
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }

        Alumno alumnoExistente = alumnoDao.getById(a);
        if (alumnoExistente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + a.getDni());
        }

        return ((DataInscripcion) dao).getByAlumnoPaginado(alumnoExistente, paginacion);
    }
}
