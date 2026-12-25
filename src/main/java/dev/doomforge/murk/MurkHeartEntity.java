package dev.doomforge.murk;

import dev.doomforge.murk.core.HeartRite;
import dev.doomforge.murk.core.HeartRite.Event;
import dev.doomforge.murk.core.HeartRite.Phase;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.core.EmberSource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Runs the waves of a {@link MurkHeartBlock}: who takes part, who is left and when it opens. */
public final class MurkHeartEntity extends BlockEntity {
    /** Blocks at which it wakes up. */
    private static final double WAKES = 12;
    /** Somebody this close is still in the fight. Leaving it for good puts the heart back to sleep. */
    private static final double FIGHT = 32;
    /** Whoever took part gets the reward from this far. */
    private static final double REWARD = 64;
    /** A mob further away than this comes back: it must not be lost, nor the fight be won by losing it. */
    private static final double LEASH = 28;
    private static final int LOOK_EVERY = 5;
    /** Mobs show up some ticks later than blocks do. Missing for longer, they are not coming. */
    private static final int LOADING_TICKS = 100;

    private HeartRite rite = new HeartRite(MurkSpawns.waves());
    private final Set<UUID> mobs = new HashSet<>();
    private final Set<UUID> fighters = new HashSet<>();
    /** Where the next wave comes out. */
    private List<Place> places = List.of();
    private int most = 1;
    private int age;
    private boolean close;
    private boolean around;
    private int left;
    /** Ticks for which somebody has been here and some of the wave have not, without having been killed. */
    private int missing;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("block.doomforge.murk_heart"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    private record Place(EntityType<?> type, BlockPos at) {
    }

    public MurkHeartEntity(BlockPos pos, BlockState state) {
        super(MurkBlocks.HEART_ENTITY.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MurkHeartEntity heart) {
        heart.tick((ServerLevel) level, pos);
    }

    private void tick(ServerLevel level, BlockPos pos) {
        age++;
        beat(level, pos);
        if (rite.phase() == Phase.OPEN) {
            return;
        }
        if (age % LOOK_EVERY == 0) {
            look(level, pos);
        }
        if (rite.phase() == Phase.RISING && age % 2 == 0) {
            for (Place p : places) {
                level.sendParticles(MurkBlocks.WISP.get(), p.at.getX() + 0.5, p.at.getY() + 0.1, p.at.getZ() + 0.5,
                        2, 0.35, 0.1, 0.35, 0.04);
            }
        }
        Event event = next(level);
        switch (event) {
            case NONE -> { }
            case MARK -> mark(level, pos);
            case SPAWN -> spawn(level, pos);
            case OPEN -> open(level, pos);
            case SLEEP -> sleep(level);
        }
        if (event != Event.NONE) {
            setChanged();
            level.setBlockAndUpdate(pos, getBlockState().setValue(MurkHeartBlock.LOOK, MurkHeartBlock.Look.of(rite.phase())));
        }
    }

    private Event next(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            // Peaceful takes the mobs away: that is leaving the fight, not winning it.
            return rite.abandon();
        }
        if (missing >= LOADING_TICKS) {
            dismiss(level);
            missing = 0;
            return rite.again();
        }
        return rite.tick(close, around, left);
    }

    private void beat(ServerLevel level, BlockPos pos) {
        int every = switch (rite.phase()) {
            case SEALED -> 50;
            case RISING, FIGHT -> 22;
            case OPEN -> 34;
        };
        if (age % every == 0) {
            level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.4F, 0.6F);
        }
    }

    /** Who is near and what is left of the wave. */
    private void look(ServerLevel level, BlockPos pos) {
        Vec3 middle = Vec3.atCenterOf(pos);
        close = false;
        around = false;
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        for (ServerPlayer player : level.players()) {
            double distance = player.distanceToSqr(middle);
            if (peaceful || !player.isAlive() || player.isCreative() || player.isSpectator() || distance > FIGHT * FIGHT) {
                bar.removePlayer(player);
                continue;
            }
            around = true;
            close |= distance < WAKES * WAKES;
            if (rite.phase() != Phase.SEALED) {
                bar.addPlayer(player);
                if (fighters.add(player.getUUID())) {
                    setChanged();
                }
            }
        }
        if (peaceful || rite.phase() != Phase.FIGHT) {
            left = Math.max(1, mobs.size());
            missing = 0;
            return;
        }
        // Dying takes them longer than from one look to the next: one that is not there was not killed.
        if (mobs.removeIf(id -> level.getEntity(id) instanceof Entity mob && !mob.isAlive())) {
            setChanged(); // Or whoever leaves now would find them alive again.
        }
        left = mobs.size();
        missing = around && mobs.stream().anyMatch(id -> level.getEntity(id) == null) ? missing + LOOK_EVERY : 0;
        for (UUID id : mobs) {
            if (level.getEntity(id) instanceof Mob mob && mob.distanceToSqr(middle) > LEASH * LEASH) {
                BlockPos back = MurkSpawns.standing(level, pos, mob.getType(), 4, 7);
                mob.teleportTo(back.getX() + 0.5, back.getY(), back.getZ() + 0.5);
            }
        }
        bar.setProgress(Math.min(1, (float) left / most));
    }

