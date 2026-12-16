package org.universidadJPA.entities;

import com.google.gson.annotations.Expose;
import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "usuarios")
public class Usuario implements EntityInterface{

    @Expose
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Expose
    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Expose
    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false)
    private Rol rol;

    @Expose
    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "usuario", fetch = FetchType.LAZY)
    private Set<Alumno> alumnos = new HashSet<>();

    public Usuario() {}

    public Usuario(Integer id, String email, Rol rol, String passwordHash, boolean activo) {
        this.id = id;
        this.email = email;
        this.rol = rol;
        this.passwordHash = passwordHash;
        this.activo = activo;
    }

    public Set<Alumno> getAlumnos() {
        return alumnos;
    }

    public void setAlumnos(Set<Alumno> alumnos) {
        this.alumnos = alumnos;
    }

    // Sincroniza ambos lados de la relacion bidireccional Usuario <-> Alumno.
    // Es seguro ignorar el warning de metodo sin uso: forma parte de la API de dominio JPA.
    public void addAlumno(Alumno alumno) {
        if (alumno != null) {
            this.alumnos.add(alumno);
            alumno.setUsuario(this);
        }
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public void setId(Integer id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public Rol getRol() {
        return this.rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Usuario other)) return false;
        return Objects.equals(this.getEmail(), other.getEmail());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
