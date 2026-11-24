package org.universidadJPA.controller;

import jakarta.persistence.EntityManager;
import org.universidadJPA.data.*;
import org.universidadJPA.entities.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

public class CuotaController extends ControllerGenerico<Cuota, DataCuota>{

    DataAlumno alumnoDao;
    DataGenerico<CicloLectivo> cicloDao;
    DataGenerico<Inscripcion> inscripcionDao;
    public CuotaController() {
        super(new DataCuota());
        alumnoDao = new DataAlumno();
        cicloDao = new DataGenerico<>(CicloLectivo.class);
        inscripcionDao = new DataGenerico<>(Inscripcion.class);
    }

    @Override
    public Cuota add(Cuota nuevaCuota) throws Exception {
        if (nuevaCuota.getAlumno() == null || nuevaCuota.getAlumno().getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID del alumno.");
        }
        if (nuevaCuota.getCicloLectivo() == null || nuevaCuota.getCicloLectivo().getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID del ciclo lectivo.");
        }

        Inscripcion inscripcion = inscripcionDao.getById(nuevaCuota.getInscripcion());
        if(inscripcion==null) {
            throw new IllegalArgumentException("La inscripción no existe");
        }

        nuevaCuota.setInscripcion(inscripcion); //completa todos los atirbutos.

        return super.add(nuevaCuota);
    }




    public Cuota addPagoCuota(Pago p)  {
        Cuota cuota = dao.getById(p.getCuota()); // Ya trae cuota + pagos en memoria
        if (cuota == null) {
            throw new IllegalArgumentException("La cuota no existe.");
        }

        cuota.registrarNuevoPago(p); // Valida en memoria y enlaza el pago

        // El merge del update() guarda el Pago nuevo y actualiza pagoCompleto en la misma transaccion
        return dao.update(cuota);
    }

    public void generarCuotas(CicloLectivo cl){
        //Generar las cuotas para todos los alumnos de un ciclo lectivo dado desde el mes A hasta el mes B
        //Dado un importe utilizar el importe para todas esas cuotas.

        //Verificar: 1. El cilo lectivo NO tiene alumnos. -> NADA
        //2. Ya se ha generado la cuota de ese mes (CA: Lo delego al motor BBDD?) -> Si el intervalo tiene
        // cuotas no generadas pueden generarse y devolver, sin recrearlas.
        //3. Si el alumno tiene BECA? -> Aplica los descuentos y la cuota debe registrar las becas aplicadas.
        //4. Si el intervalo excede al ciclo lectivo -> Se informa error


    }




}
