package dev.doomforge.path.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.AbilityTree;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The words and the advancements that the names in the code promise. */
class PathFilesTest {
    private static final List<String> LANGUAGES = List.of("en_us", "es_es");

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = PathFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject lang(String language) throws IOException {
        return read("/assets/doomforge/lang/" + language + ".json");
    }

    @Test
    void everyDeedHasItsAdvancement() throws IOException {
        for (Deed deed : Deed.values()) {
            JsonObject file = read("/data/doomforge/advancement/path/" + deed.id() + ".json");
            JsonObject criteria = file.getAsJsonObject("criteria");
            assertEquals(1, criteria.size(), deed.id());
            JsonObject done = criteria.entrySet().iterator().next().getValue().getAsJsonObject();
            assertEquals("doomforge:deed", done.get("trigger").getAsString());
            assertEquals(deed.id(), done.getAsJsonObject("conditions").get("deed").getAsString());
            String parent = file.get("parent").getAsString();
            assertTrue(parent.startsWith("doomforge:path/"), parent);
            assertNotNull(read("/data/doomforge/advancement/" + parent.substring("doomforge:".length()) + ".json"));
        }
    }

    @Test
    void everyDeedAndHintHasItsWords() throws IOException {
        for (String language : LANGUAGES) {
            JsonObject words = lang(language);
            for (Deed deed : Deed.values()) {
                assertTrue(words.has("advancement.doomforge." + deed.id()), language + " " + deed.id());
                assertTrue(words.has("advancement.doomforge." + deed.id() + ".about"), language + " " + deed.id());
            }
            for (Hint hint : Hint.values()) {
                assertTrue(words.has("hint.doomforge." + hint.id()), language + " " + hint.id());
                assertTrue(words.has("hint.doomforge." + hint.id() + ".about"), language + " " + hint.id());
            }
            for (Ability ability : Ability.values()) {
                String name = "ability.doomforge." + ability.name().toLowerCase(Locale.ROOT);
                assertTrue(words.has(name) && words.has(name + ".about"), language + " " + name);
            }
            for (AbilityTree.Branch branch : AbilityTree.Branch.values()) {
                assertTrue(words.has("screen.doomforge.branch." + branch.name().toLowerCase(Locale.ROOT)), language + " " + branch);
            }
            assertEquals("wawi", words.get("screen.doomforge.branch.wawi").getAsString(), "as the owner wrote it");
            for (PlaceKind kind : PlaceKind.values()) {
                assertTrue(words.has("guide.doomforge." + kind.id()), language + " " + kind.id());
            }
        }
        assertEquals(lang("en_us").keySet(), lang("es_es").keySet());
    }

    @Test
    void whatIsSavedGivesTheDeedsAway() {
        ProgressState state = new ProgressState();
        assertEquals(Set.of(), PastDeeds.of(state, 0, s -> 0, 0));
        assertEquals(Set.of(Deed.FORGE), PastDeeds.of(state, 1, s -> 0, 0));
        assertEquals(EnumSet.of(Deed.GORM), PastDeeds.of(state, 0, s -> s == EmberSource.GORM ? 1 : 0, 0));
        assertEquals(EnumSet.of(Deed.DEEP_FORGE, Deed.VHAL, Deed.ECHO), PastDeeds.of(state, 0, s -> 0, 2));
    }
}
