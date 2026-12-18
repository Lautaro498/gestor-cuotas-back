package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.dto.SeedResponseDTO;
import org.universidadJPA.entities.*;
import org.universidadJPA.exceptions.AppException;
import org.universidadJPA.util.PasswordUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DAO transaccional e idempotente que carga los datos iniciales de los archivos .http
 * (authTest.http, constructorFile.http y cuotasPagos.http) sin duplicar registros existentes.
 */
public class DataSeed {

    private static final Logger logger = LoggerFactory.getLogger(DataSeed.class);

    private static final List<String> CREDENCIALES_DEMO = List.of(
            "DIRECTOR: director@universidad.edu / admin123",
            "SECRETARIO: secretario@universidad.edu / sec123",
            "ALUMNO_PADRE: familia@universidad.edu / fam123"
    );

    public SeedResponseDTO ejecutarSeed() {
        EntityManager em = EntityManagerUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            int usuariosCreados = 0;
            int aniosCreados = 0;
            int cursosCreados = 0;
            int ciclosCreados = 0;
            int alumnosCreados = 0;
            int inscripcionesCreadas = 0;
            int becasCreadas = 0;
            int becasAlumnoCreadas = 0;
            int cuotasCreadas = 0;
            int pagosCreados = 0;

            // 1. Usuarios demo (authTest.http)
            if (buscarUsuarioPorEmail(em, "director@universidad.edu") == null) {
                em.persist(new Usuario(null, "director@universidad.edu", Rol.DIRECTOR, PasswordUtil.hash("admin123"), true));
                usuariosCreados++;
            }
            if (buscarUsuarioPorEmail(em, "secretario@universidad.edu") == null) {
                em.persist(new Usuario(null, "secretario@universidad.edu", Rol.SECRETARIO, PasswordUtil.hash("sec123"), true));
                usuariosCreados++;
            }
            Usuario familia = buscarUsuarioPorEmail(em, "familia@universidad.edu");
            if (familia == null) {
                familia = new Usuario(null, "familia@universidad.edu", Rol.ALUMNO_PADRE, PasswordUtil.hash("fam123"), true);
                em.persist(familia);
                usuariosCreados++;
            }

            // 2. Año Lectivo 2026 (constructorFile.http)
            AnioLectivo anio2026 = buscarAnioLectivo(em, 2026);
            if (anio2026 == null) {
                anio2026 = new AnioLectivo(2026, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 12, 15));
                em.persist(anio2026);
                aniosCreados++;
            }

            // 3. Cursos 1°1ª y 1°2ª (constructorFile.http)
            Curso curso1ro1ra = buscarCurso(em, 1, 1);
            if (curso1ro1ra == null) {
                curso1ro1ra = new Curso(1, 1);
                em.persist(curso1ro1ra);
                cursosCreados++;
            }
            Curso curso1ro2da = buscarCurso(em, 1, 2);
            if (curso1ro2da == null) {
                curso1ro2da = new Curso(1, 2);
                em.persist(curso1ro2da);
                cursosCreados++;
            }

            // 4. Ciclo Lectivo 2026 - 1°1ª (constructorFile.http)
            CicloLectivo ciclo1ro1ra = buscarCicloLectivo(em, anio2026.getId(), curso1ro1ra.getId());
            if (ciclo1ro1ra == null) {
                ciclo1ro1ra = new CicloLectivo(anio2026, curso1ro1ra, 101, "Carlos Gardel");
                em.persist(ciclo1ro1ra);
                ciclosCreados++;
            }

            // 5. Alumnos (constructorFile.http) — Lautaro vinculado a familia@universidad.edu (authTest.http)
            Alumno lautaro = em.find(Alumno.class, 40123456);
            if (lautaro == null) {
                lautaro = new Alumno(40123456, "Lautaro", "Brancatti",
                        LocalDate.of(2000, 10, 10), "Av. Pellegrini 100", "3416060601", "lautaro.brancatti@email.com");
                lautaro.setUsuario(familia);
                em.persist(lautaro);
                alumnosCreados++;
            } else if (lautaro.getUsuario() == null) {
                lautaro.setUsuario(familia);
            }

            if (em.find(Alumno.class, 40101998) == null) {
                em.persist(new Alumno(40101998, "Tam", "Cruce",
                        LocalDate.of(2000, 10, 10), "Los Angeles 200", "3416060602", "tam.cruce@email.com"));
                alumnosCreados++;
            }

            Alumno ada = em.find(Alumno.class, 41987654);
            if (ada == null) {
                ada = new Alumno(41987654, "Ada", "Lovelace",
                        LocalDate.of(2000, 10, 10), "Bv. Oroño 300", "3416060603", "ada.lovelace@email.com");
                em.persist(ada);
                alumnosCreados++;
            }

            Alumno eva = em.find(Alumno.class, 41999654);
            if (eva == null) {
                eva = new Alumno(41999654, "Eva", "Peters",
                        LocalDate.of(2000, 10, 10), "San Martín 400", "3416060604", "eva.peters@email.com");
                em.persist(eva);
                alumnosCreados++;
            }

