package dev.doomforge.progress;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.murk.Murk;
import dev.doomforge.path.Deeds;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ForgeName;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.progress.net.OpenForgePayload;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the forges do in the world: being lit, giving rest and keeping monsters away. */
public final class Forges {
    /** Time to watch it burn and read its name before the screen covers it. */
    private static final int FIRST_LOOK_TICKS = 50;
    /** Monsters that turn up by themselves. Spawners, eggs, commands and ambushes are somebody's decision. */
    private static final Set<MobSpawnType> BY_THEMSELVES = EnumSet.of(MobSpawnType.NATURAL, MobSpawnType.PATROL,
            MobSpawnType.REINFORCEMENT, MobSpawnType.JOCKEY);

    private static final List<BiConsumer<ServerPlayer, BlockPos>> RESTS = new CopyOnWriteArrayList<>();

    private Forges() {
    }

    /** For other parts of the mod: somebody has rested at this forge, and all of it is done. Register once, while the mod loads. */
    public static void onRest(BiConsumer<ServerPlayer, BlockPos> listener) {
        RESTS.add(listener);
    }

    /** The right click. */
    static void use(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ForgeBlock)) {
            return;
        }
        boolean caught = !state.getValue(ForgeBlock.LIT);
        if (caught) {
            level.setBlock(pos, state.setValue(ForgeBlock.LIT, true), Block.UPDATE_ALL);
            blaze(level, pos);
        }
        boolean isNew = rest(player, pos);
        if (isNew || caught) {
            NoticePayload.send(player, NoticePayload.Kind.FORGE, name(pos),
                    Component.translatable(caught ? "notice.doomforge.forge_lit" : "notice.doomforge.forge_found"));
        }
        if (isNew) {
            Progress.award(player, EmberSource.FORGE);
        }
        PacketDistributor.sendToPlayer(player, new OpenForgePayload(pos, isNew || caught ? FIRST_LOOK_TICKS : 0));
    }

    /**
     * Health and flask full, and this is where they come back to. True if this player had never rested here.
     * Does not check anything: the caller knows that there is a lit forge.
     */
    public static boolean rest(ServerPlayer player, BlockPos pos) {
        PlayerProgress progress = ProgressAttachments.of(player);
        GlobalPos here = GlobalPos.of(player.level().dimension(), pos);
        boolean isNew = progress.addForge(here);
        // Again: if the game died just after it was lit, the land remembers its fire and the lists do not.
        onLit(player.serverLevel(), pos);
        progress.setLastForge(here);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        EmberFlaskItem.refill(player);
        Keepsakes.give(player);
        // Not forced: then Minecraft asks the block, and falls back to the world's own start if it is gone.
        player.setRespawnPosition(player.level().dimension(), pos, 0, false, false);
        player.level().playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.7F, 0.7F);
        ProgressAttachments.sync(player);
        if (isNew) {
            Deeds.look(player);
        }
        RESTS.forEach(listener -> listener.accept(player, pos));
        return isNew;
    }

    private static void blaze(ServerLevel level, BlockPos pos) {
        Vec3 fire = Vec3.atBottomCenterOf(pos).add(0, 1, 0);
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.2F, 0.6F);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.7F);
        level.sendParticles(ProgressRegistry.EMBER.get(), fire.x, fire.y, fire.z, 90, 0.25, 0.5, 0.25, 0.14);
    }

    /** Again on the same one, nothing changes. */
    static void onLit(ServerLevel level, BlockPos pos) {
        LitForges.of(level).add(pos);
        Murk.clear(level, pos, ProgressConfig.murkRadius(), Murk.Clearing.FORGE);
    }

    static void onPutOut(ServerLevel level, BlockPos pos) {
        LitForges.of(level).remove(pos);
        Murk.restore(level, pos);
    }

    /** Whether a lit forge keeps monsters from appearing here. For whoever makes its own appear. */
    public static boolean protects(ServerLevel level, double x, double y, double z) {
        return LitForges.of(level).near(x, y, z, ProgressConfig.safeRadius());
    }

    /** Whether some forge burns this near, also far from everybody: nothing is loaded. */
    public static boolean burnsNear(ServerLevel level, BlockPos place, double blocks) {
        return LitForges.of(level).near(place.getX() + 0.5, place.getY() + 0.5, place.getZ() + 0.5, blocks);
    }

    /** Whether a forge is lit, also far from everybody: nothing is loaded. */
    public static boolean burns(MinecraftServer server, GlobalPos forge) {
        ServerLevel level = server.getLevel(forge.dimension());
        return level != null && LitForges.of(level).has(forge.pos());
    }

    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (BY_THEMSELVES.contains(event.getSpawnType()) && event.getEntity() instanceof Enemy
                && event.getLevel() instanceof ServerLevel level
                && protects(level, event.getX(), event.getY(), event.getZ())) {
            event.setSpawnCancelled(true);
        }
    }

    /** Somewhere safe to stand next to it, as with a respawn anchor, or else a little further. */
    static Optional<Vec3> standBeside(CollisionGetter level, BlockPos pos) {
        Optional<Vec3> beside = RespawnAnchorBlock.findStandUpPosition(EntityType.PLAYER, level, pos);
        if (beside.isPresent()) {
            return beside;
        }
        for (BlockPos near : BlockPos.withinManhattan(pos, 4, 3, 4)) {
            Vec3 at = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, near, true);
            if (at != null) {
                return Optional.of(at);
            }
        }
        return Optional.empty();
    }

    /** Whether some enemy near is after this player. Only on request, never every tick. */
    public static boolean chased(ServerPlayer player) {
        int radius = ProgressConfig.travelEnemyRadius();
        AABB around = player.getBoundingBox().inflate(radius);
        return !player.serverLevel().getEntitiesOfClass(Mob.class, around,
                m -> m.isAlive() && m.getTarget() == player && m.distanceToSqr(player) <= radius * radius).isEmpty();
    }

    /** Every forge has a name. The same on both sides and for the map. */
    public static Component name(BlockPos pos) {
        return named("forge.doomforge.name", pos);
    }

    /** Only what tells it from the others, for a list where all are forges. */
    public static Component shortName(BlockPos pos) {
        return named("forge.doomforge.short", pos);
    }

    private static Component named(String how, BlockPos pos) {
        ForgeName name = ForgeName.at(pos.getX(), pos.getY(), pos.getZ());
        return Component.translatable(how, Component.translatable("forge.doomforge.who." + name.who()),
                Component.translatable("forge.doomforge.how." + name.how()));
    }
}
