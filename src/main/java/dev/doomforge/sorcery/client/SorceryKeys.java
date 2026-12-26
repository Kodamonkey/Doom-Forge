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
    public static final KeyMapping FARNESS = new KeyMapping(
            "key.doomforge.farness", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping CONVERGENCE = new KeyMapping(
            "key.doomforge.convergence", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, CATEGORY);

    public static final KeyMapping ARCANE_EDGE = new KeyMapping(
            "key.doomforge.arcane_edge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);

    /** The two spells at hand while fighting, with the new core. {@link ClientSorcery} says which ones. */
    public static final KeyMapping QUICK_1 = new KeyMapping(
            "key.doomforge.quick_1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    public static final KeyMapping QUICK_2 = new KeyMapping(
            "key.doomforge.quick_2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);

    private SorceryKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(BOLT);
        event.register(AEGIS);
        event.register(REPULSION);
        event.register(FARNESS);
        event.register(CONVERGENCE);
        event.register(ARCANE_EDGE);
        event.register(QUICK_1);
        event.register(QUICK_2);
    }
}
