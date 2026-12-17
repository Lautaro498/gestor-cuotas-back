package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.data.DataBecaAlumno;
import org.universidadJPA.data.DataCuota;
import org.universidadJPA.data.DataInscripcion;
import org.universidadJPA.data.DataUsuario;
import org.universidadJPA.dto.AlumnoDetalleResponseDTO;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.ResumenCuotasAlumnoDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.util.List;

public final class AlumnoController extends ControllerGenerico<Alumno, DataAlumno> {

    private final DataUsuario usuarioDao;
    private final DataInscripcion inscripcionDao;
    private final DataBecaAlumno becaAlumnoDao;
    private final DataCuota cuotaDao;

    public AlumnoController() {
        super(new DataAlumno());
        this.usuarioDao = new DataUsuario();
        this.inscripcionDao = new DataInscripcion();
        this.becaAlumnoDao = new DataBecaAlumno();
        this.cuotaDao = new DataCuota();
    }

    @Override
    public Alumno add(Alumno a) {
        super.validarEntidad(a);

        if (a.getDni() == null || a.getDni() <= 0) {
            throw new IllegalArgumentException("El DNI es obligatorio y debe ser un numero positivo.");
        }
        if (a.getNombre() == null || a.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del alumno es obligatorio.");
        }
        if (a.getApellido() == null || a.getApellido().isBlank()) {
            throw new IllegalArgumentException("El apellido del alumno es obligatorio.");
        }
        if (a.getFechaNacimiento() != null && a.getFechaNacimiento().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura.");
        }

        // Evita error tecnico crudo de clave primaria duplicada en Hibernate
        if (dao.getById(a) != null) {
            throw new ReglaNegocioException("Ya existe un alumno registrado con el DNI " + a.getDni());
        }

        return super.add(a);
    }

    @Override
    public Alumno update(Alumno a) {
        super.validarEntidad(a);

        if (a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar el DNI del alumno a actualizar.");
        }

        Alumno existente = dao.getById(a);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno con el DNI " + a.getDni());
        }

        // Copia solo campos editables y preserva inscripciones/becasAsignadas/usuario
        if (a.getNombre() != null && !a.getNombre().isBlank()) existente.setNombre(a.getNombre());
        if (a.getApellido() != null && !a.getApellido().isBlank()) existente.setApellido(a.getApellido());
        if (a.getFechaNacimiento() != null) existente.setFechaNacimiento(a.getFechaNacimiento());
        if (a.getDireccion() != null) existente.setDireccion(a.getDireccion());
        if (a.getTelefono() != null) existente.setTelefono(a.getTelefono());
        if (a.getEmail() != null) existente.setEmail(a.getEmail());

        return super.update(existente);
    }

    public Alumno findOneConUsuario(Alumno a) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar el DNI del alumno.");
        }
        return ((DataAlumno) dao).getByDniConUsuario(a);
    }

    /**
     * Construye la vista consolidada liviana del legajo de un alumno (alumno + inscripcion activa mas reciente
     * + beca vigente a hoy + resumen agregado de cuotas sin cargar listas de cuotas ni pagos en memoria).
     */
    public AlumnoDetalleResponseDTO getDetalleLegajo(Alumno alumnoFiltro, boolean incluirVinculoUsuario) {
        if (alumnoFiltro == null || alumnoFiltro.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar el DNI del alumno.");
        }

        Alumno alumno = ((DataAlumno) dao).getByDniConUsuario(alumnoFiltro);
        if (alumno == null) {
            throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + alumnoFiltro.getDni());
        }

        Inscripcion inscripcionActual = inscripcionDao.findActivaMasRecienteByAlumno(alumno);
        BecaAlumno becaVigente = becaAlumnoDao.findByAlumnoAndFecha(alumno, LocalDate.now());
        ResumenCuotasAlumnoDTO resumenCuotas = cuotaDao.getResumenByAlumno(alumno);

        return new AlumnoDetalleResponseDTO(alumno, incluirVinculoUsuario, inscripcionActual, becaVigente, resumenCuotas);
    }

    public Alumno asignarUsuario(Alumno alumnoFiltro, Usuario usuarioFiltro) {
        if (alumnoFiltro == null || alumnoFiltro.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar el DNI del alumno.");
        }

        Alumno existente = dao.getById(alumnoFiltro);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno con el DNI " + alumnoFiltro.getDni());
        }

        if (usuarioFiltro == null || usuarioFiltro.getId() == null) {
            existente.setUsuario(null);
        } else {
            Usuario usuarioExistente = usuarioDao.getById(usuarioFiltro);
            if (usuarioExistente == null) {
                throw new RecursoNoEncontradoException("No existe un usuario con el ID " + usuarioFiltro.getId());
            }
            existente.setUsuario(usuarioExistente);
        }

        return super.update(existente);
    }

    public List<Alumno> getByUsuario(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un usuario con ID valido.");
        }
        return ((DataAlumno) dao).getByUsuarioId(usuario);
    }

    public boolean perteneceAUsuario(Alumno alumno, Usuario usuario) {
        return ((DataAlumno) dao).perteneceAUsuario(alumno, usuario);
    }

    public List<Alumno> buscar(String q, String apellido) {
        return ((DataAlumno) dao).buscar(q, apellido);
    }

    public PaginaDTO<Alumno> buscarPaginado(String q, String apellido, PageRequest paginacion) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        return ((DataAlumno) dao).buscarPaginado(q, apellido, paginacion);
    }

    public List<Alumno> getByApellido(Alumno a) {
        return ((DataAlumno) dao).getByApellido(a);
    }

    public PaginaDTO<Alumno> getByApellidoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getApellido() == null || a.getApellido().isBlank()) {
            throw new IllegalArgumentException("Debe indicar un apellido valido para buscar.");
        }
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        return ((DataAlumno) dao).getByApellidoPaginado(a, paginacion);
    }
}
