package dev.doomforge.guide.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.guide.core.GuideFacts.Loss;
import dev.doomforge.guide.core.Piece.Control;
import dev.doomforge.guide.core.Piece.Cue;
import dev.doomforge.guide.core.Piece.Lead;
import dev.doomforge.guide.core.Piece.Sign;
import dev.doomforge.progress.core.Ability;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BookTest {
    private static final Set<Ability> LIGHT = EnumSet.of(Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS,
            Ability.COUNTER_EDGE, Ability.EDGE_STORM);
    static final GuideFacts START = new GuideFacts(NextStep.FORGE, false, true, false, 0, 0, Set.of(), true, true, true,
            true, false, true, false, Loss.TOMBSTONE);

    static GuideFacts knowing(Set<Ability> known, boolean newCore) {
        return new GuideFacts(NextStep.GUARDIAN, true, true, false, 1, 2, known, true, true, true, true, newCore, true, false,
                Loss.TOMBSTONE);
    }

    private static GuideFacts at(NextStep next, boolean hadForge, boolean overworld, int embers, boolean finished) {
        return new GuideFacts(next, hadForge, overworld, finished, 3, embers, Set.of(), true, true, true, true, false, true, finished,
                Loss.TOMBSTONE);
    }

    /** Somebody who knows everything, in a world with these parts of the combat. */
    private static GuideFacts fighting(boolean combat, boolean guard, boolean warned, boolean newCore) {
        return new GuideFacts(NextStep.GUARDIAN, true, true, false, 1, 2, EnumSet.allOf(Ability.class), true, combat, guard, warned,
                newCore, true, false, Loss.TOMBSTONE);
    }

    private static GuideFacts losing(Loss loss) {
        return new GuideFacts(NextStep.GUARDIAN, true, true, false, 1, 2, Set.of(), true, true, true, true, false, true, false, loss);
    }

    /** Everything a page says, by name. */
    static List<String> ids(Chapter chapter, GuideFacts facts) {
        return Book.page(chapter, facts).stream().map(BookTest::id).toList();
    }

    private static String id(Piece piece) {
        return switch (piece) {
            case Piece.Heading heading -> heading.id();
            case Lead lead -> lead.id();
            case Piece.Text text -> text.id();
            case Control control -> control.name();
            case Cue cue -> cue.id();
            case Piece.Thing thing -> thing.id();
        };
    }

    private static List<Control> controls(GuideFacts facts) {
        return Book.page(Chapter.CONTROLS, facts).stream().filter(Control.class::isInstance).map(Control.class::cast).toList();
    }

    private static Control control(GuideFacts facts, String name) {
        return controls(facts).stream().filter(c -> c.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void everyChapterSaysSomethingToEverybody() {
        for (Chapter chapter : Chapter.values()) {
            assertFalse(Book.page(chapter, START).isEmpty(), chapter.id());
            assertFalse(Book.page(chapter, knowing(EnumSet.allOf(Ability.class), true)).isEmpty(), chapter.id());
        }
    }

    @Test
    void theFirstThingIsWhatComesNext() {
        for (NextStep step : NextStep.values()) {
            Piece first = Book.page(Chapter.NEXT, at(step, false, true, 0, false)).getFirst();
            assertEquals("next." + step.id(), first instanceof Lead lead ? lead.id() : "", step.id());
        }
    }

    @Test
    void aForgeThatWentOutIsNotTheFirstOne() {
        assertEquals("next.forge", ids(Chapter.NEXT, at(NextStep.FORGE, false, true, 0, false)).getFirst());
        assertEquals("next.forge_again", ids(Chapter.NEXT, at(NextStep.FORGE, true, true, 0, false)).getFirst());
    }

    @Test
    void unspentEmbersAreRemembered() {
        assertFalse(ids(Chapter.NEXT, at(NextStep.GUARDIAN, true, true, 0, false)).contains("next.unspent"));
        assertTrue(ids(Chapter.NEXT, at(NextStep.GUARDIAN, true, true, 2, false)).contains("next.unspent"));
    }

    @Test
    void theEmberIsExplainedWhereItWorks() {
        assertFalse(ids(Chapter.NEXT, at(NextStep.GUARDIAN, true, true, 0, false)).contains("next.elsewhere"));
        assertTrue(ids(Chapter.NEXT, at(NextStep.GUARDIAN, true, false, 0, false)).contains("next.elsewhere"));
        assertFalse(ids(Chapter.NEXT, at(NextStep.NO_RUINS, true, true, 0, false)).contains("next.ember"),
                "it has nothing to follow in a world without ruins");
    }

    @Test
    void whatIsNotLearntIsShownAsSuch() {
        assertFalse(control(START, "ability.doomforge.bolt").learnt());
        assertFalse(control(START, "ability.doomforge.double_jump").learnt());
        assertTrue(control(START, "book.doomforge.controls.dash").learnt(), "everybody dashes on the ground");
        assertTrue(control(START, "book.doomforge.controls.guard").learnt());
        assertTrue(control(knowing(Set.of(Ability.BOLT), false), "ability.doomforge.bolt").learnt());
        assertFalse(control(knowing(Set.of(Ability.BOLT), false), "ability.doomforge.aegis").learnt());
    }

    @Test
    void everyAbilityWithAKeyIsInTheControls() {
        List<String> names = controls(knowing(EnumSet.allOf(Ability.class), false)).stream().map(Control::name).toList();
        Set<Ability> passive = EnumSet.of(Ability.LONG_BREATH, Ability.FIRM_GUARD, Ability.STEADY_PULSE, Ability.DEEP_FINISH,
                Ability.ESSENCE_WELL, Ability.DEEP_FLASK, Ability.DOUBLE_EDGE);
        for (Ability ability : Ability.values()) {
            assertEquals(!passive.contains(ability), names.contains("ability.doomforge." + ability.name().toLowerCase()),
                    ability.name());
        }
    }

    @Test
    void lightWeaponTechniquesAppearOnlyOnceOneIsLearnt() {
        assertFalse(ids(Chapter.CONTROLS, START).contains("controls.light"));
        assertFalse(ids(Chapter.CONTROLS, START).contains("ability.doomforge.wind_blade"));
        for (Ability one : LIGHT) {
            List<String> page = ids(Chapter.CONTROLS, knowing(Set.of(one), false));
            assertTrue(page.contains("controls.light"), one.name());
            assertTrue(page.contains("ability.doomforge.edge_storm"), one.name());
        }
        assertEquals(List.of("key.use", "key.attack"),
                control(knowing(LIGHT, false), "ability.doomforge.wind_blade").keys());
    }

    /** The roll, the beat, the quick spells and all that comes with them. */
    @Test
    void theNewCombatIsOnlyMentionedWhereItIsOn() {
        Set<Ability> all = EnumSet.allOf(Ability.class);
        for (Chapter chapter : Chapter.values()) {
            List<String> without = ids(chapter, knowing(all, false));
            assertTrue(without.stream().noneMatch(id -> id.contains("new.")), without.toString());
        }
        assertTrue(controls(knowing(all, false)).stream().flatMap(c -> c.keys().stream())
                .noneMatch(k -> k.contains("quick") || k.equals("key.sneak")));
        List<String> controls = ids(Chapter.CONTROLS, knowing(all, true));
        assertTrue(controls.containsAll(List.of("book.doomforge.new.roll")) && controls(knowing(all, true)).stream()
                .flatMap(c -> c.keys().stream()).filter(k -> k.contains("quick")).count() == 2, controls.toString());
        List<String> fight = ids(Chapter.FIGHT, knowing(all, true));
        assertTrue(fight.containsAll(List.of("new.fight.roll", "new.fight.signs", "new.fight.beat", "new.fight.open")), fight.toString());
        assertFalse(quick(knowing(Set.of(), true), 1).learnt());
        assertTrue(quick(knowing(Set.of(Ability.REPULSION), true), 2).learnt());
    }

    /** The quick keys are named after whatever they cast now, and it is said that they can cast others only where they can. */
    @Test
    void theQuickKeysSayWhatTheyCast() {
        GuideFacts usual = knowing(Set.of(Ability.CONVERGENCE), true);
        assertEquals("ability.doomforge.bolt", quick(usual, 1).name());
        assertEquals("ability.doomforge.repulsion", quick(usual, 2).name());
        assertEquals("book.doomforge.new.quick.about", quick(usual, 2).how());
        assertFalse(quick(usual, 2).learnt());
        GuideFacts chosen = usual.quick(List.of(Ability.BOLT, Ability.CONVERGENCE), true);
        assertEquals("ability.doomforge.convergence", quick(chosen, 2).name());
        assertEquals("book.doomforge.new.quick.chosen", quick(chosen, 2).how());
        assertTrue(quick(chosen, 2).learnt());
    }

    private static Control quick(GuideFacts facts, int key) {
        return controls(facts).stream().filter(c -> c.keys().equals(List.of("key.doomforge.quick_" + key))).findFirst().orElseThrow();
    }

    @Test
    void everyWarningIsDrawn() {
        List<Sign> signs = Book.page(Chapter.FIGHT, START).stream().filter(Cue.class::isInstance).map(p -> ((Cue) p).sign()).toList();
        assertTrue(signs.containsAll(List.of(Sign.PLAIN, Sign.STRONG, Sign.UNSTOPPABLE, Sign.MAGIC, Sign.BOW, Sign.ARC)),
                signs.toString());
    }

    @Test
    void nobodyIsTaughtTheSwordWhereItsCombatIsOff() {
        GuideFacts off = fighting(false, true, true, true);
        List<String> fight = ids(Chapter.FIGHT, off);
        assertTrue(fight.contains("fight.dash"), fight.toString());
        assertFalse(fight.contains("fight.chain") || fight.contains("fight.critical"), fight.toString());
        assertTrue(ids(Chapter.CONTROLS, off).stream().noneMatch(id -> id.endsWith("controls.strike")));
        // Those keys do nothing there, whatever they have learnt.
        for (Ability deaf : EnumSet.of(Ability.PLUNGE, Ability.WIND_BLADE, Ability.STEEL_CROSS, Ability.COUNTER_EDGE, Ability.EDGE_STORM)) {
            String name = "ability.doomforge." + deaf.name().toLowerCase();
            assertFalse(ids(Chapter.CONTROLS, off).contains(name), name);
            assertTrue(ids(Chapter.CONTROLS, fighting(true, true, true, true)).contains(name), name);
        }
        assertFalse(ids(Chapter.CONTROLS, off).contains("controls.light"));
        assertFalse(ids(Chapter.CONTROLS, fighting(true, false, true, true)).contains("controls.light"), "they need the guard held");
        assertTrue(ids(Chapter.CONTROLS, off).contains("ability.doomforge.arcane_edge"), "a spell, which needs no combat");
    }

    /** Neither where the combat is off nor where only the guard is. */
    @Test
    void nobodyIsToldToGuardWhereNothingGuards() {
        List<String> guarding = List.of("book.doomforge.controls.guard", "fight.guard", "fight.parry", "fight.posture", "fight.plain",
                "fight.strong", "fight.unstoppable", "fight.magic", "new.fight.open", "abilities.stamina");
        for (GuideFacts off : List.of(fighting(false, false, false, true), fighting(false, true, true, true),
                fighting(true, false, true, true))) {
            for (Chapter chapter : Chapter.values()) {
                List<String> page = ids(chapter, off);
                assertTrue(guarding.stream().noneMatch(page::contains), page.toString());
            }
            List<String> fight = ids(Chapter.FIGHT, off);
            assertTrue(fight.containsAll(List.of("fight.posture.no_guard", "fight.plain.no_guard", "fight.strong.no_guard",
                    "fight.unstoppable.no_guard", "fight.magic.no_guard")), fight.toString());
        }
        assertTrue(ids(Chapter.FIGHT, fighting(true, false, true, true)).containsAll(List.of("fight.chain", "fight.critical",
                "new.fight.open.no_guard")));
        for (Chapter chapter : Chapter.values()) {
            List<String> page = ids(chapter, fighting(true, true, true, true));
            assertTrue(page.stream().noneMatch(id -> id.endsWith(".no_guard")), page.toString());
        }
    }

    @Test
    void whoStrikesWithoutWarningIsTold() {
        List<String> warned = ids(Chapter.FIGHT, START);
        assertTrue(warned.contains("fight.warned") && warned.contains("fight.bow"), warned.toString());
        for (GuideFacts off : List.of(fighting(true, true, false, false), fighting(false, false, true, false))) {
            List<String> page = ids(Chapter.FIGHT, off);
            assertTrue(page.contains("fight.warned.few") && !page.contains("fight.warned") && !page.contains("fight.bow"), page.toString());
        }
    }

    @Test
    void aHeartIsExplainedWhileThereAreAny() {
        assertTrue(ids(Chapter.MURK, START).contains("murk.heart"));
        List<String> golden = ids(Chapter.MURK, at(NextStep.HEART, true, true, 0, true));
        assertTrue(golden.contains("murk.heart.golden") && !golden.contains("murk.heart"), golden.toString());
    }

    @Test
    void whatIsLostByDyingIsWhatTheWorldSays() {
        assertEquals(Loss.TOMBSTONE, Loss.of(false, true, false));
        assertEquals(Loss.DROPPED, Loss.of(false, false, false));
        assertEquals(Loss.NOTHING, Loss.of(true, true, false));
        assertEquals(Loss.NOTHING, Loss.of(true, false, false));
        assertEquals(Loss.DROPPED, Loss.of(true, true, true), "nobody comes back to what they kept");
        List<String> stone = ids(Chapter.MURK, losing(Loss.TOMBSTONE));
        assertTrue(stone.containsAll(List.of("death.tombstone", "death.guardian", "death.map", "death.keep")), stone.toString());
        List<String> nothing = ids(Chapter.MURK, losing(Loss.NOTHING));
        assertTrue(nothing.containsAll(List.of("death.nothing", "death.back", "death.rival")), nothing.toString());
        assertTrue(Stream.of("death.tombstone", "death.guardian", "death.map", "death.plain").noneMatch(nothing::contains), nothing.toString());
        List<String> dropped = ids(Chapter.MURK, losing(Loss.DROPPED));
        assertTrue(dropped.contains("death.plain") && !dropped.contains("death.guardian"), dropped.toString());
    }

    @Test
    void travellingIsToldOnceAForgeBurns() {
        for (NextStep step : List.of(NextStep.GUARDIAN, NextStep.DOOR, NextStep.HEART, NextStep.ECHO)) {
            assertTrue(ids(Chapter.NEXT, at(step, true, true, 0, false)).contains("next.travel"), step.name());
        }
        for (NextStep step : List.of(NextStep.FORGE, NextStep.NO_RUINS)) {
            assertFalse(ids(Chapter.NEXT, at(step, true, true, 0, false)).contains("next.travel"), step.name());
        }
    }

    @Test
    void withoutTreeThereAreNoEmbersToExplain() {
        GuideFacts off = new GuideFacts(NextStep.GUARDIAN, true, true, false, 0, 5, EnumSet.allOf(Ability.class), false,
                true, true, true, false, true, false, Loss.TOMBSTONE);
        List<String> page = ids(Chapter.ABILITIES, off);
        assertTrue(page.contains("abilities.tree_off") && page.contains("abilities.stamina"), page.toString());
        assertFalse(page.contains("abilities.won"), page.toString());
        assertFalse(ids(Chapter.NEXT, off).contains("next.unspent"));
    }

    /** Neither the ending nor who waits there. */
    @Test
    void theEndingIsNotToldBeforeItsTime() {
        assertFalse(ids(Chapter.ABILITIES, START).contains("abilities.last"));
        assertTrue(ids(Chapter.ABILITIES, at(NextStep.HEART, true, true, 0, true)).contains("abilities.last"));
        assertFalse(ids(Chapter.MURK, START).contains("murk.golden"));
        List<String> golden = ids(Chapter.MURK, at(NextStep.HEART, true, true, 0, true));
        assertTrue(golden.contains("murk.golden") && !golden.contains("murk.breath"), golden.toString());
    }

    @Test
    void whatTheWorldHasSwitchedOffIsNotTold() {
        GuideFacts bare = new GuideFacts(NextStep.FORGE, false, true, false, 0, 0, Set.of(), true, true, true,
                true, false, false, false, Loss.DROPPED);
        List<String> page = ids(Chapter.MURK, bare);
        assertTrue(page.contains("murk.none") && page.contains("death.plain"), page.toString());
        assertTrue(Stream.of("murk.what", "murk.breath", "death.tombstone", "death.map").noneMatch(page::contains), page.toString());
    }
}
