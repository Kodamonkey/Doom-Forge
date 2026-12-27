package dev.doomforge.foe.client;

import dev.doomforge.DoomForge;
import dev.doomforge.foe.Stagger;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

/** Minecraft narrows the view of whoever is slow. Being held in place by a stagger is not that: the view stays as it was. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class SteadyView {
    private SteadyView() {
    }

    /** First, so that whoever else changes the view has the last word. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onView(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        float walking = player.getAbilities().getWalkingSpeed();
        OptionalDouble free = Stagger.speedIfFree(player);
        if (free.isEmpty() || walking == 0) {
            return;
        }
        // Minecraft's own sum: the modifier goes with half of the speed.
        double held = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / walking + 1;
        float view = (float) (event.getFovModifier() * (free.getAsDouble() / walking + 1) / held);
        event.setNewFovModifier(Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get().floatValue(), 1, view));
    }
}
