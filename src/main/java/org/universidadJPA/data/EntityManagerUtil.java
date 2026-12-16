package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class EntityManagerUtil {
    private static final String DEFAULT_PERSISTENCE_UNIT = "UniversidadPU";
    private static final String SYS_PROP_PERSISTENCE_UNIT = "universidad.persistence.unit";

    private static volatile EntityManagerFactory emf;

    private static EntityManagerFactory getEntityManagerFactory() {
        EntityManagerFactory instance = emf;
        if (instance == null || !instance.isOpen()) {
            synchronized (EntityManagerUtil.class) {
                instance = emf;
                if (instance == null || !instance.isOpen()) {
                    String puName = System.getProperty(SYS_PROP_PERSISTENCE_UNIT, DEFAULT_PERSISTENCE_UNIT);
                    instance = Persistence.createEntityManagerFactory(puName);
                    emf = instance;
                }
            }
        }
        return instance;
    }

    public static EntityManager getEntityManager() {
        return getEntityManagerFactory().createEntityManager();
    }

    public static synchronized void resetPersistenceUnit(String persistenceUnitName) {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
        emf = null;
        if (persistenceUnitName == null || persistenceUnitName.isBlank()) {
            System.clearProperty(SYS_PROP_PERSISTENCE_UNIT);
        } else {
            System.setProperty(SYS_PROP_PERSISTENCE_UNIT, persistenceUnitName);
        }
    }

    public static synchronized void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
        emf = null;
    }
}
