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

    public AlumnoResponseDTO() {
    }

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

    public Integer getDni() {
        return dni;
    }

    public void setDni(Integer dni) {
        this.dni = dni;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsuarioEmail() {
        return usuarioEmail;
    }

    public void setUsuarioEmail(String usuarioEmail) {
        this.usuarioEmail = usuarioEmail;
    }
}
