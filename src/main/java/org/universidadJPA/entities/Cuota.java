package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "cuotas", uniqueConstraints = {
		@UniqueConstraint(columnNames = {"alumno_id", "cicloLectivo_id", "mes"})
})
public class Cuota implements EntityInterface {

	@Expose
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	// ==========================================
	// RELACIONES HACIA ARRIBA (Con @Expose y EAGER)
	// ==========================================
	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "alumno_id", nullable = false)
	private Alumno alumno;

	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "cicloLectivo_id", nullable = false)
	private CicloLectivo cicloLectivo;

	// Opcional (nullable = true): una cuota puede generarse sin beca asignada
	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "beca_alumno_id", nullable = true)
	private BecaAlumno becaAlumno;

	// ==========================================
	// ATRIBUTOS DE LA CUOTA Y SNAPSHOT FINANCIERO
	// ==========================================
	@Expose
	@Column(name = "mes", nullable = false)
	private Integer mes;

	@Expose
	@Column(name = "importe_base", precision = 10, scale = 2, nullable = false)
	private BigDecimal importeBase;

	@Expose
	@Column(name = "porcentaje_descuento", precision = 5, scale = 2, nullable = false)
	private BigDecimal porcentajeDescuento = BigDecimal.ZERO;

	@Expose
	@Column(name = "importe", precision = 10, scale = 2, nullable = false)
	private BigDecimal importe;

	@Expose
	@Column(nullable = false)
	private LocalDate vencimiento;

	@Expose
	@Column(name = "codigoPago", unique = true)
	private String codigoPago;

	@Expose
	@Column(name = "pago_completo", nullable = false)
	private Boolean pagoCompleto = false;

	// ==========================================
	// RELACION HACIA ABAJO (Sin @Expose, cargada en memoria con EAGER)
	// ==========================================
	@OneToMany(mappedBy = "cuota", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
	private Set<Pago> pagos = new HashSet<>();

	public Cuota() {
	}

	public Cuota(Alumno alumno, CicloLectivo cicloLectivo, Integer mes, BigDecimal importeBase,
				 LocalDate vencimiento, String codigoPago, BecaAlumno becaAlumno, boolean pagoCompleto) {
		this.alumno = alumno;
		this.cicloLectivo = cicloLectivo;
		this.mes = mes;
		this.importeBase = importeBase;
		this.vencimiento = vencimiento;
		this.codigoPago = codigoPago;
		this.pagoCompleto = pagoCompleto;
		this.aplicarBeca(becaAlumno);
	}

	// ==========================================
	// LOGICA DE DOMINIO (Becas y Pagos)
	// ==========================================

	/**
	 * Asocia la beca (o null si no corresponde) y congela el porcentaje e importe final.
	 * Asume que Beca.descuento esta expresado en escala 0 a 100 (ej: 25.0 = 25%).
	 */
	public void aplicarBeca(BecaAlumno becaAlumno) {
		this.becaAlumno = becaAlumno;

		if (becaAlumno != null && becaAlumno.getBeca() != null && becaAlumno.getBeca().getDescuento() != null) {
			this.porcentajeDescuento = BigDecimal.valueOf(becaAlumno.getBeca().getDescuento())
					.setScale(2, RoundingMode.HALF_UP);
		} else {
			this.porcentajeDescuento = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
		}

		recalcularImporte();
	}

	public void recalcularImporte() {
		if (this.importeBase == null) {
			return;
		}
		BigDecimal porcentaje = (this.porcentajeDescuento != null) ? this.porcentajeDescuento : BigDecimal.ZERO;
		BigDecimal montoDescuento = this.importeBase
				.multiply(porcentaje)
				.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

		this.importe = this.importeBase.subtract(montoDescuento).setScale(2, RoundingMode.HALF_UP);
	}

	public void addPago(Pago p) {
		if (p == null) {
			return;
		}
		p.setCuota(this);
		this.pagos.add(p);
	}

	@Transient
	public BigDecimal getTotalPagado() {
		if (this.pagos == null || this.pagos.isEmpty()) {
			return BigDecimal.ZERO;
		}
		return this.pagos.stream()
				.map(Pago::getImporte)
				.filter(Objects::nonNull)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	@Transient
	public BigDecimal getSaldoPendiente() {
		if (this.importe == null) {
			return BigDecimal.ZERO;
		}
		return this.importe.subtract(this.getTotalPagado());
	}

	/**
	 * Valida en memoria contra los pagos cargados si el nuevo pago es admisible,
	 * enlaza el pago a la cuota y actualiza la bandera pagoCompleto.
	 */
	public void registrarNuevoPago(Pago nuevoPago) {
		if (Boolean.TRUE.equals(this.pagoCompleto)) {
			throw new IllegalStateException("La cuota ya se encuentra completamente pagada.");
		}
		if (nuevoPago == null || nuevoPago.getImporte() == null
				|| nuevoPago.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("El importe del pago debe ser mayor a cero.");
		}

		BigDecimal totalActual = this.getTotalPagado();
		BigDecimal acumulado = totalActual.add(nuevoPago.getImporte());

		if (acumulado.compareTo(this.importe) > 0) {
			BigDecimal saldoPendiente = this.importe.subtract(totalActual);
			throw new IllegalArgumentException("El pago excede el saldo pendiente de $" + saldoPendiente);
		}

		if (nuevoPago.getFecha() == null) {
			nuevoPago.setFecha(LocalDate.now());
		}

		if (acumulado.compareTo(this.importe) >= 0) {
			this.pagoCompleto = true;
		}

		this.addPago(nuevoPago);
	}

	@Transient
	public BigDecimal getMontoDescuento() {
		if (this.importeBase == null || this.importe == null) {
			return BigDecimal.ZERO;
		}
		return this.importeBase.subtract(this.importe);
	}

	// ==========================================
	// METODOS DE IGUALDAD (Clave Natural Compuesta)
	// ==========================================
	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Cuota)) return false;
		Cuota cuota = (Cuota) o;
		return Objects.equals(this.getAlumno(), cuota.getAlumno()) &&
				Objects.equals(this.getCicloLectivo(), cuota.getCicloLectivo()) &&
				Objects.equals(this.getMes(), cuota.getMes());
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}

	// ==========================================
	// GETTERS Y SETTERS
	// ==========================================
	@Override
	public Integer getId() { return this.id; }

	@Override
	public void setId(Integer id) { this.id = id; }

	public Alumno getAlumno() { return alumno; }
	public void setAlumno(Alumno alumno) { this.alumno = alumno; }

	public CicloLectivo getCicloLectivo() { return cicloLectivo; }
	public void setCicloLectivo(CicloLectivo cicloLectivo) { this.cicloLectivo = cicloLectivo; }

	public BecaAlumno getBecaAlumno() { return becaAlumno; }
	public void setBecaAlumno(BecaAlumno becaAlumno) { this.becaAlumno = becaAlumno; }

	public Integer getMes() { return mes; }
	public void setMes(Integer mes) { this.mes = mes; }

	public BigDecimal getImporteBase() { return importeBase; }
	public void setImporteBase(BigDecimal importeBase) { this.importeBase = importeBase; }

	public BigDecimal getPorcentajeDescuento() { return porcentajeDescuento; }
	public void setPorcentajeDescuento(BigDecimal porcentajeDescuento) { this.porcentajeDescuento = porcentajeDescuento; }

	public BigDecimal getImporte() { return importe; }
	public void setImporte(BigDecimal importe) { this.importe = importe; }

	public LocalDate getVencimiento() { return vencimiento; }
	public void setVencimiento(LocalDate vencimiento) { this.vencimiento = vencimiento; }

	public String getCodigoPago() { return codigoPago; }
	public void setCodigoPago(String codigoPago) { this.codigoPago = codigoPago; }

	public Boolean getPagoCompleto() { return pagoCompleto; }
	public void setPagoCompleto(Boolean pagoCompleto) { this.pagoCompleto = pagoCompleto; }

	public Set<Pago> getPagos() { return pagos; }
	public void setPagos(Set<Pago> pagos) { this.pagos = pagos; }
}