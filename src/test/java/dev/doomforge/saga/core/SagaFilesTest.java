package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The words that the names in the code promise. */
class SagaFilesTest {
    private static final int LINE = 60;

    /** Those of a later delivery need theirs as soon as {@link Delivery#NOW} reaches it. */
    @Test
    void whatCanBeLearntHasItsWords() throws IOException {
        for (String language : List.of("en_us", "es_es")) {
            try (InputStream in = getClass().getResourceAsStream("/assets/doomforge/lang/" + language + ".json")) {
                assertNotNull(in, language);
                JsonObject words = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                assertTrue(words.has("notice.doomforge.gift"), language);
                for (Gift gift : Gift.allBuilt()) {
                    assertTrue(words.has("gift.doomforge." + gift.id()), language + " " + gift);
                    String about = words.get("gift.doomforge." + gift.id() + ".about").getAsString();
                    assertTrue(about.length() <= LINE, language + " " + about);
                }
            }
        }
    }
}
