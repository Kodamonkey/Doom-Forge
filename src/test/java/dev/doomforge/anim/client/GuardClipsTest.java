package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Track;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.GuardPose;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.WeaponKind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The shipped clips of the guard and the critical. */
class GuardClipsTest {
    @ParameterizedTest @EnumSource
    void aRaisedGuardLoopsWithoutAJump(WeaponKind kind) throws Exception {
        for (String end : List.of("", "_block", "_parry")) {
            Clip clip = clip(CombatClips.guard(kind) + end);
            assertTrue(clip.loop());
            for (Track track : tracks(clip)) {
                assertEquals(ClipSampler.sample(track, clip.loopFrom()), ClipSampler.sample(track, clip.lengthTicks()));
            }
        }
    }

    @ParameterizedTest @EnumSource
    void aBlockAndAParryStartAndEndInThatGuard(WeaponKind kind) throws Exception {
        Clip guard = clip(CombatClips.guard(kind));
        for (String end : List.of("_block", "_parry")) {
            Clip moment = clip(CombatClips.guard(kind) + end);
            for (Part part : guard.parts().keySet()) {
                PartPose held = ClipSampler.sample(guard.parts().get(part), guard.loopFrom());
                if (part.name().endsWith("LEG") || part.name().endsWith("SHIN")) continue;
                assertEquals(held, ClipSampler.sample(moment.parts().get(part), 0), kind + end + " " + part);
                assertEquals(held, ClipSampler.sample(moment.parts().get(part), moment.loopFrom()), kind + end + " " + part);
            }
        }
        assertEquals(GuardPose.Moment.BLOCK.ticks(), clip(CombatClips.guard(kind) + "_block").loopFrom());
        assertEquals(GuardPose.Moment.PARRY.ticks(), clip(CombatClips.guard(kind) + "_parry").loopFrom());
    }

    @Test void theCriticalIsInTimeWithItsNumbers() throws Exception {
        Clip clip = clip(CombatClips.hit(ComboState.CRITICAL));
        HitSpec spec = CriticalTuning.defaults().hit();
        assertEquals(spec.durationTicks(), clip.lengthTicks());
        assertEquals(spec.impactTick(), clip.contactTick());
    }

    /** It ends without a turn left to undo, which would be seen as a second spin while it fades. */
    @Test void theCriticalGoesAroundOnceAndForgetsIt() throws Exception {
        Clip clip = clip(CombatClips.hit(ComboState.CRITICAL));
        for (Part part : List.of(Part.ROOT, Part.HEAD)) {
            Track track = clip.parts().get(part);
            assertTrue(ClipSampler.sample(track, 7).rotY() < -340, part.name());
            assertEquals(ClipSampler.sample(track, 10).rotY() + 360, ClipSampler.sample(track, 10.01f).rotY(), 0.5, part.name());
            assertEquals(0, ClipSampler.sample(track, clip.lengthTicks()).rotY(), part.name());
        }
    }

    @Test void everythingMovesTheWeaponInBothViewsAndLetsTheLegsWalk() throws Exception {
        List<String> all = new ArrayList<>(List.of(CombatClips.REELING, CombatClips.BOUNCE, CombatClips.hit(ComboState.CRITICAL)));
        for (WeaponKind kind : WeaponKind.values()) all.add(CombatClips.guard(kind));
        for (String id : all) {
            Clip clip = clip(id);
            assertEquals(Layer.UPPER, clip.layer(), id);
            assertFalse(clip.gesture(), id);
            assertTrue(clip.parts().containsKey(Part.RIGHT_ARM) && clip.firstPerson().containsKey(FpPart.RIGHT_ARM)
                    && clip.firstPerson().containsKey(FpPart.ITEM), id);
        }
    }

    private static List<Track> tracks(Clip clip) {
        List<Track> all = new ArrayList<>(clip.parts().values());
        all.addAll(clip.firstPerson().values());
        return all;
    }

    private static Clip clip(String id) throws Exception {
        return SwordClipsTest.clip(id);
    }
}
