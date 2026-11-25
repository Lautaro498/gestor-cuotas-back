package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;
import org.hibernate.annotations.Formula;

import java.util.*;

@Entity
@Table(name = "ciclosLectivos", uniqueConstraints = {@UniqueConstraint(columnNames = {"anioLectivo_id", "curso_id"})})
public class CicloLectivo implements EntityInterface {
	@Expose
	@Id
	@GeneratedValue( strategy = GenerationType.IDENTITY)
	private Integer id;

	//Un cicloLectivo corresponde a un anioLectivo
	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "anioLectivo_id", nullable = false)
	private AnioLectivo anioLectivo;

	//Un cicloLectivo corresponde a un curso. Un curso corresponde a muchos ciclosLectivos
	@Expose
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "curso_id", nullable = false)
	private Curso curso;

	@Expose
	private int salon;

	@Expose
	@Formula("(SELECT COUNT(*) FROM inscripciones i WHERE i.ciclolectivo_id = id AND i.activo = TRUE)")
	private Integer cantidadAlumnos;


	@Expose
	private String preceptor;

	@OneToMany(mappedBy = "cicloLectivo", cascade = CascadeType.ALL, orphanRemoval = true)
	private Set<Inscripcion> inscripciones = new HashSet<>();


	public CicloLectivo() {
	}

	public CicloLectivo(AnioLectivo anioLectivo, Curso curso, int salon, String preceptor) {
		super();
		this.anioLectivo = anioLectivo;
		this.curso = curso;
		this.salon = salon;
		this.preceptor = preceptor;

	}

	public AnioLectivo getAnioLectivo() {
		return anioLectivo;
	}

	public void setAnioLectivo(AnioLectivo anioLectivo) {
		this.anioLectivo = anioLectivo;
	}

	public Curso getCurso() {
		return curso;
	}

	public void setCurso(Curso curso) {
		this.curso = curso;
	}

	public int getSalon() {
		return salon;
	}

	public void setSalon(int salon) {
		this.salon = salon;
	}

	public String getPreceptor() {
		return preceptor;
	}

	public void setPreceptor(String preceptor) {
		this.preceptor = preceptor;
	}
	
	public Integer getCantidadAlumnos() {
		return this.cantidadAlumnos;
	}
	


	public Set<Inscripcion> getInscripciones() {
		return inscripciones;
	}

	public void setInscripciones(Set<Inscripcion> inscripciones) {
		this.inscripciones = inscripciones;
	}

	public void addInscripcion(Inscripcion insc) {
		this.inscripciones.add(insc);
	}

	// ==========================================
	// MÉTODOS DE IGUALDAD (Clave Natural Compuesta)
	// ==========================================
	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof CicloLectivo)) return false;

		CicloLectivo that = (CicloLectivo) o;

		// La igualdad de negocio la define la combinación exacta del Año y el Curso
		return ( Objects.equals(this.getAnioLectivo(), that.getAnioLectivo()) && 	Objects.equals(this.getCurso(), that.getCurso()) );
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}


	@Override
	public Integer getId() {
		return this.id;
	}

	@Override
	public void setId(Integer id) {
		this.id = id;
	}
}
