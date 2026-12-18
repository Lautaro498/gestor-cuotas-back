package org.universidadJPA.data;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.universidadJPA.util.EnvConfig;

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
        String url = EnvConfig.get("DB_URL");
        String user = EnvConfig.get("DB_USER");
        String pass = EnvConfig.get("DB_PASS");

        if (url == null || user == null || pass == null) {
            throw new IllegalStateException(
                    "Faltan variables de entorno obligatorias de base de datos (DB_URL, DB_USER, DB_PASS). " +
                    "Configuralas en el servidor/Docker o crea un archivo '.env' local a partir de '.env.example'."
            );
        }

        props.put("jakarta.persistence.jdbc.url", url);
        props.put("jakarta.persistence.jdbc.user", user);
        props.put("jakarta.persistence.jdbc.password", pass);

        String ddlAuto = EnvConfig.get("HIBERNATE_DDL_AUTO");
        if (ddlAuto != null) {
            props.put("hibernate.hbm2ddl.auto", ddlAuto);
        }
        return props;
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
