package dev.doomforge.mobility.client;

import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.DashStep;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Push;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** With the new core: how a strike carries the local player towards whoever they aim at. {@link ClientMobility} drives it. */
final class ClientLunge {
    /** As far as the longest lunge goes, and the reach of the strike at its end. */
    private static final double RANGE = 7;
    /** Full width of where it looks for somebody, in degrees. */
    private static final double AIM = 60;
    private static final double AIM_COS = Math.cos(Math.toRadians(AIM / 2));

    private static final Push PUSH = new Push();
    @Nullable
    private static LivingEntity foe;
    private static boolean flat;
    /** It does not carry the player over a drop. */
    private static boolean careful;

    private ClientLunge() {
    }

    /** @param level without falling, like a dash in the air */
    static void start(LocalPlayer player, List<Double> speeds, boolean level) {
        start(player, aimed(player), speeds, level);
    }

    /** @param one whom to go for, or null for straight ahead */
    static void start(LocalPlayer player, @Nullable LivingEntity one, List<Double> speeds, boolean level) {
        foe = one;
        Dir to = foe == null ? Dir.ZERO : towards(player, foe);
        PUSH.start(to.isZero() ? DashMath.direction(player.getYRot(), 1, 0) : to, speeds);
        flat = level;
        careful = false;
    }

    /** The one of a critical, which the player did not steer. */
    static void startCarefully(LocalPlayer player, LivingEntity one, List<Double> speeds) {
        start(player, one, speeds, false);
        careful = true;
    }

    static boolean active() {
        return PUSH.active();
    }

    static void stop() {
        PUSH.stop();
    }

    static void reset() {
        PUSH.reset();
        foe = null;
    }

    /** One tick of the push. */
    static void step(LocalPlayer player, Input input, double exitSpeed) {
        DashStep step = PUSH.step();
        Vec3 v = player.getDeltaMovement();
        if (step == DashStep.PUSH) {
            ClientRoll.holdStill(input);
            double speed = foe == null ? PUSH.speed() : Push.upTo(PUSH.speed(), distance(player, foe));
            if (careful && ClientAdvance.overEdge(player, new Vec3(PUSH.dir().x() * speed, 0, PUSH.dir().z() * speed))) {
                speed = 0;
            }
            player.setDeltaMovement(PUSH.dir().x() * speed, flat ? 0 : v.y, PUSH.dir().z() * speed);
        } else if (step == DashStep.EXIT) {
            Dir c = DashMath.clampHorizontal(v.x, v.z, exitSpeed);
            player.setDeltaMovement(c.x(), v.y, c.z());
            foe = null;
        }
    }

    /** What is left of a dash with a click waiting: it does not go past whoever that strike is for. */
    static double shortOf(LocalPlayer player, Dir dir, double speed) {
        LivingEntity ahead = aimed(player);
        if (ahead == null) {
            return speed;
        }
        Dir to = towards(player, ahead);
        return to.x() * dir.x() + to.z() * dir.z() < AIM_COS ? speed : Push.upTo(speed, distance(player, ahead));
    }

    private static LivingEntity aimed(LocalPlayer player) {
        return StrikeTargets.find(player, RANGE, AIM, ClientCombat::isRival).stream().filter(ClientCombat::isRival)
                .findFirst().orElse(null);
    }

    private static Dir towards(LocalPlayer player, LivingEntity one) {
        double x = one.getX() - player.getX();
        double z = one.getZ() - player.getZ();
        double length = Math.hypot(x, z);
        return length < 1.0E-4 ? Dir.ZERO : new Dir(x / length, z / length);
    }

    /** From the middle of the player to the body of the other one, along the floor. */
    static double distance(LocalPlayer player, LivingEntity one) {
        AABB box = one.getBoundingBox();
        return Math.hypot(player.getX() - Mth.clamp(player.getX(), box.minX, box.maxX),
                player.getZ() - Mth.clamp(player.getZ(), box.minZ, box.maxZ));
    }
}
