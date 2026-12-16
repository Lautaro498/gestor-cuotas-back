package org.universidadJPA.util;

import at.favre.lib.crypto.bcrypt.BCrypt;

public class PasswordUtil {
    private static final int COST = 12;

    private PasswordUtil() {}

    public static String hash(String passwordPlano) {
        if (passwordPlano == null || passwordPlano.isBlank()) {
            throw new IllegalArgumentException("La contrasena no puede estar vacia.");
        }
        return BCrypt.with(BCrypt.Version.VERSION_2B)
                .hashToString(COST, passwordPlano.toCharArray());
    }

    public static boolean verificar(String passwordPlano, String hashGuardado) {
        if (passwordPlano == null || hashGuardado == null || hashGuardado.isBlank()) {
            return false;
        }
        return BCrypt.verifyer().verify(passwordPlano.toCharArray(), hashGuardado).verified;
    }
}
