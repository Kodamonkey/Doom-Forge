package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipParser;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Part;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.HitSpec;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The shipped clip files: readable, and in time with the default combo. */
class SwordClipsTest {
    @Test void everyHitHasAClipThatFitsIt() throws Exception {
        ComboTuning t = ComboTuning.defaults();
        for (int hit = 0; hit < t.hitCount(); hit++) {
            String name = CombatClips.hit(hit);
            Clip clip = clip(name);
            HitSpec spec = t.hit(hit);
            assertEquals(spec.durationTicks(), clip.lengthTicks(), name);
            assertEquals(spec.impactTick(), clip.contactTick(), name);
            assertTrue(clip.parts().containsKey(Part.RIGHT_ARM), name);
            assertTrue(clip.firstPerson().containsKey(FpPart.RIGHT_ARM), name);
        }
    }

    static Clip clip(String id) throws Exception {
        return read("/assets/doomforge/player_animations/" + id.substring("doomforge:".length()) + ".json");
    }

    @SuppressWarnings("unchecked")
    private static Clip read(String path) throws Exception {
        try (InputStream in = SwordClipsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            Object tree = PlainJson.of(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            return ClipParser.parse((Map<String, ?>) tree);
        }
    }
}
