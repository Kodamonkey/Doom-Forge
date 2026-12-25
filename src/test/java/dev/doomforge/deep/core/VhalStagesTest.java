package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VhalStagesTest {
    private final VhalStages stages = new VhalStages();

    private VhalStages.Event until(VhalStages.Event wanted, double share) {
        for (int i = 0; i < 200; i++) {
            if (stages.tick(share) == wanted) return wanted;
        }
        return VhalStages.Event.NONE;
    }

    private void fight() {
        stages.wake();
        assertEquals(VhalStages.Event.FIGHT, until(VhalStages.Event.FIGHT, 1));
    }

    @Test
    void sleepsUntilWoken() {
        assertEquals(VhalStages.Event.NONE, until(VhalStages.Event.FIGHT, 1));
        assertFalse(stages.hurtable());
        fight();
        assertTrue(stages.hurtable());
    }

    @Test
    void goesThroughTheThreePhasesInOrder() {
        fight();
        assertEquals(VhalStages.Event.CHANGE, stages.tick(2 / 3.0));
        assertFalse(stages.hurtable());
        assertEquals(VhalPhase.HAMMER, stages.phase());
        assertEquals(VhalStages.Event.CHANGED, until(VhalStages.Event.CHANGED, 2 / 3.0));
        assertEquals(VhalPhase.LIT_FORGE, stages.phase());
        assertEquals(VhalStages.Event.CHANGE, until(VhalStages.Event.CHANGE, 1 / 3.0));
        assertEquals(VhalStages.Event.CHANGED, until(VhalStages.Event.CHANGED, 1 / 3.0));
        assertEquals(VhalPhase.LAST_BLADE, stages.phase());
        assertTrue(stages.hurtable());
    }

    @Test
    void noBlowSkipsAChangeNorTheJudgement() {
        fight();
        assertEquals(2 / 3.0, stages.floor(), 1e-9);
        until(VhalStages.Event.CHANGED, stages.floor());
        assertEquals(1 / 3.0, stages.floor(), 1e-9);
        until(VhalStages.Event.CHANGED, stages.floor());
        assertEquals(VhalStages.JUDGEMENT, stages.floor(), 1e-9);
        assertFalse(stages.judgementDue(0.2));
        assertTrue(stages.judgementDue(stages.floor()));
        stages.judge();
        assertEquals(0, stages.floor());
        assertFalse(stages.judgementDue(0.05));
    }

    @Test
    void changesAreShort() {
        assertTrue(VhalStages.LIGHTING <= 80 && VhalStages.DRAWING <= 80 && VhalStages.WAKING <= 60);
    }

    @Test
    void resetPutsHimBackToSleepWithEverythingAhead() {
        fight();
        until(VhalStages.Event.CHANGED, 0.5);
        stages.reset();
        assertEquals(VhalStages.Stage.ASLEEP, stages.stage());
        assertEquals(VhalPhase.HAMMER, stages.phase());
    }
}
