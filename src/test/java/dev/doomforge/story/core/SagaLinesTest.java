package dev.doomforge.story.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** saga_lines: whatever anybody says fits, in both languages. */
class SagaLinesTest {
    private static final String SAGA = "saga.doomforge.";
    private static final String NAMES = SAGA + "who.";
    private static final int NAME = 16;
    /** Whoever writes a scene of somebody new adds them here. */
    private static final List<String> SPEAKERS = List.of("ember", "zarza", "yesca", "clavo");

    private static JsonObject texts(String language) throws IOException {
        try (InputStream in = SagaLinesTest.class.getResourceAsStream("/assets/doomforge/lang/" + language + ".json")) {
            assertNotNull(in, language);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Set<String> keys(JsonObject texts) {
        return texts.keySet().stream().filter(key -> key.startsWith(SAGA)).collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void everyLineIsInBothLanguages() throws IOException {
        assertEquals(keys(texts("en_us")), keys(texts("es_es")));
    }

    @Test
    void everyLineFitsInTwoRows() throws IOException {
        for (String language : List.of("en_us", "es_es")) {
            JsonObject texts = texts(language);
            for (String key : keys(texts)) {
                String text = texts.get(key).getAsString();
                assertFalse(text.isBlank(), language + " " + key);
                assertTrue(text.length() <= (key.startsWith(NAMES) ? NAME : Line.LETTERS), language + " " + key + " " + text.length());
            }
        }
    }

    @Test
    void whoeverSpeaksHasAName() throws IOException {
        for (String language : List.of("en_us", "es_es")) {
            JsonObject texts = texts(language);
            SPEAKERS.forEach(who -> assertTrue(texts.has(NAMES + who), language + " " + who));
        }
    }
}
