package dev.doomforge.ruin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Which words a stele has. One put down by hand has those that its place chooses. */
public final class SteleEntity extends BlockEntity {
    private String text;

    public SteleEntity(BlockPos pos, BlockState state) {
        super(RuinRegistry.STELE_ENTITY.get(), pos, state);
        text = Steles.TEXTS.get(Math.floorMod(pos.hashCode(), Steles.TEXTS.size()));
    }

    public String text() {
        return text;
    }

    void write(String text) {
        this.text = text;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("text", text);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.getString("text").isEmpty()) {
            text = tag.getString("text");
        }
    }
}
