package org.universidadJPA.controller;

import org.universidadJPA.data.DataAlumno;
import org.universidadJPA.data.DataUsuario;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.exceptions.AutenticacionException;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;
import org.universidadJPA.util.PasswordUtil;

import java.util.List;

public class UsuarioController extends ControllerGenerico<Usuario, DataUsuario> {

    private final DataAlumno alumnoDao;

    public UsuarioController() {
        super(new DataUsuario());
        this.alumnoDao = new DataAlumno();
    }

    public Usuario crearUsuario(Usuario u, String passwordPlano) {
        super.validarEntidad(u);
        if (passwordPlano == null || passwordPlano.isBlank()) {
            throw new IllegalArgumentException("La contrasena es obligatoria.");
        }
        u.setPasswordHash(PasswordUtil.hash(passwordPlano));
        return add(u);
    }

    @Override
    public Usuario add(Usuario u) {
        super.validarEntidad(u);

        if (u.getEmail() == null || u.getEmail().isBlank()) {
            throw new IllegalArgumentException("El email del usuario es obligatorio.");
        }
        if (u.getRol() == null) {
            throw new IllegalArgumentException("El rol del usuario es obligatorio.");
        }
        if (u.getPasswordHash() == null || u.getPasswordHash().isBlank()) {
            throw new IllegalArgumentException("La contrasena del usuario es obligatoria.");
        }

        u.setEmail(u.getEmail().trim().toLowerCase());

        if (((DataUsuario) dao).getByEmail(u) != null) {
            throw new ReglaNegocioException("Ya existe un usuario registrado con el email " + u.getEmail());
        }

        // Si se llamo add() directamente con texto plano, lo hasheamos antes de persistir
        if (!u.getPasswordHash().startsWith("$2")) {
            u.setPasswordHash(PasswordUtil.hash(u.getPasswordHash()));
        }

        return super.add(u);
    }

    @Override
    public Usuario update(Usuario u) {
        super.validarEntidad(u);

        if (u.getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID del usuario a actualizar.");
        }

        Usuario existente = dao.getById(u);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe un usuario con el ID " + u.getId());
        }

        if (u.getEmail() != null && !u.getEmail().isBlank()) {
            String nuevoEmail = u.getEmail().trim().toLowerCase();
            if (!nuevoEmail.equalsIgnoreCase(existente.getEmail())) {
                Usuario filtroEmail = new Usuario();
                filtroEmail.setEmail(nuevoEmail);
                Usuario otro = ((DataUsuario) dao).getByEmail(filtroEmail);
                if (otro != null && !otro.getId().equals(existente.getId())) {
                    throw new ReglaNegocioException("Ya existe un usuario registrado con el email " + nuevoEmail);
                }
                existente.setEmail(nuevoEmail);
            }
        }

        if (u.getRol() != null) {
            existente.setRol(u.getRol());
        }

        existente.setActivo(u.isActivo());

        // Preserva siempre passwordHash existente (no viene en el JSON de PUT)
        return super.update(existente);
    }

    public Usuario autenticar(Usuario u, String passwordPlano) {
        if (u == null || u.getEmail() == null || u.getEmail().isBlank()
                || passwordPlano == null || passwordPlano.isBlank()) {
            throw new IllegalArgumentException("Debe ingresar los parametros solicitados para loguearse");
        }

        Usuario usuarioEncontrado = ((DataUsuario) dao).getByEmail(u);

        if (usuarioEncontrado == null || !usuarioEncontrado.isActivo()) {
            throw new AutenticacionException("Credenciales invalidas");
        }

        if (!PasswordUtil.verificar(passwordPlano, usuarioEncontrado.getPasswordHash())) {
            throw new AutenticacionException("Credenciales invalidas");
        }

        return usuarioEncontrado;
    }

    public Usuario verificarUsuarioActivo(Usuario u) {
        if (u == null || u.getId() == null) {
            throw new AutenticacionException("Token invalido o incompleto");
        }

        Usuario usuarioEncontrado = dao.getById(u);
        if (usuarioEncontrado == null || !usuarioEncontrado.isActivo()) {
            throw new AutenticacionException("La cuenta no existe o se encuentra inactiva");
        }

        return usuarioEncontrado;
    }

    /**
     * Devuelve los alumnos vinculados a un usuario existente (ordenados por apellido, nombre y DNI).
     */
    public List<Alumno> getAlumnosVinculados(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new IllegalArgumentException("Debe indicar un ID de usuario valido.");
        }

        Usuario existente = dao.getById(usuario);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe un usuario con el ID " + usuario.getId());
        }

        return alumnoDao.getByUsuarioId(existente);
    }
}
