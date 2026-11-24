package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.util.List;

public class PagosPorCuotaDTO {

    @Expose
    private Integer cuotaId;

    @Expose
    private List<PagoItemDTO> pagos;

    public PagosPorCuotaDTO(Integer cuotaId, List<PagoItemDTO> pagos) {
        this.cuotaId = cuotaId;
        this.pagos = pagos;
    }
}