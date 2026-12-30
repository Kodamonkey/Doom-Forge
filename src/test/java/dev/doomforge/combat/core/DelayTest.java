package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The player's machine and the server, 0 to 6 ticks apart each way, play the same strikes with the new core. */
class DelayTest {
    private static final int FARTHEST = 6, LAST = 60, SWORD_CRITICAL_IMPACT = 6;

    /** Plays it with every delay; both sides have to agree in all of them. */
    private static void everywhere(Consumer<TwoSides> script, Consumer<TwoSides> judge) {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                TwoSides game = new TwoSides(up, down);
                script.accept(game);
                game.play(LAST);
                String at = up + " there and " + down + " back";
                assertEquals(game.shown, game.played, at);
                try {
                    judge.accept(game);
                } catch (AssertionError e) {
                    throw new AssertionError(at + ": " + e.getMessage() + "; " + game.shown, e);
                }
            }
        }
    }

    private static long criticals(TwoSides game) { return game.played.stream().filter(s -> s.startsWith("CRITICAL")).count(); }

    private static void plays(TwoSides game, String... strikes) { assertEquals(List.of(strikes), game.played); }

    // One critical for each opening.

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 6, 7, 8, 11, 13})
    void aSecondClickOnTheSameOpeningIsNoOtherCritical(int second) {
        everywhere(g -> g.opens(-20, 1, 60).click(0, second), g -> {
            assertEquals(1, criticals(g));
            assertEquals("CRITICAL -1 at 0", g.played.get(0));
            assertEquals(List.of(1), g.spent);
            assertEquals(11, g.serverStamina);
            assertEquals(11, g.clientStamina);
        });
    }
    @Test void anotherOpeningIsAnotherCritical() {
        everywhere(g -> g.opens(-20, 1, 40).click(0).opens(25, 1, 60).click(45), g ->
                plays(g, "CRITICAL -1 at 0", "CRITICAL -1 at 45"));
    }

    // Only who asks for a critical gets it.

    @Test void aKeptClickWithoutTheStaminaStaysASlash() {
        everywhere(g -> g.stamina(3.8f).opens(-20, 1, 60).click(0, 2), g -> {
            plays(g, "CHAIN 0 at 0", "CHAIN 1 at 8");
            assertEquals(3.8f, g.serverStamina);
        });
    }
    @Test void aRivalOutOfReachGivesNone() {
        everywhere(g -> g.rival(1, 4.8).opens(-20, 1, 60).click(0, 2), g -> plays(g, "CHAIN 0 at 0", "CHAIN 1 at 8"));
    }
    @Test void anOpeningGoneBeforeTheKeptClickComesOutLeavesASlash() {
        for (int gone = 1; gone <= 12; gone++) {
            int until = gone;
            everywhere(g -> g.guard(-1).click(-2, 0).opens(-20, 1, 20 + until), g -> assertTrue(criticals(g) <= 1));
        }
    }
    @Test void theLastTicksOfAnOpeningAreStillGood() {
        for (int click = 5; click <= 14; click++) {
            int at = click;
            everywhere(g -> g.opens(-20, 1, 30).click(at), g -> assertEquals(1, g.played.size()));
        }
    }

    // When it comes out.

    @Test void theHitThatOpensThemLetsItOut() {
        everywhere(g -> g.opens(-20, 1, 60).stamina(3).click(0, 5), g -> plays(g, "CHAIN 0 at 0", "CHAIN 1 at 7"));
        everywhere(g -> g.click(0, 20, 24).opens(3, 1, 60), g -> assertEquals(1, criticals(g)));
    }
    @Test void aClickInAnyTickOfAHit() {
        for (int click = 1; click <= 9; click++) {
            int at = click;
            // Told before the hit starts, however far the client is.
            everywhere(g -> g.aims(2).rival(2, 9).opens(-20, 1, 60).click(0).aims(1, 1).click(at), g ->
                    plays(g, "CHAIN 0 at 0", "CRITICAL -1 at " + Math.max(4, at)));
        }
    }
    @Test void afterADashAndAfterAGuard() {
        for (int click = 0; click <= 8; click++) {
            int at = click;
            everywhere(g -> g.opens(-20, 1, 60).dash(0).click(at), g -> plays(g, "CRITICAL -1 at " + Math.max(4, at)));
            everywhere(g -> g.aims(2).rival(2, 9).opens(-20, 1, 60).click(0).guard(2).aims(3, 1).click(3 + at), g -> {
                assertEquals(1, criticals(g));
                assertEquals(2, g.played.size());
            });
        }
    }
    @Test void heldWithTheStreakFull() {
        everywhere(g -> g.streak(-20).hold(0).release(20), g -> {
            plays(g, "CHAIN 0 at 0", "CRITICAL -1 at 8");
            assertEquals(List.of(), g.refused);
        });
        // The beat brings it forward, and it takes the place of the kept click.
        everywhere(g -> g.streak(-20).click(0).hold(5).release(20), g -> plays(g, "CHAIN 0 at 0", "CRITICAL -1 at 7"));
    }

    // For whom.

    @Test void theOneItWasAskedForIsTheOneThatPays() {
        everywhere(g -> g.rival(2, 2).opens(-20, 1, 60).opens(-20, 2, 60).click(0).aims(1, 2).click(16), g -> {
            plays(g, "CRITICAL -1 at 0", "CRITICAL -1 at 16");
            assertEquals(List.of(1, 2), g.spent);
        });
    }
    @Test void aimingAtSomebodyClosedIsASlash() {
        everywhere(g -> g.rival(2, 2).opens(-20, 2, 60).click(0), g -> plays(g, "CHAIN 0 at 0"));
    }
    // A jump just off an edge.

    @Test void aLateJumpOutOfADashLeavesItsStrikeBehind() {
        for (int late = 1; late <= 3; late++) {
            int at = 2 + late;
            everywhere(g -> g.dash(0).air(2, 20).lateJump(at).click(6), g -> plays(g, "CHAIN 0 at 6"));
        }
    }
    @Test void aLateJumpKeepsThePlaceInTheCombo() {
        everywhere(g -> g.click(0).air(5, 24).lateJump(7).click(25), g -> plays(g, "CHAIN 0 at 0", "CHAIN 1 at 25"));
        everywhere(g -> g.click(0).air(5, 24).click(25), g -> plays(g, "CHAIN 0 at 0", "CHAIN 0 at 25"));
    }

    // A parry, which only the server sees.

    /** A slash cut by the guard at 1 owes until 8. The click waits, and comes out as soon as the player knows of the parry. */
    @Test void aParryLetsTheHeldClickOutAtOnce() {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                TwoSides game = new TwoSides(up, down).aims(2).rival(2, 9).click(0).guard(1).parries(2, 1, 30).click(2);
                game.play(LAST);
                String at = up + " there and " + down + " back";
                int knows = 2 + up + Math.max(1, down); // It moves before the server in each tick.
                assertEquals(List.of("CHAIN 0 at 0", "CHAIN 0 at " + Math.min(8, knows)), game.shown, at);
                assertEquals(game.shown, game.played, at);
            }
        }
    }
    @Test void andTheNextOneAfterwards() {
        for (int click = 2; click <= 14; click++) {
            int at = click;
            everywhere(g -> g.aims(2).rival(2, 9).click(0).guard(1).parries(3, 1, 30).click(at), g -> assertEquals(2, g.played.size()));
            everywhere(g -> g.click(0).guard(1).parries(3, 1, 30).click(at), g -> assertEquals(g.clientStamina, g.serverStamina));
        }
    }
    /** It strikes again and covers itself again before it knows. What that slash owes, it owes. */
    @Test void aSlashBegunBeforeHearingOfItOwesItsOwn() {
        everywhere(g -> g.aims(2).rival(2, 9).guard(-1).parries(0, 1, 30).click(1).guard(2).click(4), g -> assertEquals(2, g.played.size()));
        TwoSides far = new TwoSides(6, 6).aims(2).rival(2, 9).guard(-1).parries(0, 1, 30).click(1).guard(2).click(4);
        far.play(LAST);
        assertEquals(List.of("CHAIN 0 at 1", "CHAIN 0 at 9"), far.played);
    }
    @Test void aHeldClickAndAParryUnevenly() {
        for (int blow = 2; blow <= 6; blow++) {
            int at = blow;
            unevenly(g -> g.aims(2).rival(2, 9).click(0).guard(1).parries(at, 1, 30).click(4, 14), g -> { });
        }
    }

    // What arrives sooner or later than what was sent before it.

    /** The server forgives two ticks, and no more. */
    private static void unevenly(Consumer<TwoSides> script, Consumer<TwoSides> judge) {
        for (int seed = 0; seed < 200; seed++) {
            TwoSides game = new TwoSides(seed % 7, seed / 7 % 7).uneven(seed, 2);
            script.accept(game);
            game.play(LAST);
            String at = "seed " + seed + ", shown " + game.shown + ", played " + game.played + ", landed " + game.landed;
            assertEquals(List.of(), game.mistaken, at);
            assertEquals(names(game.shown), names(game.played), at);
            assertEquals(game.clientStamina, game.serverStamina, at);
            try {
                judge.accept(game);
            } catch (AssertionError e) {
                throw new AssertionError(at + ": " + e.getMessage(), e);
            }
        }
    }

    private static List<String> names(List<String> strikes) { return strikes.stream().map(s -> s.replaceAll(" at .*", "")).toList(); }

    /** A slash with a bolt on its edge and a critical right behind it: two contacts, each with its own numbers. */
    @Test void aCriticalRightAfterABoltOfTheEdgeTakesNoContactAway() {
        unevenly(g -> g.aims(2).rival(2, 9).opens(-20, 1, 60).click(0).bolt(1).aims(1, 1).click(2), g -> {
            assertEquals(List.of("CHAIN 0", "CRITICAL -1"), names(g.landed));
            assertEquals(List.of(1), g.spent);
            assertEquals(1, g.edges);
        });
    }
    @Test void anEdgeAndACriticalInTheSameTickAreTwoContacts() {
        for (int told = 1; told <= 5; told++) {
            int at = told;
            TwoSides game = new TwoSides(0, 0).aims(2).rival(2, 9).opens(-20, 1, 60).click(0).claimsEdge(at).claimsCritical(at, 2, 1);
            game.play(LAST);
            assertEquals(List.of(), game.mistaken, "told at " + at);
            assertEquals(List.of("CHAIN 0", "CRITICAL -1"), names(game.landed), "told at " + at);
            long first = tick(game.landed.get(0)), second = tick(game.landed.get(1));
            assertTrue(second - first >= SWORD_CRITICAL_IMPACT, game.landed.toString());
        }
    }
    @Test void aSpellAndAClickRightAfterABoltOfTheEdge() {
        unevenly(g -> g.click(0).bolt(1).spell(4).click(5), g -> assertEquals(List.of("CHAIN 0", "CHAIN 1"), names(g.landed)));
    }
    @Test void aBoltThatCannotBePaidForMovesNoContact() {
        for (int told = 1; told <= 3; told++) {
            int at = told;
            TwoSides game = new TwoSides(0, 0).click(0).claimsEdge(at);
            game.essence = 0;
            game.play(LAST);
            assertEquals(List.of("CHAIN 0 at 3"), game.landed, "told at " + at);
        }
    }

    /** The contact that a dash, a guard or a spell cuts short right after it hurts all the same, however late the server is. */
    @Test void whatThePlayerSawLandHurts() {
        for (int cut = 3; cut <= 6; cut++) {
            int at = cut;
            Consumer<TwoSides> judge = g -> {
                assertEquals("CHAIN 0", g.touched.getFirst());
                assertEquals(g.touched, names(g.landed));
            };
            unevenly(g -> g.click(0).dash(at).click(at + 8), judge);
            unevenly(g -> g.click(0).guard(at).click(at + 12), judge);
            unevenly(g -> g.click(0).spell(at).click(at + 8), judge);
        }
    }
    /** A click waits for what the guard cut, and the next one is made as soon as that one is out. */
    @Test void aClickRightBehindOneThatWaitedIsNotLost() {
        for (int next = 9; next <= 12; next++) {
            int at = next;
            unevenly(g -> g.click(0).guard(4).click(6, at), g -> {
                assertEquals(3, g.shown.size());
                assertEquals(g.touched, names(g.landed));
            });
        }
    }

    /**
     * Any keys, with a connection that now and then is a tick late. Without {@link ComboState#landedAlready} and
     * {@link ComboState#follows} 4 % of what the player sees land is lost. What is left are kept strikes that the server
     * begins a tick before the player, who by then had covered themselves.
     */
    @Test void almostNothingThatWasSeenToLandIsLost() {
        int seen = 0, lost = 0;
        for (int seed = 0; seed < 1000; seed++) {
            Random keys = new Random(seed);
            TwoSides game = new TwoSides(seed % 7, seed / 7 % 7).uneven(seed, 1).aims(2).rival(2, 9).stamina(500);
            int dashed = -LAST;
            for (int t = 0; t < LAST - 10; t++) {
                switch (keys.nextInt(12)) {
                    case 0, 1, 2 -> game.click(t);
                    case 3 -> {
                        if (t - dashed < 15) continue;
                        dashed = t;
                        game.dash(t);
                    }
                    case 4 -> game.guard(t);
                    case 5 -> game.spell(t);
                    default -> { }
                }
            }
            game.play(LAST);
            seen += game.touched.size();
            lost += Math.max(0, game.touched.size() - game.landed.size());
        }
        assertTrue(seen > 3000 && lost * 100 < seen, lost + " of " + seen);
    }

    /** Whatever arrives when: no contact is ever read with the numbers of the strike that follows it. */
    @Test void everyContactIsReadWithItsOwnNumbers() {
        for (int seed = 0; seed < 1000; seed++) {
            Random keys = new Random(seed);
            TwoSides game = new TwoSides(seed % 7, seed / 7 % 7).uneven(seed, 2).rival(2, 3).stamina(60);
            game.essence = LAST;
            for (int t = 0; t < LAST - 10; t++) {
                switch (keys.nextInt(9)) {
                    case 0, 1, 2 -> game.click(t);
                    case 3 -> game.bolt(t);
                    case 4 -> game.aims(t, 1 + keys.nextInt(2));
                    case 5 -> game.opens(t - 10, 1 + keys.nextInt(2), 20);
                    case 6 -> game.spell(t);
                    default -> { }
                }
            }
            game.play(LAST);
            assertEquals(List.of(), game.mistaken, "seed " + seed);
        }
    }

    // What the client has not heard of yet.

    /** Somebody else has had their critical on the same one: the click that it took the place of is gone on both sides. */
    @Test void anOpeningThatSomebodyElseUsedLeavesNoStrikeBehind() {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = Math.max(0, 2 - up); down <= FARTHEST; down++) { // Closer than that they know it in time.
                for (int click = 1; click <= 3; click++) {
                    TwoSides game = new TwoSides(up, down).aims(2).rival(2, 9).opens(-20, 1, 60).taken(up + 3, 1).click(0).aims(1, 1).click(click);
                    game.play(LAST);
                    String at = up + " there and " + down + " back, click at " + click + ": " + game.played;
                    assertEquals(List.of("CHAIN 0"), names(game.played), at);
                    assertEquals(List.of("CHAIN 0", "CRITICAL -1"), names(game.shown), at);
                    assertEquals(List.of(), game.spent, at);
                    assertEquals(15, game.clientStamina, at);
                    assertEquals(15, game.serverStamina, at);
                }
            }
        }
    }
    /** The same with the click kept during another critical. */
    @Test void norDoesItAfterAnotherCritical() {
        for (int up = 0; up <= FARTHEST; up++) {
            TwoSides game = new TwoSides(up, 2).rival(2, 2).opens(-20, 1, 60).opens(-20, 2, 60).taken(up + 6, 2).click(0).aims(1, 2).click(2);
            game.play(LAST);
            String at = up + " there: shown " + game.shown + ", played " + game.played;
            assertEquals(List.of("CRITICAL -1", "CRITICAL -1"), names(game.shown), at);
            assertEquals(List.of("CRITICAL -1"), names(game.played), at);
        }
    }
    /**
     * The opening was used by somebody else, and the press whose place the critical took had just started on the server
     * because the critical came a tick late. The next one, on somebody else who is open, is theirs.
     */
    @ParameterizedTest
    @ValueSource(ints = {9, 10, 11, 12})
    void aRefusedCriticalDoesNotCostTheNextOne(int click) {
        int late = 0;
        for (int seed = 0; seed < 200; seed++) {
            TwoSides game = new TwoSides(0, 0).uneven(seed, 1).aims(2).rival(2, 9).rival(3, 2).opens(-20, 1, 60).opens(-20, 3, 60)
                    .taken(7, 1).click(0, 5).aims(7, 1).aims(9, 3).click(click);
            game.play(LAST);
            if (!game.shown.contains("CRITICAL -1 at 7") || game.spent.contains(1) || names(game.shown).stream().filter("CRITICAL -1"::equals).count() < 2) continue;
            late++;
            assertEquals(List.of(3), game.spent, "seed " + seed + ": shown " + game.shown + ", played " + game.played + ", refused " + game.refused);
        }
        assertTrue(late > 5, "only " + late + " rounds came to it");
    }
    /** The slash was thrown back, by a guard or by a parry, and the player clicked on somebody open before they knew. */
    @ParameterizedTest
    @ValueSource(ints = {6, 8})
    void aCriticalAskedBeforeHearingOfABounceIsNotPlayedLater(int ticks) {
        for (int up = 0; up <= FARTHEST; up++) {
            for (int down = 0; down <= FARTHEST; down++) {
                for (int click = 1; click <= 8; click++) {
                    TwoSides game = new TwoSides(up, down).aims(2).rival(2, 9).opens(-20, 1, 60).turnsBack(0, ticks).click(0).aims(1, 1).click(click);
                    game.play(LAST);
                    String at = up + " there and " + down + " back, click at " + click + ": shown " + game.shown + ", played " + game.played
                            + ", landed " + game.landed;
                    // One that had already been cut on their own side costs nothing.
                    long seen = criticalsLeftAlone(game);
                    assertEquals(seen, criticals(game), at);
                    assertEquals(seen, game.spent.size(), at);
                    assertEquals(game.clientStamina, game.serverStamina, at);
                }
            }
        }
    }
    /** What the player saw through, on their own side. */
    private static long criticalsLeftAlone(TwoSides game) { return game.finished.stream().filter(s -> s.startsWith("CRITICAL")).count(); }

    private static long tick(String strike) { return Long.parseLong(strike.replaceAll(".* at ", "")); }

    // A client that is not ours.

    /** It says at once that its strike has landed, or that one that is not there has. */
    @Test void nobodyLandsAStrikeLongBeforeItsTime() {
        int contact = MoveTable.SWORD.spec(Move.CHAIN, 0).windup();
        for (int told = 0; told <= contact; told++) {
            TwoSides game = new TwoSides(0, 0).claimsPress(0, 10).claimsLanded(told, 10).claimsLanded(told, 11);
            game.play(LAST);
            assertEquals(List.of("CHAIN 0 at " + (told < contact - ComboTuning.defaults().serverSlackTicks() ? contact : told)), game.landed, "told at " + told);
        }
    }
    /** Nor does it strike more often for it. */
    @Test void norDoesItSkipARecovery() {
        skipsNoRecovery(4, new TwoSides(0, 0), (t, last) -> { });
        TwoSides game = new TwoSides(0, 0);
        skipsNoRecovery(4, game, (t, last) -> game.claimsLanded(t, last).claimsGuard(t));
        TwoSides early = new TwoSides(0, 0);
        for (int i = 0; i < LAST - 10; i++) early.claimsPress(i, i + 1).claimsLanded(i, i + 1).claimsLanded(i, i).claimsGuard(i);
        early.play(LAST);
        for (int i = 1; i < early.landed.size(); i++) {
            assertTrue(tick(early.landed.get(i)) - tick(early.landed.get(i - 1)) >= 8, early.landed.toString());
        }
    }

    /** Strikes as fast as it can and plays its trick after each contact. No contact may come before the link of the last strike. */
    private static void skipsNoRecovery(int every, TwoSides game, BiConsumer<Integer, Integer> trick) {
        for (int i = 0; i * every < LAST - 10; i++) {
            game.claimsPress(i * every, 10 * i + 10);
            trick.accept(i * every + 4, 10 * i + 10); // The contact was the tick before.
        }
        game.play(LAST);
        assertTrue(game.landed.size() > 3, game.landed.toString());
        for (int i = 1; i < game.landed.size(); i++) {
            assertTrue(tick(game.landed.get(i)) - tick(game.landed.get(i - 1)) >= MoveTable.SWORD.spec(Move.CHAIN, 0).link(),
                    game.landed.toString());
        }
    }
    @Test void aRefusedCriticalForgivesNoRecovery() {
        TwoSides game = new TwoSides(0, 0);
        skipsNoRecovery(4, game, (t, last) -> game.claimsCritical(t, last + 1, last, TwoSides.NOBODY));
    }
    /** The bolt of the edge brings the contact forward, and the refused critical comes in the same tick. */
    @Test void norAfterABoltOfTheEdge() {
        TwoSides game = new TwoSides(0, 0).claimsPress(0, 10).claimsEdge(1).claimsCritical(1, 11, 10, TwoSides.NOBODY);
        game.claimsPress(3, 20).play(LAST);
        assertEquals(List.of("CHAIN 0 at 1", "CHAIN 0 at " + (MoveTable.SWORD.spec(Move.CHAIN, 0).hit().durationTicks() + 3)), game.landed);
    }
    /** It earns one, says that it takes the place of the strike that has landed, and gives it up before it is paid for. */
    @Test void norDoesOneThatIsGivenUp() {
        TwoSides game = new TwoSides(0, 0).opens(-20, 1, 100);
        skipsNoRecovery(4, game, (t, last) -> game.claimsCritical(t, last + 1, last, 1).claimsGuard(t));
        assertEquals(List.of(), game.spent);
    }
    /** It keeps the parry in its pocket until it owes something. */
    @Test void aParryHeardOfLaterForgivesNoRecovery() {
        for (int told = 5; told <= 9; told++) {
            TwoSides game = new TwoSides(0, 0).silent().guard(-1).parries(0, 1, 60);
            game.claimsPress(1, 10).claimsGuard(5).claimsHeard(told, 1).claimsPress(told, 20).play(LAST);
            assertEquals(1, game.parried);
            assertEquals(List.of("CHAIN 0 at 4", "CHAIN 0 at 12"), game.landed, "told at " + told);
        }
    }
    /** The numbers are the client's to choose: one that falls, or comes again, is a later strike all the same. */
    @Test void norDoesOneWithNumbersThatDoNotGrow() {
        for (int[] numbers : new int[][] {{-10, -9}, {-10, -20}, {0, 0}, {10, 10}, {10, 5}, {Integer.MIN_VALUE, Integer.MAX_VALUE}}) {
            TwoSides game = new TwoSides(0, 0).silent().guard(-1).parries(0, 1, 60);
            game.claimsPress(1, numbers[0]).claimsGuard(5).claimsHeard(5, 1).claimsPress(5, numbers[1]).play(LAST);
            assertEquals(1, game.parried);
            assertEquals(List.of("CHAIN 0 at 4", "CHAIN 0 at 12"), game.landed, "numbers " + numbers[0] + " and " + numbers[1]);
        }
    }
    /** Nor do several, one for each strike. */
    @Test void norDoAPocketfulOfThem() {
        for (int step : new int[] {1, 0, -1}) {
            TwoSides game = new TwoSides(0, 0).silent();
            for (int i = 0; i < 4; i++) game.guard(4 * i - 13).parries(4 * i - 12, 1, 60);
            for (int i = 0; i < 5; i++) {
                int t = 1 + 4 * i;
                game.claimsPress(t, step * (i + 1)).claimsGuard(t + 4).claimsHeard(t + 4, i + 1);
            }
            game.play(LAST);
            assertEquals(4, game.parried);
            for (int i = 1; i < game.landed.size(); i++) {
                assertTrue(tick(game.landed.get(i)) - tick(game.landed.get(i - 1)) >= 8, "steps of " + step + ": " + game.landed);
            }
        }
    }

    /** Nor is one that never was, or that has been heard of. */
    @Test void norDoesAParryThatNobodyMade() {
        TwoSides game = new TwoSides(0, 0).guard(-1).parries(0, 1, 60);
        game.claimsPress(1, 10).claimsGuard(5).claimsHeard(5, 1).claimsHeard(5, 2).claimsHeard(5, -1).claimsPress(5, 20).play(LAST);
        assertEquals(List.of("CHAIN 0 at 4", "CHAIN 0 at 12"), game.landed);
    }
    /** It earns one, and with another request says that it was for nobody. */
    @Test void norDoesOneWhoseRivalIsTakenBack() {
        TwoSides game = new TwoSides(0, 0).opens(-20, 1, 100);
        skipsNoRecovery(5, game, (t, last) -> game.claimsCritical(t, last + 1, 1).claimsCritical(t, last + 2, TwoSides.NOBODY));
    }

    /** It earns one, and steps out of reach before it is paid for. */
    @Test void norDoesOneWalkedAwayFrom() {
        TwoSides game = new TwoSides(0, 0).rival(2, 6.4).opens(-20, 2, 100);
        for (int i = 0; i < 3; i++) {
            int t = 5 * i;
            game.steps(t, 2, 6.4).claimsPress(t, 10 * i + 10).claimsCritical(t + 4, 10 * i + 11, 2).steps(t + 4, 2, 6.6);
        }
        game.play(LAST);
        assertEquals(List.of(2), game.spent, game.landed.toString());
        assertEquals(11, game.serverStamina);
    }

    /** Whatever the keys: clicks, the button held, dashes and guards on two rivals that keep being opened. */
    @Test void anyFightIsTheSameOnBothSides() {
        for (int seed = 0; seed < 300; seed++) {
            int number = seed;
            everywhere(g -> {
                Random keys = new Random(number);
                int[] opened = {-100, -100, -100};
                g.rival(2, 3).stamina(60);
                for (int t = 0; t < LAST - 10; t++) {
                    switch (keys.nextInt(12)) {
                        case 0, 1, 2 -> g.click(t);
                        case 3 -> {
                            if (t - opened[0] < 15) continue; // Nor dashes before their wait.
                            opened[0] = t;
                            g.dash(t);
                        }
                        case 4 -> g.guard(t);
                        case 7 -> g.hold(t).release(t + 6);
                        case 5 -> g.aims(t, 1 + keys.nextInt(2));
                        case 6 -> {
                            int foe = 1 + keys.nextInt(2), ticks = 8 + keys.nextInt(20);
                            if (t - opened[foe] < 8) continue; // No faster than the hits that do it.
                            opened[foe] = t;
                            g.opens(t - 10, foe, ticks);
                        }
                        default -> { }
                    }
                }
            }, g -> {
                assertTrue(g.spent.size() <= criticals(g), "seed " + number);
                assertEquals(g.clientStamina, g.serverStamina, "seed " + number);
            });
        }
    }
    @Test void bothSidesPayTheSame() {
        everywhere(g -> g.opens(-20, 1, 60).click(0, 3, 7, 12, 15, 20), g -> assertEquals(g.clientStamina, g.serverStamina));
    }
}
