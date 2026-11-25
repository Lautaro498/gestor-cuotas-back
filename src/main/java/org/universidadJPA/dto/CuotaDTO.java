package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Cuota;

import java.math.BigDecimal;
import java.time.LocalDate;

public class CuotaDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer mes;

    @Expose
    private BigDecimal importeFinal;

    @Expose
    private BigDecimal porcentajeDescuento;

    @Expose
    private LocalDate vencimiento;

    @Expose
    private String nombreAlumno;

    public CuotaDTO() {
    }

    public CuotaDTO(Cuota cuota) {
        if (cuota == null) {
            return;
        }
        this.id = cuota.getId();
        this.mes = cuota.getMes();
        this.importeFinal = cuota.getImporte();
        this.porcentajeDescuento = cuota.getPorcentajeDescuento();
        this.vencimiento = cuota.getVencimiento();

        if (cuota.getInscripcion() != null && cuota.getInscripcion().getAlumno() != null) {
            Alumno alumno = cuota.getInscripcion().getAlumno();
            String nombre = alumno.getNombre() != null ? alumno.getNombre() : "";
            String apellido = alumno.getApellido() != null ? alumno.getApellido() : "";
            this.nombreAlumno = (nombre + " " + apellido).trim();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getMes() {
        return mes;
    }

    public void setMes(Integer mes) {
        this.mes = mes;
    }

    public BigDecimal getImporteFinal() {
        return importeFinal;
    }

    public void setImporteFinal(BigDecimal importeFinal) {
        this.importeFinal = importeFinal;
    }

    public BigDecimal getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public void setPorcentajeDescuento(BigDecimal porcentajeDescuento) {
        this.porcentajeDescuento = porcentajeDescuento;
    }

    public LocalDate getVencimiento() {
        return vencimiento;
    }

    public void setVencimiento(LocalDate vencimiento) {
        this.vencimiento = vencimiento;
    }

    public String getNombreAlumno() {
        return nombreAlumno;
    }

    public void setNombreAlumno(String nombreAlumno) {
        this.nombreAlumno = nombreAlumno;
    }
}