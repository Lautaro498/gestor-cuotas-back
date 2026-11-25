package org.universidadJPA.controller;

import jakarta.persistence.EntityManager;
import org.universidadJPA.data.*;
import org.universidadJPA.entities.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class CuotaController extends ControllerGenerico<Cuota, DataCuota>{

    DataAlumno alumnoDao;
    DataGenerico<CicloLectivo> cicloDao;
    DataGenerico<Inscripcion> inscripcionDao;
    DataBecaAlumno becaAlumnoDao;
    public CuotaController() {
        super(new DataCuota());
        alumnoDao = new DataAlumno();
        cicloDao = new DataGenerico<>(CicloLectivo.class);
        inscripcionDao = new DataGenerico<>(Inscripcion.class);
        becaAlumnoDao = new DataBecaAlumno();
    }


    /**
     *
     * Verifica que el ID Inscripción exista. Valida el mes enviado, el Importe Base, y la fecha de vencimiento
     * mayor a la actual. Por defecto se asigna el pagoCompleto como false. En caso de que el Alumno contenga
     * becas se la asigna a la cuota. Se calcula su importe final y se llama al metodo del Data.
     *
     *
     * @param c Cuota
     * @return Cuota registrada con su ID.
     * @throws Exception
     *

     */
    @Override
    public Cuota add(Cuota c) throws Exception {
         //DEBO HIDRATAR EL MODELO

        //Verificar que no se asigne desde afuera un valor de descuento
        c.setPorcentajeDescuento(new BigDecimal(0));
        c.setImporteBase(c.getImporteBase() != null ? c.getImporteBase() : new BigDecimal(0) );

        //Verifico la existencia de la Inscripción
        Inscripcion inscripcion = inscripcionDao.getById(c.getInscripcion());
        if(inscripcion==null) {
            throw new IllegalArgumentException("La inscripción no existe");
        }

        c.setInscripcion(inscripcion); //completa todos los atirbutos.

        if(c.getMes() == null || !(c.getMes() <= 12  && c.getMes() >= 1)) {
            throw new IllegalArgumentException("Debe ingresar un mes valido entre 1 y 12");
        }

        if(c.getImporteBase() == null ||  c.getImporteBase().compareTo( new BigDecimal(0)) <= 0 ){
            throw new IllegalArgumentException("El importe de la cuota debe ser mayor a cero.");
        }

        if(c.getVencimiento() == null || c.getVencimiento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de vencimiento debe ser posterior a la fecha actual");
        }

        c.setPagoCompleto(false);

        //Se pioriza si el alumno tiene o no beca. No debería poder asignar un valor de descuento

        BecaAlumno becaAlumno = becaAlumnoDao.findByAlumnoAndFecha(inscripcion.getAlumno(), c.getVencimiento() );
        c.aplicarBeca(becaAlumno);


        return super.add(c);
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
