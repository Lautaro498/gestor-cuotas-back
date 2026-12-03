package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;

import java.util.ArrayList;
import java.util.List;

public class InscripcionesPorCicloDTO {

    @Expose
    private CicloLectivoResponseDTO cicloLectivo;

    @Expose
    private List<InscripcionItemDTO> inscripciones;

    public InscripcionesPorCicloDTO() {
        this.inscripciones = new ArrayList<>();
    }

    public InscripcionesPorCicloDTO(CicloLectivo cicloLectivo, List<Inscripcion> inscripciones) {
        this.cicloLectivo = (cicloLectivo != null) ? new CicloLectivoResponseDTO(cicloLectivo) : null;
        this.inscripciones = (inscripciones != null)
                ? inscripciones.stream().map(InscripcionItemDTO::new).toList()
                : new ArrayList<>();
    }

    public CicloLectivoResponseDTO getCicloLectivo() {
        return cicloLectivo;
    }

    public void setCicloLectivo(CicloLectivoResponseDTO cicloLectivo) {
        this.cicloLectivo = cicloLectivo;
    }

    public List<InscripcionItemDTO> getInscripciones() {
        return inscripciones;
    }

    public void setInscripciones(List<InscripcionItemDTO> inscripciones) {
        this.inscripciones = inscripciones;
    }
}