package org.universidadJPA.controller;

import org.universidadJPA.data.DataCurso;
import org.universidadJPA.data.DataGenerico;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Curso;

public class CuotaController extends ControllerGenerico<Cuota, DataGenerico<Cuota>>{

    public CuotaController() {
        super(new DataGenerico<>(Cuota.class));
    }

    public void generarCuotas(CicloLectivo cl){
        //Generar las cuotas para todos los alumnos de un ciclo lectivo dado desde el mes A hasta el mes B
        //Dado un importe utilizar el importe para todas esas cuotas.

        //Verificar: 1. El cilo lectivo NO tiene alumnos. -> NADA
        //2. Ya se ha generado la cuota de ese mes (CA: Lo delego al motor BBDD?)
        //3. Si el alumno tiene BECA? -> Aplica los descuentos y la cuota debe registrar las becas aplicadas.
        //4.


    }

}
