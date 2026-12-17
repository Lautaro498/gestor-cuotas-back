package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.Beca;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Curso;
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
    private Integer anio;

    @Expose
    private Integer nivel;

    @Expose
    private Integer division;

    @Expose
    private Integer becaAlumnoId;

    @Expose
    private String becaTipo;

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
    private Integer cantidadPagos;

    @Expose
    private String estado;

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

    /**
     * Constructor optimizado para listados de cuotas: usa los agregados (totalPagado, cantidadPagos)
     * calculados en BD sin tocar la coleccion LAZY cuota.getPagos() y deja pagos = null (omitido por Gson).
     */
    public CuotaResponseDTO(Cuota cuota, BigDecimal totalPagado, int cantidadPagos) {
        if (cuota == null) {
            return;
        }
        poblarDatosBase(cuota);

        BigDecimal pagado = (totalPagado != null ? totalPagado : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        this.totalPagado = pagado;
        BigDecimal saldo = (cuota.getImporte() != null)
                ? cuota.getImporte().subtract(pagado).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.saldoPendiente = saldo;
        this.cantidadPagos = cantidadPagos;
        this.estado = EstadoCuota.calcularEstado(cuota.getPagoCompleto(), cuota.getVencimiento(), pagado).name();
        this.pagos = null;
    }

    /**
     * Constructor completo para operaciones puntuales (GET /{id}, POST, PUT, POST /generar)
     * donde la coleccion pagos ya esta inicializada en memoria.
     */
    public CuotaResponseDTO(Cuota cuota) {
        if (cuota == null) {
            return;
        }
        poblarDatosBase(cuota);

        BigDecimal pagado = cuota.getTotalPagado().setScale(2, RoundingMode.HALF_UP);
        this.totalPagado = pagado;
        this.saldoPendiente = cuota.getSaldoPendiente().setScale(2, RoundingMode.HALF_UP);

        Set<Pago> pagosRealizados = cuota.getPagos();
        this.cantidadPagos = (pagosRealizados != null) ? pagosRealizados.size() : 0;
        this.estado = EstadoCuota.calcularEstado(cuota.getPagoCompleto(), cuota.getVencimiento(), pagado).name();

        if (pagosRealizados != null && !pagosRealizados.isEmpty()) {
            this.pagos = pagosRealizados.stream()
                    .sorted(Comparator
                            .comparing(Pago::getFecha, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Pago::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(PagoItemDTO::new)
                    .toList();
        }
    }

    private void poblarDatosBase(Cuota cuota) {
        this.id = cuota.getId();
        this.mes = cuota.getMes();
        this.importeBase = cuota.getImporteBase();
        this.porcentajeDescuento = cuota.getPorcentajeDescuento();
        this.montoDescuento = cuota.getMontoDescuento().setScale(2, RoundingMode.HALF_UP);
        this.importe = cuota.getImporte();
        this.vencimiento = cuota.getVencimiento();
        this.codigoPago = cuota.getCodigoPago();
        this.pagoCompleto = cuota.getPagoCompleto();

        Inscripcion inscripcion = cuota.getInscripcion();
        if (inscripcion != null) {
            this.inscripcionId = inscripcion.getId();

            Alumno alumno = inscripcion.getAlumno();
            if (alumno != null) {
                this.alumnoDni = alumno.getDni();
                this.nombreAlumno = DtoFormatUtil.formatearNombreAlumno(alumno);
            }

            CicloLectivo ciclo = inscripcion.getCicloLectivo();
            if (ciclo != null) {
                this.cicloLectivoId = ciclo.getId();

                AnioLectivo anioLectivo = ciclo.getAnioLectivo();
                if (anioLectivo != null) {
                    this.anio = anioLectivo.getAnio();
                }

                Curso curso = ciclo.getCurso();
                if (curso != null) {
                    this.nivel = curso.getNivel();
                    this.division = curso.getDivision();
                }
            }
        }

        BecaAlumno becaAlumno = cuota.getBecaAlumno();
        if (becaAlumno != null) {
            this.becaAlumnoId = becaAlumno.getId();
            Beca beca = becaAlumno.getBeca();
            if (beca != null) {
                this.becaTipo = beca.getTipo();
            }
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

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }

    public Integer getNivel() {
        return nivel;
    }

    public void setNivel(Integer nivel) {
        this.nivel = nivel;
    }

    public Integer getDivision() {
        return division;
    }

    public void setDivision(Integer division) {
        this.division = division;
    }

    public Integer getBecaAlumnoId() {
        return becaAlumnoId;
    }

    public void setBecaAlumnoId(Integer becaAlumnoId) {
        this.becaAlumnoId = becaAlumnoId;
    }

    public String getBecaTipo() {
        return becaTipo;
    }

    public void setBecaTipo(String becaTipo) {
        this.becaTipo = becaTipo;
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

    public Integer getCantidadPagos() {
        return cantidadPagos;
    }

    public void setCantidadPagos(Integer cantidadPagos) {
        this.cantidadPagos = cantidadPagos;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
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
