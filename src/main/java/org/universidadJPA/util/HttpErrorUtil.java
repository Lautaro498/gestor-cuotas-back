package org.universidadJPA.util;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.universidadJPA.exceptions.AppException;
import org.universidadJPA.exceptions.AutenticacionException;
import org.universidadJPA.exceptions.RecursoNoEncontradoException;
import org.universidadJPA.exceptions.ReglaNegocioException;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Punto unico de traduccion de excepciones Java a respuestas HTTP JSON
 * y registro centralizado en SLF4J/Logback.
 */
public final class HttpErrorUtil {

    private static final Logger logger = LoggerFactory.getLogger(HttpErrorUtil.class);
    private static final Gson GSON = new Gson();
    private static final String MENSAJE_ERROR_INTERNO =
            "Ocurrio un error interno al procesar la solicitud. Por favor, contacte a soporte indicando el codigo de referencia.";

    private HttpErrorUtil() {
    }

    /**
     * Escribe una respuesta de error JSON uniforme: {"error": "..."}.
     */
    public static void escribirError(HttpServletResponse resp, int status, String mensaje) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Map<String, String> body = new LinkedHashMap<>();
        body.put("error", (mensaje != null && !mensaje.isBlank()) ? mensaje : "Error al procesar la solicitud.");
        resp.getWriter().print(GSON.toJson(body));
    }

    /**
     * Escribe una respuesta HTTP 500 con codigo de correlacion para el log.
     */
    public static void escribirErrorInterno(HttpServletResponse resp, String codigoError, String detalleTecnico)
            throws IOException {
        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Map<String, String> body = new LinkedHashMap<>();
        body.put("error", MENSAJE_ERROR_INTERNO);
        body.put("codigoError", codigoError);
        // SOLO DESARROLLO / MATERIA: comentar la siguiente linea en produccion para no exponer detalles tecnicos
        body.put("detalleTecnico", detalleTecnico);

        resp.getWriter().print(GSON.toJson(body));
    }

    /**
     * Traduce cualquier excepcion capturada en un Servlet a su codigo HTTP estricto
     * y registra el evento en los logs con contexto del request.
     */
    public static void manejarExcepcion(HttpServletRequest req, HttpServletResponse resp, Exception e)
            throws IOException {

        String metodo = (req != null) ? req.getMethod() : "?";
        String uri = (req != null) ? req.getRequestURI() : "?";
        Object usuarioId = (req != null) ? req.getAttribute("usuarioId") : null;

        if (e instanceof JsonSyntaxException) {
            logger.warn("HTTP 400 [JSON invalido] {} {} (usuarioId={}): {}", metodo, uri, usuarioId, e.getMessage());
            escribirError(resp, HttpServletResponse.SC_BAD_REQUEST, "El formato del JSON enviado es invalido.");
            return;
        }

        if (e instanceof JsonParseException) {
            logger.warn("HTTP 400 [Parseo JSON] {} {} (usuarioId={}): {}", metodo, uri, usuarioId, e.getMessage());
            String msg = (e.getMessage() != null && !e.getMessage().isBlank())
                    ? e.getMessage()
                    : "El formato de uno de los campos enviados es invalido.";
            escribirError(resp, HttpServletResponse.SC_BAD_REQUEST, msg);
            return;
        }

        if (e instanceof NumberFormatException) {
            logger.warn("HTTP 400 [Numero invalido] {} {} (usuarioId={}): {}", metodo, uri, usuarioId, e.getMessage());
            escribirError(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "Uno de los parametros numericos enviados no es valido.");
            return;
        }

        if (e instanceof IllegalArgumentException) {
            logger.warn("HTTP 400 [Validacion] {} {} (usuarioId={}): {}", metodo, uri, usuarioId, e.getMessage());
            escribirError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            return;
        }

        if (e instanceof AutenticacionException) {
            logger.warn("HTTP 401 [Autenticacion] {} {}: {}", metodo, uri, e.getMessage());
            escribirError(resp, HttpServletResponse.SC_UNAUTHORIZED, e.getMessage());
            return;
        }

        if (e instanceof RecursoNoEncontradoException) {
            logger.warn("HTTP 404 [No encontrado] {} {} (usuarioId={}): {}", metodo, uri, usuarioId, e.getMessage());
            escribirError(resp, HttpServletResponse.SC_NOT_FOUND, e.getMessage());
            return;
        }

        if (e instanceof ReglaNegocioException || e instanceof IllegalStateException) {
            if (e.getCause() != null) {
                logger.warn("HTTP 409 [Regla de negocio] {} {} (usuarioId={}): {} | causa: {}",
                        metodo, uri, usuarioId, e.getMessage(), e.getCause().getMessage());
            } else {
                logger.warn("HTTP 409 [Regla de negocio] {} {} (usuarioId={}): {}",
                        metodo, uri, usuarioId, e.getMessage());
            }
            escribirError(resp, HttpServletResponse.SC_CONFLICT, e.getMessage());
            return;
        }

        // Errores tecnicos controlados (AppException) o inesperados (NPE, etc.) -> HTTP 500
        String codigoError = "ERR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String detalleTecnico = construirDetalleTecnico(e);

        if (e instanceof AppException) {
            logger.error("[{}] HTTP 500 [Infraestructura/BD] {} {} (usuarioId={}): {}",
                    codigoError, metodo, uri, usuarioId, detalleTecnico, e);
        } else {
            logger.error("[{}] HTTP 500 [Error inesperado] {} {} (usuarioId={}): {}",
                    codigoError, metodo, uri, usuarioId, detalleTecnico, e);
        }

        escribirErrorInterno(resp, codigoError, detalleTecnico);
    }

    private static String construirDetalleTecnico(Throwable e) {
        if (e == null) {
            return "Error tecnico sin detalle";
        }
        // Se usa StringBuilder por buena practica estandar en Java al construir strings dinamicos dentro de multiples if.
        StringBuilder sb = new StringBuilder(e.getClass().getSimpleName());
        if (e.getMessage() != null && !e.getMessage().isBlank()) {
            sb.append(": ").append(e.getMessage());
        }
        Throwable causa = e.getCause();
        // Throwable encadena causas como una lista enlazada mediante getCause() (JPA -> Hibernate -> PostgreSQL);
        // el while avanza hasta el ultimo eslabon para obtener la causa raiz real.
        while (causa != null && causa.getCause() != null) {
            causa = causa.getCause();
        }
        if (causa != null && causa != e && causa.getMessage() != null && !causa.getMessage().isBlank()) {
            sb.append(" | Causa raiz (").append(causa.getClass().getSimpleName()).append("): ")
              .append(causa.getMessage());
        }
        return sb.toString();
    }
}
