package dev.doomforge.anim.client;

import com.google.common.collect.MapMaker;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.Motion;
import dev.doomforge.mobility.FactsReader;
import java.util.Map;
import net.minecraft.util.Mth;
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
