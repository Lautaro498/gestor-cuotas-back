package org.universidadJPA.data;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class EntityManagerUtil {
    // Usa el nombre exacto de tu persistence-unit del archivo XML
    private static final EntityManagerFactory emf = Persistence.createEntityManagerFactory("UniversidadPU");

    public static jakarta.persistence.EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    public static void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }
}