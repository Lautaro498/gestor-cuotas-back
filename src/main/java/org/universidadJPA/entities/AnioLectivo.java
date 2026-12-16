package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;

import java.time.LocalDate;

@Entity()
@Table(name = "aniosLectivos")
public class AnioLectivo implements EntityInterface{

	@Expose
	@Id()
	@Column(nullable = false)
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	// Tu antigua clave primaria, ahora tratada como una clave de negocio única
	// updatable = false asegura que nadie pueda cambiar el año una vez creado
	@Expose
	@Column(name = "anio", unique = true, nullable = false, updatable = false)
	private Integer anio;

	@Expose
	private LocalDate fechaInicio;

	@Expose
	private LocalDate fechaFin;
	

	public AnioLectivo() {
	}
	
	

	public AnioLectivo(int anio, LocalDate fechaInicio, LocalDate fechaFin) {
		super();
		this.anio = anio;
		this.fechaInicio = fechaInicio;
		this.fechaFin = fechaFin;
	}



	public Integer getAnio() {
		return anio;
	}

	public void setAnio(int anio) {
		this.anio = anio;
	}

	public LocalDate getFechaInicio() {
		return fechaInicio;
	}

	// Es seguro ignorar el warning de metodo sin uso: setter estandar JavaBean/JPA de propiedad @Expose.
	public void setFechaInicio(LocalDate fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	public LocalDate getFechaFin() {
		return fechaFin;
	}

	// Es seguro ignorar el warning de metodo sin uso: setter estandar JavaBean/JPA de propiedad @Expose.
	public void setFechaFin(LocalDate fechaFin) {
		this.fechaFin = fechaFin;
	}


	@Override
	public Integer getId() {
		return this.id;
	}

	@Override
	public void setId(Integer id) {
		this.id = id;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		AnioLectivo comparando = (AnioLectivo) o;
		// Son el mismo si tienen el mismo año
		return (anio != null && anio.equals(comparando.getAnio()));
	}

	@Override
	public int hashCode() {
		// Si usas Hibernate, es buena práctica devolver un valor constante
		// o basarlo exclusivamente en el campo inmutable (anio)
		return getClass().hashCode();
	}
}
