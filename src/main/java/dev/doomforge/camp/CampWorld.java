package dev.doomforge.camp;

import dev.doomforge.camp.core.CampLog;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.saga.Pages;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Where the {@link CampLog} is saved. Asking never writes anything, and while the saga is off neither does telling. */
final class CampWorld extends SavedData {
    private static final String NAME = "doomforge_camps";
    private static final Factory<CampWorld> FACTORY = new Factory<>(CampWorld::new, CampWorld::load);

    private CampLog log = CampLog.NEW;

    private CampWorld() {
    }

    private static CampWorld load(CompoundTag tag, HolderLookup.Provider registries) {
        CampWorld world = new CampWorld();
        world.log = CampLog.read(Pages.read(tag));
        return world;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return tag.merge(Pages.write(log.write()));
    }

    @Nullable
    private static CampWorld saved(MinecraftServer server) {
        return server.overworld().getDataStorage().get(FACTORY, NAME);
    }

    static CampLog of(MinecraftServer server) {
        CampWorld world = saved(server);
        return world == null ? CampLog.NEW : world.log;
    }

    static void set(MinecraftServer server, CampLog now) {
        if (!SagaConfig.camps() || now.equals(of(server))) {
            return;
        }
        CampWorld world = server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        world.log = now;
        world.setDirty();
    }

    static void reset(MinecraftServer server) {
        CampWorld world = saved(server);
        if (world != null) {
            world.log = CampLog.NEW;
            world.setDirty();
        }
    }
}
