package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.entities.Alumno;

import java.time.LocalDate;
import java.util.List;

public final class AlumnoController extends ControllerGenerico<Alumno, DataAlumno> {


    public AlumnoController() {
        super(new DataAlumno());
    }

    @Override
    public Alumno add(Alumno a) throws Exception {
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
            throw new IllegalArgumentException("Ya existe un alumno registrado con el DNI " + a.getDni());
        }

        return super.add(a);
    }

    @Override
    public Alumno update(Alumno a) throws Exception {
        super.validarEntidad(a);

        if (a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar el DNI del alumno a actualizar.");
        }

        Alumno existente = dao.getById(a);
        if (existente == null) {
            throw new IllegalArgumentException("No existe un alumno con el DNI " + a.getDni());
        }

        // Copia solo campos editables y preserva inscripciones/becasAsignadas
        if (a.getNombre() != null && !a.getNombre().isBlank()) existente.setNombre(a.getNombre());
        if (a.getApellido() != null && !a.getApellido().isBlank()) existente.setApellido(a.getApellido());
        if (a.getFechaNacimiento() != null) existente.setFechaNacimiento(a.getFechaNacimiento());
        if (a.getDireccion() != null) existente.setDireccion(a.getDireccion());
        if (a.getTelefono() != null) existente.setTelefono(a.getTelefono());
        if (a.getEmail() != null) existente.setEmail(a.getEmail());

        return super.update(existente);
    }


    public List<Alumno> getByApellido(Alumno a) throws Exception{
        return ((DataAlumno) dao).getByApellido(a);
    }
}
