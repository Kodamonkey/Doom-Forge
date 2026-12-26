package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The player's machine and the server, 0 to 6 ticks apart each way, play the same strikes with the new core. */
class DelayTest {
    private static final int FARTHEST = 6, LAST = 60;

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
