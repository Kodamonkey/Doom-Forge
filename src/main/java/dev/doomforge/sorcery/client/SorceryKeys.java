package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.DoomForge;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** Key bindings of the sorcery module, in their own category. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class SorceryKeys {
    private static final String CATEGORY = "key.categories.doomforge.sorcery";

    public static final KeyMapping BOLT = new KeyMapping(
            "key.doomforge.arcane_bolt", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping AEGIS = new KeyMapping(
            "key.doomforge.aegis", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyMapping REPULSION = new KeyMapping(
            "key.doomforge.repulsion", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);

    private SorceryKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(BOLT);
        event.register(AEGIS);
        event.register(REPULSION);
    }
}
