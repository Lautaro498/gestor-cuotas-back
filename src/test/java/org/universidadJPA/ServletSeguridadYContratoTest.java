package org.universidadJPA;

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
    private static Cuota cuotaHijo;
    private static Cuota cuotaAjena;

    private static AlumnoServlet alumnoServlet;
    private static CuotaServlet cuotaServlet;
    private static PagoServlet pagoServlet;
    private static InscripcionServlet inscripcionServlet;

    @BeforeAll
    static void setUp() {
        EntityManagerUtil.resetPersistenceUnit("UniversidadTestPU");

        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            usuarioPadre = new Usuario(null, "padre.seguridad@test.edu", Rol.ALUMNO_PADRE, "$2a$12$secret", true);
            em.persist(usuarioPadre);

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

            cuotaHijo = new Cuota(inscHijo, 3, new BigDecimal("50000.00"), LocalDate.now().plusDays(15), "COD-HIJO", null, false);
            em.persist(cuotaHijo);
            Pago pagoHijo = new Pago(cuotaHijo, LocalDate.now().minusDays(1), "TRANSFERENCIA", new BigDecimal("10000.00"));
            cuotaHijo.registrarNuevoPago(pagoHijo);
            em.persist(pagoHijo);

            cuotaAjena = new Cuota(inscAjeno, 3, new BigDecimal("50000.00"), LocalDate.now().plusDays(15), "COD-AJENO", null, false);
            em.persist(cuotaAjena);

            em.getTransaction().commit();
        } finally {
            em.close();
        }

        alumnoServlet = new AlumnoServlet();
        cuotaServlet = new CuotaServlet();
        pagoServlet = new PagoServlet();
        inscripcionServlet = new InscripcionServlet();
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
        return ejecutarHttp(servlet, "doGet", "GET", pathInfo, params, null, usuarioId, rol);
    }

    private MockResponse ejecutarHttp(
            Object servlet,
            String methodName,
            String httpMethod,
            String pathInfo,
            Map<String, String> params,
            String body,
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
                    case "getParameter" -> params != null ? params.get(args[0]) : null;
                    case "getAttribute" -> attrs.get(args[0]);
                    case "getMethod" -> httpMethod;
                    case "getRequestURI" -> "/universidad/api/test" + (pathInfo != null ? pathInfo : "");
                    case "getReader" -> new BufferedReader(new StringReader(body != null ? body : ""));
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
                    default -> null;
                }
        );

        Method target = servlet.getClass().getDeclaredMethod(methodName, HttpServletRequest.class, HttpServletResponse.class);
        target.setAccessible(true);
        target.invoke(servlet, req, resp);
        pw.flush();
        return new MockResponse(statusHolder[0], sw.toString());
    }

    @Test
    void alumnoDetalleRbacYAntiIdor() throws Exception {
        // DIRECTOR ve detalle completo incluyendo usuarioId y usuarioEmail (sin passwordHash)
        MockResponse rDirector = ejecutarGet(alumnoServlet, "/30111222/detalle", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(200, rDirector.status());
        JsonObject bodyDir = rDirector.json().getAsJsonObject();
        assertEquals(usuarioPadre.getId(), bodyDir.getAsJsonObject("alumno").get("usuarioId").getAsInt());
        assertEquals("padre.seguridad@test.edu", bodyDir.getAsJsonObject("alumno").get("usuarioEmail").getAsString());
        assertFalse(bodyDir.getAsJsonObject("alumno").has("passwordHash"));
        assertEquals(1, bodyDir.getAsJsonArray("cuotas").size());

        // ALUMNO_PADRE ve a su hijo, pero SIN usuarioId ni usuarioEmail
        MockResponse rPadrePropio = ejecutarGet(alumnoServlet, "/30111222/detalle", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(200, rPadrePropio.status());
        JsonObject bodyPadre = rPadrePropio.json().getAsJsonObject();
        assertFalse(bodyPadre.getAsJsonObject("alumno").has("usuarioId"));
        assertFalse(bodyPadre.getAsJsonObject("alumno").has("usuarioEmail"));

        // ALUMNO_PADRE intentando ver alumno ajeno -> 403 Forbidden
        MockResponse rPadreAjeno = ejecutarGet(alumnoServlet, "/30999888/detalle", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadreAjeno.status());

        // DIRECTOR consultando DNI inexistente -> 404 Not Found
        MockResponse rNotFound = ejecutarGet(alumnoServlet, "/99999999/detalle", Map.of(), 1, Rol.DIRECTOR);
        assertEquals(404, rNotFound.status());
    }

    @Test
    void alumnoGetIndividualExponeVinculoSoloParaStaffYNuncaEnListado() throws Exception {
        // GET /api/alumnos/{dni} como SECRETARIO -> incluye usuarioId y usuarioEmail
        MockResponse rSec = ejecutarGet(alumnoServlet, "/30111222", Map.of(), 2, Rol.SECRETARIO);
        assertEquals(200, rSec.status());
        assertEquals("padre.seguridad@test.edu", rSec.json().getAsJsonObject().get("usuarioEmail").getAsString());

        // GET /api/alumnos/{dni} como ALUMNO_PADRE (hijo propio) -> sin usuarioId/usuarioEmail
        MockResponse rPadre = ejecutarGet(alumnoServlet, "/30111222", Map.of(), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(200, rPadre.status());
        assertFalse(rPadre.json().getAsJsonObject().has("usuarioId"));
        assertFalse(rPadre.json().getAsJsonObject().has("usuarioEmail"));

        // GET /api/alumnos?q=ruiz como DIRECTOR -> listado plano sin usuarioId ni usuarioEmail
        MockResponse rLista = ejecutarGet(alumnoServlet, null, Map.of("q", "ruiz"), 1, Rol.DIRECTOR);
        assertEquals(200, rLista.status());
        JsonObject item = rLista.json().getAsJsonArray().get(0).getAsJsonObject();
        assertEquals(30111222, item.get("dni").getAsInt());
        assertFalse(item.has("usuarioId"));
        assertFalse(item.has("usuarioEmail"));

        // GET /api/alumnos?q=ruiz como ALUMNO_PADRE -> 403
        MockResponse rListaPadre = ejecutarGet(alumnoServlet, null, Map.of("q", "ruiz"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rListaPadre.status());
    }

    @Test
    void cuotasFiltrosSeguridadYValidacionesHttp() throws Exception {
        // ALUMNO_PADRE intentando filtrar globalmente sin alumnoDni -> 403
        MockResponse rGlobalPadre = ejecutarGet(cuotaServlet, null, Map.of("estado", "PARCIAL"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rGlobalPadre.status());

        // ALUMNO_PADRE filtrando su propio hijo con estado=PARCIAL -> 200
        MockResponse rHijoParcial = ejecutarGet(
                cuotaServlet, null, Map.of("alumnoDni", "30111222", "estado", "PARCIAL"),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(200, rHijoParcial.status());
        assertEquals(1, rHijoParcial.json().getAsJsonArray().size());
        assertEquals("Ruiz, Mateo", rHijoParcial.json().getAsJsonArray().get(0).getAsJsonObject().get("nombreAlumno").getAsString());

        // ALUMNO_PADRE intentando filtrar hijo ajeno -> 403
        MockResponse rAjeno = ejecutarGet(
                cuotaServlet, null, Map.of("alumnoDni", "30999888"),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(403, rAjeno.status());

        // Estado invalido como DIRECTOR -> 400
        MockResponse rEstadoInvalido = ejecutarGet(cuotaServlet, null, Map.of("estado", "CUALQUIERA"), 1, Rol.DIRECTOR);
        assertEquals(400, rEstadoInvalido.status());

        // Mes invalido -> 400
        MockResponse rMesInvalido = ejecutarGet(cuotaServlet, null, Map.of("mes", "0"), 1, Rol.DIRECTOR);
        assertEquals(400, rMesInvalido.status());
    }

    @Test
    void pagosFiltrosSeguridadYRetrocompatibilidadCuotaId() throws Exception {
        // ALUMNO_PADRE intentando filtro global -> 403
        MockResponse rPadreGlobal = ejecutarGet(pagoServlet, null, Map.of("formaPago", "TRANSFERENCIA"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadreGlobal.status());

        // DIRECTOR con fecha invalida -> 400
        MockResponse rFechaInvalida = ejecutarGet(pagoServlet, null, Map.of("fechaDesde", "2026-99-99"), 1, Rol.DIRECTOR);
        assertEquals(400, rFechaInvalida.status());

        // DIRECTOR con fechaDesde > fechaHasta -> 400
        MockResponse rRangoInvalido = ejecutarGet(
                pagoServlet, null, Map.of("fechaDesde", "2026-12-31", "fechaHasta", "2026-01-01"),
                1, Rol.DIRECTOR
        );
        assertEquals(400, rRangoInvalido.status());

        // DIRECTOR filtro valido paginado -> 200 PaginaDTO<PagoResponseDTO> enriquecido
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
                pagoServlet, null, Map.of("cuotaId", String.valueOf(cuotaHijo.getId())),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(200, rCuotaHijo.status());
        assertEquals(cuotaHijo.getId(), rCuotaHijo.json().getAsJsonObject().get("cuotaId").getAsInt());

        MockResponse rCuotaAjena = ejecutarGet(
                pagoServlet, null, Map.of("cuotaId", String.valueOf(cuotaAjena.getId())),
                usuarioPadre.getId(), Rol.ALUMNO_PADRE
        );
        assertEquals(403, rCuotaAjena.status());
    }

    @Test
    void inscripcionesFiltrosValidacionYSeguridad() throws Exception {
        // ALUMNO_PADRE intentando filtrar globalmente por anio -> 403
        MockResponse rPadre = ejecutarGet(inscripcionServlet, null, Map.of("anio", "2026"), usuarioPadre.getId(), Rol.ALUMNO_PADRE);
        assertEquals(403, rPadre.status());

        // Boolean invalido -> 400
        MockResponse rBoolInvalido = ejecutarGet(inscripcionServlet, null, Map.of("activo", "si"), 1, Rol.DIRECTOR);
        assertEquals(400, rBoolInvalido.status());

        // DIRECTOR filtrando por anio=2026&activo=true -> 200 con DTO enriquecido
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
}
