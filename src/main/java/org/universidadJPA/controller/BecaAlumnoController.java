package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.data.DataBecaAlumno;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Beca;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.util.List;

public class BecaAlumnoController extends ControllerGenerico<BecaAlumno, DataBecaAlumno>{
    DataGenerico<Beca> becaDao;
    DataAlumno alumnoDao;

    public BecaAlumnoController() {
        super(new DataBecaAlumno());
        becaDao = new DataGenerico<>(Beca.class);
        alumnoDao = new DataAlumno();
    }

    /**
     * Verifica que exista Beca y Alumno, la FechaHasta mayor a actual y mayor a fechaDesde. Si no existe fechaDesde o es menor
     * a la fecha actual, se le asigna la fechaActual.
     * Verifica que el Alumno no tenga ninguna Beca activa para la fecha de Inicio de la nueva Beca.
     *
     * @param becaAlumno Entidad de asignacion de beca a alumno
     * @return BecaAlumno registrada
     */
    @Override
    public BecaAlumno add(BecaAlumno becaAlumno) {
        super.validarEntidad(becaAlumno);

        if (becaAlumno.getFechaDesde() == null || becaAlumno.getFechaDesde().isBefore(LocalDate.now())) {
            becaAlumno.setFechaDesde(LocalDate.now());
        }
        if (becaAlumno.getFechaDesde() != null && becaAlumno.getFechaHasta() != null) {
            if (becaAlumno.getFechaHasta().isBefore(becaAlumno.getFechaDesde())) {
                throw new IllegalArgumentException("La Fecha Hasta no puede ser anterior a la Fecha Desde");
            }
        }

        Beca beca = becaDao.getById(becaAlumno.getBeca());
        if (beca == null) {
            throw new RecursoNoEncontradoException("Beca inexistente");
        }

        Alumno alumno = alumnoDao.getById(becaAlumno.getAlumno());
        if (alumno == null) {
            throw new RecursoNoEncontradoException("Alumno inexistente");
        }

        boolean solapamiento = ((DataBecaAlumno) dao).existeSolapamiento(alumno, becaAlumno.getFechaDesde(), becaAlumno.getFechaHasta());
        if (solapamiento) {
            throw new ReglaNegocioException("El Alumno solo puede tener una unica Beca activa en un mismo momento dado.");
        }

        becaAlumno.setAlumno(alumno);
        becaAlumno.setBeca(beca);

        return super.add(becaAlumno);
    }

    @Override
    public BecaAlumno update(BecaAlumno becaAlumno) {
        super.validarEntidad(becaAlumno);

        if (becaAlumno.getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID de la asignacion de beca a actualizar.");
        }

        BecaAlumno existente = dao.getById(becaAlumno);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe una asignacion de beca con el ID " + becaAlumno.getId());
        }

        if (becaAlumno.getAlumno() != null && becaAlumno.getAlumno().getDni() != null) {
            Alumno alumno = alumnoDao.getById(becaAlumno.getAlumno());
            if (alumno == null) {
                throw new RecursoNoEncontradoException("Alumno inexistente");
            }
            existente.setAlumno(alumno);
        }

        if (becaAlumno.getBeca() != null && becaAlumno.getBeca().getId() != null) {
            Beca beca = becaDao.getById(becaAlumno.getBeca());
            if (beca == null) {
                throw new RecursoNoEncontradoException("Beca inexistente");
            }
            existente.setBeca(beca);
        }

        if (becaAlumno.getFechaDesde() != null) {
            existente.setFechaDesde(becaAlumno.getFechaDesde());
        }
        existente.setFechaHasta(becaAlumno.getFechaHasta());

        if (existente.getFechaDesde() != null && existente.getFechaHasta() != null
                && existente.getFechaHasta().isBefore(existente.getFechaDesde())) {
            throw new IllegalArgumentException("La Fecha Hasta no puede ser anterior a la Fecha Desde");
        }

        if (becaAlumno.getDetalle() != null) {
            existente.setDetalle(becaAlumno.getDetalle());
        }
        if (becaAlumno.getMotivoAutorizado() != null) {
            existente.setMotivoAutorizado(becaAlumno.getMotivoAutorizado());
        }
        if (becaAlumno.getNombreAutorizador() != null) {
            existente.setNombreAutorizador(becaAlumno.getNombreAutorizador());
        }

        super.update(existente);
        return existente;
    }

    public List<BecaAlumno> getBecasByAlumno(Alumno a) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar un alumno con DNI valido.");
        }

        Alumno alumnoExistente = alumnoDao.getById(a);
        if (alumnoExistente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + a.getDni());
        }

        return ((DataBecaAlumno) dao).getByAlumno(alumnoExistente);
    }

    public PaginaDTO<BecaAlumno> getBecasByAlumnoPaginado(Alumno a, PageRequest paginacion) {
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

        return ((DataBecaAlumno) dao).getByAlumnoPaginado(alumnoExistente, paginacion);
    }
}
