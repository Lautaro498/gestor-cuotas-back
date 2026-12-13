package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Rol;

public class LoginResponseDTO {
    @Expose
    private String token;

    @Expose
    private String email;

    @Expose
    private Rol rol;

    public LoginResponseDTO() {
    }

    public LoginResponseDTO(String token, String email, Rol rol) {
        this.token = token;
        this.email = email;
        this.rol = rol;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }
}
