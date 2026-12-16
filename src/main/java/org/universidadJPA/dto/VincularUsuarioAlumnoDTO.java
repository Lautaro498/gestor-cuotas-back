package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

public class VincularUsuarioAlumnoDTO {

    @Expose
    private Integer usuarioId;

    // Es seguro ignorar el warning de constructor sin uso: Gson lo invoca por reflexion al deserializar JSON.
    public VincularUsuarioAlumnoDTO() {
    }

    /*
     * Codigo en desuso: este DTO se utiliza unicamente como entrada HTTP y Gson lo instancia
     * por reflexion usando el constructor vacio, sin instanciacion manual desde Java.
     *
     * public VincularUsuarioAlumnoDTO(Integer usuarioId) {
     *     this.usuarioId = usuarioId;
     * }
     */

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }
}
