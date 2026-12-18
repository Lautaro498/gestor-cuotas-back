package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.util.List;

public class SeedResponseDTO {

    @Expose
    private final String mensaje;

    @Expose
    private final int usuariosCreados;

    @Expose
    private final int aniosLectivosCreados;

    @Expose
    private final int cursosCreados;

    @Expose
    private final int ciclosLectivosCreados;

    @Expose
    private final int alumnosCreados;

    @Expose
    private final int inscripcionesCreadas;

    @Expose
    private final int becasCreadas;

    @Expose
    private final int becasAlumnoCreadas;

    @Expose
    private final int cuotasCreadas;

    @Expose
    private final int pagosCreados;

    @Expose
    private final List<String> credencialesDemo;

    public SeedResponseDTO(
            String mensaje,
            int usuariosCreados,
            int aniosLectivosCreados,
            int cursosCreados,
            int ciclosLectivosCreados,
            int alumnosCreados,
            int inscripcionesCreadas,
            int becasCreadas,
            int becasAlumnoCreadas,
            int cuotasCreadas,
            int pagosCreados,
            List<String> credencialesDemo
    ) {
        this.mensaje = mensaje;
        this.usuariosCreados = usuariosCreados;
        this.aniosLectivosCreados = aniosLectivosCreados;
        this.cursosCreados = cursosCreados;
        this.ciclosLectivosCreados = ciclosLectivosCreados;
        this.alumnosCreados = alumnosCreados;
        this.inscripcionesCreadas = inscripcionesCreadas;
        this.becasCreadas = becasCreadas;
        this.becasAlumnoCreadas = becasAlumnoCreadas;
        this.cuotasCreadas = cuotasCreadas;
        this.pagosCreados = pagosCreados;
        this.credencialesDemo = credencialesDemo != null ? List.copyOf(credencialesDemo) : List.of();
    }

    public String getMensaje() {
        return mensaje;
    }

    public int getUsuariosCreados() {
        return usuariosCreados;
    }

    public int getAniosLectivosCreados() {
        return aniosLectivosCreados;
    }

    public int getCursosCreados() {
        return cursosCreados;
    }

    public int getCiclosLectivosCreados() {
        return ciclosLectivosCreados;
    }

    public int getAlumnosCreados() {
        return alumnosCreados;
    }

    public int getInscripcionesCreadas() {
        return inscripcionesCreadas;
    }

    public int getBecasCreadas() {
        return becasCreadas;
    }

    public int getBecasAlumnoCreadas() {
        return becasAlumnoCreadas;
    }

    public int getCuotasCreadas() {
        return cuotasCreadas;
    }

    public int getPagosCreados() {
        return pagosCreados;
    }

    public List<String> getCredencialesDemo() {
        return credencialesDemo;
    }

    public int getTotalCreados() {
        return usuariosCreados + aniosLectivosCreados + cursosCreados + ciclosLectivosCreados
                + alumnosCreados + inscripcionesCreadas + becasCreadas + becasAlumnoCreadas
                + cuotasCreadas + pagosCreados;
    }
}
