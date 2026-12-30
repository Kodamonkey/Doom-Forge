package dev.doomforge.saga;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.murk.Murk;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.saga.core.Choice;
import dev.doomforge.saga.core.Site;
import dev.doomforge.saga.core.Spot;
import dev.doomforge.saga.core.WorldSaga;
import java.util.Optional;
import java.util.function.UnaryOperator;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * What the world remembers of the saga: how far it has gone, what was seen and what was decided, for all who play in it.
 * On the server only. Asking never writes anything, and while the saga is off neither does telling: the world stays as
 * it is.
 */
public final class SagaWorld extends SavedData {
    private static final String NAME = "doomforge_saga";
    private static final Factory<SagaWorld> FACTORY = new Factory<>(SagaWorld::new, SagaWorld::load);

    private WorldSaga saga = WorldSaga.NEW;

    private SagaWorld() {
    }

    private static SagaWorld load(CompoundTag tag, HolderLookup.Provider registries) {
        SagaWorld world = new SagaWorld();
        world.saga = WorldSaga.read(Pages.read(tag));
        return world;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return tag.merge(Pages.write(saga.write()));
    }

    /** All of it, for whoever needs more than one thing. */
    public static WorldSaga of(MinecraftServer server) {
        SagaWorld world = saved(server);
        return world == null ? WorldSaga.NEW : world.saga;
    }

    @Nullable
    private static SagaWorld saved(MinecraftServer server) {
        return server.overworld().getDataStorage().get(FACTORY, NAME);
    }

    /** As if nothing had ever happened. Nothing in the game does. */
    public static void reset(MinecraftServer server) {
        SagaWorld world = saved(server);
        if (world != null) {
            world.saga = WorldSaga.NEW;
            world.setDirty();
        }
    }

    private static boolean change(MinecraftServer server, UnaryOperator<WorldSaga> change) {
        if (!SagaConfig.enabled()) {
            return false;
        }
        SagaWorld world = server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
        WorldSaga now = change.apply(world.saga);
        if (now.equals(world.saga)) {
            return false;
        }
        world.saga = now;
        world.setDirty();
        return true;
    }

    /** Writes down where the world is. Again, it changes nothing. */
    static void open(MinecraftServer server) {
        change(server, saga -> saga.reaching(chapter(server)));
    }

    /** The one that the world is in, from 1 to 7. It opens places; what each player has lived is in their own record. */
    public static int chapter(MinecraftServer server) {
        return of(server).chapter(Murk.golden(server.overworld()));
    }

    /** Never back. Saved at once. */
    public static void reach(MinecraftServer server, int chapter) {
        once(server, saga -> saga.reaching(chapter));
    }

    /** Whether somebody has already seen this scene in this world. */
    public static boolean seen(MinecraftServer server, String scene) {
        return of(server).seen(scene);
    }

    public static void see(MinecraftServer server, String scene) {
        once(server, saga -> saga.seeing(scene));
    }

    /** Nothing while it has not been decided. */
    public static Optional<String> choice(MinecraftServer server, Choice choice) {
        return of(server).choice(choice);
    }

    /**
     * Decides for ever, and saves it at once. False, and nothing changes, if it was already decided or the saga is off.
     *
     * @param answer one of {@link Choice#answers}; any name for those that have none
     */
    public static boolean choose(MinecraftServer server, Choice choice, String answer) {
        return once(server, saga -> saga.choosing(choice, answer));
    }

    public static Optional<GlobalPos> site(MinecraftServer server, Site site) {
        return of(server).site(site).flatMap(spot -> Optional.ofNullable(ResourceLocation.tryParse(spot.dimension()))
                .map(id -> GlobalPos.of(ResourceKey.create(Registries.DIMENSION, id),
                        new BlockPos(spot.x(), spot.y(), spot.z()))));
    }

    public static void place(MinecraftServer server, Site site, GlobalPos at) {
        once(server, saga -> saga.placing(site, new Spot(at.dimension().location().toString(), at.pos().getX(),
                at.pos().getY(), at.pos().getZ())));
    }

    private static boolean once(MinecraftServer server, UnaryOperator<WorldSaga> change) {
        boolean changed = change(server, change);
        if (changed) {
            WorldSaves.soon(server);
        }
        return changed;
    }
}
