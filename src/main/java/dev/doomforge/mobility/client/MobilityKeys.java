package dev.doomforge.mobility.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.DoomForge;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** Key bindings of the mobility module. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MobilityKeys {
    public static final KeyMapping AIR_DASH = new KeyMapping(
            "key.doomforge.air_dash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.doomforge");

    private MobilityKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(AIR_DASH);
    }
}
