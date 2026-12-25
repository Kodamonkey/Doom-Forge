package dev.doomforge.ruin.foundry;

import dev.doomforge.ruin.foundry.core.DoorShape;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * The great door and the hall behind it. It opens once, when all its crucibles burn or when somebody touches it
 * from inside, and stays open. When the guardian of the hall dies its walls can be broken.
 */
public final class FoundryDoorEntity extends BlockEntity {
    /** Blocks of the hall looked at each tick once its walls give in. */
    private static final int LOOSENED = 700;
    private static final long NEVER = Long.MIN_VALUE;

    /** @param at game time it caught fire, for the seal that answers it */
    private record Fire(BlockPos crucible, long at) {
    }

    private final List<BlockPos> crucibles = new ArrayList<>();
    private final List<Fire> lit = new ArrayList<>();
    private long openedAt = NEVER;
    /** Only this block is left of it, out of the way. */
    private boolean gone;
    private BoundingBox hall;
    /** Blocks of the hall already loosened, or -1 while its guardian lives. */
    private int loosened = -1;

    public FoundryDoorEntity(BlockPos pos, BlockState state) {
        super(FoundryBlocks.DOOR_ENTITY.get(), pos, state);
    }

    /** @param hall everything its unbreakable walls enclose, with them */
    public void bind(List<BlockPos> itsCrucibles, BoundingBox hall) {
        crucibles.clear();
        crucibles.addAll(itsCrucibles);
        this.hall = hall;
        setChanged();
    }

    public Direction facing() {
        return getBlockState().getValue(FoundryDoorBlock.FACING);
    }

    public int missing() {
        return Math.max(0, crucibles.size() - lit.size());
    }

    public boolean isOpen() {
        return openedAt != NEVER;
    }

    /** Whether nothing is left of it to draw. */
    public boolean isGone() {
        return gone;
    }

    /** Ticks since it started to open. */
    public double opening(double gameTime) {
        return isOpen() ? gameTime - openedAt : 0;
    }

    /** From 0 to 1: how much its first or its second seal shines. */
    public float seal(int index, double gameTime) {
        if (isOpen()) {
            return 1;
        }
        return index < lit.size() ? (float) Math.clamp((gameTime - lit.get(index).at) / 30, 0.0, 1.0) : 0;
    }

