package org.universidadJPA.controller;

import org.universidadJPA.data.*;
import org.universidadJPA.dto.CuotaConResumenPagos;
import org.universidadJPA.dto.EstadoCuota;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.dto.ResumenCuotasDTO;
import org.universidadJPA.entities.*;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CuotaController extends ControllerGenerico<Cuota, DataCuota>{

    DataAlumno alumnoDao;
    DataGenerico<CicloLectivo> cicloDao;
    DataBecaAlumno becaAlumnoDao;
    DataInscripcion inscripcionDao;
    public CuotaController() {
        super(new DataCuota());
        alumnoDao = new DataAlumno();
        cicloDao = new DataGenerico<>(CicloLectivo.class);
        becaAlumnoDao = new DataBecaAlumno();
        inscripcionDao = new DataInscripcion();
    }


    /**
     * Verifica que el ID Inscripción exista. Valida el mes enviado, el Importe Base, y la fecha de vencimiento
     * mayor a la actual. Por defecto se asigna el pagoCompleto como false. En caso de que el Alumno contenga
     * becas se la asigna a la cuota. Se calcula su importe final y se llama al metodo del Data.
     *
     * @param c Cuota
     * @return Cuota registrada con su ID.
     */
    @Override
    public Cuota add(Cuota c) {
        super.validarEntidad(c);

        //Verificar que no se asigne desde afuera un valor de descuento
        c.setPorcentajeDescuento(new BigDecimal(0));
        c.setImporteBase(c.getImporteBase() != null ? c.getImporteBase() : new BigDecimal(0));

        if (c.getInscripcion() == null) {
            throw new IllegalArgumentException("Debe indicar una inscripcion valida.");
        }

        //Verifico la existencia de la Inscripción (hidratada con alumno y cicloLectivo)
        Inscripcion inscripcion = inscripcionDao.getById(c.getInscripcion());
        if (inscripcion == null) {
            throw new RecursoNoEncontradoException("La inscripción no existe");
        }

        c.setInscripcion(inscripcion);

        if (c.getMes() == null || !(c.getMes() <= 12 && c.getMes() >= 1)) {
            throw new IllegalArgumentException("Debe ingresar un mes valido entre 1 y 12");
        }

        if (c.getImporteBase() == null || c.getImporteBase().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El importe de la cuota debe ser mayor a cero.");
        }

        if (c.getVencimiento() == null || c.getVencimiento().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de vencimiento debe ser posterior a la fecha actual");
        }

        c.setPagoCompleto(false);

        BecaAlumno becaAlumno = becaAlumnoDao.findByAlumnoAndFecha(inscripcion.getAlumno(), c.getVencimiento());
        c.aplicarBeca(becaAlumno);

        return super.add(c);
    }

    @Override
    public Cuota update(Cuota c) {
        super.validarEntidad(c);

        if (c.getId() == null) {
            throw new IllegalArgumentException("Debe indicar el ID de la cuota a actualizar.");
        }

        Cuota existente = dao.getById(c);
        if (existente == null) {
            throw new RecursoNoEncontradoException("No existe una cuota con el ID " + c.getId());
        }

        if (c.getInscripcion() != null && c.getInscripcion().getId() != null) {
            Inscripcion inscripcion = inscripcionDao.getById(c.getInscripcion());
            if (inscripcion == null) {
                throw new RecursoNoEncontradoException("La inscripción indicada no existe.");
            }
            existente.setInscripcion(inscripcion);
        }

        if (c.getBecaAlumno() != null && c.getBecaAlumno().getId() != null) {
            BecaAlumno becaAlumno = becaAlumnoDao.getById(c.getBecaAlumno());
            if (becaAlumno == null) {
                throw new RecursoNoEncontradoException("La asignacion de beca indicada no existe.");
            }
            existente.setBecaAlumno(becaAlumno);
        } else if (c.getBecaAlumno() == null) {
            existente.setBecaAlumno(null);
        }

        if (c.getMes() != null) {
            if (c.getMes() < 1 || c.getMes() > 12) {
                throw new IllegalArgumentException("Debe ingresar un mes valido entre 1 y 12.");
            }
            existente.setMes(c.getMes());
        }
        if (c.getImporteBase() != null) {
            if (c.getImporteBase().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("El importe base de la cuota debe ser mayor a cero.");
            }
            existente.setImporteBase(c.getImporteBase());
        }
        if (c.getPorcentajeDescuento() != null) {
            existente.setPorcentajeDescuento(c.getPorcentajeDescuento());
        }
        if (c.getImporte() != null) {
            existente.setImporte(c.getImporte());
        }
        if (c.getVencimiento() != null) {
            existente.setVencimiento(c.getVencimiento());
        }
        if (c.getCodigoPago() != null) {
            existente.setCodigoPago(c.getCodigoPago());
        }
        if (c.getPagoCompleto() != null) {
            existente.setPagoCompleto(c.getPagoCompleto());
        }

        // Preserva pagos existentes en 'existente' y devuelve entidad completamente hidratada
        super.update(existente);
        return dao.getById(existente);
    }

    public List<CuotaConResumenPagos> buscarCuotasConResumen(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado
    ) {
        validarFiltrosCuota(alumnoDni, mes);
        return ((DataCuota) dao).buscarConResumen(alumnoDni, cicloId, mes, estado);
    }

    public PaginaDTO<CuotaConResumenPagos> buscarCuotasConResumenPaginado(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        validarFiltrosCuota(alumnoDni, mes);
        return ((DataCuota) dao).buscarConResumenPaginado(alumnoDni, cicloId, mes, estado, paginacion);
    }

    public ResumenCuotasDTO getResumenCuotas(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado
    ) {
        validarFiltrosCuota(alumnoDni, mes);
        return ((DataCuota) dao).getResumenGeneral(alumnoDni, cicloId, mes, estado);
    }

    public List<Cuota> buscarCuotas(Integer alumnoDni, Integer cicloId, Integer mes, EstadoCuota estado) {
        validarFiltrosCuota(alumnoDni, mes);
        return ((DataCuota) dao).buscar(alumnoDni, cicloId, mes, estado);
    }

    public PaginaDTO<Cuota> buscarCuotasPaginado(
            Integer alumnoDni,
            Integer cicloId,
            Integer mes,
            EstadoCuota estado,
            PageRequest paginacion
    ) {
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }
        validarFiltrosCuota(alumnoDni, mes);
        return ((DataCuota) dao).buscarPaginado(alumnoDni, cicloId, mes, estado, paginacion);
    }

    private void validarFiltrosCuota(Integer alumnoDni, Integer mes) {
        if (mes != null && (mes < 1 || mes > 12)) {
            throw new IllegalArgumentException("El parametro 'mes' debe estar comprendido entre 1 y 12.");
        }
        if (alumnoDni != null) {
            Alumno alumnoFiltro = new Alumno();
            alumnoFiltro.setDni(alumnoDni);
            if (alumnoDao.getById(alumnoFiltro) == null) {
                throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + alumnoDni);
            }
        }
    }

    public List<Cuota> getCuotasByAlumno(Alumno a) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar un alumno con DNI valido.");
        }

        Alumno alumnoExistente = alumnoDao.getById(a);
        if (alumnoExistente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + a.getDni());
        }

        return ((DataCuota) dao).getByAlumno(alumnoExistente);
    }

    public PaginaDTO<Cuota> getCuotasByAlumnoPaginado(Alumno a, PageRequest paginacion) {
        if (a == null || a.getDni() == null) {
            throw new IllegalArgumentException("Debe indicar un alumno con DNI valido.");
        }
        if (paginacion == null) {
            throw new IllegalArgumentException("Debe indicar los parametros de paginacion.");
        }

        Alumno alumnoExistente = alumnoDao.getById(a);
        if (alumnoExistente == null) {
            throw new RecursoNoEncontradoException("No existe un alumno registrado con el DNI " + a.getDni());
        }

        return ((DataCuota) dao).getByAlumnoPaginado(alumnoExistente, paginacion);
    }

    public List<Cuota> generarCuotas(CicloLectivo cl, Integer mesDesde, Integer mesHasta, BigDecimal importeBase){
        List<Cuota> cuotasGenerar = new ArrayList<>();

        if (importeBase == null || importeBase.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Debe ingresar un importe valido");
        }

        if (mesDesde == null || mesHasta == null) {
            throw new IllegalArgumentException("Debe indicar mesDesde y mesHasta");
        }

        if (cl == null || cl.getId() == null) {
            throw new IllegalArgumentException("El ciclo lectivo debe contener un ID");
        }

        CicloLectivo cicloLectivo = cicloDao.getById(cl);

        if (cicloLectivo == null) {
            throw new RecursoNoEncontradoException("El ciclo lectivo es inexistente");
        }

        validarIntervaloMeses(mesDesde, mesHasta, cicloLectivo.getAnioLectivo());

        List<Inscripcion> inscripciones = inscripcionDao.getByCicloLectivo(cicloLectivo);

        if (inscripciones.isEmpty()) {
            throw new ReglaNegocioException("El ciclo lectivo no tiene inscripciones registradas");
        }

        for (Inscripcion insc : inscripciones) {
            for (int m = mesDesde; m <= mesHasta; m++) {
                Cuota c = new Cuota();
                c.setInscripcion(insc);
                c.setImporteBase(importeBase);
                c.setMes(m);
                c.setPagoCompleto(false);
                //Se vencen el 25 del mes que le toca.
                LocalDate vto = LocalDate.of(cicloLectivo.getAnioLectivo().getAnio(), m, 25);
                c.setVencimiento(vto);
                c.setCodigoPago(insc.getAlumno().getDni().toString() + '-' + m + '-' + vto.getYear());

                BecaAlumno becaAlumno = becaAlumnoDao.findByAlumnoAndFecha(insc.getAlumno(), vto);
                c.aplicarBeca(becaAlumno);

                cuotasGenerar.add(c);
            }
        }

        return ((DataCuota) dao).generarCuotasDesdeListado(cuotasGenerar);
    }

    private void validarIntervaloMeses(Integer mesDesde, Integer mesHasta, AnioLectivo anioLectivo) {
        if (mesDesde == null || mesHasta == null) {
            throw new IllegalArgumentException("Debe ingresar tanto el mes de inicio como el mes de fin.");
        }

        if (mesDesde < 1 || mesDesde > 12 || mesHasta < 1 || mesHasta > 12) {
            throw new IllegalArgumentException("Los meses deben estar comprendidos entre 1 y 12.");
        }

        // Se permite mesDesde == mesHasta para generar un único mes
        if (mesDesde > mesHasta) {
            throw new IllegalArgumentException(
                    "El mes desde (" + mesDesde + ") no puede ser posterior al mes hasta (" + mesHasta + ")."
            );
        }

        if (anioLectivo != null && anioLectivo.getFechaInicio() != null && anioLectivo.getFechaFin() != null) {
            int mesInicioLectivo = anioLectivo.getFechaInicio().getMonthValue();
            int mesFinLectivo = anioLectivo.getFechaFin().getMonthValue();

            if (mesDesde < mesInicioLectivo || mesHasta > mesFinLectivo) {
                throw new IllegalArgumentException(
                        "El intervalo (" + mesDesde + " a " + mesHasta + ") excede el rango del año lectivo "
                                + anioLectivo.getAnio() + " (" + mesInicioLectivo + " a " + mesFinLectivo + ")."
                );
            }
        }
    }
}
