package org.universidadJPA;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.universidadJPA.dto.AlumnoDetalleResponseDTO;
import org.universidadJPA.dto.AlumnoResponseDTO;
import org.universidadJPA.dto.AlumnoResumenDTO;
import org.universidadJPA.dto.BecaAlumnoResponseDTO;
import org.universidadJPA.dto.CuotaResponseDTO;
import org.universidadJPA.dto.DtoFormatUtil;
import org.universidadJPA.dto.EstadoCuota;
import org.universidadJPA.dto.InscripcionResponseDTO;
import org.universidadJPA.dto.PagoResponseDTO;
import org.universidadJPA.dto.ResumenCuotasAlumnoDTO;
import org.universidadJPA.dto.ResumenCuotasDTO;
import org.universidadJPA.entities.Alumno;
import org.universidadJPA.entities.AnioLectivo;
import org.universidadJPA.entities.Beca;
import org.universidadJPA.entities.BecaAlumno;
import org.universidadJPA.entities.CicloLectivo;
import org.universidadJPA.entities.Cuota;
import org.universidadJPA.entities.Curso;
import org.universidadJPA.entities.Inscripcion;
import org.universidadJPA.entities.Pago;
import org.universidadJPA.entities.Rol;
import org.universidadJPA.entities.Usuario;
import org.universidadJPA.servlet.LocalDateAdapterUtil;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DtoEnriquecimientoTest {

    private final Gson gson = new GsonBuilder()
            .excludeFieldsWithoutExposeAnnotation()
            .registerTypeAdapter(LocalDate.class, new LocalDateAdapterUtil())
            .create();

    private Alumno crearAlumnoDemo() {
        Alumno a = new Alumno(40123456, "Juan", "Perez", LocalDate.of(2005, 4, 12), "Calle 1", "123", "juan@mail.com");
        Usuario u = new Usuario(7, "padre@mail.com", Rol.ALUMNO_PADRE, "$2a$12$secretHash", true);
        a.setUsuario(u);
        return a;
    }

    private CicloLectivo crearCicloDemo() {
        AnioLectivo al = new AnioLectivo(2026, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 15));
        al.setId(1);
        Curso cur = new Curso(3, 2);
        cur.setId(5);
        CicloLectivo cl = new CicloLectivo(al, cur, 204, "Carlos Gomez");
        cl.setId(10);
        return cl;
    }

    @Test
    void formatearNombreAlumnoUsaFormatoApellidoComaNombre() {
        Alumno a = new Alumno();
        a.setApellido("  Gomez ");
        a.setNombre(" Ana  ");
        assertEquals("Gomez, Ana", DtoFormatUtil.formatearNombreAlumno(a));

        Alumno soloApellido = new Alumno();
        soloApellido.setApellido("Lopez");
        assertEquals("Lopez", DtoFormatUtil.formatearNombreAlumno(soloApellido));

        Alumno soloNombre = new Alumno();
        soloNombre.setNombre("Maria");
        assertEquals("Maria", DtoFormatUtil.formatearNombreAlumno(soloNombre));

        assertNull(DtoFormatUtil.formatearNombreAlumno(new Alumno()));
        assertNull(DtoFormatUtil.formatearNombreAlumno(null));
    }

    @Test
    void estadoCuotaParseaCaseInsensitiveCalculaPrecedenciaYRechazaInvalidos() {
        assertEquals(EstadoCuota.PAGADA, EstadoCuota.fromParam("pagada"));
        assertEquals(EstadoCuota.PARCIAL, EstadoCuota.fromParam(" Parcial "));
        assertEquals(EstadoCuota.VENCIDA, EstadoCuota.fromParam("VENCIDA"));
        assertEquals(EstadoCuota.PENDIENTE, EstadoCuota.fromParam("pendiente"));
        assertEquals(EstadoCuota.IMPAGA, EstadoCuota.fromParam("impaga"));

        assertThrows(IllegalArgumentException.class, () -> EstadoCuota.fromParam(""));
        assertThrows(IllegalArgumentException.class, () -> EstadoCuota.fromParam("DESCONOCIDO"));

        LocalDate hoy = LocalDate.now();
        assertEquals(EstadoCuota.PAGADA, EstadoCuota.calcularEstado(true, hoy.minusDays(5), new BigDecimal("100")));
        // Impaga vencida con pago parcial -> VENCIDA tiene precedencia sobre PARCIAL
        assertEquals(EstadoCuota.VENCIDA, EstadoCuota.calcularEstado(false, hoy.minusDays(1), new BigDecimal("50")));
        assertEquals(EstadoCuota.PARCIAL, EstadoCuota.calcularEstado(false, hoy.plusDays(5), new BigDecimal("50")));
        assertEquals(EstadoCuota.PENDIENTE, EstadoCuota.calcularEstado(false, hoy.plusDays(5), BigDecimal.ZERO));
    }

    @Test
    void pagoResponseIncluyeDatosEnriquecidosDeAlumnoYCuota() {
        Alumno alumno = crearAlumnoDemo();
        CicloLectivo ciclo = crearCicloDemo();

        Inscripcion insc = new Inscripcion();
        insc.setId(15);
        insc.setAlumno(alumno);
        insc.setCicloLectivo(ciclo);

        Cuota cuota = new Cuota(insc, 5, new BigDecimal("50000.00"), LocalDate.of(2026, 5, 25), "40123456-5-2026", null, false);
        cuota.setId(30);

        Pago pago = new Pago(cuota, LocalDate.of(2026, 5, 10), "TRANSFERENCIA", new BigDecimal("20000.00"));
        pago.setId(99);
        cuota.addPago(pago);

        PagoResponseDTO dto = new PagoResponseDTO(pago);
        JsonObject json = JsonParser.parseString(gson.toJson(dto)).getAsJsonObject();

        assertEquals(99, json.get("id").getAsInt());
        assertEquals(30, json.get("cuotaId").getAsInt());
        assertEquals(40123456, json.get("alumnoDni").getAsInt());
        assertEquals("Perez, Juan", json.get("nombreAlumno").getAsString());
        assertEquals("40123456-5-2026", json.get("codigoPago").getAsString());
        assertEquals(5, json.get("mes").getAsInt());
        assertEquals(2026, json.get("anio").getAsInt());
        assertEquals("2026-05-10", json.get("fecha").getAsString());
        assertEquals(0, new BigDecimal("30000.00").compareTo(json.get("cuotaSaldoPendiente").getAsBigDecimal()));
    }

    @Test
    void inscripcionResponseIncluyeDatosCicloYMotivoBajaOpcional() {
        Inscripcion insc = new Inscripcion();
        insc.setId(12);
        insc.setAlumno(crearAlumnoDemo());
        insc.setCicloLectivo(crearCicloDemo());
        insc.setFechaInscripcion(LocalDate.of(2026, 2, 20));
        insc.setActivo(false);
        insc.setMotivoBaja("Cambio de institucion");

        JsonObject jsonConBaja = JsonParser.parseString(gson.toJson(new InscripcionResponseDTO(insc))).getAsJsonObject();
        assertEquals("Perez, Juan", jsonConBaja.get("nombreAlumno").getAsString());
        assertEquals(2026, jsonConBaja.get("anio").getAsInt());
        assertEquals(3, jsonConBaja.get("nivel").getAsInt());
        assertEquals(2, jsonConBaja.get("division").getAsInt());
        assertEquals(204, jsonConBaja.get("salon").getAsInt());
        assertEquals("Carlos Gomez", jsonConBaja.get("preceptor").getAsString());
        assertEquals("Cambio de institucion", jsonConBaja.get("motivoBaja").getAsString());

        insc.setActivo(true);
        insc.setMotivoBaja(null);
        JsonObject jsonActiva = JsonParser.parseString(gson.toJson(new InscripcionResponseDTO(insc))).getAsJsonObject();
        assertFalse(jsonActiva.has("motivoBaja"));
    }

    @Test
    void becaAlumnoResponseIncluyeNombreAlumnoEnFormatoUnificado() {
        Beca beca = new Beca();
        beca.setId(3);
        beca.setTipo("Merito");
        beca.setDescuento(new BigDecimal("25.00"));

        BecaAlumno ba = new BecaAlumno();
        ba.setId(8);
        ba.setAlumno(crearAlumnoDemo());
        ba.setBeca(beca);
        ba.setFechaDesde(LocalDate.of(2026, 3, 1));

        JsonObject json = JsonParser.parseString(gson.toJson(new BecaAlumnoResponseDTO(ba))).getAsJsonObject();
        assertEquals("Perez, Juan", json.get("nombreAlumno").getAsString());
        assertEquals("Merito", json.get("becaTipo").getAsString());
        assertEquals(0, new BigDecimal("25.00").compareTo(json.get("becaDescuento").getAsBigDecimal()));
        assertFalse(json.has("fechaHasta"));
    }

    @Test
    void cuotaResponseListadoOmitePagosEIncluyeEstadoYCantidadPagos() {
        Beca beca = new Beca();
        beca.setId(3);
        beca.setTipo("Hermanos");
        beca.setDescuento(new BigDecimal("20.00"));

        BecaAlumno ba = new BecaAlumno();
        ba.setId(8);
        ba.setAlumno(crearAlumnoDemo());
        ba.setBeca(beca);

        Inscripcion insc = new Inscripcion();
        insc.setId(15);
        insc.setAlumno(crearAlumnoDemo());
        insc.setCicloLectivo(crearCicloDemo());

        Cuota cuota = new Cuota(insc, 4, new BigDecimal("50000.00"), LocalDate.now().plusDays(15), "40123456-4-2026", ba, false);
        cuota.setId(21);

        // Constructor de listado (sin cargar pagos)
        CuotaResponseDTO dtoListado = new CuotaResponseDTO(cuota, new BigDecimal("15000.00"), 2);
        JsonObject jsonListado = JsonParser.parseString(gson.toJson(dtoListado)).getAsJsonObject();
        assertEquals("Perez, Juan", jsonListado.get("nombreAlumno").getAsString());
        assertEquals(2026, jsonListado.get("anio").getAsInt());
        assertEquals(3, jsonListado.get("nivel").getAsInt());
        assertEquals(2, jsonListado.get("division").getAsInt());
        assertEquals("Hermanos", jsonListado.get("becaTipo").getAsString());
        assertEquals("PARCIAL", jsonListado.get("estado").getAsString());
        assertEquals(2, jsonListado.get("cantidadPagos").getAsInt());
        assertEquals(0, new BigDecimal("15000.00").compareTo(jsonListado.get("totalPagado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("25000.00").compareTo(jsonListado.get("saldoPendiente").getAsBigDecimal()));
        assertFalse(jsonListado.has("pagos"));

        // Sin beca aplicada -> omite becaTipo y becaAlumnoId
        Cuota cuotaSinBeca = new Cuota(insc, 5, new BigDecimal("50000.00"), LocalDate.now().plusDays(20), "40123456-5-2026", null, false);
        JsonObject jsonSinBeca = JsonParser.parseString(gson.toJson(new CuotaResponseDTO(cuotaSinBeca, BigDecimal.ZERO, 0))).getAsJsonObject();
        assertFalse(jsonSinBeca.has("becaTipo"));
        assertFalse(jsonSinBeca.has("becaAlumnoId"));
        assertEquals("PENDIENTE", jsonSinBeca.get("estado").getAsString());
        assertEquals(0, jsonSinBeca.get("cantidadPagos").getAsInt());
    }

    @Test
    void alumnoResponseYDetalleLivianoConResumenCuotasYSinListaCuotas() {
        Alumno alumno = crearAlumnoDemo();

        JsonObject paraDirector = JsonParser.parseString(gson.toJson(new AlumnoResponseDTO(alumno, true))).getAsJsonObject();
        assertEquals(7, paraDirector.get("usuarioId").getAsInt());
        assertEquals("padre@mail.com", paraDirector.get("usuarioEmail").getAsString());
        assertFalse(paraDirector.has("passwordHash"));

        JsonObject paraPadre = JsonParser.parseString(gson.toJson(new AlumnoResponseDTO(alumno, false))).getAsJsonObject();
        assertFalse(paraPadre.has("usuarioId"));
        assertFalse(paraPadre.has("usuarioEmail"));
        assertFalse(paraPadre.has("passwordHash"));

        Inscripcion insc = new Inscripcion();
        insc.setId(15);
        insc.setAlumno(alumno);
        insc.setCicloLectivo(crearCicloDemo());
        insc.setFechaInscripcion(LocalDate.of(2026, 2, 15));
        insc.setActivo(true);

        ResumenCuotasAlumnoDTO resumen = new ResumenCuotasAlumnoDTO(
                12, 8, 4, 1, new BigDecimal("240000.00"), new BigDecimal("120000.00")
        );

        AlumnoDetalleResponseDTO detalle = new AlumnoDetalleResponseDTO(alumno, true, insc, null, resumen);
        JsonObject jsonDetalle = JsonParser.parseString(gson.toJson(detalle)).getAsJsonObject();
        assertTrue(jsonDetalle.has("alumno"));
        assertTrue(jsonDetalle.has("inscripcionActual"));
        assertEquals(2026, jsonDetalle.getAsJsonObject("inscripcionActual").get("anioLectivo").getAsInt());
        assertEquals(15, jsonDetalle.getAsJsonObject("inscripcionActual").get("inscripcionId").getAsInt());
        assertFalse(jsonDetalle.has("becaVigente"));
        assertFalse(jsonDetalle.has("cuotas"));

        JsonObject jsonResumen = jsonDetalle.getAsJsonObject("resumenCuotas");
        assertEquals(12, jsonResumen.get("totalCuotas").getAsLong());
        assertEquals(8, jsonResumen.get("cuotasPagas").getAsLong());
        assertEquals(4, jsonResumen.get("cuotasImpagas").getAsLong());
        assertEquals(1, jsonResumen.get("cuotasVencidas").getAsLong());
        assertEquals(0, new BigDecimal("240000.00").compareTo(jsonResumen.get("totalAbonado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("120000.00").compareTo(jsonResumen.get("saldoTotalDeudor").getAsBigDecimal()));

        ResumenCuotasDTO resumenGlobal = new ResumenCuotasDTO(
                120, 85, new BigDecimal("4500000"), new BigDecimal("420000"),
                new BigDecimal("3200000"), new BigDecimal("1300000")
        );
        JsonObject jsonGlobal = JsonParser.parseString(gson.toJson(resumenGlobal)).getAsJsonObject();
        assertEquals(120, jsonGlobal.get("totalCuotas").getAsLong());
        assertEquals(85, jsonGlobal.get("cuotasPagas").getAsLong());
        assertEquals(0, new BigDecimal("4500000.00").compareTo(jsonGlobal.get("totalEmitido").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("420000.00").compareTo(jsonGlobal.get("totalBonificado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("3200000.00").compareTo(jsonGlobal.get("totalRecaudado").getAsBigDecimal()));
        assertEquals(0, new BigDecimal("1300000.00").compareTo(jsonGlobal.get("totalPendiente").getAsBigDecimal()));
    }

    @Test
    void alumnoResumenExponeSoloDniYNombreFormateado() {
        Alumno alumno = crearAlumnoDemo();
        AlumnoResumenDTO dto = new AlumnoResumenDTO(alumno);

        assertEquals(40123456, dto.getDni());
        assertEquals("Perez, Juan", dto.getNombre());

        JsonObject json = JsonParser.parseString(gson.toJson(dto)).getAsJsonObject();
        assertEquals(2, json.size());
        assertEquals(40123456, json.get("dni").getAsInt());
        assertEquals("Perez, Juan", json.get("nombre").getAsString());
        assertFalse(json.has("apellido"));
        assertFalse(json.has("email"));
        assertFalse(json.has("telefono"));
        assertFalse(json.has("usuarioId"));
        assertFalse(json.has("passwordHash"));
    }
}
