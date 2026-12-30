package dev.doomforge.mobility.client;

import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.core.Advance;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.GroundMotion;
import dev.doomforge.mobility.core.Push;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * With the new core: the step of a strike of the chain towards whoever is almost in reach, on top of what the keys of
 * whoever walks forward do. Whoever runs is quick enough: with it too, only running and striking would win.
 * {@link ClientMobility} drives it.
 */
final class ClientAdvance {
    private static List<Double> steps = List.of();
    private static int next;
    @Nullable
    private static LivingEntity foe;
    /** What it added to the speed on the last tick. The floor has taken some of it since. */
    private static Vec3 added = Vec3.ZERO;

    private ClientAdvance() {
    }

    static void start(LocalPlayer player, MoveSpec strike) {
        steps = strike.push();
        next = 0;
        double far = strike.reach() + steps.stream().mapToDouble(d -> d).sum();
        foe = StrikeTargets.find(player, far, Advance.AIM, ClientCombat::isRival).stream().filter(ClientCombat::isRival)
                .findFirst().orElse(null);
        if (foe == null) {
            stop(); // Or striking the air would be a way of running.
        }
    }

    static void stop() {
        next = steps.size();
    }

    static void reset() {
        stop();
        foe = null;
        added = Vec3.ZERO;
    }

    /** Before anybody reads the speed of the player: what is left in it of the last step is not theirs. */
    static void forget(LocalPlayer player) {
        if (added != Vec3.ZERO) {
            Vec3 v = player.getDeltaMovement();
            Vec3 left = added.scale(GroundMotion.drag(FactsReader.groundFriction(player)));
            // A wall has stopped them.
            player.setDeltaMovement(player.horizontalCollision ? v : v.subtract(left));
            added = Vec3.ZERO;
        }
    }

    /** Once the speed of this tick is the one that the keys give. */
    static void step(LocalPlayer player, Input input, boolean pushed) {
        if (next >= steps.size()) {
            return;
        }
        double speed = steps.get(next++);
        if (pushed || input.forwardImpulse <= 0 || input.jumping || player.isSprinting() || !player.onGround() || player.hurtTime > 0 || player.isInWater()) {
            stop();
            return;
        }
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Dir ahead = new Dir(-Mth.sin(yaw), Mth.cos(yaw));
        Vec3 v = player.getDeltaMovement();
        Vec3 walked = v.scale(1 / GroundMotion.drag(FactsReader.groundFriction(player)));
        Dir to = Advance.towards(ahead, foe.getX() - player.getX(), foe.getZ() - player.getZ());
        speed = Push.upTo(speed, ClientLunge.distance(player, foe) - Math.max(0, walked.x * to.x() + walked.z * to.z()));
        Vec3 step = new Vec3(to.x() * speed, 0, to.z() * speed);
        if (speed <= 0 || overEdge(player, walked.add(step))) {
            return;
        }
        added = step;
        player.setDeltaMovement(v.add(step));
    }

    /** Going there would leave the player over a drop. */
    static boolean overEdge(LocalPlayer player, Vec3 way) {
        AABB there = player.getBoundingBox().move(way.x, 0, way.z);
        return player.onGround() && player.level().noCollision(player, there.expandTowards(0, -Advance.DROP - 0.05, 0));
    }
}
