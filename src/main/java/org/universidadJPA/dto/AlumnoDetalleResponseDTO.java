package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.Inscripcion;

public class AlumnoDetalleResponseDTO {

    @Expose
    private AlumnoResponseDTO alumno;

    @Expose
    private InscripcionActualDTO inscripcionActual;

    @Expose
    private BecaAlumnoResponseDTO becaVigente;

    @Expose
    private ResumenCuotasAlumnoDTO resumenCuotas;

    public AlumnoDetalleResponseDTO() {
        this.resumenCuotas = new ResumenCuotasAlumnoDTO();
    }

    public AlumnoDetalleResponseDTO(
            Alumno alumno,
            boolean incluirVinculoUsuario,
            Inscripcion inscripcionActual,
            BecaAlumno becaVigente,
            ResumenCuotasAlumnoDTO resumenCuotas
    ) {
        this.alumno = (alumno != null) ? new AlumnoResponseDTO(alumno, incluirVinculoUsuario) : null;
        this.inscripcionActual = (inscripcionActual != null) ? new InscripcionActualDTO(inscripcionActual) : null;
        this.becaVigente = (becaVigente != null) ? new BecaAlumnoResponseDTO(becaVigente) : null;
        this.resumenCuotas = (resumenCuotas != null) ? resumenCuotas : new ResumenCuotasAlumnoDTO();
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

    public ResumenCuotasAlumnoDTO getResumenCuotas() {
        return resumenCuotas;
    }

    public void setResumenCuotas(ResumenCuotasAlumnoDTO resumenCuotas) {
        this.resumenCuotas = resumenCuotas;
    }
}
