package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.data.DataInscripcion;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.exceptions.AppException;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.util.*;

public class InscripcionController extends ControllerGenerico<Inscripcion, DataInscripcion>{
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
     * @return Inscripcion - registrada
     */
    @Override
    public Inscripcion add(Inscripcion inscripcion) {
        super.validarEntidad(inscripcion);

        if(inscripcion.getAlumno()==null) {
            throw new IllegalArgumentException("La inscripción debe contener el ID de un Alumno");
        }
        if(inscripcion.getCicloLectivo()==null) {
            throw new IllegalArgumentException("La inscripción debe contener el ID de un Ciclo Lectivo");
        }

        Alumno alumno = alumnoDao.getById(inscripcion.getAlumno());

        if(alumno==null) {
            throw new RecursoNoEncontradoException("Alumno ingresado inexistente");
        }

        CicloLectivo cicloLectivo = cicloLectivoDao.getById(inscripcion.getCicloLectivo());
        if(cicloLectivo==null) {
            throw new RecursoNoEncontradoException("Ciclo Lectivo ingresado inexistente");
        }

        inscripcion.setActivo(true);

        inscripcion.setFechaInscripcion(LocalDate.now());

        return super.add(inscripcion);
    }


    public List<Inscripcion> migrarAlumnos(CicloLectivo clAnterior, CicloLectivo clNuevo, List<Alumno> alumnosLista) {
        //Verifica existencia de ambos ciclos lectivos.
        //Verifica existencia alumnos
        //Verifica que la inscripcion anterior sea estado true
        //Verifica que los alumnos pertenezcan al clAnterior
        //Genera las nuevas inscripciones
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

        // Mapea DNI -> Alumno ya hidratado desde las inscripciones activas del ciclo origen
        List<Inscripcion> inscripcionesCicloAnterior = ((DataInscripcion) dao).getByCicloLectivo(cicloAnterior);

//        Map<Integer, Alumno> alumnosActivosPorDni = inscripcionesCicloAnterior.stream()
//                .map(Inscripcion::getAlumno)
//                .collect(Collectors.toMap(Alumno::getDni, a -> a, (a1, a2) -> a1));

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

        List<Inscripcion> inscripcionesDarBaja = new ArrayList<>();
        for (Inscripcion insc : inscripcionesCicloAnterior) {
            if(dnisSolicitados.contains(insc.getAlumno().getDni())) {
                insc.setActivo(false);
                inscripcionesDarBaja.add(insc);
            }
        }

        List<Inscripcion> inscripcionesNuevas = new ArrayList<>();
        LocalDate hoy = LocalDate.now();

        for (Integer dni : dnisSolicitados) {
            Inscripcion insc = new Inscripcion();
            insc.setFechaInscripcion(hoy);
            insc.setActivo(true);
            insc.setCicloLectivo(cicloNuevo);                  // Hidratado
            insc.setAlumno(alumnosActivosPorDni.get(dni));     // Hidratado

            inscripcionesNuevas.add(insc);
        }

        //Modificiar las inscripcionesAnterior y dar de baja. -->
        //METODO PARA HACER AMBOS EN UNA MISMA TRANSACCIÓN
        return ((DataInscripcion) dao).migrarInscripcionesTransaccional(inscripcionesNuevas, inscripcionesDarBaja);

        //EN CASO DE HACER EN DOS PROCESOS SEPARADOS
        //((DataInscripcion) dao).updateFromList(inscripcionesCicloAnterior);
        //return ((DataInscripcion) dao).generarInscripcionesDesdeListado(inscripcionesNuevas);
    }

    public List<Inscripcion> getInscripcionesByCicloLectivo (CicloLectivo cl) {
        if(cl == null || cl.getId()==null) {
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
