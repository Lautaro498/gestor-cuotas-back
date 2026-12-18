package org.universidadJPA.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.universidadJPA.entities.Usuario;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class JwtUtil {

    private static final String ISSUER = "universidad-api";
    private static final long EXPIRACION_MINUTOS = obtenerExpiracionMinutos();

    private static final String SECRET = obtenerSecreto();
    private static final Algorithm ALGORITHM = Algorithm.HMAC256(SECRET);
    private static final JWTVerifier VERIFIER = JWT.require(ALGORITHM)
            .withIssuer(ISSUER)
            .build();

    private JwtUtil() {
    }

    private static long obtenerExpiracionMinutos() {
        String envMinutos = EnvConfig.get("JWT_EXPIRATION_MINUTES");
        if (envMinutos != null) {
            try {
                long minutos = Long.parseLong(envMinutos);
                if (minutos > 0) {
                    return minutos;
                }
            } catch (NumberFormatException ignored) {
                // Usa fallback en horas si no es numerico
            }
        }
        String envHoras = EnvConfig.get("JWT_EXPIRATION_HOURS");
        if (envHoras != null) {
            try {
                long horas = Long.parseLong(envHoras);
                if (horas > 0) {
                    return horas * 60L;
                }
            } catch (NumberFormatException ignored) {
                // Usa valor por defecto si la variable no es numerica
            }
        }
        return 8L * 60L;
    }

    private static String obtenerSecreto() {
        String envSecret = EnvConfig.get("JWT_SECRET");
        if (envSecret != null) {
            return envSecret;
        }
        // Solo para desarrollo local: definir JWT_SECRET en produccion (min. 32 caracteres)
        return "dev-secret-universidad-cambiar-en-produccion-32chars!";
    }

    public static String generarToken(Usuario usuario) {
        if (usuario == null || usuario.getId() == null || usuario.getRol() == null) {
            throw new IllegalArgumentException("El usuario debe tener ID y rol para generar un token.");
        }
        Instant ahora = Instant.now();
        return JWT.create()
                .withIssuer(ISSUER)
                .withSubject(String.valueOf(usuario.getId()))
                .withClaim("rol", usuario.getRol().name())
                .withIssuedAt(ahora)
                .withExpiresAt(ahora.plus(EXPIRACION_MINUTOS, ChronoUnit.MINUTES))
                .sign(ALGORITHM);
    }

    public static DecodedJWT validarToken(String token) {
        // Si la firma es invalida o el token expiro, lanza JWTVerificationException
        return VERIFIER.verify(token);
    }

    public static Integer extraerUsuarioId(DecodedJWT jwt) {
        return Integer.valueOf(jwt.getSubject());
    }

    public static String extraerRol(DecodedJWT jwt) {
        return jwt.getClaim("rol").asString();
    }
}