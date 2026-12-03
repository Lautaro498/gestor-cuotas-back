package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;

import java.util.Objects;


@Entity
@Table(name = "cursos", uniqueConstraints = {@UniqueConstraint(columnNames = {"nivel", "division"})})
public class Curso implements EntityInterface{

	@Expose
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Expose
	@Column(name = "nivel", nullable = false)
	private Integer nivel;

	@Expose
	@Column(name = "division", nullable = false) //, length = 1
	private Integer division;
	
	public Curso() {
		// TODO Auto-generated constructor stub
	}
	
	public Curso(int nivel, int division) {
		this.nivel=nivel;
		this.division=division;
	}

	public Integer getId() {
		return id;
	}


	public void setId(Integer id) {
		this.id = id;
	}
	
	public Integer getDivision() {
		return division;
	}
	
	public Integer getNivel() {
		return nivel;
	}
	
	public void setDivision(Integer division) {
		this.division = division;
	}
	
	public void setNivel(Integer nivel) {
		this.nivel = nivel;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Curso curso = (Curso) o;
		return ( Objects.equals(nivel, curso.nivel) && Objects.equals(division, curso.division) );
	}

	@Override
	public int hashCode() {
		// Genera el hash estático para la clase, ignorando el id autogeneradoE
		// return Objects.hash(nivel, division);
		// Solo si nunca van a cambiar.
		//TODO verificar hash.
		return getClass().hashCode();
	}

}
