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
    private static final long EXPIRACION_HORAS = obtenerExpiracionHoras();

    private static final String SECRET = obtenerSecreto();
    private static final Algorithm ALGORITHM = Algorithm.HMAC256(SECRET);
    private static final JWTVerifier VERIFIER = JWT.require(ALGORITHM)
            .withIssuer(ISSUER)
            .build();

    private JwtUtil() {
    }

    private static long obtenerExpiracionHoras() {
        String envHoras = System.getenv("JWT_EXPIRATION_HOURS");
        if (envHoras != null && !envHoras.isBlank()) {
            try {
                long horas = Long.parseLong(envHoras.trim());
                if (horas > 0) {
                    return horas;
                }
            } catch (NumberFormatException ignored) {
                // Usa valor por defecto si la variable no es numerica
            }
        }
        return 8L;
    }

    private static String obtenerSecreto() {
        String envSecret = System.getenv("JWT_SECRET");
        if (envSecret != null && !envSecret.isBlank()) {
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
                .withExpiresAt(ahora.plus(EXPIRACION_HORAS, ChronoUnit.HOURS))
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