package dev.doomforge.progress.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.DoomForge;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** Looks at the tree from anywhere. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ProgressKeys {
    public static final KeyMapping TREE = new KeyMapping(
            "key.doomforge.tree", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.doomforge");

    private ProgressKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TREE);
    }
}
