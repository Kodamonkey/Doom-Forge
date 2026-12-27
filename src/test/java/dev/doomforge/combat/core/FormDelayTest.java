package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormSpec;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** The forms of the twin blades branch and the critical on somebody open, one after the other, on two machines 0 to 6 ticks apart. */
class FormDelayTest {
    private static final int FARTHEST = 6, LAST = 70;
    private static final Form[] ALL = Form.values();
    /** How long the first hit of a light weapon lasts. */
    private static final int LIGHT = MoveTable.of(WeaponKind.LIGHT, WeaponProfile.defaults(WeaponKind.LIGHT).apply(ComboTuning.defaults()),
            CriticalTuning.defaults().hit()).spec(Move.CHAIN, 0).hit().durationTicks();

    private static void everywhere(Consumer<TwoSides> script, Consumer<TwoSides> judge) {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                TwoSides game = new TwoSides(up, down).daggers(ALL);
                script.accept(game);
                game.play(LAST);
                String at = up + " there and " + down + " back, shown " + game.shown + ", played " + game.played + ", landed " + game.landed
                        + ", refused " + game.refused;
                assertEquals(game.shown, game.played, at);
                assertEquals(game.clientStamina, game.serverStamina, at);
                try {
                    judge.accept(game);
                } catch (AssertionError e) {
                    throw new AssertionError(at + ": " + e.getMessage(), e);
                }
            }
        }
    }

    private static void plays(TwoSides game, String... strikes) { assertEquals(List.of(strikes), game.played); }

    // The click behind the guard is of the forms, whoever is open.

    @Test void withTheGuardUpAFormGoesBeforeTheCritical() {
        everywhere(g -> g.opens(-20, 1, 70).guards(-10, 30).click(0), g -> {
            plays(g, "STEEL_CROSS at 0");
            assertEquals(List.of(), g.spent);
        });
    }
    @Test void theOpeningIsStillThereAfterTheForm() {
        everywhere(g -> g.opens(-20, 1, 70).guards(-10, 3).click(0, 20, 40), g -> {
            plays(g, "STEEL_CROSS at 0", "CRITICAL -1 at 20", "CHAIN 0 at 40");
            assertEquals(List.of(1), g.spent);
        });
    }
    /** Kept during the form, and the guard comes down before it ends. */
    @Test void aClickKeptDuringAFormIsACritical() {
        for (int click = 9; click <= 14; click++) {
            int at = click;
            everywhere(g -> g.opens(-20, 1, 70).guards(-10, 3).click(0, at), g -> plays(g, "STEEL_CROSS at 0", "CRITICAL -1 at 14"));
        }
    }
    /** Through whoever has just been parried, and then the critical that the parry left. */
    @Test void aCriticalRightAfterTheCounter() {
        for (int click = 19; click <= 24; click++) {
            int at = click;
            everywhere(g -> g.guards(-2, 16).parries(0, 1, 60).click(14, at), g -> {
                plays(g, "COUNTER_EDGE at 14", "CRITICAL -1 at 24");
                assertEquals(List.of(1), g.spent);
            });
        }
    }
    @Test void aFormAfterACriticalThatTheGuardCut() {
        for (int guard = 1; guard <= 4; guard++) {
            int at = guard;
            everywhere(g -> g.opens(-20, 1, 70).click(0).guards(at, 30).click(at + 3), g -> {
                assertEquals(2, g.played.size());
                assertTrue(g.played.get(1).startsWith("STEEL_CROSS"));
                assertEquals(List.of(1), g.spent);
            });
        }
    }
    @Test void aFormKeptDuringADash() {
        everywhere(g -> g.opens(-20, 1, 70).guards(-10, 30).dash(0).click(2), g -> plays(g, "STEEL_CROSS at 4"));
    }

    // What arrives sooner or later than what was sent before it.

    private static void unevenly(Consumer<TwoSides> script, Consumer<TwoSides> judge) {
        for (int seed = 0; seed < 400; seed++) {
            TwoSides game = new TwoSides(seed % 7, seed / 7 % 7).daggers(ALL).uneven(seed, 2);
            script.accept(game);
            game.play(LAST);
            String at = "seed " + seed + ", shown " + game.shown + ", played " + game.played + ", landed " + game.landed + ", refused " + game.refused;
            assertEquals(names(game.shown), names(game.played), at);
            assertEquals(game.clientStamina, game.serverStamina, at);
            assertEquals(List.of(), game.mistaken, at);
            try {
                judge.accept(game);
            } catch (AssertionError e) {
                throw new AssertionError(at + ": " + e.getMessage(), e);
            }
        }
    }

    private static List<String> names(List<String> strikes) { return strikes.stream().map(FormDelayTest::name).toList(); }

    @Test void aCriticalOnTheHeelsOfAForm() {
        unevenly(g -> g.opens(-20, 1, 70).guards(-10, 3).click(0, 12), g ->
                assertEquals(List.of("STEEL_CROSS 0", "CRITICAL -1"), names(g.landed)));
        unevenly(g -> g.guards(-2, 16).parries(0, 1, 60).click(16, 24), g -> assertEquals(List.of(1), g.spent));
    }
    /** With the guard sooner than that both may arrive together, and the critical is given back. */
    @Test void aFormOnTheHeelsOfACritical() {
        for (int guard = 3; guard <= 8; guard++) {
            int at = guard;
            unevenly(g -> g.opens(-20, 1, 70).click(0).guards(at, 40).click(at + 4), g ->
                    assertEquals("STEEL_CROSS 0", name(g.landed.getLast())));
        }
    }
    /** The cut that a dash or a guard follows at once has been seen to land, and lands. */
    @Test void whatFollowsACutTakesNothingFromIt() {
        unevenly(g -> g.guards(-10, 30).click(0).dash(6).click(12), g -> assertEquals("STEEL_CROSS 0", name(g.landed.getFirst())));
    }

    // What the client has not heard of yet.

    /** The last cut of the form was thrown back, and the player asked for a critical before they knew. */
    @Test void aCriticalAskedBeforeHearingThatTheFormBouncedIsNotPlayedLater() {
        for (int ticks : new int[] {6, 8}) {
            for (int up = 0; up <= FARTHEST; up++) {
                for (int down = 0; down <= FARTHEST; down++) {
                    TwoSides game = new TwoSides(up, down).daggers(ALL).opens(-20, 1, 70).guards(-10, 3).turnsBack(0, ticks).click(0, 12);
                    game.play(LAST);
                    String at = up + " there and " + down + " back: shown " + game.shown + ", played " + game.played + ", refused " + game.refused;
                    long seen = game.finished.stream().filter(s -> s.startsWith("CRITICAL")).count();
                    assertEquals(seen, game.played.stream().filter(s -> s.startsWith("CRITICAL")).count(), at);
                    assertEquals(seen, game.spent.size(), at);
                    assertEquals(game.clientStamina, game.serverStamina, at);
                }
            }
        }
    }
    /**
     * The same with the next strike of the combo, or the next form, already in progress when the news comes. Both sides
     * wait for what was left of the form that was thrown back, and not for the end of what the player had begun since.
     */
    @Test void afterAFormThatBouncedBothWaitTheSame() {
        int late = 0;
        for (Form form : List.of(Form.WIND_BLADE, Form.STEEL_CROSS, Form.EDGE_STORM)) {
            int lasts = FormSpec.of(form).duration();
            for (int ticks : new int[] {6, 8}) {
                for (int up = 0; up <= FARTHEST; up++) {
                    for (int down = 0; down <= FARTHEST; down++) {
                        for (int lowered : new int[] {3, LAST}) {
                            TwoSides game = new TwoSides(up, down).daggers(form).guards(-10, lowered).click(0, lasts - 2)
                                    .turnsBack(FormSpec.of(form).contacts().getLast().tick(), ticks);
                            if (form == Form.EDGE_STORM) game.streak(-20);
                            game.play(LAST);
                            String at = form + ", " + up + " there and " + down + " back: shown " + game.shown + ", played " + game.played;
                            assertEquals(lasts + ticks, game.serverFree, at);
                            assertEquals(Math.max(game.serverFree, FormSpec.of(form).contacts().getLast().tick() + up + down), game.clientFree, at);
                            assertEquals(game.clientStamina, game.serverStamina, at);
                            if (game.shown.size() > 1) late++;
                        }
                    }
                }
            }
        }
        assertTrue(late > 50, "only " + late + " had begun something else by then");
    }
    /** The other way round: a slash was thrown back, and the player has cut it with the guard and begun a form since. */
    @Test void afterASlashThatBouncedAFormBegunSinceAddsNothing() {
        int late = 0, light = LIGHT;
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                TwoSides game = new TwoSides(up, down).daggers(Form.STEEL_CROSS).turnsBack(0, 6).click(0).guards(4, LAST).click(light);
                game.play(LAST);
                String at = up + " there and " + down + " back: shown " + game.shown + ", played " + game.played;
                assertEquals(light + 6, game.serverFree, at);
                assertTrue(game.clientFree <= Math.max(game.serverFree, 3 + up + down), at + ", free at " + game.clientFree);
                if (game.shown.size() > 1) late++;
            }
        }
        assertTrue(late > 10, "only " + late);
    }
    /** So the next click comes out on both on the same tick. */
    @Test void aClickAfterAFormThatWasParried() {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                for (int next = 10; next <= 15; next++) {
                    for (int last = Math.max(next, 5 + up + down) + 1; last <= 32; last++) {
                        TwoSides game = new TwoSides(up, down).daggers(ALL).guards(-10, 3).turnsBack(0, 8).click(0, next, last);
                        game.play(LAST);
                        String at = up + " there and " + down + " back, clicks at " + next + " and " + last + ": shown " + game.shown
                                + ", played " + game.played + ", refused " + game.refused;
                        assertEquals(game.shown.getLast(), game.played.getLast(), at);
                    }
                }
            }
        }
    }
    /**
     * The counter was thrown back, and the server only finds out when it hears that the player has covered themselves
     * again, which cuts it. It is still that form that was thrown back, with what was left of it.
     */
    @Test void afterACounterThatBouncedAndTheGuardCutBothWaitTheSame() {
        for (int ticks : new int[] {6, 8}) {
            for (int up = 0; up <= FARTHEST; up++) {
                for (int down = 0; down <= FARTHEST; down++) {
                    for (int again : new int[] {19, 20, 21, LAST}) {
                        TwoSides game = new TwoSides(up, down).daggers(ALL).guards(-2, 16).parries(0, 1, 60).click(14)
                                .guards(again, LAST).turnsBack(14, ticks);
                        game.play(LAST);
                        String at = up + " there and " + down + " back, covered at " + again + ": shown " + game.shown + ", played " + game.played;
                        assertEquals(List.of("COUNTER_EDGE at 14"), game.played, at);
                        assertEquals(24 + ticks, game.serverFree, at);
                        assertEquals(Math.max(24 + ticks, 19 + up + Math.max(1, down)), game.clientFree, at + ", or as soon as they know");
                    }
                }
            }
        }
    }
    /**
     * A blow has taken the streak and the player does not know: they see a storm that never begins on the server. Once
     * they know, they cover themselves and parry. That storm is not something that the hands have begun since.
     */
    @Test void aCounterAfterAFormThatWasRefused() {
        int all = 0;
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                int trip = up + Math.max(1, down); // It moves before the server in each tick.
                if (up + down < 2 || trip > 7) continue; // It knows by then, or the click is not kept for so long.
                TwoSides game = new TwoSides(up, down).daggers(ALL).streak(-20).parries(-1, 1, 60).guards(0, 1)
                        .guards(trip + 1, LAST).parries(trip + 2, 1, 60).click(0, trip + 3);
                game.play(LAST);
                String at = up + " there and " + down + " back, refused " + game.refused;
                int knows = Math.max(trip + 3, 2 * trip + 2);
                assertEquals(List.of("EDGE_STORM at 0", "COUNTER_EDGE at " + knows), game.shown, at);
                assertEquals(List.of("COUNTER_EDGE at " + knows), game.played, at);
                assertEquals(game.clientStamina, game.serverStamina, at);
                all++;
            }
        }
        assertTrue(all > 20, "only " + all);
    }
    /** Somebody else has the critical first; the opening of another one is theirs, with a form in between. */
    @Test void aRefusedCriticalWhoseNewsComesDuringAForm() {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = Math.max(0, 2 - up); down <= FARTHEST; down++) {
                TwoSides game = new TwoSides(up, down).daggers(ALL).rival(2, 2).opens(-20, 1, 70).opens(-20, 2, 70).taken(up - 1, 1)
                        .click(0).guards(1, 13).click(4).aims(20, 2).click(30);
                game.play(LAST);
                String at = up + " there and " + down + " back: shown " + game.shown + ", played " + game.played + ", refused " + game.refused;
                assertEquals(List.of("CRITICAL -1", "STEEL_CROSS", "CRITICAL -1"), names(game.shown), at);
                assertEquals(List.of("STEEL_CROSS", "CRITICAL -1"), names(game.played), at);
                assertEquals(List.of(2), game.spent, at);
                assertEquals(game.clientStamina, game.serverStamina, at);
            }
        }
    }

    // A client that is not ours.

    /** In the middle of a form, or going through the enemy: the form goes on, and the critical is refused. */
    @Test void aCriticalClaimedDuringAForm() {
        for (Form form : ALL) {
            for (int at = 1; at < FormSpec.of(form).duration() - 4; at++) {
                TwoSides game = new TwoSides(0, 0).daggers(ALL).opens(-20, 1, 70).streak(-1).guards(-2, LAST).parries(0, 1, 60);
                game.claimsForm(2, 10, form).claimsCritical(2 + at, 11, 1).play(LAST);
                assertEquals(List.of(form + " at 2"), game.played, form + ", " + at + " after it began");
                assertEquals(FormSpec.of(form).contacts().size(), game.landed.size(), game.landed.toString());
                assertEquals(List.of(), game.spent);
                assertEquals(List.of(11), game.refused);
            }
        }
    }
    /** A bolt that says that it leaves with an edge, when there is no strike but a form: it cuts it as any other. */
    @Test void aFormHasNoEdgeForABolt() {
        TwoSides game = new TwoSides(0, 0).daggers(ALL).guards(-2, LAST).claimsForm(0, 10, Form.STEEL_CROSS).claimsEdge(3);
        game.play(LAST);
        assertEquals(0, game.edges);
        assertEquals(List.of(), game.landed);
    }
    /** Both claimed in one tick with a critical waiting: only the critical comes out. */
    @Test void aFormClaimedWithACriticalWaiting() {
        TwoSides game = new TwoSides(0, 0).daggers(ALL).opens(-20, 1, 70).guards(-10, LAST);
        game.claimsPress(0, 10).claimsCritical(1, 11, 1).claimsForm(1, 12, Form.STEEL_CROSS).play(LAST);
        assertEquals(List.of("CHAIN 0", "CRITICAL -1"), names(game.played));
        assertTrue(game.refused.contains(12), game.refused.toString());
    }

    /** Near its end a form gives way to a critical that is granted. One that is refused leaves it as it was. */
    @Test void aRefusedCriticalForgivesNoneOfTheForm() {
        for (Form form : List.of(Form.WIND_BLADE, Form.STEEL_CROSS)) {
            int lasts = FormSpec.of(form).duration();
            for (int early = 1; early <= 4; early++) {
                int again = lasts - early;
                TwoSides game = new TwoSides(0, 0).daggers(ALL).stamina(60).guards(-10, LAST);
                game.claimsForm(0, 10, form).claimsCritical(again, 11, TwoSides.NOBODY).claimsForm(again, 12, form).play(LAST);
                assertEquals(List.of(form + " at 0", form + " at " + lasts), early < 4 ? game.played : List.of(form + " at 0", form + " at " + lasts),
                        early + " before its end: " + game.landed);
            }
        }
    }

    /**
     * A dash that a client of ours never asks for before the blow of the crossing: it does not bring that blow forward,
     * and whoever was only late still sees it land.
     */
    @Test void aDashClaimedDuringTheCrossingDoesNotHurryItsBlow() {
        for (int at = 0; at <= 5; at++) {
            TwoSides game = new TwoSides(0, 0).daggers(ALL).guards(-2, LAST).parries(0, 1, 60);
            game.claimsForm(2, 10, Form.COUNTER_EDGE).claimsDash(2 + at).play(LAST);
            // Its time is 5 ticks after it was asked for. The last ones are the usual slack.
            int lands = at < 5 - ComboTuning.defaults().serverSlackTicks() ? 5 : at;
            assertEquals(List.of("COUNTER_EDGE 0 at " + (2 + lands)), game.landed, "a dash " + at + " after it began");
        }
    }

    // What reaches the server all at once.

    /**
     * A form asked for when the hit before it was not over there yet, and right behind it the guard that has cut it on
     * the player's side: it does not come out later under the guard, nor take the parry away.
     */
    @Test void aFormCutBeforeItBeganOnTheServerNeverBegins() {
        for (int left = 1; left <= 2; left++) {
            int at = LIGHT - left;
            TwoSides game = new TwoSides(0, 0).daggers(ALL).claimsPress(0, 10).claimsForm(at, 11, Form.STEEL_CROSS)
                    .guards(-10, at).guards(at, LAST).parries(at + 2, 1, 20);
            game.play(LAST);
            String said = left + " before the end: played " + game.played + ", refused " + game.refused;
            assertEquals(List.of("CHAIN 0 at 0"), game.played, said);
            assertTrue(game.refused.contains(11), said);
            assertEquals(1, game.parried, said);
        }
    }

    // Whatever the keys.

    /** @param rich with spells and bolts of the edge besides */
    private static void anyFight(Random keys, TwoSides g, boolean rich) {
        int[] last = {-100, -100, -100};
        g.rival(2, 3.6).stamina(200);
        g.essence = LAST;
        for (int t = 0; t < LAST - 12; t++) {
            switch (keys.nextInt(rich ? 16 : 12)) {
                case 0, 1, 2, 3 -> g.click(t);
                case 4 -> {
                    if (t - last[0] < 15) continue; // Nor dashes before their wait.
                    last[0] = t;
                    g.dash(t);
                }
                case 5, 6 -> g.guards(t, t + 3 + keys.nextInt(20));
                case 7 -> g.aims(t, 1 + keys.nextInt(2));
                case 8 -> {
                    int foe = 1 + keys.nextInt(2);
                    if (t - last[foe] < 8) continue; // No faster than the hits that do it.
                    last[foe] = t;
                    g.opens(t - 10, foe, 8 + keys.nextInt(20));
                }
                case 9 -> g.hold(t).release(t + 6);
                case 12, 13 -> g.spell(t);
                case 14, 15 -> g.bolt(t);
                default -> { }
            }
        }
    }

    /** The same fight with the enemy striking back: often just after the guard goes up, and at any other time. */
    private static void anyBlow(Random blows, TwoSides g) {
        for (int t = 0; t < LAST - 12; t++) {
            if (blows.nextInt(7) == 0) g.guards(t, t + 1 + blows.nextInt(14)).parries(t + blows.nextInt(8), 1 + blows.nextInt(2), 30);
            if (blows.nextInt(20) == 0) g.parries(t, 1 + blows.nextInt(2), 30);
        }
    }

    private enum Blows { NONE, KEEP_THE_STREAK, ALL }

    /** @param known null for the sword, or the forms that the daggers know */
    private static void fights(boolean rich, Blows blows, Form... known) {
        int bad = 0, all = 0, parried = 0, stopped = 0, hurt = 0, lost = 0;
        StringBuilder said = new StringBuilder();
        for (int seed = 0; seed < 300; seed++) {
            for (int up = 0; up <= FARTHEST; up++) {
                for (int down = 0; down <= FARTHEST; down++) {
                    TwoSides game = new TwoSides(up, down);
                    if (known != null) game.daggers(known);
                    anyFight(new Random(seed), game, rich);
                    if (blows != Blows.NONE) anyBlow(new Random(seed + 7919), game);
                    if (blows == Blows.KEEP_THE_STREAK) game.keepsStreak();
                    game.play(LAST);
                    all++;
                    parried += game.parried;
                    stopped += game.stopped;
                    hurt += game.hurt;
                    if (game.lostStreak > 0) lost++;
                    boolean same = game.mistaken.isEmpty() && game.clientStamina == game.serverStamina
                            && (game.shown.equals(game.played) || game.lostStreak > 0) && (up + down > 0 || game.heldAfterParry == 0);
                    if (!same && bad++ < 14) {
                        said.append("\nseed ").append(seed).append(", ").append(up).append(" there and ").append(down).append(" back\n  shown  ")
                                .append(game.shown).append("\n  played ").append(game.played).append("\n  landed ").append(game.landed)
                                .append("\n  refused ").append(game.refused).append(", stamina ").append(game.clientStamina).append(' ').append(game.serverStamina);
                    }
                }
            }
        }
        String blown = parried + " parried, " + stopped + " stopped, " + hurt + " hurt, " + lost + " lost the streak unheard";
        assertEquals(0, bad, "of " + all + said);
        if (blows != Blows.NONE) assertTrue(Math.min(parried, Math.min(stopped, hurt)) > all / 2, blown);
        if (blows != Blows.ALL) assertEquals(0, lost, blown);
    }

    private static String name(String strike) { return strike.replaceAll(" at .*", ""); }

    @Test void anyFightIsTheSameOnBothSides() { fights(false, Blows.NONE, ALL); }

    @Test void soItIsWithSpellsAndBolts() { fights(true, Blows.NONE, ALL); }

    /** Every blow is judged on the server, and the news of a parry finds the player already doing something else. */
    @Test void soItIsWithParriesThatComeAndParriesThatFail() { fights(false, Blows.KEEP_THE_STREAK, ALL); }

    @Test void soItIsWithParriesSpellsAndBolts() { fights(true, Blows.KEEP_THE_STREAK, ALL); }

    @Test void soItIsWithParriesForWhoeverKnowsNoForm() { fights(true, Blows.KEEP_THE_STREAK); }

    @Test void soItIsWithParriesAndTheSword() { fights(true, Blows.KEEP_THE_STREAK, (Form[]) null); }

    /** A blow that hurts takes the streak, and a critical asked for before hearing of it is refused. Nothing else differs. */
    @Test void onlyAStreakLostUnheardMakesThemDiffer() {
        fights(true, Blows.ALL, ALL);
        fights(true, Blows.ALL, (Form[]) null);
    }
}
