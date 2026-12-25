package dev.doomforge.ruin.foundry;

import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.ruin.foundry.core.Room;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Knows which door it opens, and wakes the lamps of its room when it catches fire. */
public final class CrucibleEntity extends BlockEntity {
    /** Everybody this close is told. */
    private static final double HEARD = 64;
    private static final int LOW = -4;
    private static final int HIGH = 11;
    /** How far the light has got, in blocks. */
    private int spread;
    @Nullable
    private BlockPos door;

    public CrucibleEntity(BlockPos pos, BlockState state) {
        super(FoundryBlocks.CRUCIBLE_ENTITY.get(), pos, state);
    }

    public void setDoor(@Nullable BlockPos heart) {
        door = heart;
        setChanged();
    }

    void light(ServerLevel level) {
        BlockPos pos = getBlockPos();
        level.setBlockAndUpdate(pos, getBlockState().setValue(CrucibleBlock.LIT, true));
        spread = 1;
        setChanged();
        level.scheduleTick(pos, getBlockState().getBlock(), 4);
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.1;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.FLAME, x, y + 0.6, z, 90, 0.18, 0.7, 0.18, 0.06);
        level.sendParticles(ParticleTypes.LAVA, x, y, z, 24, 0.3, 0.1, 0.3, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 2, z, 20, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.6F, 0.5F);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2, 0.5F);

        // It may be some chunks away; asking for it loads it.
        int missing = door != null && level.getBlockEntity(door) instanceof FoundryDoorEntity heart
                ? heart.kindle(level, pos) : -1;
        Component detail = missing < 0 ? Component.empty() : missing == 0
                ? Component.translatable("notice.doomforge.crucible.open")
                : Component.translatable("notice.doomforge.crucible.missing." + (missing == 1 ? "one" : "many"), missing);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(Vec3.atCenterOf(pos)) < HEARD * HEARD) {
                NoticePayload.send(player, NoticePayload.Kind.EMBER, Component.translatable("notice.doomforge.crucible"), detail);
            }
        }
    }

    /** One step of the light: from the middle of the room to its corners. */
    void spread(ServerLevel level) {
        BlockPos pos = getBlockPos();
        boolean any = false;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-Room.HALF, LOW, -Room.HALF), pos.offset(Room.HALF, HIGH, Room.HALF))) {
            double far = Math.sqrt(at.distSqr(pos));
            if (far >= spread + 2 || far < spread) {
                continue;
            }
            BlockState lamp = level.getBlockState(at);
            if (lamp.getBlock() instanceof LampBlock && !lamp.getValue(LampBlock.LIT)) {
                level.setBlockAndUpdate(at, lamp.setValue(LampBlock.LIT, true));
                any = true;
            }
        }
        if (any) {
            level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.2F, 0.5F + spread * 0.04F);
        }
        spread += 2;
        setChanged();
        if (spread < 2 * Room.HALF) {
            level.scheduleTick(pos, getBlockState().getBlock(), 3);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        door = NbtUtils.readBlockPos(tag, "door").orElse(null);
        spread = tag.getInt("spread");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (door != null) {
            tag.put("door", NbtUtils.writeBlockPos(door));
        }
        tag.putInt("spread", spread);
    }
}