    /** They are seen coming: each place smokes before anything stands on it. */
    private void mark(ServerLevel level, BlockPos pos) {
        List<Place> found = new ArrayList<>();
        for (EntityType<?> type : MurkSpawns.wave(rite.wave())) {
            found.add(new Place(type, MurkSpawns.standing(level, pos, type, 4, 7)));
        }
        places = found;
        bar.setName(Component.translatable("message.doomforge.murk_heart.wave", rite.wave() + 1, rite.waves()));
        bar.setProgress(1);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    private void spawn(ServerLevel level, BlockPos pos) {
        if (places.isEmpty()) {
            mark(level, pos); // It was saved while they were rising.
        }
        mobs.clear();
        for (Place p : places) {
            Mob mob = MurkSpawns.spawn(level, p.type, p.at, MobSpawnType.EVENT);
            if (mob == null) {
                continue;
            }
            mob.setPersistenceRequired();
            Player target = level.getNearestPlayer(mob, FIGHT);
            if (target != null && !target.isCreative() && !target.isSpectator()) {
                mob.setTarget(target);
                mob.lookAt(target, 180, 180);
            }
            mobs.add(mob.getUUID());
            level.sendParticles(MurkBlocks.WISP.get(), mob.getX(), mob.getY() + 0.8, mob.getZ(), 12, 0.3, 0.6, 0.3, 0.08);
            level.playSound(null, p.at, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
        }
        places = List.of();
        most = Math.max(1, mobs.size());
        left = mobs.size();
    }

    private void open(ServerLevel level, BlockPos pos) {
        bar.removeAllPlayers();
        mobs.clear();
        level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BREAK, SoundSource.BLOCKS, 2, 0.5F);
        level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.5F, 0.6F);
        level.sendParticles(MurkBlocks.WISP.get(), pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 30, 0.4, 0.4,
                0.4, 0.2);
        tell(level, Component.translatable("message.doomforge.murk_heart.open"));
    }

    private void sleep(ServerLevel level) {
        dismiss(level);
        bar.removeAllPlayers();
        fighters.clear();
        places = List.of();
    }

    private void dismiss(ServerLevel level) {
        for (UUID id : mobs) {
            if (level.getEntity(id) instanceof Mob mob) {
                mob.discard();
            }
        }
        mobs.clear();
    }

    /** The block goes away before its time, with a command or in creative. */
    void abandon() {
        bar.removeAllPlayers();
        if (level instanceof ServerLevel serverLevel) {
            dismiss(serverLevel);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        bar.removeAllPlayers();
    }

    /** To whoever fought for it and is still near, and to whoever breaks it. */
    void reward(ServerLevel level, Player breaker) {
        BlockPos pos = worldPosition;
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2, 0.6F);
        level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 3, 0.5F);
        level.sendParticles(MurkBlocks.WISP.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 80, 0.5, 0.5,
                0.5, 0.6);
        tell(level, Component.translatable("message.doomforge.murk_heart.broken"));
        for (ServerPlayer player : level.players()) {
            if (player == breaker || fighters.contains(player.getUUID())
                    && player.distanceToSqr(Vec3.atCenterOf(pos)) < REWARD * REWARD) {
                Progress.award(player, EmberSource.HEART);
            }
        }
    }

    private void tell(ServerLevel level, Component message) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(Vec3.atCenterOf(worldPosition)) < REWARD * REWARD) {
                player.displayClientMessage(message, true);
            }
        }
    }

    public Phase phase() {
        return rite.phase();
    }

    /** The mobs of the wave that is being fought. */
    public Set<UUID> mobs() {
        return Set.copyOf(mobs);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("phase", rite.phase().name());
        tag.putInt("wave", rite.wave());
        tag.putInt("most", most);
        tag.put("mobs", write(mobs));
        tag.put("fighters", write(fighters));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Phase phase = Phase.SEALED;
        for (Phase p : Phase.values()) {
            phase = p.name().equals(tag.getString("phase")) ? p : phase;
        }
        rite = new HeartRite(MurkSpawns.waves(), phase, tag.getInt("wave"));
        most = Math.max(1, tag.getInt("most"));
        read(tag, "mobs", mobs);
        read(tag, "fighters", fighters);
        left = Math.max(1, mobs.size());
    }

    private static ListTag write(Set<UUID> ids) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(NbtUtils.createUUID(id)));
        return list;
    }

    private static void read(CompoundTag tag, String name, Set<UUID> into) {
        into.clear();
        for (Tag id : tag.getList(name, Tag.TAG_INT_ARRAY)) {
            if (((net.minecraft.nbt.IntArrayTag) id).size() == 4) {
                into.add(NbtUtils.loadUUID(id));
            }
        }
    }
}