            // 6. Inscripciones activas en Ciclo 2026 - 1°1ª (constructorFile.http)
            Inscripcion inscLautaro = buscarInscripcion(em, lautaro.getDni(), ciclo1ro1ra.getId());
            if (inscLautaro == null) {
                inscLautaro = crearInscripcion(lautaro, ciclo1ro1ra, LocalDate.of(2026, 2, 15));
                em.persist(inscLautaro);
                inscripcionesCreadas++;
            }

            Inscripcion inscEva = buscarInscripcion(em, eva.getDni(), ciclo1ro1ra.getId());
            if (inscEva == null) {
                inscEva = crearInscripcion(eva, ciclo1ro1ra, LocalDate.of(2026, 2, 15));
                em.persist(inscEva);
                inscripcionesCreadas++;
            }

            Inscripcion inscAda = buscarInscripcion(em, ada.getDni(), ciclo1ro1ra.getId());
            if (inscAda == null) {
                inscAda = crearInscripcion(ada, ciclo1ro1ra, LocalDate.of(2026, 2, 16));
                em.persist(inscAda);
                inscripcionesCreadas++;
            }

            // 7. Beca Hermanos 25% y asignacion a Lautaro (constructorFile.http)
            Beca becaHermanos = buscarBecaPorTipo(em, "Hermanos");
            if (becaHermanos == null) {
                becaHermanos = new Beca();
                becaHermanos.setTipo("Hermanos");
                becaHermanos.setDescuento(new BigDecimal("25.00"));
                becaHermanos.setDescripcion("Descuento por hermanos inscriptos en la institucion");
                em.persist(becaHermanos);
                becasCreadas++;
            }

            LocalDate becaDesde = LocalDate.of(2026, 3, 1);
            LocalDate becaHasta = LocalDate.of(2026, 12, 30);
            BecaAlumno becaLautaro = buscarBecaAlumno(em, lautaro.getDni(), becaHermanos.getId(), becaDesde);
            if (becaLautaro == null) {
                becaLautaro = new BecaAlumno();
                becaLautaro.setAlumno(lautaro);
                becaLautaro.setBeca(becaHermanos);
                becaLautaro.setDetalle("Beca anual por grupo familiar");
                becaLautaro.setMotivoAutorizado("Dos hermanos cursando");
                becaLautaro.setNombreAutorizador("Direccion General");
                becaLautaro.setFechaDesde(becaDesde);
                becaLautaro.setFechaHasta(becaHasta);
                em.persist(becaLautaro);
                becasAlumnoCreadas++;
            }

            // 8. Cuotas meses 3 a 6 ($50.000 base, vencimiento dia 25, con beca aplicada a Lautaro)
            BigDecimal importeBase = new BigDecimal("50000.00");
            List<Inscripcion> inscripcionesSeed = List.of(inscLautaro, inscEva, inscAda);

            Cuota cuotaLautaroMes3 = null;
            Cuota cuotaLautaroMes4 = null;
            Cuota cuotaEvaMes3 = null;

            for (Inscripcion insc : inscripcionesSeed) {
                boolean tieneBeca = insc.getAlumno().getDni().equals(lautaro.getDni());
                for (int mes = 3; mes <= 6; mes++) {
                    Cuota cuota = buscarCuota(em, insc.getId(), mes);
                    if (cuota == null) {
                        LocalDate vto = LocalDate.of(2026, mes, 25);
                        String codigoPago = insc.getAlumno().getDni() + "-" + mes + "-2026";
                        cuota = new Cuota(insc, mes, importeBase, vto, codigoPago, tieneBeca ? becaLautaro : null, false);
                        em.persist(cuota);
                        cuotasCreadas++;
                    }
                    if (insc == inscLautaro && mes == 3) {
                        cuotaLautaroMes3 = cuota;
                    } else if (insc == inscLautaro && mes == 4) {
                        cuotaLautaroMes4 = cuota;
                    } else if (insc == inscEva && mes == 3) {
                        cuotaEvaMes3 = cuota;
                    }
                }
            }

            em.flush();

            // 9. Pagos de muestra (inspirados en cuotasPagos.http) — solo si la cuota aun no tiene pagos
            if (cuotaLautaroMes3 != null && contarPagosDeCuota(em, cuotaLautaroMes3.getId()) == 0) {
                Pago pago = new Pago(cuotaLautaroMes3, LocalDate.of(2026, 3, 10), "TRANSFERENCIA", cuotaLautaroMes3.getImporte());
                cuotaLautaroMes3.registrarNuevoPago(pago);
                em.persist(pago);
                pagosCreados++;
            }

            if (cuotaLautaroMes4 != null && contarPagosDeCuota(em, cuotaLautaroMes4.getId()) == 0) {
                Pago pago = new Pago(cuotaLautaroMes4, LocalDate.of(2026, 4, 12), "EFECTIVO", new BigDecimal("20000.00"));
                cuotaLautaroMes4.registrarNuevoPago(pago);
                em.persist(pago);
                pagosCreados++;
            }

