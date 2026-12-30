package dev.doomforge.story;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.doomforge.DoomForge;
import dev.doomforge.story.core.Words;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How long the texts of the saga are, read from the mod itself: a server only has one language, and it is not that of all
 * its players.
 */
final class Texts {
    private static final List<String> LANGUAGES = List.of("en_us", "es_es");
    private static final String SAGA = "saga.doomforge.";
    private static Words words;

    private Texts() {
    }

    static synchronized Words words() {
        if (words == null) {
            List<Map<String, String>> all = new ArrayList<>();
            LANGUAGES.forEach(language -> all.add(read(language)));
            words = Words.of(all);
        }
        return words;
    }

    private static Map<String, String> read(String language) {
        Map<String, String> texts = new HashMap<>();
        String file = "/assets/" + DoomForge.MOD_ID + "/lang/" + language + ".json";
        try (InputStream in = Texts.class.getResourceAsStream(file)) {
            if (in == null) {
                throw new IOException("it is not there");
            }
            for (Map.Entry<String, JsonElement> text : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().entrySet()) {
                if (text.getKey().startsWith(SAGA)) {
                    texts.put(text.getKey(), text.getValue().getAsString());
                }
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            DoomForge.LOGGER.warn("Lines will last as long as the longest may, for {} cannot be read: {}", file, e.toString());
        }
        return texts;
    }
}
