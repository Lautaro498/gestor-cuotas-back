package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Usuario;

import java.time.LocalDate;

public class AlumnoResponseDTO {

    @Expose
    private Integer dni;

    @Expose
    private String nombre;

    @Expose
    private String apellido;

    @Expose
    private LocalDate fechaNacimiento;

    @Expose
    private String direccion;

    @Expose
    private String telefono;

    @Expose
    private String email;

    @Expose
    private Integer usuarioId;

    @Expose
    private String usuarioEmail;

    public AlumnoResponseDTO(Alumno alumno, boolean incluirVinculoUsuario) {
        if (alumno == null) {
            return;
        }
        this.dni = alumno.getDni();
        this.nombre = alumno.getNombre();
        this.apellido = alumno.getApellido();
        this.fechaNacimiento = alumno.getFechaNacimiento();
        this.direccion = alumno.getDireccion();
        this.telefono = alumno.getTelefono();
        this.email = alumno.getEmail();

        if (incluirVinculoUsuario) {
            Usuario usuario = alumno.getUsuario();
            if (usuario != null) {
                this.usuarioId = usuario.getId();
                this.usuarioEmail = usuario.getEmail();
            }
        }
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public String getUsuarioEmail() {
        return usuarioEmail;
    }
}
