package dev.doomforge.murk;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.DoomForge;
import dev.doomforge.config.BestiaryConfig;
import dev.doomforge.murk.core.Band;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.event.EventHooks;
import org.slf4j.Logger;

/**
 * Which mobs the fog brings, by identifier, from {@code data/<namespace>/murk/dwellers.json} and
 * {@code heart_waves.json}. A type that is not in the game is skipped.
 */
public final class MurkSpawns extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation DWELLERS = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "dwellers");
    private static final ResourceLocation WAVES = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "heart_waves");
    /** Fights for the heart in place of a mob that is not in the game or is switched off. */
    private static final String STAND_IN = "minecraft:husk";

    /**
     * A pack that lives in the fog: how often it comes compared with the others, and how many at once.
     *
     * @param with who comes along with them, one entry for each
     */
    public record Dweller(EntityType<?> type, int weight, int min, int max, List<EntityType<?>> with) {
        public Dweller(EntityType<?> type, int weight, int min, int max) {
            this(type, weight, min, max, List.of());
        }
    }

    private record DwellerEntry(ResourceLocation type, int weight, int min, int max, List<Band> with) {
        static final Codec<DwellerEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("type").forGetter(DwellerEntry::type),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(DwellerEntry::weight),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("min", 1).forGetter(DwellerEntry::min),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("max", 1).forGetter(DwellerEntry::max),
                BAND.listOf().optionalFieldOf("with", List.of()).forGetter(DwellerEntry::with)
        ).apply(i, DwellerEntry::new));
    }

    private static final Codec<Band> BAND = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.xmap(ResourceLocation::toString, ResourceLocation::parse).fieldOf("type")
                    .forGetter(Band::type),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(Band::count)
    ).apply(i, Band::new));

    private static volatile List<Dweller> dwellers = List.of();
    private static volatile List<List<Band>> waves = List.of(List.of(new Band(STAND_IN, 3)), List.of(new Band(STAND_IN, 4)));

    MurkSpawns() {
        super(new Gson(), "murk");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        read(files, DWELLERS, DwellerEntry.CODEC.listOf().fieldOf("dwellers").codec(), entries -> {
            List<Dweller> found = new ArrayList<>();
            for (DwellerEntry e : entries) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(e.type)
                        .ifPresent(t -> found.add(new Dweller(t, e.weight, e.min, Math.max(e.min, e.max), company(e.with))));
            }
            dwellers = List.copyOf(found);
        });
        read(files, WAVES, BAND.listOf().listOf().fieldOf("waves").codec(), found -> {
            if (!found.isEmpty()) {
                waves = found;
            }
        });
    }

    private static <T> void read(Map<ResourceLocation, JsonElement> files, ResourceLocation id, Codec<T> codec,
            Consumer<T> use) {
        JsonElement json = files.get(id);
        if (json != null) {
            codec.parse(JsonOps.INSTANCE, json).resultOrPartial(e -> LOGGER.error("Bad murk/{}: {}", id, e)).ifPresent(use);
        }
    }

    private static List<EntityType<?>> company(List<Band> bands) {
        List<EntityType<?>> out = new ArrayList<>();
        for (Band band : bands) {
            type(band.type()).ifPresent(t -> out.addAll(Collections.nCopies(band.count(), t)));
        }
        return List.copyOf(out);
    }

    /** Those that are in the game and not switched off. */
    public static List<Dweller> dwellers() {
        return dwellers.stream().filter(d -> allowed(d.type)).toList();
    }

    static boolean allowed(EntityType<?> type) {
        return BestiaryConfig.allows(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    /** How many waves a heart has. */
    public static int waves() {
        return waves.size();
    }

    /** One type for each mob of the wave. */
    static List<EntityType<?>> wave(int index) {
        List<Band> wanted = index < waves.size() ? waves.get(index) : List.of();
        List<EntityType<?>> types = new ArrayList<>();
        for (Band band : Band.present(wanted, id -> type(id).filter(MurkSpawns::allowed).isPresent(), STAND_IN)) {
            for (int i = 0; i < band.count(); i++) {
                types.add(type(band.type()).orElse(EntityType.HUSK));
            }
        }
        return types;
    }

    private static Optional<EntityType<?>> type(String id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id));
    }

    /** Somewhere it fits, between two distances of {@code around}; if there is no such place, right on top of it. */
    static BlockPos standing(ServerLevel level, BlockPos around, EntityType<?> type, int nearest, int furthest) {
        for (int i = 0; i < 24; i++) {
            BlockPos found = ground(level, ring(level.random, around, nearest, furthest), type, 4);
            if (found != null) {
                return found;
            }
        }
        return around.above();
    }

    public static BlockPos ring(RandomSource random, BlockPos around, int nearest, int furthest) {
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = nearest + random.nextDouble() * (furthest - nearest);
        return BlockPos.containing(around.getX() + 0.5 + Math.cos(angle) * distance, around.getY(),
                around.getZ() + 0.5 + Math.sin(angle) * distance);
    }

    /** The closest height, up to {@code reach} blocks up or down, where this mob can stand. Loads nothing. */
    @Nullable
    public static BlockPos ground(ServerLevel level, BlockPos from, EntityType<?> type, int reach) {
        if (!level.isLoaded(from)) {
            return null;
        }
        for (int i = 0; i <= reach * 2; i++) {
            BlockPos pos = from.above(i % 2 == 0 ? i / 2 : -(i + 1) / 2);
            if (SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type)
                    && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                return pos;
            }
        }
        return null;
    }

    @Nullable
    public static Mob spawn(ServerLevel level, EntityType<?> type, BlockPos at, MobSpawnType reason) {
        if (!(type.create(level) instanceof Mob mob)) {
            return null;
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        mob.setYHeadRot(mob.getYRot());
        mob.setYBodyRot(mob.getYRot());
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(at), reason, null);
        if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
            mob.stopRiding();
        }
        return level.addFreshEntity(mob) ? mob : null;
    }
}
