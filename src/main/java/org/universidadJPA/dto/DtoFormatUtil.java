package org.universidadJPA.dto;

import org.universidadJPA.entities.Alumno;

public final class DtoFormatUtil {

    private DtoFormatUtil() {
    }

    /**
     * Formatea el nombre del alumno bajo la convencion unificada "Apellido, Nombre".
     */
    public static String formatearNombreAlumno(Alumno alumno) {
        if (alumno == null) {
            return null;
        }
        String apellido = alumno.getApellido() != null ? alumno.getApellido().trim() : "";
        String nombre = alumno.getNombre() != null ? alumno.getNombre().trim() : "";

        if (!apellido.isEmpty() && !nombre.isEmpty()) {
            return apellido + ", " + nombre;
        }
        if (!apellido.isEmpty()) {
            return apellido;
        }
        if (!nombre.isEmpty()) {
            return nombre;
        }
        return null;
    }
}
