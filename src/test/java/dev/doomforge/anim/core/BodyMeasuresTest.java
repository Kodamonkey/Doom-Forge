package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Measure 18 of nucleo.md, clip by clip: how much a foot slides while it is on the floor, and how far the waist opens. */
class BodyMeasuresTest {
    /** Ticks between two looks. The design read 8.4 and 11.2 pixels where this reads 8.5 and 11.3. */
    private static final double STEP = 0.1;

    /** Pixels per tick along the floor. */
    private static double slide(Skeleton body) {
        double most = 0;
        for (boolean right : new boolean[] {true, false}) {
            for (int i = 0; i < Math.round(body.length() / STEP); i++) {
                double from = i * STEP;
                double to = (i + 1) * STEP;
                if (!body.planted(right, from) || !body.planted(right, to)) continue;
                double[] a = body.sole(right, from);
                double[] b = body.sole(right, to);
                most = Math.max(most, Math.hypot(b[0] - a[0], b[2] - a[2]) / STEP);
            }
        }
        return most;
    }

    private static double gap(Skeleton body) {
        double most = 0;
        for (int i = 0; i <= Math.round(body.length() / STEP); i++) most = Math.max(most, body.waistGap(i * STEP));
        return most;
    }

    /** What there is, so that whoever changes a clip or how it is drawn sees which way it went. */
    @ParameterizedTest
    @CsvSource({"sword_slash_1, 7.2, 2.35", "sword_slash_2, 8.5, 2.75", "sword_slash_3, 7.0, 1.4", "sword_critical, 11.3, 2.4"})
    void asItIsToday(String clip, double slide, double gap) {
        Skeleton body = Skeleton.of(clip);
        assertEquals(slide, slide(body), 0.051, "slide");
        assertEquals(gap, gap(body), 0.051, "gap");
    }

    /** Those of the new core. The critical is still the one of before: it goes right round over the head. */
    @ParameterizedTest
    @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "sword_answer", "dash_hit", "roll_hit", "launch", "silent_behind",
            "silent_trail", "sword_ready", "sword_rest"})
    void aFootOnTheFloorStaysAndTheWaistIsShut(String clip) {
        Skeleton body = Skeleton.of(clip);
        assertTrue(slide(body) <= 0.6, "slide " + slide(body));
        assertTrue(gap(body) <= 0.5, "gap " + gap(body));
    }

    /** Standing without a clip nothing slides: what is measured is the clip. */
    @Test
    void whoeverStandsStillHasBothFeetOnTheFloor() {
        Skeleton still = new Skeleton(new Clip(8, -1, Layer.UPPER, false, Map.of(), Map.of()));
        assertTrue(still.planted(true, 0) && still.planted(false, 0));
        assertEquals(0, slide(still), 1e-9);
        assertEquals(0, gap(still), 1e-9);
    }
}
