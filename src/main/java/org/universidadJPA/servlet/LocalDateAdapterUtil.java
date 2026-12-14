package org.universidadJPA.servlet;

import com.google.gson.*;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class LocalDateAdapterUtil implements JsonDeserializer<LocalDate>, JsonSerializer<LocalDate> {

    private static final DateTimeFormatter FORMATO_ENTRADA = DateTimeFormatter.ofPattern("yyyy-M-d");
    private static final DateTimeFormatter FORMATO_SALIDA = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public LocalDate deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
            throws JsonParseException {
        if (json == null || json.isJsonNull()) {
            return null;
        }

        // Caso 1: Viene como String "year-month-day" (ej: "2026-11-25" o "2026-3-5")
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            String valor = json.getAsString().trim();
            if (valor.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(valor, FORMATO_ENTRADA);
            } catch (DateTimeParseException e) {
                throw new JsonParseException("Formato de fecha invalido ('" + valor + "'). Se esperaba yyyy-MM-dd.", e);
            }
        }

        // Caso 2: Viene como Objeto {"year": 2026, "month": 11, "day": 25}
        if (json.isJsonObject()) {
            JsonObject obj = json.getAsJsonObject();

            if (!obj.has("year") || !obj.has("month") || !obj.has("day")) {
                throw new JsonParseException("El objeto fecha debe contener los campos 'year', 'month' y 'day'.");
            }

            try {
                int year = obj.get("year").getAsInt();
                int month = obj.get("month").getAsInt();
                int day = obj.get("day").getAsInt();
                return LocalDate.of(year, month, day);
            } catch (Exception e) {
                throw new JsonParseException("Valores de fecha invalidos en el objeto JSON.", e);
            }
        }

        throw new JsonParseException("Tipo de dato no soportado para la fecha. Se esperaba texto con formato yyyy-MM-dd.");
    }

    @Override
    public JsonElement serialize(LocalDate src, Type typeOfSrc, JsonSerializationContext context) {
        if (src == null) {
            return JsonNull.INSTANCE;
        }
        return new JsonPrimitive(src.format(FORMATO_SALIDA));
    }
}