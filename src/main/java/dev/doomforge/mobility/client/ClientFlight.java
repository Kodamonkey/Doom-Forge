package dev.doomforge.mobility.client;

import dev.doomforge.combat.core.SilentTrail;
import javax.annotation.Nullable;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** With the new core: a strike that takes the local player through the air to somebody. {@link ClientMobility} drives it. */
final class ClientFlight {
    /** Blocks in a tick, whatever whoever it is for does meanwhile. */
    private static final double FASTEST = 3;

    @Nullable
    private static LivingEntity foe;
    private static Vec3 from = Vec3.ZERO;
    private static int ticks;
    private static int gone;

    private ClientFlight() {
    }

    /** @param length ticks until they are there */
    static void start(LocalPlayer player, LivingEntity one, int length) {
        foe = one;
        from = player.position();
        ticks = length;
        gone = 0;
    }

    static boolean active() {
        return foe != null;
    }

    static void reset() {
        foe = null;
    }

    static void step(LocalPlayer player, Input input) {
        if (foe == null) {
            return;
        }
        ClientRoll.holdStill(input);
        if (gone >= ticks) {
            foe = null;
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }
        gone++;
        double share = (double) gone / ticks;
        Vec3 way = foe.position().subtract(from);
        double length = way.horizontalDistance();
        double along = length < 1.0E-4 ? 0 : share * Math.max(0, length - foe.getBbWidth() / 2 - SilentTrail.KEPT) / length;
        Vec3 to = from.add(way.x * along, way.y * SilentTrail.height(way.y, share), way.z * along);
        Vec3 step = to.subtract(player.position());
        player.setDeltaMovement(step.length() > FASTEST ? step.normalize().scale(FASTEST) : step);
        player.resetFallDistance();
    }
}
