package dev.doomforge.place.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

/**
 * The files of the dimension. Minecraft reads the two first ones again each time that a world opens, also in worlds that
 * already exist ({@code WorldDimensions.bake}): to change them is to change the ground that people have walked on, and a
 * mistake keeps a world from opening. They were born finished. If this fails, the file is what is wrong.
 */
class HeldDaysFilesTest {
    private static JsonObject read(String file) throws IOException {
        try (InputStream in = HeldDaysFilesTest.class.getResourceAsStream(file)) {
            assertNotNull(in, file);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject data(String kind) throws IOException {
        return read("/data/doomforge/" + kind + "/held_days.json");
    }

    @Test
    void theDimensionIsForEver() throws IOException {
        assertEquals(JsonParser.parseString("""
                {"type": "doomforge:held_days", "generator": {"type": "doomforge:drawn", "biome": "doomforge:held_days"}}
                """), data("dimension"));
    }

    /** All the fields of {@code DimensionType.DIRECT_CODEC}, and no other. */
    @Test
    void soIsItsType() throws IOException {
        assertEquals(JsonParser.parseString("""
                {"fixed_time": 18000, "has_skylight": true, "has_ceiling": false, "ultrawarm": false, "natural": false,
                 "coordinate_scale": 1.0, "bed_works": true, "respawn_anchor_works": false, "min_y": 0, "height": 256,
                 "logical_height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "doomforge:held_days",
                 "ambient_light": 0.0, "piglin_safe": true, "has_raids": false, "monster_spawn_light_level": 0,
                 "monster_spawn_block_light_limit": 0}
                """), data("dimension_type"));
    }

    @Test
    void theDrawingIsAsHighAsTheDimension() throws IOException {
        assertEquals(Drawing.MIN_Y, data("dimension_type").get("min_y").getAsInt());
        assertEquals(Drawing.HEIGHT, data("dimension_type").get("height").getAsInt());
    }

    /** Nothing falls from its sky, nothing grows and nothing is born in it. */
    @Test
    void itsAirIsEmpty() throws IOException {
        JsonObject biome = data("worldgen/biome");
        assertEquals(false, biome.get("has_precipitation").getAsBoolean());
        assertTrue(biome.getAsJsonArray("features").isEmpty());
        assertTrue(biome.getAsJsonObject("spawners").isEmpty());
        assertTrue(biome.getAsJsonObject("carvers").isEmpty());
    }

    @Test
    void whatItSaysHasItsWords() throws IOException {
        for (String language : List.of("en_us", "es_es")) {
            JsonObject words = read("/assets/doomforge/lang/" + language + ".json");
            for (String key : List.of("dimension.doomforge.held_days", "biome.doomforge.held_days", "place.doomforge.leave",
                    "refused.doomforge.place_closed", "refused.doomforge.place_from_here", "refused.doomforge.small_anvil_full")) {
                assertTrue(words.has(key), language + " " + key);
            }
            for (PlaceId place : PlaceId.values()) {
                assertTrue(words.has("place.doomforge." + place.id() + ".way_out"), language + " " + place);
            }
        }
    }
}
