package dev.doomforge.place;

import com.mojang.serialization.MapCodec;
import dev.doomforge.DoomForge;
import dev.doomforge.place.net.PlaceNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The held days: one dimension with every place of the saga in it. */
public final class PlaceModule {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, DoomForge.MOD_ID);

    static {
        GENERATORS.register("drawn", () -> DrawnGenerator.CODEC);
    }

    private PlaceModule() {
    }

    /** Called once by {@code DoomForge}. The dimension is there also while the saga is off: worlds would not open without it. */
    public static void register(IEventBus modBus) {
        GENERATORS.register(modBus);
        modBus.addListener(PlaceNetwork::register);
        NeoForge.EVENT_BUS.addListener(Places::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Places::onLogin);
        NeoForge.EVENT_BUS.addListener(Places::onLogout);
        NeoForge.EVENT_BUS.addListener(Places::onServerStopped);
        PlaceRules.register(NeoForge.EVENT_BUS);
    }
}
