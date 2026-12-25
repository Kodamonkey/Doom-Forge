package dev.doomforge.rival;

import dev.doomforge.DoomForge;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.murk.MurkSpawns;
import dev.doomforge.progress.Forges;
import dev.doomforge.rival.core.SpawnRule;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Brings a rival to a player now and then (fights design, 10.5). It asks seldom and looks at few places. */
public final class RivalSpawner {
    /** {@code data/doomforge/tags/worldgen/biome/without_rivals.json}. */
    private static final TagKey<Biome> WITHOUT = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "without_rivals"));
    private static final double APART = 128;
    private static final int NEAREST = 28;
    private static final int FURTHEST = 46;
    private static final int TRIES = 8;
    private static final int GROUND_REACH = 12;

    private RivalSpawner() {
    }

    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || (player.tickCount + player.getId()) % SpawnRule.EVERY != 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        long last = RivalRecord.of(player).lastCame();
        if (last == SpawnRule.NEVER || last > now) {
            RivalRecord.came(player, now);
            return;
        }
        if (level.dimension() == Level.OVERWORLD && level.getDifficulty() != Difficulty.PEACEFUL && !player.isSpectator()
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                && RivalConfig.spawning().due(now, last, player.getRandom().nextFloat())) {
            bring(player);
        }
    }

    /** One comes near this player, if there is a place for it. Null if not. */
    @Nullable
    public static Rival bring(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<EntityType<?>> kinds = new ArrayList<>();
        if (RivalConfig.knightAppears()) {
            kinds.add(RivalEntities.RUNE_KNIGHT.get());
        }
        if (RivalConfig.arcanistAppears()) {
            kinds.add(RivalEntities.RENEGADE_ARCANIST.get());
        }
        if (kinds.isEmpty() || anotherNear(level, player.getBoundingBox())) {
            return null;
        }
        EntityType<?> kind = kinds.get(level.random.nextInt(kinds.size()));
        for (int i = 0; i < TRIES; i++) {
            BlockPos at = MurkSpawns.ground(level,
                    MurkSpawns.ring(level.random, player.blockPosition(), NEAREST, FURTHEST), kind, GROUND_REACH);
            if (at != null && fits(level, at)
                    && MurkSpawns.spawn(level, kind, at, MobSpawnType.NATURAL) instanceof Rival rival) {
                for (ServerPlayer each : level.players()) {
                    if (each.distanceTo(rival) < APART) {
                        RivalRecord.came(each, level.getGameTime());
                    }
                }
                return rival;
            }
        }
        return null;
    }

    public static boolean fits(ServerLevel level, BlockPos at) {
        return SpawnRule.fits(new SpawnRule.Place(!level.getBiome(at).is(WITHOUT), level.getBrightness(LightLayer.BLOCK, at),
                level.isVillage(at), Forges.protects(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5), false))
                && !level.hasNearbyAlivePlayer(at.getX(), at.getY(), at.getZ(), NEAREST - 6);
    }

    /** Those that wait for somebody do not count: they were here before. */
    private static boolean anotherNear(ServerLevel level, AABB around) {
        return !level.getEntitiesOfClass(Rival.class, around.inflate(APART), r -> !r.waiting()).isEmpty();
    }
}
