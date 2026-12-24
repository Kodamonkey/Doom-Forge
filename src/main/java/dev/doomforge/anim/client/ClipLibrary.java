package dev.doomforge.anim.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipFormatException;
import dev.doomforge.anim.core.ClipParser;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** The clips in {@code assets/<namespace>/player_animations}; F3+T reads them again. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClipLibrary extends SimpleJsonResourceReloadListener {
    private static Map<String, Clip> clips = Map.of();

    private ClipLibrary() {
        super(new Gson(), "player_animations");
    }

    public static Optional<Clip> get(String id) {
        return Optional.ofNullable(clips.get(id));
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ClipLibrary());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Clip> loaded = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                loaded.put(id.toString(), parse(json));
            } catch (ClipFormatException e) {
                DoomForge.LOGGER.warn("Skipping player animation {}: {}", id, e.getMessage());
            }
        });
        clips = Map.copyOf(loaded);
        DoomForge.LOGGER.info("Loaded {} player animations", clips.size());
    }

    @SuppressWarnings("unchecked") // PlainJson only makes maps with text keys
    private static Clip parse(JsonElement json) throws ClipFormatException {
        if (!json.isJsonObject()) {
            throw new ClipFormatException("the file must hold an object");
        }
        return ClipParser.parse((Map<String, ?>) PlainJson.of(json));
    }
}