            if (cuotaEvaMes3 != null && contarPagosDeCuota(em, cuotaEvaMes3.getId()) == 0) {
                Pago pago = new Pago(cuotaEvaMes3, LocalDate.of(2026, 3, 15), "TRANSFERENCIA", cuotaEvaMes3.getImporte());
                cuotaEvaMes3.registrarNuevoPago(pago);
                em.persist(pago);
                pagosCreados++;
            }

            em.getTransaction().commit();

            int total = usuariosCreados + aniosCreados + cursosCreados + ciclosCreados
                    + alumnosCreados + inscripcionesCreadas + becasCreadas + becasAlumnoCreadas
                    + cuotasCreadas + pagosCreados;

            String mensaje = (total > 0)
                    ? "Seed ejecutado correctamente. Se crearon " + total + " registros iniciales."
                    : "Los datos de prueba ya se encontraban cargados. No se crearon duplicados.";

            logger.info("TX COMMIT [SEED] totalCreados={}", total);

            return new SeedResponseDTO(
                    mensaje,
                    usuariosCreados,
                    aniosCreados,
                    cursosCreados,
                    ciclosCreados,
                    alumnosCreados,
                    inscripcionesCreadas,
                    becasCreadas,
                    becasAlumnoCreadas,
                    cuotasCreadas,
                    pagosCreados,
                    CREDENCIALES_DEMO
            );
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            logger.error("TX ROLLBACK [SEED] motivo={}", e.getMessage(), e);
            throw new AppException("Error al ejecutar la carga inicial (seed)", e);
        } finally {
            if (em.isOpen()) {
                em.close();
            }
        }
    }

    private static Inscripcion crearInscripcion(Alumno alumno, CicloLectivo ciclo, LocalDate fecha) {
        Inscripcion i = new Inscripcion();
        i.setAlumno(alumno);
        i.setCicloLectivo(ciclo);
        i.setFechaInscripcion(fecha);
        i.setActivo(true);
        return i;
    }

    private static Usuario buscarUsuarioPorEmail(EntityManager em, String email) {
        List<Usuario> res = em.createQuery("SELECT u FROM Usuario u WHERE LOWER(u.email) = LOWER(:email)", Usuario.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static AnioLectivo buscarAnioLectivo(EntityManager em, int anio) {
        List<AnioLectivo> res = em.createQuery("SELECT al FROM AnioLectivo al WHERE al.anio = :anio", AnioLectivo.class)
                .setParameter("anio", anio)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static Curso buscarCurso(EntityManager em, int nivel, int division) {
        List<Curso> res = em.createQuery("SELECT c FROM Curso c WHERE c.nivel = :nivel AND c.division = :division", Curso.class)
                .setParameter("nivel", nivel)
                .setParameter("division", division)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static CicloLectivo buscarCicloLectivo(EntityManager em, Integer anioLectivoId, Integer cursoId) {
        List<CicloLectivo> res = em.createQuery(
                        "SELECT cl FROM CicloLectivo cl WHERE cl.anioLectivo.id = :alId AND cl.curso.id = :cursoId",
                        CicloLectivo.class
                )
                .setParameter("alId", anioLectivoId)
                .setParameter("cursoId", cursoId)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static Inscripcion buscarInscripcion(EntityManager em, Integer dni, Integer cicloId) {
        List<Inscripcion> res = em.createQuery(
                        "SELECT i FROM Inscripcion i WHERE i.alumno.dni = :dni AND i.cicloLectivo.id = :cicloId",
                        Inscripcion.class
                )
                .setParameter("dni", dni)
                .setParameter("cicloId", cicloId)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static Beca buscarBecaPorTipo(EntityManager em, String tipo) {
        List<Beca> res = em.createQuery("SELECT b FROM Beca b WHERE LOWER(b.tipo) = LOWER(:tipo)", Beca.class)
                .setParameter("tipo", tipo)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static BecaAlumno buscarBecaAlumno(EntityManager em, Integer dni, Integer becaId, LocalDate fechaDesde) {
        List<BecaAlumno> res = em.createQuery(
                        "SELECT ba FROM BecaAlumno ba WHERE ba.alumno.dni = :dni AND ba.beca.id = :becaId AND ba.fechaDesde = :fechaDesde",
                        BecaAlumno.class
                )
                .setParameter("dni", dni)
                .setParameter("becaId", becaId)
                .setParameter("fechaDesde", fechaDesde)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static Cuota buscarCuota(EntityManager em, Integer inscripcionId, int mes) {
        List<Cuota> res = em.createQuery(
                        "SELECT c FROM Cuota c WHERE c.inscripcion.id = :inscId AND c.mes = :mes",
                        Cuota.class
                )
                .setParameter("inscId", inscripcionId)
                .setParameter("mes", mes)
                .setMaxResults(1)
                .getResultList();
        return res.isEmpty() ? null : res.getFirst();
    }

    private static long contarPagosDeCuota(EntityManager em, Integer cuotaId) {
        Long count = em.createQuery("SELECT COUNT(p) FROM Pago p WHERE p.cuota.id = :cuotaId", Long.class)
                .setParameter("cuotaId", cuotaId)
                .getSingleResult();
        return count != null ? count : 0L;
    }
}
