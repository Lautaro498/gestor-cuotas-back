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

    public String getNombreAlumno() {
        return nombreAlumno;
    }

    public String getBecaTipo() {
        return becaTipo;
    }
}
