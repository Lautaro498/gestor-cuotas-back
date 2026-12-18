package org.universidadJPA.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Resolucion centralizada de configuracion por variables de entorno.
 *
 * Orden de prioridad:
 * 1. System.getenv(key)       -> Produccion, Docker, Tomcat setenv.sh, Run Config de IntelliJ.
 * 2. System.getProperty(key)  -> Propiedades JVM (-DCLAVE=valor).
 * 3. Archivo ".env" local     -> Solo desarrollo local (ignorado por Git).
 */
public final class EnvConfig {

    private static final Logger logger = LoggerFactory.getLogger(EnvConfig.class);
    private static final Map<String, String> DOTENV_VALUES = cargarDotEnvSiExiste();

    private EnvConfig() {
    }

    public static String get(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String fromEnv = System.getenv(key);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        String fromProp = System.getProperty(key);
        if (fromProp != null && !fromProp.isBlank()) {
            return fromProp.trim();
        }
        String fromDotEnv = DOTENV_VALUES.get(key);
        if (fromDotEnv != null && !fromDotEnv.isBlank()) {
            return fromDotEnv.trim();
        }
        return null;
    }

    public static String getOrDefault(String key, String defaultValue) {
        String valor = get(key);
        return (valor != null) ? valor : defaultValue;
    }

    private static Map<String, String> cargarDotEnvSiExiste() {
        Path envPath = localizarArchivoEnv();
        if (envPath == null) {
            return Collections.emptyMap();
        }

        Map<String, String> mapa = new HashMap<>();
        try {
            List<String> lineas = Files.readAllLines(envPath, StandardCharsets.UTF_8);
            for (String lineaRaw : lineas) {
                String linea = lineaRaw.trim();
                if (linea.isEmpty() || linea.startsWith("#")) {
                    continue;
                }
                if (linea.startsWith("export ")) {
                    linea = linea.substring("export ".length()).trim();
                }
                int idx = linea.indexOf('=');
                if (idx <= 0) {
                    continue;
                }
                String clave = linea.substring(0, idx).trim();
                String valor = linea.substring(idx + 1).trim();
                valor = quitarComillasEnvolventes(valor);
                if (!clave.isEmpty() && !valor.isEmpty()) {
                    mapa.put(clave, valor);
                }
            }
            logger.info("Configuracion local cargada desde archivo .env ({} claves): {}",
                    mapa.size(), envPath.toAbsolutePath().normalize());
        } catch (IOException e) {
            logger.warn("No se pudo leer el archivo .env en {}: {}", envPath, e.getMessage());
        }
        return Collections.unmodifiableMap(mapa);
    }

    private static Path localizarArchivoEnv() {
        // 1. Ruta explicita por -Denv.file=...
        String customPath = System.getProperty("env.file");
        if (customPath != null && !customPath.isBlank()) {
            Path p = Path.of(customPath.trim());
            if (Files.isRegularFile(p)) {
                return p;
            }
        }

        // 2. Directorio de trabajo actual (SmartTomcat / Maven / ejecucion en raiz) y su padre
        String userDir = System.getProperty("user.dir");
        if (userDir != null && !userDir.isBlank()) {
            Path base = Path.of(userDir);
            Path enUserDir = base.resolve(".env");
            if (Files.isRegularFile(enUserDir)) {
                return enUserDir;
            }
            Path padre = base.getParent();
            if (padre != null && Files.isRegularFile(padre.resolve(".env"))) {
                return padre.resolve(".env");
            }
        }

        // 3. Carpeta base de Tomcat (si el usuario dejo .env junto a conf/ o en CATALINA_BASE)
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isBlank()) {
            Path base = Path.of(catalinaBase);
            if (Files.isRegularFile(base.resolve(".env"))) {
                return base.resolve(".env");
            }
            if (Files.isRegularFile(base.resolve("conf").resolve(".env"))) {
                return base.resolve("conf").resolve(".env");
            }
        }

        // 4. Subiendo desde la ubicacion compilada (util en IntelliJ Tomcat nativo con war exploded en target/)
        try {
            var codeSource = EnvConfig.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                URI uri = codeSource.getLocation().toURI();
                Path actual = Path.of(uri);
                for (int nivel = 0; nivel < 6 && actual != null; nivel++) {
                    Path candidato = actual.resolve(".env");
                    if (Files.isRegularFile(candidato)) {
                        return candidato;
                    }
                    actual = actual.getParent();
                }
            }
        } catch (Exception ignored) {
            // Ignora si el classloader no expone ruta de archivo
        }

        return null;
    }

    private static String quitarComillasEnvolventes(String valor) {
        if (valor.length() >= 2) {
            char primero = valor.charAt(0);
            char ultimo = valor.charAt(valor.length() - 1);
            if ((primero == '"' && ultimo == '"') || (primero == '\'' && ultimo == '\'')) {
                return valor.substring(1, valor.length() - 1).trim();
            }
        }
        return valor;
    }
}
