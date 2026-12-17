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
        this.saldoPendiente = (cuota.getImporte() != null)
                ? cuota.getImporte().subtract(pagado).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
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

    public Integer getCantidadPagos() {
        return cantidadPagos;
    }

    public String getEstado() {
        return estado;
    }

    public List<PagoItemDTO> getPagos() {
        return pagos;
    }
}
