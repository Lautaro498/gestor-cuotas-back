
package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import java.math.BigDecimal;

public class GenerarCuotasDTO {

    @Expose
    private Integer cicloLectivoId;

    @Expose
    private Integer mesDesde;

    @Expose
    private Integer mesHasta;

    @Expose
    private BigDecimal importeBase;

    public GenerarCuotasDTO() {
    }

    public Integer getCicloLectivoId() {
        return cicloLectivoId;
    }

    public void setCicloLectivoId(Integer cicloLectivoId) {
        this.cicloLectivoId = cicloLectivoId;
    }

    public Integer getMesDesde() {
        return mesDesde;
    }

    public void setMesDesde(Integer mesDesde) {
        this.mesDesde = mesDesde;
    }

    public Integer getMesHasta() {
        return mesHasta;
    }

    public void setMesHasta(Integer mesHasta) {
        this.mesHasta = mesHasta;
    }

    public BigDecimal getImporteBase() {
        return importeBase;
    }

    public void setImporteBase(BigDecimal importeBase) {
        this.importeBase = importeBase;
    }
}
