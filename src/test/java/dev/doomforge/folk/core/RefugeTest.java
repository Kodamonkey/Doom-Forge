package dev.doomforge.folk.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.doomforge.saga.core.Page;
import dev.doomforge.saga.core.Spot;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RefugeTest {
    private static final Home FORGE = new Home(new Spot("minecraft:overworld", 10, 64, -3), 90);
    private static final Home ROOF = new Home(new Spot("minecraft:overworld", 12, 70, -3), -45);

    @Test void itComesBackAsItWasWritten() {
        Refuge refuge = Refuge.NEW.settling(Who.YESCA, FORGE).settling(Who.ZARZA, ROOF);
        Refuge read = Refuge.read(refuge.write());
        assertEquals(refuge, read);
        assertEquals(Optional.of(FORGE), read.home(Who.YESCA));
        assertEquals(Optional.of(ROOF), read.home(Who.ZARZA));
    }

    @Test void nobodyLivesInANewWorld() { assertTrue(Refuge.NEW.homes().isEmpty()); }

    @Test void whoeverLeavesIsGoneAndTheOthersAreNot() {
        Refuge refuge = Refuge.read(Refuge.NEW.settling(Who.YESCA, FORGE).settling(Who.ZARZA, ROOF).leaving(Who.ZARZA).write());
        assertEquals(Map.of(Who.YESCA, FORGE), refuge.homes());
    }

    @Test void oneThatCannotBeReadDoesNotTakeTheOtherAway() {
        Page folk = Refuge.NEW.settling(Who.YESCA, FORGE).write().page("folk").orElseThrow();
        Page damaged = Page.EMPTY.with("folk", folk.with("zarza", 7));
        assertEquals(Map.of(Who.YESCA, FORGE), Refuge.read(damaged).homes());
        assertTrue(Refuge.read(Page.EMPTY.with("folk", "nobody")).homes().isEmpty());
    }

    @Test void whatALaterVersionWroteStays() {
        Page later = Refuge.NEW.settling(Who.YESCA, FORGE).write().with("bell", 3);
        later = later.with("version", 9).with("folk", later.page("folk").orElseThrow().with("calamo", Page.EMPTY.with("at", "x")));
        Page again = Refuge.read(later).settling(Who.ZARZA, ROOF).write();
        assertEquals(3, again.number("bell", 0));
        assertEquals(9, again.number("version", 0));
        assertTrue(again.page("folk").orElseThrow().page("calamo").isPresent());
    }

    // ---- What they say

    @Test void nothingIsSaidTwiceUntilAllHasBeenSaid() {
        Sayings sayings = new Sayings(Who.ZARZA, 2);
        Set<String> said = new HashSet<>();
        for (int i = 0; i < Who.ZARZA.sayings(); i++) {
            assertTrue(said.add(sayings.next()));
            sayings.said();
        }
        assertTrue(said.contains(sayings.next()));
    }

    /** Whoever was near was listening to somebody else. */
    @Test void whatNobodyHeardIsStillToBeSaid() {
        Sayings sayings = new Sayings(Who.YESCA, 0);
        assertEquals(sayings.next(), sayings.next());
    }

    @Test void allOfItIsWritten() throws IOException {
        for (String language : List.of("en_us", "es_es")) {
            try (InputStream in = RefugeTest.class.getResourceAsStream("/assets/doomforge/lang/" + language + ".json")) {
                assertNotNull(in);
                JsonObject texts = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Who who : Who.values()) {
                    Sayings sayings = new Sayings(who, 0);
                    for (int i = 0; i < who.sayings(); i++) {
                        String key = sayings.next();
                        sayings.said();
                        assertTrue(texts.has(key), language + " " + key);
                    }
                    assertTrue(texts.has(who.shout()), language + " " + who.shout());
                    assertTrue(texts.get(who.shout()).getAsString().split(" ").length <= 6, "in a fight, six words");
                    assertTrue(texts.has("entity.doomforge." + who.id()), who.id());
                }
            }
        }
    }

    @Test void theirNamesAreForEver() {
        assertEquals(List.of("zarza", "yesca"), java.util.Arrays.stream(Who.values()).map(Who::id).toList());
    }
}
