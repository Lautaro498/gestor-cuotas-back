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
import org.junit.jupiter.api.Test;
import org.universidadJPA.data.EntityManagerUtil;
import org.universidadJPA.entities.*;
import org.universidadJPA.servlet.AlumnoServlet;
import org.universidadJPA.servlet.CuotaServlet;
import org.universidadJPA.servlet.InscripcionServlet;
import org.universidadJPA.servlet.PagoServlet;
import org.universidadJPA.servlet.UsuarioServlet;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServletSeguridadYContratoTest {

    private static Usuario usuarioPadre;
    private static Usuario usuarioSinAlumnos;
    private static Cuota cuotaHijoReciente;
    private static Cuota cuotaHijoAntigua;
    private static Cuota cuotaAjena;

    private static AlumnoServlet alumnoServlet;
    private static CuotaServlet cuotaServlet;
    private static PagoServlet pagoServlet;
    private static InscripcionServlet inscripcionServlet;
    private static UsuarioServlet usuarioServlet;

    @BeforeAll
    static void setUp() {
        EntityManagerUtil.resetPersistenceUnit("UniversidadTestPU");

        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            em.getTransaction().begin();

            usuarioPadre = new Usuario(null, "padre.seguridad@test.edu", Rol.ALUMNO_PADRE, "$2a$12$secret", true);
            em.persist(usuarioPadre);

            usuarioSinAlumnos = new Usuario(null, "sin.hijos@test.edu", Rol.ALUMNO_PADRE, "$2a$12$secret2", true);
            em.persist(usuarioSinAlumnos);

            Alumno hijo = new Alumno(30111222, "Mateo", "Ruiz", LocalDate.of(2009, 3, 10), "Dir A", "111", "mateo@test.edu");
            hijo.setUsuario(usuarioPadre);
            em.persist(hijo);

            Alumno ajeno = new Alumno(30999888, "Camila", "Diaz", LocalDate.of(2009, 6, 15), "Dir B", "222", "camila@test.edu");
            em.persist(ajeno);

            AnioLectivo al2026 = new AnioLectivo(2026, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 15));
            em.persist(al2026);
            Curso cur = new Curso(1, 2);
            em.persist(cur);
            CicloLectivo cl = new CicloLectivo(al2026, cur, 105, "Preceptor Test");
            em.persist(cl);

            Inscripcion inscHijo = new Inscripcion();
            inscHijo.setAlumno(hijo);
            inscHijo.setCicloLectivo(cl);
            inscHijo.setFechaInscripcion(LocalDate.of(2026, 2, 10));
            inscHijo.setActivo(true);
            em.persist(inscHijo);

            Inscripcion inscAjeno = new Inscripcion();
            inscAjeno.setAlumno(ajeno);
            inscAjeno.setCicloLectivo(cl);
            inscAjeno.setFechaInscripcion(LocalDate.of(2026, 2, 10));
            inscAjeno.setActivo(true);
            em.persist(inscAjeno);

            // Cuota antigua del hijo: VENCIDA
            cuotaHijoAntigua = new Cuota(inscHijo, 2, new BigDecimal("50000.00"), LocalDate.now().minusDays(20), "COD-HIJO-OLD", null, false);
            em.persist(cuotaHijoAntigua);

            // Cuota reciente del hijo: PARCIAL (10000 pagados)
            cuotaHijoReciente = new Cuota(inscHijo, 3, new BigDecimal("50000.00"), LocalDate.now().plusDays(15), "COD-HIJO", null, false);
            em.persist(cuotaHijoReciente);
            Pago pagoHijo = new Pago(cuotaHijoReciente, LocalDate.now().minusDays(1), "TRANSFERENCIA", new BigDecimal("10000.00"));
            cuotaHijoReciente.registrarNuevoPago(pagoHijo);
            em.persist(pagoHijo);

            // Cuota ajena: PENDIENTE
            cuotaAjena = new Cuota(inscAjeno, 3, new BigDecimal("50000.00"), LocalDate.now().plusDays(15), "COD-AJENO", null, false);
            em.persist(cuotaAjena);

            em.getTransaction().commit();
        }

        alumnoServlet = new AlumnoServlet();
        cuotaServlet = new CuotaServlet();
        pagoServlet = new PagoServlet();
        inscripcionServlet = new InscripcionServlet();
        usuarioServlet = new UsuarioServlet();
    }

    @AfterAll
    static void tearDown() {
        EntityManagerUtil.resetPersistenceUnit(null);
    }

    private record MockResponse(int status, String body) {
        JsonElement json() {
            return JsonParser.parseString(body);
        }
    }

    private MockResponse ejecutarGet(
            Object servlet,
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
                    case "getRequestURI" -> "/universidad/api/test" + (pathInfo != null ? pathInfo : "");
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

        Method target = servlet.getClass().getDeclaredMethod("doGet", HttpServletRequest.class, HttpServletResponse.class);
        target.setAccessible(true);
        target.invoke(servlet, req, resp);
        pw.flush();
        return new MockResponse(statusHolder[0], sw.toString());
    }

    @Test
    void alumnoDetalleLivianoRbacYAntiIdor() throws Exception {
        // DIRECTOR ve detalle con resumenCuotas y SIN cuotas[], incluyendo usuarioId y usuarioEmail
        MockResponse rDirector = ejecutarGet(alumnoServlet, "/30111222/detalle", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(200, rDirector.status());
        JsonObject bodyDir = rDirector.json().getAsJsonObject();
        assertEquals(usuarioPadre.getId(), bodyDir.getAsJsonObject("alumno").get("usuarioId").getAsInt());
        assertEquals("padre.seguridad@test.edu", bodyDir.getAsJsonObject("alumno").get("usuarioEmail").getAsString());
        assertFalse(bodyDir.getAsJsonObject("alumno").has("passwordHash"));
        assertFalse(bodyDir.has("cuotas"));

        JsonObject resumen = bodyDir.getAsJsonObject("resumenCuotas");
        assertEquals(2, resumen.get("totalCuotas").getAsLong());
        assertEquals(0, resumen.get("cuotasPagas").getAsLong());
        assertEquals(2, resumen.get("cuotasImpagas").getAsLong());
        assertEquals(1, resumen.get("cuotasVencidas").getAsLong());
        assertEquals(0, new BigDecimal("10000.00").compareTo(resumen.get("totalAbonado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("90000.00").compareTo(resumen.get("saldoTotalDeudor").getAsBigDecimal()));

        // ALUMNO_PADRE ve a su hijo, pero SIN usuarioId ni usuarioEmail
        MockResponse rPadrePropio = ejecutarGet(alumnoServlet, "/30111222/detalle", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(200, rPadrePropio.status());
        JsonObject bodyPadre = rPadrePropio.json().getAsJsonObject();
        assertFalse(bodyPadre.getAsJsonObject("alumno").has("usuarioId"));
        assertFalse(bodyPadre.getAsJsonObject("alumno").has("usuarioEmail"));
        assertTrue(bodyPadre.has("resumenCuotas"));

        // ALUMNO_PADRE intentando ver alumno ajeno -> 403 Forbidden
        MockResponse rPadreAjeno = ejecutarGet(alumnoServlet, "/30999888/detalle", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadreAjeno.status());

        // DIRECTOR consultando DNI inexistente -> 404 Not Found
        MockResponse rNotFound = ejecutarGet(alumnoServlet, "/99999999/detalle", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(404, rNotFound.status());
    }

    @Test
    void alumnoGetIndividualExponeVinculoSoloParaStaffYNuncaEnListado() throws Exception {
        MockResponse rSec = ejecutarGet(alumnoServlet, "/30111222", Map.of(), 2, Rol.SECRETARIO);
        assertEquals(200, rSec.status());
        assertEquals("padre.seguridad@test.edu", rSec.json().getAsJsonObject().get("usuarioEmail").getAsString());

        MockResponse rPadre = ejecutarGet(alumnoServlet, "/30111222", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(200, rPadre.status());
        assertFalse(rPadre.json().getAsJsonObject().has("usuarioId"));
        assertFalse(rPadre.json().getAsJsonObject().has("usuarioEmail"));

        MockResponse rLista = ejecutarGet(alumnoServlet, null, Map.of("q", "ruiz"), 1, Rol.DIRECTOR);
        assertEquals(200, rLista.status());
        JsonObject item = rLista.json().getAsJsonArray().get(0).getAsJsonObject();
        assertEquals(30111222, item.get("dni").getAsInt());
        assertFalse(item.has("usuarioId"));
        assertFalse(item.has("usuarioEmail"));

        MockResponse rListaPadre = ejecutarGet(alumnoServlet, null, Map.of("q", "ruiz"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rListaPadre.status());
    }

    @Test
    void cuotasListadoLivianoOrdenDescEstadoImpagaYDetallePuntualConPagos() throws Exception {
        // ALUMNO_PADRE intentando filtrar globalmente sin alumnoDni -> 403
        MockResponse rGlobalPadre = ejecutarGet(cuotaServlet, null, Map.of("estado", "IMPAGA"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rGlobalPadre.status());

        // ALUMNO_PADRE listando su hijo con estado=IMPAGA -> orden vencimiento DESC, sin array pagos, con estado y cantidadPagos
        MockResponse rHijoImpagas = ejecutarGet(
                cuotaServlet, null, Map.of("alumnoDni", "30111222", "estado", "IMPAGA"),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(200, rHijoImpagas.status());
        JsonArray arr = rHijoImpagas.json().getAsJsonArray();
        assertEquals(2, arr.size());

        JsonObject primera = arr.get(0).getAsJsonObject();
        JsonObject segunda = arr.get(1).getAsJsonObject();
        assertEquals(cuotaHijoReciente.getId(), primera.get("id").getAsInt());
        assertEquals("PARCIAL", primera.get("estado").getAsString());
        assertEquals(1, primera.get("cantidadPagos").getAsInt());
        assertFalse(primera.has("pagos"));
        assertEquals("Ruiz, Mateo", primera.get("nombreAlumno").getAsString());

        assertEquals(cuotaHijoAntigua.getId(), segunda.get("id").getAsInt());
        assertEquals("VENCIDA", segunda.get("estado").getAsString());
        assertEquals(0, segunda.get("cantidadPagos").getAsInt());
        assertFalse(segunda.has("pagos"));

        // GET /api/cuotas/{id} puntual mantiene pagos + estado + cantidadPagos
        MockResponse rDetalleCuota = ejecutarGet(
                cuotaServlet, "/" + cuotaHijoReciente.getId(), Map.of(),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(200, rDetalleCuota.status());
        JsonObject detalleCuota = rDetalleCuota.json().getAsJsonObject();
        assertEquals("PARCIAL", detalleCuota.get("estado").getAsString());
        assertEquals(1, detalleCuota.get("cantidadPagos").getAsInt());
        assertEquals(1, detalleCuota.getAsJsonArray("pagos").size());

        // ALUMNO_PADRE intentando filtrar hijo ajeno -> 403
        MockResponse rAjeno = ejecutarGet(
                cuotaServlet, null, Map.of("alumnoDni", "30999888"),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(403, rAjeno.status());

        // Estado invalido -> 400
        MockResponse rEstadoInvalido = ejecutarGet(cuotaServlet, null, Map.of("estado", "CUALQUIERA"), 1, Rol.DIRECTOR);
        assertEquals(400, rEstadoInvalido.status());

        // Mes invalido -> 400
        MockResponse rMesInvalido = ejecutarGet(cuotaServlet, null, Map.of("mes", "0"), 1, Rol.DIRECTOR);
        assertEquals(400, rMesInvalido.status());
    }

    @Test
    void cuotasResumenEndpointKpisRbacYAntiIdor() throws Exception {
        // DIRECTOR global -> 3 cuotas, 150000 emitido, 10000 recaudado, 140000 pendiente
        MockResponse rGlobal = ejecutarGet(cuotaServlet, "/resumen", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(200, rGlobal.status());
        JsonObject kpis = rGlobal.json().getAsJsonObject();
        assertEquals(3, kpis.get("totalCuotas").getAsLong());
        assertEquals(0, kpis.get("cuotasPagas").getAsLong());
        assertEquals(0, new BigDecimal("150000.00").compareTo(kpis.get("totalEmitido").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("0.00").compareTo(kpis.get("totalBonificado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("10000.00").compareTo(kpis.get("totalRecaudado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("140000.00").compareTo(kpis.get("totalPendiente").getAsBigDecimal()));

        // ALUMNO_PADRE sin alumnoDni -> 403
        MockResponse rPadreGlobal = ejecutarGet(cuotaServlet, "/resumen", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadreGlobal.status());

        // ALUMNO_PADRE con hijo propio -> 200
        MockResponse rPadreHijo = ejecutarGet(
                cuotaServlet, "/resumen", Map.of("alumnoDni", "30111222", "estado", "IMPAGA"),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(200, rPadreHijo.status());
        assertEquals(2, rPadreHijo.json().getAsJsonObject().get("totalCuotas").getAsLong());
        assertEquals(0, new BigDecimal("90000.00").compareTo(rPadreHijo.json().getAsJsonObject().get("totalPendiente").getAsBigDecimal()));

        // ALUMNO_PADRE con alumno ajeno -> 403
        MockResponse rPadreAjeno = ejecutarGet(
                cuotaServlet, "/resumen", Map.of("alumnoDni", "30999888"),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(403, rPadreAjeno.status());

        // Estado invalido -> 400
        MockResponse rBad = ejecutarGet(cuotaServlet, "/resumen", Map.of("estado", "NO_EXISTE"), 1, Rol.DIRECTOR);
        assertEquals(400, rBad.status());
    }

    @Test
    void pagosFiltrosSeguridadYRetrocompatibilidadCuotaId() throws Exception {
        MockResponse rPadreGlobal = ejecutarGet(pagoServlet, null, Map.of("formaPago", "TRANSFERENCIA"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadreGlobal.status());

        MockResponse rFechaInvalida = ejecutarGet(pagoServlet, null, Map.of("fechaDesde", "2026-99-99"), 1, Rol.DIRECTOR);
        assertEquals(400, rFechaInvalida.status());

        MockResponse rRangoInvalido = ejecutarGet(
                pagoServlet, null, Map.of("fechaDesde", "2026-12-31", "fechaHasta", "2026-01-01"),
                1, Rol.DIRECTOR
        );
        assertEquals(400, rRangoInvalido.status());

        MockResponse rPaginado = ejecutarGet(
                pagoServlet, null, Map.of("formaPago", "transferencia", "page", "1", "size", "10"),
                1, Rol.DIRECTOR
        );
        assertEquals(200, rPaginado.status());
        JsonObject pagoJson = rPaginado.json().getAsJsonObject().getAsJsonArray("data").get(0).getAsJsonObject();
        assertEquals(30111222, pagoJson.get("alumnoDni").getAsInt());
        assertEquals("Ruiz, Mateo", pagoJson.get("nombreAlumno").getAsString());
        assertEquals("COD-HIJO", pagoJson.get("codigoPago").getAsString());
        assertEquals(3, pagoJson.get("mes").getAsInt());
        assertEquals(2026, pagoJson.get("anio").getAsInt());

        // Retrocompatibilidad: GET /api/pagos?cuotaId={id} como ALUMNO_PADRE (hijo propio -> 200, ajeno -> 403)
        MockResponse rCuotaHijo = ejecutarGet(
                pagoServlet, null, Map.of("cuotaId", String.valueOf(cuotaHijoReciente.getId())),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(200, rCuotaHijo.status());
        assertEquals(cuotaHijoReciente.getId(), rCuotaHijo.json().getAsJsonObject().get("cuotaId").getAsInt());

        MockResponse rCuotaAjena = ejecutarGet(
                pagoServlet, null, Map.of("cuotaId", String.valueOf(cuotaAjena.getId())),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(403, rCuotaAjena.status());
    }

    @Test
    void inscripcionesFiltrosValidacionYSeguridad() throws Exception {
        MockResponse rPadre = ejecutarGet(inscripcionServlet, null, Map.of("anio", "2026"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadre.status());

        MockResponse rBoolInvalido = ejecutarGet(inscripcionServlet, null, Map.of("activo", "si"), 1, Rol.DIRECTOR);
        assertEquals(400, rBoolInvalido.status());

        MockResponse rOk = ejecutarGet(inscripcionServlet, null, Map.of("anio", "2026", "activo", "true"), 1, Rol.DIRECTOR);
        assertEquals(200, rOk.status());
        assertEquals(2, rOk.json().getAsJsonArray().size());
        JsonObject first = rOk.json().getAsJsonArray().get(0).getAsJsonObject();
        assertEquals(2026, first.get("anio").getAsInt());
        assertEquals(1, first.get("nivel").getAsInt());
        assertEquals(2, first.get("division").getAsInt());
        assertEquals(105, first.get("salon").getAsInt());
        assertEquals("Preceptor Test", first.get("preceptor").getAsString());
    }

    @Test
    void usuarioAlumnosVinculadosSoloDirectorYSecretario() throws Exception {
        String rutaPadre = "/" + usuarioPadre.getId() + "/alumnos";

        // DIRECTOR -> 200 OK con SOLO dni y nombre ("Apellido, Nombre")
        MockResponse rDirector = ejecutarGet(usuarioServlet, rutaPadre, Map.of(), 1, Rol.DIRECTOR);
        assertEquals(200, rDirector.status());
        JsonArray arrDir = rDirector.json().getAsJsonArray();
        assertEquals(1, arrDir.size());
        JsonObject item = arrDir.get(0).getAsJsonObject();
        assertEquals(2, item.size());
        assertEquals(30111222, item.get("dni").getAsInt());
        assertEquals("Ruiz, Mateo", item.get("nombre").getAsString());
        assertFalse(item.has("email"));
        assertFalse(item.has("apellido"));

        // SECRETARIO (incluyendo barra final) -> 200 OK
        MockResponse rSecretario = ejecutarGet(usuarioServlet, rutaPadre + "/", Map.of(), 2, Rol.SECRETARIO);
        assertEquals(200, rSecretario.status());
        assertEquals(1, rSecretario.json().getAsJsonArray().size());

        // Usuario existente sin alumnos vinculados -> 200 OK con lista vacia
        MockResponse rVacio = ejecutarGet(usuarioServlet, "/" + usuarioSinAlumnos.getId() + "/alumnos", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(200, rVacio.status());
        assertEquals(0, rVacio.json().getAsJsonArray().size());

        // ALUMNO_PADRE intentando consultar INCLUSO SU PROPIO ID -> 403 Forbidden
        MockResponse rPadrePropio = ejecutarGet(usuarioServlet, rutaPadre, Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadrePropio.status());

        // ALUMNO_PADRE intentando consultar un ID inexistente -> 403 Forbidden (sin enumerar IDs)
        MockResponse rPadreInexistente = ejecutarGet(usuarioServlet, "/99999/alumnos", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadreInexistente.status());

        // Sin rol -> 403 Forbidden
        MockResponse rSinRol = ejecutarGet(usuarioServlet, rutaPadre, Map.of(), null, null);
        assertEquals(403, rSinRol.status());

        // DIRECTOR consultando usuario inexistente -> 404 Not Found
        MockResponse rNotFound = ejecutarGet(usuarioServlet, "/99999/alumnos", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(404, rNotFound.status());

        // Ruta o ID invalido -> 400 Bad Request
        MockResponse rIdInvalido = ejecutarGet(usuarioServlet, "/abc/alumnos", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(400, rIdInvalido.status());

        MockResponse rRutaInvalida = ejecutarGet(usuarioServlet, "/1/extra/alumnos", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(400, rRutaInvalida.status());
    }
}
