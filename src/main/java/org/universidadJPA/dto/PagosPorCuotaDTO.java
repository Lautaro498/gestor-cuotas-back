package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.util.ArrayList;
import java.util.List;

public class PagosPorCuotaDTO {

    @Expose
    private Integer cuotaId;

    @Expose
    private List<PagoItemDTO> pagos;

    public PagosPorCuotaDTO() {
        this.pagos = new ArrayList<>();
    }

    public PagosPorCuotaDTO(Integer cuotaId, List<PagoItemDTO> pagos) {
        this.cuotaId = cuotaId;
        this.pagos = (pagos != null) ? pagos : new ArrayList<>();
    }

    public Integer getCuotaId() {
        return cuotaId;
    }

    public void setCuotaId(Integer cuotaId) {
        this.cuotaId = cuotaId;
    }

    public List<PagoItemDTO> getPagos() {
        return pagos;
    }

    public void setPagos(List<PagoItemDTO> pagos) {
        this.pagos = pagos;
    }
}