package dev.doomforge.folk;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.folk.core.Refuge;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.saga.Pages;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Where the {@link Refuge} is saved. Asking never writes anything, and while the saga is off neither does telling. */
final class RefugeWorld extends SavedData {
    private static final String NAME = "doomforge_refuge";
    private static final Factory<RefugeWorld> FACTORY = new Factory<>(RefugeWorld::new, RefugeWorld::load);

    private Refuge refuge = Refuge.NEW;

    private RefugeWorld() {
    }

    private static RefugeWorld load(CompoundTag tag, HolderLookup.Provider registries) {
        RefugeWorld world = new RefugeWorld();
        world.refuge = Refuge.read(Pages.read(tag));
        return world;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return tag.merge(Pages.write(refuge.write()));
    }

    @Nullable
    private static RefugeWorld saved(MinecraftServer server) {
        return server.overworld().getDataStorage().get(FACTORY, NAME);
    }

    static Refuge of(MinecraftServer server) {
        RefugeWorld world = saved(server);
        return world == null ? Refuge.NEW : world.refuge;
    }

    /** Whether anything has changed. Saved at once: who has come back is told only once. */
    static boolean change(MinecraftServer server, UnaryOperator<Refuge> change) {
        if (!SagaConfig.enabled()) {
            return false;
        }
        Refuge before = of(server);
        Refuge now = change.apply(before);
        if (now.equals(before)) {
            return false;
        }
        RefugeWorld world = server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        world.refuge = now;
        world.setDirty();
        WorldSaves.soon(server);
        return true;
    }

    static void reset(MinecraftServer server) {
        RefugeWorld world = saved(server);
        if (world != null) {
            world.refuge = Refuge.NEW;
            world.setDirty();
        }
    }
}
