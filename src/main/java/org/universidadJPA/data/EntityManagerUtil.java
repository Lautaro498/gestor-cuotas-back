package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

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
                    Map<String, String> overrides = construirOverridesEntorno(puName);
                    instance = overrides.isEmpty()
                            ? Persistence.createEntityManagerFactory(puName)
                            : Persistence.createEntityManagerFactory(puName, overrides);
                    emf = instance;
                }
            }
        }
        return instance;
    }

    private static Map<String, String> construirOverridesEntorno(String puName) {
        Map<String, String> props = new HashMap<>();
        if (!DEFAULT_PERSISTENCE_UNIT.equals(puName)) {
            return props;
        }
        agregarSiPresente(props, "jakarta.persistence.jdbc.url", "DB_URL");
        agregarSiPresente(props, "jakarta.persistence.jdbc.user", "DB_USER");
        agregarSiPresente(props, "jakarta.persistence.jdbc.password", "DB_PASS");
        agregarSiPresente(props, "hibernate.hbm2ddl.auto", "HIBERNATE_DDL_AUTO");
        return props;
    }

    private static void agregarSiPresente(Map<String, String> props, String jpaKey, String envName) {
        String valor = System.getenv(envName);
        if (valor != null && !valor.isBlank()) {
            props.put(jpaKey, valor.trim());
        }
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
