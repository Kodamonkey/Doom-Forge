package dev.doomforge.playtest.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SceneTagsTest {
    private static SceneTags of(String... tags) {
        SceneTags all = new SceneTags();
        for (String tag : tags) {
            all.add(tag);
        }
        return all;
    }

    private static boolean fits(SceneTags tags, String asked) {
        return tags.fit(SceneTags.asked(asked));
    }

    @Test
    void theTagsOfThePlan() {
        assertEquals(List.of("core", "cuerpo", "altura", "sombra", "poder", "enemigos", "jefes", "gente", "mundo", "historia", "red"),
                SceneTags.SYSTEMS);
        assertEquals(List.of("c0", "c1", "c2", "c3", "c4", "c5", "c6"), SceneTags.CHAPTERS);
        assertEquals(List.of("base", "pair"), SceneTags.MARKS);
    }

    @Test
    void asksForASystemAndAChapter() {
        assertEquals(List.of("a system", "a chapter"), of().missing());
        assertEquals(List.of("a system", "a chapter"), of("pair").missing());
        assertEquals(List.of("a chapter"), of("altura").missing());
        assertEquals(List.of("a system"), of("c1").missing());
        assertEquals(List.of(), of("altura", "c1").missing());
        assertEquals(List.of(), of("altura", "c1", "base", "pair").missing());
    }

    @Test
    void hasOnlyOneOfEach() {
        assertThrows(IllegalArgumentException.class, () -> of("altura", "sombra"));
        assertThrows(IllegalArgumentException.class, () -> of("c0", "c1"));
        assertEquals("altura c1", of("altura", "c1", "altura").toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"alturas", "c7", "Core", ""})
    void refusesWhatIsNoTag(String tag) {
        assertThrows(IllegalArgumentException.class, () -> of(tag));
        assertThrows(IllegalArgumentException.class, () -> SceneTags.asked("core," + tag));
    }

    /** What a file says of all its scenes does not change what one of them says of itself. */
    @Test
    void fillsInOnlyWhatIsMissing() {
        SceneTags tags = of("enemigos", "pair");
        tags.fillIn("core");
        tags.fillIn("c0");
        assertEquals("enemigos c0 pair", tags.toString());
        assertThrows(IllegalArgumentException.class, () -> tags.fillIn("cero"));
    }

    @Test
    void nothingAskedIsEverything() {
        assertEquals(Set.of(), SceneTags.asked(""));
        assertEquals(Set.of(), SceneTags.asked("  "));
        assertTrue(fits(of("core", "c0"), ""));
        assertTrue(fits(of("red", "c1", "pair"), ""));
    }

    @Test
    void oneOfThoseOfTheSameKindIsEnough() {
        assertTrue(fits(of("core", "c0"), "core,altura"));
        assertTrue(fits(of("altura", "c1"), "core, altura"));
        assertFalse(fits(of("sombra", "c1"), "core,altura"));
        assertTrue(fits(of("sombra", "c2"), "c1,c2"));
    }

    @Test
    void butItTakesOneOfEveryKind() {
        assertTrue(fits(of("altura", "c1"), "altura,c1"));
        assertFalse(fits(of("altura", "c0"), "altura,c1"));
        assertFalse(fits(of("core", "c1"), "altura,c1"));
        assertTrue(fits(of("altura", "c1", "pair"), "pair"));
        assertFalse(fits(of("altura", "c1"), "pair"));
        assertFalse(fits(of("altura", "c1"), "altura,pair"));
        assertTrue(fits(of("altura", "c1", "pair"), "core,altura,c1,pair"));
    }

    @Test
    void saysWhetherItHasOne() {
        assertTrue(of("red", "c1", "pair").has("pair"));
        assertFalse(of("red", "c1").has("pair"));
        assertThrows(IllegalArgumentException.class, () -> of("red").has("two"));
    }
}
