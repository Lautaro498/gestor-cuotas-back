package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.entities.Pago;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class PagoResponseDTO {

    @Expose
    private Integer id;

    @Expose
    private Integer cuotaId;

    @Expose
    private Integer alumnoDni;

    @Expose
    private String nombreAlumno;

    @Expose
    private String codigoPago;

    @Expose
    private Integer mes;

    @Expose
    private Integer anio;

    @Expose
    private LocalDate fecha;

    @Expose
    private String formaPago;

    @Expose
    private BigDecimal importe;

    @Expose
    private Boolean cuotaPagoCompleto;

    @Expose
    private BigDecimal cuotaSaldoPendiente;

    public PagoResponseDTO(Pago pago) {
        if (pago == null) {
            return;
        }
        this.id = pago.getId();
        this.fecha = pago.getFecha();
        this.formaPago = pago.getFormaPago();
        this.importe = pago.getImporte();

        Cuota cuota = pago.getCuota();
        if (cuota != null) {
            this.cuotaId = cuota.getId();
            this.codigoPago = cuota.getCodigoPago();
            this.mes = cuota.getMes();
            this.cuotaPagoCompleto = cuota.getPagoCompleto();
            if (cuota.getImporte() != null) {
                this.cuotaSaldoPendiente = cuota.getSaldoPendiente().setScale(2, RoundingMode.HALF_UP);
            }

            Inscripcion inscripcion = cuota.getInscripcion();
            if (inscripcion != null) {
                Alumno alumno = inscripcion.getAlumno();
                if (alumno != null) {
                    this.alumnoDni = alumno.getDni();
                    this.nombreAlumno = DtoFormatUtil.formatearNombreAlumno(alumno);
                }

                CicloLectivo ciclo = inscripcion.getCicloLectivo();
                if (ciclo != null) {
                    AnioLectivo anioLectivo = ciclo.getAnioLectivo();
                    if (anioLectivo != null) {
                        this.anio = anioLectivo.getAnio();
                    }
                }
            }
        }
    }
}
