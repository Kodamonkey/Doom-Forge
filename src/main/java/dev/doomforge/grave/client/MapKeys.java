package dev.doomforge.grave.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.DoomForge;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** The key of the map. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MapKeys {
    /** Normal, big, off. */
    public static final KeyMapping MAP = new KeyMapping(
            "key.doomforge.map", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.doomforge");

    private MapKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(MAP);
    }
}
