package org.universidadJPA;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.universidadJPA.controller.AlumnoController;
import org.universidadJPA.controller.BecaAlumnoController;
import org.universidadJPA.controller.CuotaController;
import org.universidadJPA.controller.InscripcionController;
import org.universidadJPA.controller.PagoController;
import org.universidadJPA.data.EntityManagerUtil;
import org.universidadJPA.dto.AlumnoDetalleResponseDTO;
import org.universidadJPA.dto.EstadoCuota;
import org.universidadJPA.dto.PageRequest;
import org.universidadJPA.dto.PaginaDTO;
import org.universidadJPA.entities.*;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FiltrosYLegajoIntegracionTest {

    private static AlumnoController alumnoController;
    private static InscripcionController inscripcionController;
    private static CuotaController cuotaController;
    private static PagoController pagoController;
    private static BecaAlumnoController becaAlumnoController;

    private static CicloLectivo ciclo2025;
    private static CicloLectivo ciclo2026;
    private static CicloLectivo ciclo2027;
    private static Inscripcion inscAlumno1_2025;
    private static Inscripcion inscAlumno1_2026;
    private static Inscripcion inscAlumno2_2026;
    private static Cuota cuotaPagada;
    private static Cuota cuotaParcial;
    private static Cuota cuotaVencida;
    private static Cuota cuotaPendiente;

    @BeforeAll
    static void setUpDatabase() {
        EntityManagerUtil.resetPersistenceUnit("UniversidadTestPU");

        alumnoController = new AlumnoController();
        inscripcionController = new InscripcionController();
        cuotaController = new CuotaController();
        pagoController = new PagoController();
        becaAlumnoController = new BecaAlumnoController();

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            Usuario padre1 = new Usuario(null, "familia.gomez@test.edu", Rol.ALUMNO_PADRE, "$2a$12$hash1", true);
            em.persist(padre1);

            Alumno a1 = new Alumno(40111222, "Lucas", "Gomez", LocalDate.of(2008, 5, 10), "Dir 1", "111", "lucas@test.edu");
            a1.setUsuario(padre1);
            em.persist(a1);

            Alumno a2 = new Alumno(41999888, "Martina", "Fernandez", LocalDate.of(2009, 8, 20), "Dir 2", "222", "martina@test.edu");
            em.persist(a2);

            Alumno a3 = new Alumno(42555666, "Sofia", "Gomez", LocalDate.of(2010, 1, 15), "Dir 3", "333", "sofia@test.edu");
            em.persist(a3);

            AnioLectivo al2025 = new AnioLectivo(2025, LocalDate.of(2025, 3, 1), LocalDate.of(2025, 12, 15));
            AnioLectivo al2026 = new AnioLectivo(2026, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 15));
            AnioLectivo al2027 = new AnioLectivo(2027, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 12, 15));
            em.persist(al2025);
            em.persist(al2026);
            em.persist(al2027);

            Curso c1 = new Curso(1, 1);
            Curso c2 = new Curso(2, 1);
            Curso c3 = new Curso(3, 2);
            em.persist(c1);
            em.persist(c2);
            em.persist(c3);

            ciclo2025 = new CicloLectivo(al2025, c1, 101, "Preceptor Uno");
            ciclo2026 = new CicloLectivo(al2026, c2, 202, "Preceptor Dos");
            ciclo2027 = new CicloLectivo(al2027, c3, 303, "Preceptor Tres");
            em.persist(ciclo2025);
            em.persist(ciclo2026);
            em.persist(ciclo2027);

            // Inscripcion 2025 activa (lista para probar migracion a 2027 para a3 y baja historica para a1)
            inscAlumno1_2025 = new Inscripcion();
            inscAlumno1_2025.setAlumno(a1);
            inscAlumno1_2025.setCicloLectivo(ciclo2025);
            inscAlumno1_2025.setFechaInscripcion(LocalDate.of(2025, 2, 10));
            inscAlumno1_2025.setActivo(false);
            inscAlumno1_2025.setMotivoBaja("Fin de ciclo 2025");
            em.persist(inscAlumno1_2025);

            inscAlumno1_2026 = new Inscripcion();
            inscAlumno1_2026.setAlumno(a1);
            inscAlumno1_2026.setCicloLectivo(ciclo2026);
            inscAlumno1_2026.setFechaInscripcion(LocalDate.of(2026, 2, 15));
            inscAlumno1_2026.setActivo(true);
            em.persist(inscAlumno1_2026);

            inscAlumno2_2026 = new Inscripcion();
            inscAlumno2_2026.setAlumno(a2);
            inscAlumno2_2026.setCicloLectivo(ciclo2026);
            inscAlumno2_2026.setFechaInscripcion(LocalDate.of(2026, 2, 18));
            inscAlumno2_2026.setActivo(true);
            em.persist(inscAlumno2_2026);

            // Inscripcion activa en ciclo 2025 (ya finalizado) para probar migracion
            Inscripcion inscAlumno3_2025 = new Inscripcion();
            inscAlumno3_2025.setAlumno(a3);
            inscAlumno3_2025.setCicloLectivo(ciclo2025);
            inscAlumno3_2025.setFechaInscripcion(LocalDate.of(2025, 2, 20));
            inscAlumno3_2025.setActivo(true);
            em.persist(inscAlumno3_2025);

            Beca becaMerito = new Beca();
            becaMerito.setTipo("Merito Academico");
            becaMerito.setDescuento(new BigDecimal("25.00"));
            em.persist(becaMerito);

            LocalDate hoy = LocalDate.now();
            BecaAlumno becaVigenteA1 = new BecaAlumno();
            becaVigenteA1.setAlumno(a1);
            becaVigenteA1.setBeca(becaMerito);
            becaVigenteA1.setFechaDesde(hoy.minusMonths(2));
            becaVigenteA1.setFechaHasta(hoy.plusMonths(2));
            em.persist(becaVigenteA1);

            // 4 cuotas con los 4 estados: PAGADA, PARCIAL, VENCIDA, PENDIENTE
            cuotaPagada = new Cuota(inscAlumno1_2026, 3, new BigDecimal("40000.00"), hoy.minusDays(40), "COD-PAGADA", becaVigenteA1, false);
            em.persist(cuotaPagada);
            Pago p1 = new Pago(cuotaPagada, hoy.minusDays(45), "TRANSFERENCIA", new BigDecimal("30000.00"));
            cuotaPagada.registrarNuevoPago(p1);
            em.persist(p1);

            cuotaParcial = new Cuota(inscAlumno1_2026, 4, new BigDecimal("40000.00"), hoy.plusDays(10), "COD-PARCIAL", null, false);
            em.persist(cuotaParcial);
            Pago p2 = new Pago(cuotaParcial, hoy.minusDays(5), "EFECTIVO", new BigDecimal("15000.00"));
            cuotaParcial.registrarNuevoPago(p2);
            em.persist(p2);

            cuotaVencida = new Cuota(inscAlumno1_2026, 5, new BigDecimal("40000.00"), hoy.minusDays(10), "COD-VENCIDA", null, false);
            em.persist(cuotaVencida);

            cuotaPendiente = new Cuota(inscAlumno2_2026, 6, new BigDecimal("45000.00"), hoy.plusDays(30), "COD-PENDIENTE", null, false);
            em.persist(cuotaPendiente);

            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    @AfterAll
    static void tearDown() {
        EntityManagerUtil.resetPersistenceUnit(null);
    }

    @Test
    void alumnosBuscarPorQMatcheaApellidoNombreYDniParcialYRespetaPaginacion() {
        List<Alumno> porApellido = alumnoController.buscar("gom", null);
        assertEquals(2, porApellido.size());

        List<Alumno> porNombre = alumnoController.buscar("marti", null);
        assertEquals(1, porNombre.size());
        assertEquals(41999888, porNombre.getFirst().getDni());

        List<Alumno> porDni = alumnoController.buscar("1112", null);
        assertEquals(1, porDni.size());
        assertEquals(40111222, porDni.getFirst().getDni());

        PaginaDTO<Alumno> paginado = alumnoController.buscarPaginado("gom", null, new PageRequest(1, 1));
        assertEquals(2, paginado.getTotalElements());
        assertEquals(2, paginado.getTotalPages());
        assertEquals(1, paginado.getData().size());
        assertEquals("Lucas", paginado.getData().getFirst().getNombre());
    }

    @Test
    void cuotasFiltrosCombinablesYEstadosYPaginacionEnDosPasos() {
        // Estado PAGADA
        List<Cuota> pagadas = cuotaController.buscarCuotas(null, ciclo2026.getId(), null, EstadoCuota.PAGADA);
        assertEquals(1, pagadas.size());
        assertEquals(cuotaPagada.getId(), pagadas.getFirst().getId());
        assertEquals("Merito Academico", pagadas.getFirst().getBecaAlumno().getBeca().getTipo());
        assertEquals(1, pagadas.getFirst().getPagos().size());

        // Estado PARCIAL
        List<Cuota> parciales = cuotaController.buscarCuotas(null, ciclo2026.getId(), null, EstadoCuota.PARCIAL);
        assertEquals(1, parciales.size());
        assertEquals(cuotaParcial.getId(), parciales.getFirst().getId());

        // Estado VENCIDA
        List<Cuota> vencidas = cuotaController.buscarCuotas(null, ciclo2026.getId(), null, EstadoCuota.VENCIDA);
        assertEquals(1, vencidas.size());
        assertEquals(cuotaVencida.getId(), vencidas.getFirst().getId());

        // Estado PENDIENTE (cuotaParcial vence hoy+10 y cuotaPendiente vence hoy+30)
        List<Cuota> pendientes = cuotaController.buscarCuotas(null, ciclo2026.getId(), 6, EstadoCuota.PENDIENTE);
        assertEquals(1, pendientes.size());
        assertEquals(cuotaPendiente.getId(), pendientes.getFirst().getId());

        // Paginacion 2 pasos con coleccion pagos hidratada sin error ni perdida de orden
        PaginaDTO<Cuota> pagina1 = cuotaController.buscarCuotasPaginado(40111222, null, null, null, new PageRequest(1, 2));
        assertEquals(3, pagina1.getTotalElements());
        assertEquals(2, pagina1.getTotalPages());
        assertEquals(2, pagina1.getData().size());
        // Orden para alumno: vencimiento ASC (pagada hoy-40, vencida hoy-10, parcial hoy+10)
        assertEquals(cuotaPagada.getId(), pagina1.getData().get(0).getId());
        assertEquals(cuotaVencida.getId(), pagina1.getData().get(1).getId());
        assertEquals(1, pagina1.getData().get(0).getPagos().size());

        // Mes invalido -> IllegalArgumentException (400)
        assertThrows(IllegalArgumentException.class,
                () -> cuotaController.buscarCuotas(null, null, 13, null));
    }

    @Test
    void pagosFiltrosCombinablesFormaPagoYRangoFechasYPaginacion() {
        LocalDate hoy = LocalDate.now();

        List<Pago> transferencias = pagoController.buscarPagos("transferencia", null, null);
        assertEquals(1, transferencias.size());
        assertEquals(40111222, transferencias.getFirst().getCuota().getInscripcion().getAlumno().getDni());

        List<Pago> recientes = pagoController.buscarPagos(null, hoy.minusDays(10), hoy);
        assertEquals(1, recientes.size());
        assertEquals("EFECTIVO", recientes.getFirst().getFormaPago());

        PaginaDTO<Pago> pagina = pagoController.buscarPagosPaginado(null, hoy.minusDays(60), hoy, new PageRequest(1, 1));
        assertEquals(2, pagina.getTotalElements());
        assertEquals(1, pagina.getData().size());
        // Ordenado fecha DESC -> primero efectivo (hoy-5)
        assertEquals("EFECTIVO", pagina.getData().getFirst().getFormaPago());

        // fechaDesde > fechaHasta -> 400
        assertThrows(IllegalArgumentException.class,
                () -> pagoController.buscarPagos(null, hoy, hoy.minusDays(1)));
    }

    @Test
    void inscripcionesFiltrosAnioActivoMotivoBajaYMigracion() {
        List<Inscripcion> activas2026 = inscripcionController.buscarInscripciones(null, 2026, true);
        assertEquals(2, activas2026.size());

        List<Inscripcion> inactivas2025 = inscripcionController.buscarInscripciones(null, 2025, false);
        assertEquals(1, inactivas2025.size());
        assertEquals("Fin de ciclo 2025", inactivas2025.getFirst().getMotivoBaja());

        // Actualizar con baja + motivoBaja y luego reactivar -> debe limpiar motivoBaja
        Inscripcion bajaReq = new Inscripcion();
        bajaReq.setId(inscAlumno2_2026.getId());
        bajaReq.setActivo(false);
        bajaReq.setMotivoBaja("  Pase a otra escuela  ");
        Inscripcion dadaDeBaja = inscripcionController.update(bajaReq);
        assertFalse(dadaDeBaja.getActivo());
        assertEquals("Pase a otra escuela", dadaDeBaja.getMotivoBaja());

        Inscripcion reactivarReq = new Inscripcion();
        reactivarReq.setId(inscAlumno2_2026.getId());
        reactivarReq.setActivo(true);
        reactivarReq.setMotivoBaja("No debe guardarse");
        Inscripcion reactivada = inscripcionController.update(reactivarReq);
        assertTrue(reactivada.getActivo());
        assertNull(reactivada.getMotivoBaja());

        // Migracion masiva de a3 del ciclo 2025 (finalizado) al ciclo 2027 (3° 2ª)
        Alumno alumnoMigrar = new Alumno();
        alumnoMigrar.setDni(42555666);
        List<Inscripcion> nuevas = inscripcionController.migrarAlumnos(ciclo2025, ciclo2027, List.of(alumnoMigrar));
        assertEquals(1, nuevas.size());
        assertTrue(nuevas.getFirst().getActivo());
        assertNull(nuevas.getFirst().getMotivoBaja());

        // La inscripcion anterior en 2025 debe haber quedado inactiva con motivo descriptivo
        List<Inscripcion> historialA3 = inscripcionController.buscarInscripciones(42555666, 2025, false);
        assertEquals(1, historialA3.size());
        assertEquals("Promovido por migración al ciclo 2027 3° 2ª", historialA3.getFirst().getMotivoBaja());
    }

    @Test
    void legajoConsolidadoDevuelveAlumnoInscripcionActualBecaVigenteYCuotasOrdenadas() {
        Alumno filtro = new Alumno();
        filtro.setDni(40111222);

        AlumnoDetalleResponseDTO detalleDirector = alumnoController.getDetalleLegajo(filtro, true);
        assertNotNull(detalleDirector.getAlumno());
        assertEquals("familia.gomez@test.edu", detalleDirector.getAlumno().getUsuarioEmail());
        assertNotNull(detalleDirector.getAlumno().getUsuarioId());

        assertNotNull(detalleDirector.getInscripcionActual());
        assertEquals(inscAlumno1_2026.getId(), detalleDirector.getInscripcionActual().getInscripcionId());
        assertEquals(2026, detalleDirector.getInscripcionActual().getAnioLectivo());
        assertEquals(2, detalleDirector.getInscripcionActual().getNivel());
        assertEquals(1, detalleDirector.getInscripcionActual().getDivision());
        assertEquals(202, detalleDirector.getInscripcionActual().getSalon());
        assertEquals("Preceptor Dos", detalleDirector.getInscripcionActual().getPreceptor());

        assertNotNull(detalleDirector.getBecaVigente());
        assertEquals("Gomez, Lucas", detalleDirector.getBecaVigente().getNombreAlumno());
        assertEquals("Merito Academico", detalleDirector.getBecaVigente().getBecaTipo());

        assertEquals(3, detalleDirector.getCuotas().size());
        assertEquals(cuotaPagada.getId(), detalleDirector.getCuotas().get(0).getId());
        assertEquals(cuotaVencida.getId(), detalleDirector.getCuotas().get(1).getId());
        assertEquals(cuotaParcial.getId(), detalleDirector.getCuotas().get(2).getId());

        // Para ALUMNO_PADRE: sin usuarioId ni usuarioEmail
        AlumnoDetalleResponseDTO detallePadre = alumnoController.getDetalleLegajo(filtro, false);
        assertNull(detallePadre.getAlumno().getUsuarioId());
        assertNull(detallePadre.getAlumno().getUsuarioEmail());

        // Alumno inexistente -> 404
        Alumno inexistente = new Alumno();
        inexistente.setDni(99999999);
        assertThrows(RecursoNoEncontradoException.class,
                () -> alumnoController.getDetalleLegajo(inexistente, true));
    }

    @Test
    void becaAlumnoUpdateHidrataNombreAlumnoYValidaFechas() {
        Alumno filtro = new Alumno();
        filtro.setDni(40111222);
        List<BecaAlumno> becas = becaAlumnoController.getBecasByAlumno(filtro);
        assertEquals(1, becas.size());

        BecaAlumno mod = new BecaAlumno();
        mod.setId(becas.getFirst().getId());
        mod.setDetalle("Actualizado");
        mod.setFechaHasta(becas.getFirst().getFechaHasta());
        BecaAlumno actualizada = becaAlumnoController.update(mod);
        assertEquals("Actualizado", actualizada.getDetalle());
        assertEquals("Gomez", actualizada.getAlumno().getApellido());
        assertEquals("Merito Academico", actualizada.getBeca().getTipo());
    }
}
