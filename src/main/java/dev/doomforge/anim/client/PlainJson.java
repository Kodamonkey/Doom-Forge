package dev.doomforge.anim.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns Gson's tree into plain maps, lists and values, which is what the animation core reads. */
final class PlainJson {
    private PlainJson() {
    }

    static Object of(JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return null;
        }
        if (json.isJsonObject()) {
            Map<String, Object> out = new LinkedHashMap<>();
            json.getAsJsonObject().entrySet().forEach(e -> out.put(e.getKey(), of(e.getValue())));
            return out;
        }
        if (json.isJsonArray()) {
            List<Object> out = new ArrayList<>();
            json.getAsJsonArray().forEach(e -> out.add(of(e)));
            return out;
        }
        JsonPrimitive value = json.getAsJsonPrimitive();
        if (value.isNumber()) {
            return value.getAsDouble();
        }
        return value.isBoolean() ? (Object) value.getAsBoolean() : value.getAsString();
    }
}
