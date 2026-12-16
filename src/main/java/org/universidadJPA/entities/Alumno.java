package org.universidadJPA.entities;

import jakarta.persistence.*;
import com.google.gson.annotations.Expose;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "alumnos")
public class Alumno implements EntityInterface{

    @Expose
    @Id
    @Column(nullable = false)
    private Integer dni;

    @Expose
    @Column(name = "nombre")
    private String nombre;

    @Expose
    @Column(name = "apellido")
    private String apellido;

    @Expose
    @Column(name = "fechaNacimiento")
    private LocalDate fechaNacimiento;

    @Expose
    @Column(name = "direccion")
    private String direccion;

    @Expose
    @Column(name = "telefono")
    private String telefono;

    @Expose
    @Column(name = "email")
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;


    @OneToMany(mappedBy = "alumno")
    private Set<Inscripcion> inscripciones = new HashSet<>();

    @OneToMany(mappedBy = "alumno")
    private Set<BecaAlumno> becasAsignadas = new HashSet<>();

    public Alumno() {

    }

    public Alumno(Integer dni, String nombre, String apellido, LocalDate fechaNacimiento, String direccion, String telefono, String email) {
        this.dni = dni;
        this.nombre = nombre;
        this.apellido = apellido;
        this.fechaNacimiento = fechaNacimiento;
        this.direccion = direccion;
        this.telefono = telefono;
        this.email = email;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    @Override
    public Integer getId() {
        return dni;
    }

    @Override
    public void setId(Integer id) {
        this.dni = id;
    }


    @Override
    public String toString() {
        return "Alumno{" +
                "dni=" + dni +
                ", nombre='" + nombre + '\'' +
                ", apellido='" + apellido + '\'' +
                ", fechaNacimiento=" + fechaNacimiento +
                ", direccion='" + direccion + '\'' +
                ", telefono='" + telefono + '\'' +
                ", email='" + email + '\'' +
                '}';
    }

    public Set<Inscripcion> getInscripciones() {
        return inscripciones;
    }

    public void setInscripciones(Set<Inscripcion> inscripciones) {
        this.inscripciones = inscripciones;
    }

    // Sincroniza ambos lados de la relacion bidireccional Alumno <-> Inscripcion.
    // Es seguro ignorar el warning de metodo sin uso: forma parte de la API de dominio JPA.
    public void addInscripcion(Inscripcion insc) {
        if (insc != null) {
            this.inscripciones.add(insc);
            insc.setAlumno(this);
        }
    }

    // Es seguro ignorar el warning de metodo sin uso: getter/setter estandar JavaBean/JPA de la coleccion @OneToMany.
    public Set<BecaAlumno> getBecasAsignadas() {
        return becasAsignadas;
    }

    public void setBecasAsignadas(Set<BecaAlumno> becasAsignadas) {
        this.becasAsignadas = becasAsignadas;
    }

    // Sincroniza ambos lados de la relacion bidireccional Alumno <-> BecaAlumno.
    // Es seguro ignorar el warning de metodo sin uso: forma parte de la API de dominio JPA.
    public void addBecaAsignada(BecaAlumno b) {
        if (b != null) {
            this.becasAsignadas.add(b);
            b.setAlumno(this);
        }
    }

    public Integer getDni() {
        return dni;
    }

    public void setDni(Integer dni) {
        this.dni = dni;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }



    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }


    @Override
    public boolean equals(Object o) {
        // 1. Verificación de identidad en memoria
        if (this == o) return true;

        // 2. Uso de instanceof con pattern variable para tolerar los proxies de Hibernate
        if (!(o instanceof Alumno al)) return false;

        // 3. Uso de getters en AMBOS lados y delegación a Objects.equals
        return Objects.equals(this.getDni(), al.getDni());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
