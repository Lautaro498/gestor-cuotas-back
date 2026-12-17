package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;

import java.time.LocalDate;

public class InscripcionResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer alumnoDni;

    @Expose
    private String nombreAlumno;

    @Expose
    private Integer cicloLectivoId;

    @Expose
    private Integer anio;

    @Expose
    private Integer nivel;

    @Expose
    private Integer division;

    @Expose
    private Integer salon;

    @Expose
    private String preceptor;

    @Expose
    private LocalDate fechaInscripcion;

    @Expose
    private Boolean activo;

    @Expose
    private String motivoBaja;

    public InscripcionResponseDTO(Inscripcion inscripcion) {
        if (inscripcion == null) {
            return;
        }
        this.id = inscripcion.getId();
        this.fechaInscripcion = inscripcion.getFechaInscripcion();
        this.activo = inscripcion.getActivo();
        this.motivoBaja = inscripcion.getMotivoBaja();

        Alumno alumno = inscripcion.getAlumno();
        if (alumno != null) {
            this.alumnoDni = alumno.getDni();
            this.nombreAlumno = DtoFormatUtil.formatearNombreAlumno(alumno);
        }

        CicloLectivo ciclo = inscripcion.getCicloLectivo();
        if (ciclo != null) {
            this.cicloLectivoId = ciclo.getId();
            this.salon = ciclo.getSalon();
            this.preceptor = ciclo.getPreceptor();

            AnioLectivo anioLectivo = ciclo.getAnioLectivo();
            if (anioLectivo != null) {
                this.anio = anioLectivo.getAnio();
            }

            Curso curso = ciclo.getCurso();
            if (curso != null) {
                this.nivel = curso.getNivel();
                this.division = curso.getDivision();
            }
        }
    }
}