    /** A crucible burns. Returns how many are missing. */
    int kindle(ServerLevel level, BlockPos crucible) {
        if (crucibles.contains(crucible) && lit.stream().noneMatch(f -> f.crucible.equals(crucible))) {
            lit.add(new Fire(crucible, level.getGameTime()));
            level.playSound(null, getBlockPos(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 3, 0.5F);
            if (missing() == 0) {
                open(level);
            }
            sync(level);
        }
        return missing();
    }

    void touched(ServerLevel level, Player player) {
        if (isOpen()) {
            return;
        }
        // One that was lit while this chunk could not be reached.
        for (BlockPos crucible : List.copyOf(crucibles)) {
            BlockState state = level.getBlockState(crucible);
            if (state.getBlock() instanceof CrucibleBlock && state.getValue(CrucibleBlock.LIT)) {
                kindle(level, crucible);
            }
        }
        if (isOpen()) {
            return;
        }
        Vec3 from = player.position().subtract(Vec3.atCenterOf(getBlockPos()));
        if (from.dot(Vec3.atLowerCornerOf(facing().getNormal())) < 0) {
            // Nobody is ever locked in.
            open(level);
            sync(level);
            return;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5F, 0.5F);
        int missing = missing();
        player.displayClientMessage(Component.translatable("message.doomforge.foundry_door."
                + (missing == 1 ? "one" : "many"), missing), true);
    }

    private void open(ServerLevel level) {
        openedAt = level.getGameTime();
        level.playSound(null, getBlockPos(), SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 4, 0.5F);
        level.playSound(null, getBlockPos(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 3, 0.5F);
    }

    void tick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (isOpen() && !gone) {
            rise(server, opening(server.getGameTime()));
        }
        if (loosened >= 0 && hall != null) {
            loosen(server);
        }
    }

    private void rise(ServerLevel level, double ticks) {
        BlockPos foot = getBlockPos().below(DoorShape.HEIGHT - 1);
        Direction across = facing().getClockWise();
        boolean done = DoorShape.done(ticks);
        for (int row = 0; row < DoorShape.HEIGHT; row++) {
            if (!DoorShape.free(row, ticks)) {
                break;
            }
            for (int column = -(DoorShape.WIDTH / 2); column <= DoorShape.WIDTH / 2; column++) {
                BlockPos at = foot.relative(across, column).above(row);
                BlockState state = level.getBlockState(at);
                if (!(state.getBlock() instanceof FoundryDoorBlock)) {
                    continue;
                }
                if (done && !at.equals(getBlockPos())) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                } else if (!state.getValue(FoundryDoorBlock.OPEN)) {
                    level.setBlock(at, state.setValue(FoundryDoorBlock.OPEN, true), Block.UPDATE_ALL);
                }
            }
        }
        long time = level.getGameTime();
        double x = foot.getX() + 0.5;
        double z = foot.getZ() + 0.5;
        if (ticks >= DoorShape.WAIT && !done) {
            if (time % 9 == 0) {
                level.playSound(null, foot, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.6F, 0.5F);
                level.playSound(null, foot, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 2, 0.5F);
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, FoundryBlocks.PLATE.get().defaultBlockState()),
                    x, foot.getY() + DoorShape.HEIGHT - 0.2, z, 4, across.getStepX() * 1.3 + 0.2, 0, across.getStepZ() * 1.3 + 0.2, 0);
            level.sendParticles(ParticleTypes.CLOUD, x, foot.getY() + 0.1, z, 2, across.getStepX() * 1.3 + 0.2, 0.05,
                    across.getStepZ() * 1.3 + 0.2, 0.02);
        }
        if (done) {
            gone = true;
            level.playSound(null, foot, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.5F, 0.5F);
            sync(level);
        }
    }

    /** Whether that place belongs to its hall. */
    boolean holds(BlockPos pos) {
        return hall != null && hall.isInside(pos);
    }

    /** The guardian is dead: the way out opens and the walls stop resisting. */
    void release(ServerLevel level) {
        if (loosened < 0) {
            loosened = 0;
            if (!isOpen()) {
                open(level);
            }
            sync(level);
        }
    }

    private void loosen(ServerLevel level) {
        int wide = hall.getXSpan();
        int deep = hall.getZSpan();
        int all = wide * deep * hall.getYSpan();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < LOOSENED && loosened < all; i++, loosened++) {
            at.set(hall.minX() + loosened % wide, hall.minY() + loosened / (wide * deep), hall.minZ() + loosened / wide % deep);
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof PlateBlock && state.getValue(PlateBlock.SEALED)) {
                level.setBlock(at, state.setValue(PlateBlock.SEALED, false), Block.UPDATE_CLIENTS);
            }
        }
        if (loosened >= all) {
            // Nothing left to look after.
            hall = null;
        }
        setChanged();
    }

    private void sync(ServerLevel level) {
        setChanged();
        level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        crucibles.clear();
        for (Tag each : tag.getList("crucibles", Tag.TAG_COMPOUND)) {
            NbtUtils.readBlockPos((CompoundTag) each, "pos").ifPresent(crucibles::add);
        }
        lit.clear();
        for (Tag each : tag.getList("lit", Tag.TAG_COMPOUND)) {
            NbtUtils.readBlockPos((CompoundTag) each, "pos")
                    .ifPresent(pos -> lit.add(new Fire(pos, ((CompoundTag) each).getLong("at"))));
        }
        openedAt = tag.contains("opened_at") ? tag.getLong("opened_at") : NEVER;
        gone = tag.getBoolean("gone");
        int[] box = tag.getIntArray("hall");
        hall = box.length == 6 ? new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]) : null;
        loosened = tag.contains("loosened") ? tag.getInt("loosened") : -1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag all = new ListTag();
        for (BlockPos crucible : crucibles) {
            all.add(at(crucible));
        }
        tag.put("crucibles", all);
        ListTag burning = new ListTag();
        for (Fire fire : lit) {
            CompoundTag each = at(fire.crucible);
            each.putLong("at", fire.at);
            burning.add(each);
        }
        tag.put("lit", burning);
        if (isOpen()) {
            tag.putLong("opened_at", openedAt);
        }
        tag.putBoolean("gone", gone);
        if (hall != null) {
            tag.putIntArray("hall", new int[] {hall.minX(), hall.minY(), hall.minZ(), hall.maxX(), hall.maxY(), hall.maxZ()});
        }
        tag.putInt("loosened", loosened);
    }

    private static CompoundTag at(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.put("pos", NbtUtils.writeBlockPos(pos));
        return tag;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
