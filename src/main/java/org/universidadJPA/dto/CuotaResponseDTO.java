package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class CuotaResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer inscripcionId;

    @Expose
    private Integer alumnoDni;

    @Expose
    private String nombreAlumno;

    @Expose
    private Integer cicloLectivoId;

    @Expose
    private Integer becaAlumnoId;

    @Expose
    private Integer mes;

    @Expose
    private BigDecimal importeBase;

    @Expose
    private BigDecimal porcentajeDescuento;

    @Expose
    private BigDecimal montoDescuento;

    @Expose
    private BigDecimal importe;

    @Expose
    private BigDecimal totalPagado;

    @Expose
    private BigDecimal saldoPendiente;

    @Expose
    private LocalDate vencimiento;

    @Expose
    private String codigoPago;

    @Expose
    private Boolean pagoCompleto;

    @Expose
    private List<PagoItemDTO> pagos;

    public CuotaResponseDTO() {
    }

    public CuotaResponseDTO(Cuota cuota) {
        if (cuota == null) {
            return;
        }
        this.id = cuota.getId();
        this.mes = cuota.getMes();
        this.importeBase = cuota.getImporteBase();
        this.porcentajeDescuento = cuota.getPorcentajeDescuento();
        this.montoDescuento = cuota.getMontoDescuento().setScale(2, RoundingMode.HALF_UP);
        this.importe = cuota.getImporte();
        this.totalPagado = cuota.getTotalPagado().setScale(2, RoundingMode.HALF_UP);
        this.saldoPendiente = cuota.getSaldoPendiente().setScale(2, RoundingMode.HALF_UP);
        this.vencimiento = cuota.getVencimiento();
        this.codigoPago = cuota.getCodigoPago();
        this.pagoCompleto = cuota.getPagoCompleto();

        Inscripcion inscripcion = cuota.getInscripcion();
        if (inscripcion != null) {
            this.inscripcionId = inscripcion.getId();

            Alumno alumno = inscripcion.getAlumno();
            if (alumno != null) {
                this.alumnoDni = alumno.getDni();
                String nombre = alumno.getNombre() != null ? alumno.getNombre() : "";
                String apellido = alumno.getApellido() != null ? alumno.getApellido() : "";
                String nombreCompleto = (nombre + " " + apellido).trim();
                this.nombreAlumno = nombreCompleto.isEmpty() ? null : nombreCompleto;
            }

            CicloLectivo ciclo = inscripcion.getCicloLectivo();
            if (ciclo != null) {
                this.cicloLectivoId = ciclo.getId();
            }
        }

        BecaAlumno becaAlumno = cuota.getBecaAlumno();
        if (becaAlumno != null) {
            this.becaAlumnoId = becaAlumno.getId();
        }

        Set<Pago> pagosRealizados = cuota.getPagos();
        if (pagosRealizados != null && !pagosRealizados.isEmpty()) {
            this.pagos = pagosRealizados.stream()
                    .sorted(Comparator
                            .comparing(Pago::getFecha, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Pago::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(PagoItemDTO::new)
                    .toList();
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getInscripcionId() {
        return inscripcionId;
    }

    public void setInscripcionId(Integer inscripcionId) {
        this.inscripcionId = inscripcionId;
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

    public Integer getCicloLectivoId() {
        return cicloLectivoId;
    }

    public void setCicloLectivoId(Integer cicloLectivoId) {
        this.cicloLectivoId = cicloLectivoId;
    }

    public Integer getBecaAlumnoId() {
        return becaAlumnoId;
    }

    public void setBecaAlumnoId(Integer becaAlumnoId) {
        this.becaAlumnoId = becaAlumnoId;
    }

    public Integer getMes() {
        return mes;
    }

    public void setMes(Integer mes) {
        this.mes = mes;
    }

    public BigDecimal getImporteBase() {
        return importeBase;
    }

    public void setImporteBase(BigDecimal importeBase) {
        this.importeBase = importeBase;
    }

    public BigDecimal getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public void setPorcentajeDescuento(BigDecimal porcentajeDescuento) {
        this.porcentajeDescuento = porcentajeDescuento;
    }

    public BigDecimal getMontoDescuento() {
        return montoDescuento;
    }

    public void setMontoDescuento(BigDecimal montoDescuento) {
        this.montoDescuento = montoDescuento;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    public BigDecimal getTotalPagado() {
        return totalPagado;
    }

    public void setTotalPagado(BigDecimal totalPagado) {
        this.totalPagado = totalPagado;
    }

    public BigDecimal getSaldoPendiente() {
        return saldoPendiente;
    }

    public void setSaldoPendiente(BigDecimal saldoPendiente) {
        this.saldoPendiente = saldoPendiente;
    }

    public LocalDate getVencimiento() {
        return vencimiento;
    }

    public void setVencimiento(LocalDate vencimiento) {
        this.vencimiento = vencimiento;
    }

    public String getCodigoPago() {
        return codigoPago;
    }

    public void setCodigoPago(String codigoPago) {
        this.codigoPago = codigoPago;
    }

    public Boolean getPagoCompleto() {
        return pagoCompleto;
    }

    public void setPagoCompleto(Boolean pagoCompleto) {
        this.pagoCompleto = pagoCompleto;
    }

    public List<PagoItemDTO> getPagos() {
        return pagos;
    }

    public void setPagos(List<PagoItemDTO> pagos) {
        this.pagos = pagos;
    }
}
