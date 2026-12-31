package dev.doomforge.rival;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.place.core.BridgeSite;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.saga.Pages;
import dev.doomforge.saga.core.Page;
import dev.doomforge.saga.core.Spot;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The forge near which the bridge was asked for and, once there is one, how it lies. Asking never writes anything, and while the
 * saga is off neither does telling. {@code Site.BRIDGE} says where it is to the rest of the saga.
 */
final class BridgeWorld extends SavedData {
    private static final String NAME = "doomforge_bridge";
    private static final Factory<BridgeWorld> FACTORY = new Factory<>(BridgeWorld::new, BridgeWorld::load);
    private static final String FORGE = "forge";
    private static final String BRIDGE = "bridge";

    private Page page = Page.EMPTY;

    private BridgeWorld() {
    }

    private static BridgeWorld load(CompoundTag tag, HolderLookup.Provider registries) {
        BridgeWorld world = new BridgeWorld();
        world.page = Pages.read(tag);
        return world;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return tag.merge(Pages.write(page));
    }

    @Nullable
    private static BridgeWorld saved(MinecraftServer server) {
        return server.overworld().getDataStorage().get(FACTORY, NAME);
    }

    private static Page of(MinecraftServer server) {
        BridgeWorld world = saved(server);
        return world == null ? Page.EMPTY : world.page;
    }

    static Optional<Spot> forge(MinecraftServer server) {
        return Spot.read(of(server).text(FORGE));
    }

    /** In the dimension of its forge. */
    static Optional<BridgeSite> bridge(MinecraftServer server) {
        return BridgeSite.read(of(server).text(BRIDGE));
    }

    static ResourceKey<Level> dimension(Spot forge) {
        ResourceLocation id = ResourceLocation.tryParse(forge.dimension());
        return id == null ? Level.OVERWORLD : ResourceKey.create(Registries.DIMENSION, id);
    }

    static void ask(MinecraftServer server, Spot forge) {
        change(server, of(server).with(FORGE, forge.write()));
    }

    static void built(MinecraftServer server, BridgeSite bridge) {
        change(server, of(server).with(BRIDGE, bridge.write()));
    }

    private static void change(MinecraftServer server, Page now) {
        if (!SagaConfig.enabled()) {
            return;
        }
        BridgeWorld world = server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        world.page = now;
        world.setDirty();
        WorldSaves.soon(server);
    }

    static void reset(MinecraftServer server) {
        BridgeWorld world = saved(server);
        if (world != null) {
            world.page = Page.EMPTY;
            world.setDirty();
        }
    }
}
