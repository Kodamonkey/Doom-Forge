package dev.doomforge.anim.client;

import com.google.common.collect.MapMaker;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.Motion;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Follows how each player on screen moves, for the gait. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class BodyMotion {
    /** By player and not by id, which a player who comes back to life keeps. */
    private static final Map<Player, Motion> MOTIONS = new MapMaker().weakKeys().makeMap();

    private BodyMotion() {
    }

    static Motion.Now of(Player player, float partialTick) {
        Motion motion = MOTIONS.get(player);
        return motion == null ? Motion.Now.STILL : motion.at(partialTick);
    }

    /**
     * How much the legs are needed for walking, from 0 to 1. Crouching or in the air, they already are where they should be.
     */
    static float walk(boolean crouching, Motion.Now motion) {
        return crouching ? 1 : Math.max(motion.speed(), motion.air());
    }

    /** What a clip has to know of the body that plays it, at the beginning of this tick. */
    static LayeredBody.Bearing bearing(AbstractClientPlayer player) {
        boolean sits = player.isPassenger() && player.getVehicle() != null && player.getVehicle().shouldRiderSit();
        return new LayeredBody.Bearing(sits || hasItsOwnWay(player, player.getSwimAmount(0)), MobilityAttachments.stance(player),
                walk(player.isCrouching(), of(player, 0)), player.getMainArm() == HumanoidArm.LEFT);
    }

    /** Swimming, gliding, asleep or spinning with a trident: Minecraft moves the whole body. */
    static boolean hasItsOwnWay(AbstractClientPlayer player, float swimming) {
        return swimming > 0 || player.isFallFlying() || player.isSleeping() || player.isAutoSpinAttack();
    }

    /** Last, once the body has its direction for this tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            return;
        }
        double x = player.getX() - player.xo;
        double z = player.getZ() - player.zo;
        double sin = Mth.sin(player.yBodyRot * Mth.DEG_TO_RAD);
        double cos = Mth.cos(player.yBodyRot * Mth.DEG_TO_RAD);
        MOTIONS.computeIfAbsent(player, p -> new Motion()).tick(z * cos - x * sin, x * cos + z * sin,
                player.getY() - player.yo, FactsReader.groundedForTick(player), player.isSprinting());
    }
}
