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
    /** Left Ctrl by default (D-032); it shares the key with vanilla sprint unless that is unbound. */
    public static final KeyMapping DASH = new KeyMapping(
            "key.doomforge.dash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories.doomforge");

    private MobilityKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DASH);
    }
}
