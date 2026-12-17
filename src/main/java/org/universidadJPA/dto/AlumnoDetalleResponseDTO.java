package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.Inscripcion;

public class AlumnoDetalleResponseDTO {

    @Expose
    private final AlumnoResponseDTO alumno;

    @Expose
    private final InscripcionActualDTO inscripcionActual;

    @Expose
    private final BecaAlumnoResponseDTO becaVigente;

    @Expose
    private final ResumenCuotasAlumnoDTO resumenCuotas;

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

    public InscripcionActualDTO getInscripcionActual() {
        return inscripcionActual;
    }

    public BecaAlumnoResponseDTO getBecaVigente() {
        return becaVigente;
    }

    public ResumenCuotasAlumnoDTO getResumenCuotas() {
        return resumenCuotas;
    }
}
