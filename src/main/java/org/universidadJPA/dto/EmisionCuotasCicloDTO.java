package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

public class EmisionCuotasCicloDTO {

    @Expose
    private final Integer cicloLectivoId;

    @Expose
    private final Integer anio;

    @Expose
    private final Integer nivel;

    @Expose
    private final Integer division;

    @Expose
    private final String preceptor;

    @Expose
    private final long alumnosActivos;

    @Expose
    private final long cuotasGeneradasMes;

    @Expose
    private final long alumnosSinCuotaMes;

    @Expose
    private final Integer ultimoMesGenerado;

    @Expose
    private final EstadoEmisionCiclo estadoEmision;

    public EmisionCuotasCicloDTO(
            Integer cicloLectivoId,
            Integer anio,
            Integer nivel,
            Integer division,
            String preceptor,
            long alumnosActivos,
            long cuotasGeneradasMes,
            Integer ultimoMesGenerado
    ) {
        long activosNormalizados = Math.max(0L, alumnosActivos);
        long generadasNormalizadas = Math.max(0L, cuotasGeneradasMes);

        this.cicloLectivoId = cicloLectivoId;
        this.anio = anio;
        this.nivel = nivel;
        this.division = division;
        this.preceptor = preceptor;
        this.alumnosActivos = activosNormalizados;
        this.cuotasGeneradasMes = generadasNormalizadas;
        this.alumnosSinCuotaMes = Math.max(0L, activosNormalizados - generadasNormalizadas);
        this.ultimoMesGenerado = ultimoMesGenerado;
        this.estadoEmision = EstadoEmisionCiclo.calcularEstado(activosNormalizados, generadasNormalizadas);
    }

    public Integer getCicloLectivoId() {
        return cicloLectivoId;
    }

    public Integer getAnio() {
        return anio;
    }

    public Integer getNivel() {
        return nivel;
    }

    public Integer getDivision() {
        return division;
    }

    public String getPreceptor() {
        return preceptor;
    }

    public long getAlumnosActivos() {
        return alumnosActivos;
    }

    public long getCuotasGeneradasMes() {
        return cuotasGeneradasMes;
    }

    public long getAlumnosSinCuotaMes() {
        return alumnosSinCuotaMes;
    }

    public Integer getUltimoMesGenerado() {
        return ultimoMesGenerado;
    }

    public EstadoEmisionCiclo getEstadoEmision() {
        return estadoEmision;
    }
}
