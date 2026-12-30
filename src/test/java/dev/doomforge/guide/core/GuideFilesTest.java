package dev.doomforge.guide.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.doomforge.guide.core.GuideFacts.Loss;
import dev.doomforge.progress.core.Ability;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** The words, the pictures and the numbers that the guide promises are in the mod's files. */
class GuideFilesTest {
    private static final String OURS = "book.doomforge.";

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = GuideFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject lang(String language) throws IOException {
        return read("/assets/doomforge/lang/" + language + ".json");
    }

    /** Every way the book can be. */
    private static List<GuideFacts> readers() {
        List<GuideFacts> all = new ArrayList<>();
        for (NextStep step : NextStep.values()) {
            for (int i = 0; i < 1 << 9; i++) {
                boolean finished = (i & 1) != 0;
                all.add(new GuideFacts(step, (i & 2) != 0, (i & 4) != 0, finished, 1, 3,
                        (i & 8) != 0 ? EnumSet.allOf(Ability.class) : Set.of(), (i & 16) != 0, (i & 32) != 0,
                        (i & 128) != 0, (i & 256) != 0, (i & 64) != 0, (i & 2) != 0, finished, Loss.values()[i % 3])
                        .quick(List.of(Ability.FARNESS, Ability.AEGIS), (i & 4) != 0));
            }
        }
        return all;
    }

    private static int holes(String text) {
        return text.split("%s", -1).length - 1;
    }

    @Test
    void everyWordIsInBothLanguagesWithAsManyHolesAsArguments() throws IOException {
        for (String language : List.of("en_us", "es_es")) {
            JsonObject words = lang(language);
            for (Chapter chapter : Chapter.values()) {
                assertTrue(words.has(OURS + "chapter." + chapter.id()), language + " " + chapter);
                for (GuideFacts facts : readers()) {
                    for (Piece piece : Book.page(chapter, facts)) {
                        check(words, language, piece);
                    }
                }
            }
        }
    }

    private static void check(JsonObject words, String language, Piece piece) {
        switch (piece) {
            case Piece.Heading heading -> check(words, language, OURS + heading.id(), List.of());
            case Piece.Lead lead -> check(words, language, OURS + lead.id(), lead.args());
            case Piece.Text text -> check(words, language, OURS + text.id(), text.args());
            case Piece.Cue cue -> check(words, language, OURS + cue.id(), cue.args());
            case Piece.Control control -> {
                check(words, language, control.name(), List.of());
                check(words, language, control.how(), List.of());
            }
            case Piece.Thing thing -> {
                check(words, language, OURS + thing.id(), thing.args());
                assertTrue(words.has("item.doomforge." + thing.item()) || words.has("block.doomforge." + thing.item()), thing.item());
            }
        }
    }

    private static void check(JsonObject words, String language, String key, List<Arg> args) {
        assertTrue(words.has(key), language + " " + key);
        assertEquals(args.size(), holes(words.get(key).getAsString()), language + " " + key);
        for (Arg arg : args) {
            if (arg instanceof Arg.Word word) {
                assertTrue(words.has(word.key()), language + " " + word.key());
            }
        }
    }

    /** Words that nobody reads any more. */
    @Test
    void theBookHasNoLooseWords() throws IOException {
        Set<String> used = new TreeSet<>();
        for (GuideFacts facts : readers()) {
            for (Chapter chapter : Chapter.values()) {
                used.add(OURS + "chapter." + chapter.id());
                for (Piece piece : Book.page(chapter, facts)) {
                    switch (piece) {
                        case Piece.Heading heading -> used.add(OURS + heading.id());
                        case Piece.Lead lead -> used.add(OURS + lead.id());
                        case Piece.Text text -> used.add(OURS + text.id());
                        case Piece.Cue cue -> used.add(OURS + cue.id());
                        case Piece.Thing thing -> used.add(OURS + thing.id());
                        case Piece.Control control -> {
                            used.add(control.name());
                            used.add(control.how());
                        }
                    }
                }
            }
        }
        for (String language : List.of("en_us", "es_es")) {
            for (var word : lang(language).entrySet()) {
                if (word.getKey().startsWith(OURS)) {
                    // Those of the frame around the pages are used by the screen itself.
                    assertTrue(used.contains(word.getKey()) || word.getKey().startsWith(OURS + "screen."), word.getKey());
                }
            }
        }
    }

    @Test
    void everyRecipeAndPictureIsThere() throws IOException {
        for (Piece piece : Book.page(Chapter.MATERIALS, BookTest.START)) {
            if (piece instanceof Piece.Thing thing) {
                for (String recipe : thing.recipes()) {
                    assertNotNull(read("/data/doomforge/recipe/" + recipe + ".json"));
                }
            }
        }
    }

    @Test
    void theOreIsWhereTheGuideSays() throws IOException {
        JsonObject height = null;
        for (var placement : read("/data/doomforge/worldgen/placed_feature/vesperite_ore.json").getAsJsonArray("placement")) {
            if (placement.getAsJsonObject().get("type").getAsString().equals("minecraft:height_range")) {
                height = placement.getAsJsonObject().getAsJsonObject("height");
            }
        }
        assertNotNull(height);
        // This shape without a plateau has its peak half way.
        assertEquals("minecraft:trapezoid", height.get("type").getAsString());
        assertFalse(height.has("plateau"));
        assertEquals(Map.of("top", OreDepth.TOP, "bottom", OreDepth.BOTTOM), Map.of(
                "top", height.getAsJsonObject("max_inclusive").get("absolute").getAsInt(),
                "bottom", height.getAsJsonObject("min_inclusive").get("absolute").getAsInt()));
        JsonObject tag = read("/data/minecraft/tags/block/needs_iron_tool.json");
        assertTrue(tag.toString().contains("vesperite_ore"), "an iron pickaxe is what it takes");
    }
}
