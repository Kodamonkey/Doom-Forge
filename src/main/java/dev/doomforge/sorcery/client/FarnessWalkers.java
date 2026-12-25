package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.WalkAnimationState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Mobs that attack somebody behind Farness keep walking although they get nowhere. Minecraft moves the
 * legs by the distance covered, and would leave them standing still.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class FarnessWalkers {
    /** Walking amount of a mob that runs at someone; 1 is Minecraft's most. */
    private static final float STRIDE = 0.7F;

    private FarnessWalkers() {
    }

    @SubscribeEvent
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Mob mob) || !mob.isAggressive()) {
            return;
        }
        WalkAnimationState legs = mob.walkAnimation;
        float stride = STRIDE * WorldEffects.lost(mob);
        if (stride > legs.speed()) {
            // The position goes along, or the legs would jump back between one tick and the next.
            legs.position += stride - legs.speed();
            legs.setSpeed(stride);
        }
    }
}
