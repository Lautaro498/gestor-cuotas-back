package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Inscripcion;

public class InscripcionesPorCicloPaginadoDTO {

    @Expose
    private CicloLectivoResponseDTO cicloLectivo;

    @Expose
    private PaginaDTO<InscripcionItemDTO> inscripciones;

    public InscripcionesPorCicloPaginadoDTO() {
    }

    public InscripcionesPorCicloPaginadoDTO(CicloLectivo cicloLectivo, PaginaDTO<Inscripcion> pagina) {
        this.cicloLectivo = (cicloLectivo != null) ? new CicloLectivoResponseDTO(cicloLectivo) : null;
        this.inscripciones = (pagina != null) ? pagina.map(InscripcionItemDTO::new) : null;
    }

    public CicloLectivoResponseDTO getCicloLectivo() {
        return cicloLectivo;
    }

    public void setCicloLectivo(CicloLectivoResponseDTO cicloLectivo) {
        this.cicloLectivo = cicloLectivo;
    }

    public PaginaDTO<InscripcionItemDTO> getInscripciones() {
        return inscripciones;
    }

    public void setInscripciones(PaginaDTO<InscripcionItemDTO> inscripciones) {
        this.inscripciones = inscripciones;
    }
}
