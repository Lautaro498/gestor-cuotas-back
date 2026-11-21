package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "cuotas", uniqueConstraints = {@UniqueConstraint(columnNames = {"alumno_id","cicloLectivo_id", "mes" })})
public class Cuota implements EntityInterface {

	@Expose
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private  Integer id;

	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "alumno_id", nullable = false)
	private Alumno alumno;

	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "cicloLectivo_id", nullable = false)
	private CicloLectivo cicloLectivo;

	@Expose
	@Column(name="mes", nullable = false)
	private Integer mes;

	// Definir la precisión para BigDecimal previene errores de redondeo en bases de datos (ej. SQLite)
	@Expose
	@Column(precision = 10, scale = 2, nullable = false)
	private BigDecimal importe;

	@Expose
	@Column(nullable = false)
	private LocalDate vencimiento;

	// String es más seguro para códigos de pago/facturación para no perder ceros a la izquierda
	@Expose
	@Column(name = "codigoPago", unique = true)
	private String codigoPago;

	// Este campo nace en null y se actualiza al registrar el pago
	@Expose
	@Column(name = "fechaPago")
	private LocalDate fechaPago;

	@Expose
	@Column(name = "formaPago")
	private String formaPago; // Considerar usar un Enum (EFECTIVO, TRANSFERENCIA, DEBITO)

	public Cuota() {
		// TODO Auto-generated constructor stub
	}
	
	
	
	public Cuota(Alumno alumno, CicloLectivo cicloLectivo, int mes, BigDecimal importe, LocalDate vencimiento,
			String codigoPago) {
		super();
		this.alumno = alumno;
		this.cicloLectivo = cicloLectivo;
		this.mes = mes;
		this.importe = importe;
		this.vencimiento = vencimiento;
		this.codigoPago = codigoPago;
	}

	// ==========================================
	// MÉTODOS DE IGUALDAD (Clave Natural Compuesta)
	// ==========================================
	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Cuota)) return false;

		Cuota cuota = (Cuota) o;

		// Dos cuotas son idénticas si pertenecen al mismo alumno, en el mismo ciclo, para el mismo mes
		return Objects.equals(this.getAlumno(), cuota.getAlumno()) &&
				Objects.equals(this.getCicloLectivo(), cuota.getCicloLectivo()) &&
				Objects.equals(this.getMes(), cuota.getMes());
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}



	public Alumno getAlumno() {
		return alumno;
	}
	public void setAlumno(Alumno alumno) {
		this.alumno = alumno;
	}
	public CicloLectivo getCicloLectivo() {
		return cicloLectivo;
	}
	public void setCicloLectivo(CicloLectivo cicloLectivo) {
		this.cicloLectivo = cicloLectivo;
	}
	public int getMes() {
		return mes;
	}
	public void setMes(int mes) {
		this.mes = mes;
	}
	public BigDecimal getImporte() {
		return importe;
	}
	public void setImporte(BigDecimal importe) {
		this.importe = importe;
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
	public LocalDate getFechaPago() {
		return fechaPago;
	}
	public void setFechaPago(LocalDate fechaPago) {
		this.fechaPago = fechaPago;
	}
	public String getFormaPago() {
		return formaPago;
	}
	public void setFormaPago(String formaPago) {
		this.formaPago = formaPago;
	}


	@Override
	public Integer getId() {
		return this.id;
	}

	@Override
	public void setId(Integer id) {
		this.id = id;	}

	@Transient // No se guarda en la base de datos
	public boolean isPagada() {
		return this.fechaPago != null;
	}
}

