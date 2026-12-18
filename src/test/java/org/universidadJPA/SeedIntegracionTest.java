package org.universidadJPA;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.universidadJPA.data.EntityManagerUtil;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.servlet.SeedServlet;
import org.universidadJPA.util.PasswordUtil;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SeedIntegracionTest {

    private static SeedServlet seedServlet;

    @BeforeAll
    static void setUpAll() {
        EntityManagerUtil.resetPersistenceUnit("UniversidadTestPU");
        seedServlet = new SeedServlet();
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
        JsonObject json() {
            return JsonParser.parseString(body).getAsJsonObject();
        }
    }

    private MockResponse invocar(String metodoHttp) throws Exception {
        HttpServletRequest req = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{ HttpServletRequest.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMethod" -> metodoHttp;
                    case "getRequestURI" -> "/universidad/seed";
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

        String methodName = "POST".equalsIgnoreCase(metodoHttp) ? "doPost" : "doGet";
        Method target = seedServlet.getClass().getDeclaredMethod(methodName, HttpServletRequest.class, HttpServletResponse.class);
        target.setAccessible(true);
        target.invoke(seedServlet, req, resp);
        pw.flush();
        return new MockResponse(statusHolder[0], sw.toString());
    }

    @Test
    void seedCargaDatosCompletosYEsIdempotente() throws Exception {
        // Primera ejecucion -> 201 Created con todos los registros de los .http
        MockResponse primera = invocar("POST");
        assertEquals(201, primera.status());
        JsonObject j1 = primera.json();
        assertEquals(3, j1.get("usuariosCreados").getAsInt());
        assertEquals(1, j1.get("aniosLectivosCreados").getAsInt());
        assertEquals(2, j1.get("cursosCreados").getAsInt());
        assertEquals(1, j1.get("ciclosLectivosCreados").getAsInt());
        assertEquals(4, j1.get("alumnosCreados").getAsInt());
        assertEquals(3, j1.get("inscripcionesCreadas").getAsInt());
        assertEquals(1, j1.get("becasCreadas").getAsInt());
        assertEquals(1, j1.get("becasAlumnoCreadas").getAsInt());
        assertEquals(12, j1.get("cuotasCreadas").getAsInt());
        assertEquals(3, j1.get("pagosCreados").getAsInt());
        assertEquals(3, j1.getAsJsonArray("credencialesDemo").size());

        // Verificar hashes BCrypt, vinculo familia->Lautaro y beca 25% aplicada a cuotas de Lautaro
        try (EntityManager em = EntityManagerUtil.getEntityManager()) {
            Usuario director = em.createQuery("SELECT u FROM Usuario u WHERE u.email = :e", Usuario.class)
                    .setParameter("e", "director@universidad.edu")
                    .getSingleResult();
            assertTrue(PasswordUtil.verificar("admin123", director.getPasswordHash()));

            Alumno lautaro = em.find(Alumno.class, 40123456);
            assertNotNull(lautaro);
            assertNotNull(lautaro.getUsuario());
            assertEquals("familia@universidad.edu", lautaro.getUsuario().getEmail());

            List<Cuota> cuotasLautaro = em.createQuery(
                            "SELECT c FROM Cuota c WHERE c.inscripcion.alumno.dni = 40123456 ORDER BY c.mes ASC",
                            Cuota.class
                    )
                    .getResultList();
            assertEquals(4, cuotasLautaro.size());
            assertEquals(0, new BigDecimal("37500.00").compareTo(cuotasLautaro.get(0).getImporte()));
            assertTrue(cuotasLautaro.get(0).getPagoCompleto());
            assertFalse(cuotasLautaro.get(1).getPagoCompleto());
        }

        // Segunda ejecucion -> 200 OK sin duplicar nada
        MockResponse segunda = invocar("POST");
        assertEquals(200, segunda.status());
        JsonObject j2 = segunda.json();
        assertEquals(0, j2.get("usuariosCreados").getAsInt());
        assertEquals(0, j2.get("alumnosCreados").getAsInt());
        assertEquals(0, j2.get("cuotasCreadas").getAsInt());
        assertEquals(0, j2.get("pagosCreados").getAsInt());

        // GET /seed -> 405 Method Not Allowed
        MockResponse getResp = invocar("GET");
        assertEquals(405, getResp.status());
        assertTrue(getResp.json().has("error"));
    }
}
