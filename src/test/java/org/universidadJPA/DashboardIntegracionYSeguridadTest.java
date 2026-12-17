package org.universidadJPA;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.universidadJPA.controller.DashboardController;
import org.universidadJPA.data.EntityManagerUtil;
import org.universidadJPA.dto.DashboardResumenDTO;
import org.universidadJPA.dto.EmisionCuotasCicloDTO;
import org.universidadJPA.dto.EstadoEmisionCiclo;
import org.universidadJPA.entities.*;
import org.universidadJPA.servlet.DashboardServlet;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DashboardIntegracionYSeguridadTest {

    private static DashboardController dashboardController;
    private static DashboardServlet dashboardServlet;

    @BeforeAll
    static void setUpAll() {
        EntityManagerUtil.resetPersistenceUnit("UniversidadTestPU");
        dashboardController = new DashboardController();
        dashboardServlet = new DashboardServlet(dashboardController);
    }

    @AfterAll
    static void tearDownAll() {
        EntityManagerUtil.resetPersistenceUnit(null);
    }

    @BeforeEach
    void limpiarBaseDeDatos() {
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            em.getTransaction().begin();
            em.createQuery("DELETE FROM Pago").executeUpdate();
            em.createQuery("DELETE FROM Cuota").executeUpdate();
            em.createQuery("DELETE FROM Inscripcion").executeUpdate();
            em.createQuery("DELETE FROM BecaAlumno").executeUpdate();
            em.createQuery("DELETE FROM Beca").executeUpdate();
            em.createQuery("DELETE FROM CicloLectivo").executeUpdate();
            em.createQuery("DELETE FROM Curso").executeUpdate();
            em.createQuery("DELETE FROM AnioLectivo").executeUpdate();
            em.createQuery("DELETE FROM Alumno").executeUpdate();
            em.createQuery("DELETE FROM Usuario").executeUpdate();
            em.getTransaction().commit();
        }
    }

    private record MockResponse(int status, String body) {
        JsonElement json() {
            return JsonParser.parseString(body);
        }
    }

    private MockResponse ejecutarGet(
            String pathInfo,
            Map<String, String> params,
            Integer usuarioId,
            Rol rol
    ) throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("usuarioId", usuarioId);
        attrs.put("rol", rol);

        HttpServletRequest req = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{ HttpServletRequest.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPathInfo" -> pathInfo;
                    case "getParameter" -> params != null ? params.get((String) args[0]) : null;
                    case "getAttribute" -> attrs.get((String) args[0]);
                    case "getMethod" -> "GET";
                    case "getRequestURI" -> "/universidad/api/dashboard" + (pathInfo != null ? pathInfo : "");
                    case "getReader" -> new BufferedReader(new StringReader(""));
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "MockHttpServletRequest";
                    default -> null;
                }
        );

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        int[] statusHolder = { 200 };

        HttpServletResponse resp = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{ HttpServletResponse.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "setStatus" -> {
                        statusHolder[0] = (Integer) args[0];
                        yield null;
                    }
                    case "getStatus" -> statusHolder[0];
                    case "getWriter" -> pw;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "MockHttpServletResponse";
                    default -> null;
                }
        );

        Method target = dashboardServlet.getClass().getDeclaredMethod("doGet", HttpServletRequest.class, HttpServletResponse.class);
        target.setAccessible(true);
        target.invoke(dashboardServlet, req, resp);
        pw.flush();
        return new MockResponse(statusHolder[0], sw.toString());
    }

    @Test
    void baseDeDatosVaciaSinNpeNiDivisionPorCero() throws Exception {
        LocalDate hoy = LocalDate.now();
        MockResponse resp = ejecutarGet("/resumen", Map.of(), 1, Rol.DIRECTOR);

        assertEquals(200, resp.status());
        JsonObject json = resp.json().getAsJsonObject();

        assertEquals(hoy.getYear(), json.get("anioConsultado").getAsInt());
        assertEquals(hoy.getMonthValue(), json.get("mesConsultado").getAsInt());
        assertFalse(json.has("anioLectivoVigente"));

        assertEquals(0L, json.get("alumnosActivos").getAsLong());
        assertEquals(0L, json.get("totalAlumnosRegistrados").getAsLong());
        assertEquals(0, json.get("cursosAbiertos").getAsInt());
        assertEquals(0L, json.get("cuotasNoVencidasTotal").getAsLong());
        assertEquals(0L, json.get("cuotasNoVencidasPagas").getAsLong());
        assertEquals(0.0, json.get("porcentajeCuotasNoVencidasPagas").getAsDouble(), 0.0001);
        assertEquals(0, BigDecimal.ZERO.compareTo(json.get("importeVencidoPorCobrar").getAsBigDecimal()));
        assertEquals(0L, json.get("cantidadCuotasVencidas").getAsLong());
        assertEquals(0L, json.get("cantidadAlumnosConMora").getAsLong());
        assertEquals(0, BigDecimal.ZERO.compareTo(json.get("importeCobradoMes").getAsBigDecimal()));
        assertEquals(0L, json.get("cantidadPagosMes").getAsLong());
        assertEquals(0, BigDecimal.ZERO.compareTo(json.get("importeVenceMes").getAsBigDecimal()));
        assertEquals(0.0, json.get("porcentajeCobradoSobreVencimientoMes").getAsDouble(), 0.0001);
        assertEquals(0, json.get("ciclosConEmisionPendiente").getAsInt());

        JsonArray ciclos = json.getAsJsonArray("emisionCuotasPorCiclo");
        assertNotNull(ciclos);
        assertEquals(0, ciclos.size());
    }

    @Test
    void fallbackAnioLectivoReferencia() {
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            em.getTransaction().begin();
            em.persist(new AnioLectivo(2024, LocalDate.of(2024, 3, 1), LocalDate.of(2024, 12, 15)));
            em.persist(new AnioLectivo(2025, LocalDate.of(2025, 3, 1), LocalDate.of(2025, 12, 15)));
            em.getTransaction().commit();
        }

        LocalDate fechaRef = LocalDate.of(2026, 6, 15);

        // Sin anio vigente a fechaRef, pero coincide anioConsultado = 2024
        DashboardResumenDTO rCoincideAnio = dashboardController.obtenerResumen(2024, 6, fechaRef);
        assertNotNull(rCoincideAnio.getAnioLectivoVigente());
        assertEquals(2024, rCoincideAnio.getAnioLectivoVigente().getAnio());

        // Sin anio vigente ni coincidente con 2026 -> toma el mas reciente (2025)
        DashboardResumenDTO rMasReciente = dashboardController.obtenerResumen(2026, 6, fechaRef);
        assertNotNull(rMasReciente.getAnioLectivoVigente());
        assertEquals(2025, rMasReciente.getAnioLectivoVigente().getAnio());

        // Ahora agregamos 2026 vigente a fechaRef -> tiene precedencia sobre anioConsultado = 2024
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            em.getTransaction().begin();
            em.persist(new AnioLectivo(2026, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 20)));
            em.getTransaction().commit();
        }

        DashboardResumenDTO rVigente = dashboardController.obtenerResumen(2024, 6, fechaRef);
        assertNotNull(rVigente.getAnioLectivoVigente());
        assertEquals(2026, rVigente.getAnioLectivoVigente().getAnio());
    }

    @Test
    void calculoCompletoKpisMoraRecaudacionYEmisionPorCiclo() {
        LocalDate hoy = LocalDate.of(2026, 6, 15);
        CicloLectivo cl1_1;
        CicloLectivo cl1_2;
        CicloLectivo cl2_1;
        CicloLectivo cl3_1;

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            em.getTransaction().begin();

            AnioLectivo al2025 = new AnioLectivo(2025, LocalDate.of(2025, 3, 1), LocalDate.of(2025, 12, 15));
            AnioLectivo al2026 = new AnioLectivo(2026, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 20));
            em.persist(al2025);
            em.persist(al2026);

            // Cursos persistidos fuera de orden para verificar ORDER BY nivel ASC, division ASC, id ASC
            Curso cur2_1 = new Curso(2, 1);
            Curso cur1_2 = new Curso(1, 2);
            Curso cur1_1 = new Curso(1, 1);
            Curso cur3_1 = new Curso(3, 1);
            em.persist(cur2_1);
            em.persist(cur1_2);
            em.persist(cur1_1);
            em.persist(cur3_1);

            CicloLectivo cl2025 = new CicloLectivo(al2025, cur1_1, 100, "Preceptor 2025");
            cl2_1 = new CicloLectivo(al2026, cur2_1, 201, "Carlos Paz");
            cl1_2 = new CicloLectivo(al2026, cur1_2, 102, null); // preceptor null -> debe omitirse en JSON
            cl1_1 = new CicloLectivo(al2026, cur1_1, 101, "Laura Benitez");
            cl3_1 = new CicloLectivo(al2026, cur3_1, 301, "Sin Alumnos");
            em.persist(cl2025);
            em.persist(cl2_1);
            em.persist(cl1_2);
            em.persist(cl1_1);
            em.persist(cl3_1);

            Alumno a1 = new Alumno(40000001, "Ana", "Alonso", LocalDate.of(2010, 1, 1), "Dir 1", "111", "a1@test.edu");
            Alumno a2 = new Alumno(40000002, "Bruno", "Baez", LocalDate.of(2010, 2, 2), "Dir 2", "222", "a2@test.edu");
            Alumno a3 = new Alumno(40000003, "Carla", "Castro", LocalDate.of(2010, 3, 3), "Dir 3", "333", "a3@test.edu");
            Alumno a4 = new Alumno(40000004, "Diego", "Diaz", LocalDate.of(2010, 4, 4), "Dir 4", "444", "a4@test.edu");
            Alumno a5 = new Alumno(40000005, "Elena", "Esteban", LocalDate.of(2010, 5, 5), "Dir 5", "555", "a5@test.edu");
            Alumno a6 = new Alumno(40000006, "Franco", "Funes", LocalDate.of(2010, 6, 6), "Dir 6", "666", "a6@test.edu");
            Alumno a7 = new Alumno(40000007, "Gala", "Gomez", LocalDate.of(2010, 7, 7), "Dir 7", "777", "a7@test.edu");
            em.persist(a1);
            em.persist(a2);
            em.persist(a3);
            em.persist(a4);
            em.persist(a5);
            em.persist(a6);
            em.persist(a7);

            // Inscripciones activas en 2026:
            // cl1_1: a1, a2 (2 activos)
            Inscripcion iA1 = crearInscripcion(a1, cl1_1, true);
            Inscripcion iA2 = crearInscripcion(a2, cl1_1, true);
            // a2 tuvo una inscripcion previa inactiva en cl1_2 en el mismo anio lectivo (cambio de division)
            Inscripcion iA2Previa = crearInscripcion(a2, cl1_2, false);
            // cl1_2: a3, a4 (2 activos)
            Inscripcion iA3 = crearInscripcion(a3, cl1_2, true);
            Inscripcion iA4 = crearInscripcion(a4, cl1_2, true);
            // cl2_1: a5 activo + a6 inactivo (1 activo)
            Inscripcion iA5 = crearInscripcion(a5, cl2_1, true);
            Inscripcion iA6Baja = crearInscripcion(a6, cl2_1, false);
            // cl2025: a7 activo en anio anterior (no cuenta en alumnosActivos de 2026)
            Inscripcion iA7_2025 = crearInscripcion(a7, cl2025, true);

            em.persist(iA1);
            em.persist(iA2);
            em.persist(iA2Previa);
            em.persist(iA3);
            em.persist(iA4);
            em.persist(iA5);
            em.persist(iA6Baja);
            em.persist(iA7_2025);

            // Cuotas no vencidas (vencimiento >= 2026-06-15):
            // q1: a1, mes 6, 100000, vto 2026-06-25, PAGADA en junio
            Cuota q1 = new Cuota(iA1, 6, new BigDecimal("100000.00"), LocalDate.of(2026, 6, 25), "40000001-6-2026", null, false);
            em.persist(q1);
            Pago p1 = new Pago(q1, LocalDate.of(2026, 6, 10), "TRANSFERENCIA", new BigDecimal("100000.00"));
            q1.registrarNuevoPago(p1);
            em.persist(p1);

            // q2: a2 (facturada en su inscripcion previa del mismo anio 2026), mes 6, 100000, vto == hoy (2026-06-15), PAGADA en junio
            Cuota q2 = new Cuota(iA2Previa, 6, new BigDecimal("100000.00"), hoy, "40000002-6-2026", null, false);
            em.persist(q2);
            Pago p2 = new Pago(q2, LocalDate.of(2026, 6, 12), "EFECTIVO", new BigDecimal("100000.00"));
            q2.registrarNuevoPago(p2);
            em.persist(p2);

            // q3: a3, mes 6, 80000, vto 2026-06-25, IMPAGA
            Cuota q3 = new Cuota(iA3, 6, new BigDecimal("80000.00"), LocalDate.of(2026, 6, 25), "40000003-6-2026", null, false);
            em.persist(q3);

            // Cuotas vencidas impagas (pagoCompleto=false y vencimiento < 2026-06-15):
            // q4: a4, mes 5, 100000, vto 2026-05-25, con DOS pagos parciales (20000 en mayo + 15000 en junio -> saldo 65000)
            Cuota q4 = new Cuota(iA4, 5, new BigDecimal("100000.00"), LocalDate.of(2026, 5, 25), "40000004-5-2026", null, false);
            em.persist(q4);
            Pago p4a = new Pago(q4, LocalDate.of(2026, 5, 28), "EFECTIVO", new BigDecimal("20000.00"));
            q4.registrarNuevoPago(p4a);
            em.persist(p4a);
            Pago p4b = new Pago(q4, LocalDate.of(2026, 6, 5), "TRANSFERENCIA", new BigDecimal("15000.00"));
            q4.registrarNuevoPago(p4b);
            em.persist(p4b);

            // q5: a4 (mismo alumno con mora!), mes 4, 50000, vto 2026-04-25, sin pagos -> saldo 50000
            Cuota q5 = new Cuota(iA4, 4, new BigDecimal("50000.00"), LocalDate.of(2026, 4, 25), "40000004-4-2026", null, false);
            em.persist(q5);

            // q6: a5, mes 5, 60000, vto 2026-05-25, sin pagos -> saldo 60000
            Cuota q6 = new Cuota(iA5, 5, new BigDecimal("60000.00"), LocalDate.of(2026, 5, 25), "40000005-5-2026", null, false);
            em.persist(q6);

            // q7: cuota vencida PERO ya pagada completamente (no cuenta en mora ni en no-vencidas)
            Cuota q7 = new Cuota(iA6Baja, 3, new BigDecimal("40000.00"), LocalDate.of(2026, 3, 25), "40000006-3-2026", null, false);
            em.persist(q7);
            Pago p7 = new Pago(q7, LocalDate.of(2026, 3, 20), "EFECTIVO", new BigDecimal("40000.00"));
            q7.registrarNuevoPago(p7);
            em.persist(p7);

            em.getTransaction().commit();
        }

        DashboardResumenDTO dto = dashboardController.obtenerResumen(2026, 6, hoy);

        assertEquals(2026, dto.getAnioConsultado());
        assertEquals(6, dto.getMesConsultado());
        assertNotNull(dto.getAnioLectivoVigente());
        assertEquals(2026, dto.getAnioLectivoVigente().getAnio());

        // Matricula y cursos
        assertEquals(5L, dto.getAlumnosActivos());
        assertEquals(7L, dto.getTotalAlumnosRegistrados());
        assertEquals(4, dto.getCursosAbiertos());

        // Cuotas no vencidas: q1 (paga), q2 (paga, vto==hoy), q3 (impaga) -> 2/3 = 66.67%
        assertEquals(3L, dto.getCuotasNoVencidasTotal());
        assertEquals(2L, dto.getCuotasNoVencidasPagas());
        assertEquals(66.67, dto.getPorcentajeCuotasNoVencidasPagas(), 0.0001);

        // Mora: q4 (65000), q5 (50000), q6 (60000) -> 175000.00, 3 cuotas, 2 alumnos (a4 y a5)
        assertEquals(0, new BigDecimal("175000.00").compareTo(dto.getImporteVencidoPorCobrar()));
        assertEquals(3L, dto.getCantidadCuotasVencidas());
        assertEquals(2L, dto.getCantidadAlumnosConMora());

        // Recaudacion junio 2026: p1 (100000) + p2 (100000) + p4b (15000) = 215000.00 (3 pagos)
        // Vencen en junio 2026: q1 (100000) + q2 (100000) + q3 (80000) = 280000.00 -> 76.79%
        assertEquals(0, new BigDecimal("215000.00").compareTo(dto.getImporteCobradoMes()));
        assertEquals(3L, dto.getCantidadPagosMes());
        assertEquals(0, new BigDecimal("280000.00").compareTo(dto.getImporteVenceMes()));
        assertEquals(76.79, dto.getPorcentajeCobradoSobreVencimientoMes(), 0.0001);

        // Emision por ciclo (orden: 1°1ª, 1°2ª, 2°1ª, 3°1ª)
        assertEquals(2, dto.getCiclosConEmisionPendiente());
        List<EmisionCuotasCicloDTO> ciclos = dto.getEmisionCuotasPorCiclo();
        assertEquals(4, ciclos.size());

        // 1°1ª -> COMPLETO (a1 tiene q1 en cl1_1; a2 tiene q2 en el mismo anio lectivo -> 2/2)
        EmisionCuotasCicloDTO e1_1 = ciclos.get(0);
        assertEquals(cl1_1.getId(), e1_1.getCicloLectivoId());
        assertEquals(1, e1_1.getNivel());
        assertEquals(1, e1_1.getDivision());
        assertEquals("Laura Benitez", e1_1.getPreceptor());
        assertEquals(2L, e1_1.getAlumnosActivos());
        assertEquals(2L, e1_1.getCuotasGeneradasMes());
        assertEquals(0L, e1_1.getAlumnosSinCuotaMes());
        assertEquals(6, e1_1.getUltimoMesGenerado());
        assertEquals(EstadoEmisionCiclo.COMPLETO, e1_1.getEstadoEmision());

        // 1°2ª -> PARCIAL (a3 con cuota mes 6, a4 sin cuota mes 6)
        EmisionCuotasCicloDTO e1_2 = ciclos.get(1);
        assertEquals(cl1_2.getId(), e1_2.getCicloLectivoId());
        assertEquals(1, e1_2.getNivel());
        assertEquals(2, e1_2.getDivision());
        assertNull(e1_2.getPreceptor());
        assertEquals(2L, e1_2.getAlumnosActivos());
        assertEquals(1L, e1_2.getCuotasGeneradasMes());
        assertEquals(1L, e1_2.getAlumnosSinCuotaMes());
        assertEquals(6, e1_2.getUltimoMesGenerado());
        assertEquals(EstadoEmisionCiclo.PARCIAL, e1_2.getEstadoEmision());

        // 2°1ª -> PENDIENTE (a5 sin cuota mes 6; ultimoMesGenerado = 5)
        EmisionCuotasCicloDTO e2_1 = ciclos.get(2);
        assertEquals(cl2_1.getId(), e2_1.getCicloLectivoId());
        assertEquals(2, e2_1.getNivel());
        assertEquals(1, e2_1.getDivision());
        assertEquals(1L, e2_1.getAlumnosActivos());
        assertEquals(0L, e2_1.getCuotasGeneradasMes());
        assertEquals(1L, e2_1.getAlumnosSinCuotaMes());
        assertEquals(5, e2_1.getUltimoMesGenerado());
        assertEquals(EstadoEmisionCiclo.PENDIENTE, e2_1.getEstadoEmision());

        // 3°1ª -> SIN_ALUMNOS (ultimoMesGenerado == null)
        EmisionCuotasCicloDTO e3_1 = ciclos.get(3);
        assertEquals(cl3_1.getId(), e3_1.getCicloLectivoId());
        assertEquals(3, e3_1.getNivel());
        assertEquals(1, e3_1.getDivision());
        assertEquals(0L, e3_1.getAlumnosActivos());
        assertEquals(0L, e3_1.getCuotasGeneradasMes());
        assertEquals(0L, e3_1.getAlumnosSinCuotaMes());
        assertNull(e3_1.getUltimoMesGenerado());
        assertEquals(EstadoEmisionCiclo.SIN_ALUMNOS, e3_1.getEstadoEmision());

        // Mes sin vencimientos ni pagos (enero 2026) -> 0.0 sin division por cero
        DashboardResumenDTO dtoEnero = dashboardController.obtenerResumen(2026, 1, hoy);
        assertEquals(0, BigDecimal.ZERO.compareTo(dtoEnero.getImporteCobradoMes()));
        assertEquals(0L, dtoEnero.getCantidadPagosMes());
        assertEquals(0, BigDecimal.ZERO.compareTo(dtoEnero.getImporteVenceMes()));
        assertEquals(0.0, dtoEnero.getPorcentajeCobradoSobreVencimientoMes(), 0.0001);
    }

    @Test
    void seguridadRbacValidacionParametrosYContratoJsonServlet() throws Exception {
        LocalDate hoy = LocalDate.now();
        int anioActual = hoy.getYear();

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            em.getTransaction().begin();
            AnioLectivo al = new AnioLectivo(anioActual, LocalDate.of(anioActual, 1, 1), LocalDate.of(anioActual, 12, 31));
            em.persist(al);
            Curso cur = new Curso(1, 1);
            em.persist(cur);
            CicloLectivo cl = new CicloLectivo(al, cur, 10, null);
            em.persist(cl);
            em.getTransaction().commit();
        }

        // DIRECTOR -> 200 OK y contrato JSON exacto (fechas ISO YYYY-MM-DD, omision de null)
        MockResponse rDirector = ejecutarGet("/resumen", Map.of("anio", String.valueOf(anioActual), "mes", "6"), 1, Rol.DIRECTOR);
        assertEquals(200, rDirector.status());
        JsonObject body = rDirector.json().getAsJsonObject();
        assertEquals(anioActual, body.get("anioConsultado").getAsInt());
        assertEquals(6, body.get("mesConsultado").getAsInt());

        JsonObject alJson = body.getAsJsonObject("anioLectivoVigente");
        assertNotNull(alJson);
        assertEquals(anioActual, alJson.get("anio").getAsInt());
        assertEquals(anioActual + "-01-01", alJson.get("fechaInicio").getAsString());
        assertEquals(anioActual + "-12-31", alJson.get("fechaFin").getAsString());

        JsonArray ciclos = body.getAsJsonArray("emisionCuotasPorCiclo");
        assertEquals(1, ciclos.size());
        JsonObject ciclo0 = ciclos.get(0).getAsJsonObject();
        assertFalse(ciclo0.has("preceptor"));
        assertFalse(ciclo0.has("ultimoMesGenerado"));
        assertEquals("SIN_ALUMNOS", ciclo0.get("estadoEmision").getAsString());

        // SECRETARIO -> 200 OK (tambien acepta trailing slash)
        MockResponse rSecretario = ejecutarGet("/resumen/", Map.of(), 2, Rol.SECRETARIO);
        assertEquals(200, rSecretario.status());

        // ALUMNO_PADRE -> 403 Forbidden (incluso si envia parametros invalidos)
        MockResponse rPadre = ejecutarGet("/resumen", Map.of("mes", "99"), 3, Rol.ALUMNO_PADRE);
        assertEquals(403, rPadre.status());
        assertTrue(rPadre.json().getAsJsonObject().has("error"));

        // Sin rol -> 403 Forbidden
        MockResponse rSinRol = ejecutarGet("/resumen", Map.of(), null, null);
        assertEquals(403, rSinRol.status());

        // Ruta invalida -> 404 Not Found
        MockResponse rNotFound = ejecutarGet("/otro", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(404, rNotFound.status());
        assertTrue(rNotFound.json().getAsJsonObject().has("error"));

        // Validaciones 400 Bad Request para mes y anio invalidos
        List<Map<String, String>> casosInvalidos = List.of(
                Map.of("mes", "0"),
                Map.of("mes", "13"),
                Map.of("mes", "-1"),
                Map.of("mes", "abc"),
                Map.of("mes", ""),
                Map.of("anio", "0"),
                Map.of("anio", "-2026"),
                Map.of("anio", "10000"),
                Map.of("anio", "xyz"),
                Map.of("anio", "   ")
        );
        for (Map<String, String> paramsInvalidos : casosInvalidos) {
            MockResponse rBad = ejecutarGet("/resumen", paramsInvalidos, 1, Rol.DIRECTOR);
            assertEquals(400, rBad.status(), "Se esperaba 400 para params=" + paramsInvalidos);
            assertTrue(rBad.json().getAsJsonObject().has("error"));
        }
    }

    private static Inscripcion crearInscripcion(Alumno alumno, CicloLectivo ciclo, boolean activo) {
        Inscripcion i = new Inscripcion();
        i.setAlumno(alumno);
        i.setCicloLectivo(ciclo);
        i.setFechaInscripcion(LocalDate.of(ciclo.getAnioLectivo().getAnio(), 2, 15));
        i.setActivo(activo);
        return i;
    }
}
