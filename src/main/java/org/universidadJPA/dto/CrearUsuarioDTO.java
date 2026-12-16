package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Rol;

public class CrearUsuarioDTO {

    @Expose
    private String email;

    @Expose
    private String password;

    @Expose
    private Rol rol;

    @Expose
    private Boolean activo;

    // Es seguro ignorar el warning de constructor sin uso: Gson lo invoca por reflexion al deserializar JSON.
    public CrearUsuarioDTO() {
    }

    /*
     * Codigo en desuso: este DTO se utiliza unicamente como entrada HTTP y Gson lo instancia
     * por reflexion usando el constructor vacio, sin instanciacion manual desde Java.
     *
     * public CrearUsuarioDTO(String email, String password, Rol rol, Boolean activo) {
     *     this.email = email;
     *     this.password = password;
     *     this.rol = rol;
     *     this.activo = activo;
     * }
     */

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}
