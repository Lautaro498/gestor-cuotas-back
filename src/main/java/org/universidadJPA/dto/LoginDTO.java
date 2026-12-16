package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

public class LoginDTO {

    @Expose
    private String email;

    @Expose
    private String password;

    // Es seguro ignorar el warning de constructor sin uso: Gson lo invoca por reflexion al deserializar JSON.
    public LoginDTO() { }

    /*
     * Codigo en desuso: este DTO se utiliza unicamente como entrada HTTP y Gson lo instancia
     * por reflexion usando el constructor vacio, sin instanciacion manual desde Java.
     *
     * public LoginDTO(String email, String password) {
     *     this.email = email;
     *     this.password = password;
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
}
