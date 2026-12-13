package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

public class VincularUsuarioAlumnoDTO {

    @Expose
    private Integer usuarioId;

    public VincularUsuarioAlumnoDTO() {
    }

    public VincularUsuarioAlumnoDTO(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }
}
