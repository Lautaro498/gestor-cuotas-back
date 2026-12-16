package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Beca;
import org.universidadJPA.entities.BecaAlumno;

import java.math.BigDecimal;
import java.time.LocalDate;

public class BecaAlumnoResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer alumnoDni;

    @Expose
    private String nombreAlumno;

    @Expose
    private Integer becaId;

    @Expose
    private String becaTipo;

    @Expose
    private BigDecimal becaDescuento;

    @Expose
    private String detalle;

    @Expose
    private String motivoAutorizado;

    @Expose
    private String nombreAutorizador;

    @Expose
    private LocalDate fechaDesde;

    @Expose
    private LocalDate fechaHasta;

    public BecaAlumnoResponseDTO() {
    }

    public BecaAlumnoResponseDTO(BecaAlumno becaAlumno) {
        if (becaAlumno == null) {
            return;
        }
        this.id = becaAlumno.getId();
        this.detalle = becaAlumno.getDetalle();
        this.motivoAutorizado = becaAlumno.getMotivoAutorizado();
        this.nombreAutorizador = becaAlumno.getNombreAutorizador();
        this.fechaDesde = becaAlumno.getFechaDesde();
        this.fechaHasta = becaAlumno.getFechaHasta();

        Alumno alumno = becaAlumno.getAlumno();
        if (alumno != null) {
            this.alumnoDni = alumno.getDni();
            this.nombreAlumno = DtoFormatUtil.formatearNombreAlumno(alumno);
        }

        Beca beca = becaAlumno.getBeca();
        if (beca != null) {
            this.becaId = beca.getId();
            this.becaTipo = beca.getTipo();
            this.becaDescuento = beca.getDescuento();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getAlumnoDni() {
        return alumnoDni;
    }

    public void setAlumnoDni(Integer alumnoDni) {
        this.alumnoDni = alumnoDni;
    }

    public String getNombreAlumno() {
        return nombreAlumno;
    }

    public void setNombreAlumno(String nombreAlumno) {
        this.nombreAlumno = nombreAlumno;
    }

    public Integer getBecaId() {
        return becaId;
    }

    public void setBecaId(Integer becaId) {
        this.becaId = becaId;
    }

    public String getBecaTipo() {
        return becaTipo;
    }

    public void setBecaTipo(String becaTipo) {
        this.becaTipo = becaTipo;
    }

    public BigDecimal getBecaDescuento() {
        return becaDescuento;
    }

    public void setBecaDescuento(BigDecimal becaDescuento) {
        this.becaDescuento = becaDescuento;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public String getMotivoAutorizado() {
        return motivoAutorizado;
    }

    public void setMotivoAutorizado(String motivoAutorizado) {
        this.motivoAutorizado = motivoAutorizado;
    }

    public String getNombreAutorizador() {
        return nombreAutorizador;
    }

    public void setNombreAutorizador(String nombreAutorizador) {
        this.nombreAutorizador = nombreAutorizador;
    }

    public LocalDate getFechaDesde() {
        return fechaDesde;
    }

    public void setFechaDesde(LocalDate fechaDesde) {
        this.fechaDesde = fechaDesde;
    }

    public LocalDate getFechaHasta() {
        return fechaHasta;
    }

    public void setFechaHasta(LocalDate fechaHasta) {
        this.fechaHasta = fechaHasta;
    }
}
