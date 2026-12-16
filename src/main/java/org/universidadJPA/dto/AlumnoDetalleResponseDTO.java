package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Inscripcion;

import java.util.ArrayList;
import java.util.List;

public class AlumnoDetalleResponseDTO {

    @Expose
    private AlumnoResponseDTO alumno;

    @Expose
    private InscripcionActualDTO inscripcionActual;

    @Expose
    private BecaAlumnoResponseDTO becaVigente;

    @Expose
    private List<CuotaResponseDTO> cuotas;

    public AlumnoDetalleResponseDTO() {
        this.cuotas = new ArrayList<>();
    }

    public AlumnoDetalleResponseDTO(
            Alumno alumno,
            boolean incluirVinculoUsuario,
            Inscripcion inscripcionActual,
            BecaAlumno becaVigente,
            List<Cuota> cuotas
    ) {
        this.alumno = (alumno != null) ? new AlumnoResponseDTO(alumno, incluirVinculoUsuario) : null;
        this.inscripcionActual = (inscripcionActual != null) ? new InscripcionActualDTO(inscripcionActual) : null;
        this.becaVigente = (becaVigente != null) ? new BecaAlumnoResponseDTO(becaVigente) : null;
        this.cuotas = (cuotas != null)
                ? cuotas.stream().map(CuotaResponseDTO::new).toList()
                : new ArrayList<>();
    }

    public AlumnoResponseDTO getAlumno() {
        return alumno;
    }

    public void setAlumno(AlumnoResponseDTO alumno) {
        this.alumno = alumno;
    }

    public InscripcionActualDTO getInscripcionActual() {
        return inscripcionActual;
    }

    public void setInscripcionActual(InscripcionActualDTO inscripcionActual) {
        this.inscripcionActual = inscripcionActual;
    }

    public BecaAlumnoResponseDTO getBecaVigente() {
        return becaVigente;
    }

    public void setBecaVigente(BecaAlumnoResponseDTO becaVigente) {
        this.becaVigente = becaVigente;
    }

    public List<CuotaResponseDTO> getCuotas() {
        return cuotas;
    }

    public void setCuotas(List<CuotaResponseDTO> cuotas) {
        this.cuotas = cuotas;
    }
}
