package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.rival.Rival;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** Draws a guardian of ours: its runes light it a little, and it dies in its own way instead of falling over in red. */
class SwornRenderer<T extends Rival, M extends RivalModel<T>> extends RivalRenderer<T, M> {
    private final int dies;
    private final int lit;

    /**
     * @param dies ticks it takes
     * @param lit  the light it has at least, from 0 to 15
     */
    SwornRenderer(EntityRendererProvider.Context context, M model, String name, String shine, int dies, int lit) {
        super(context, model, name, shine);
        this.dies = dies;
        this.lit = lit;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        int death = entity.deathTime;
        model.dying = death > 0 ? Mth.clamp((death + partialTick) / dies, 0, 1) : 0;
        int hurt = entity.hurtTime;
        if (death > 0) {
            entity.deathTime = 0; // Minecraft would lay it on its side and paint it red until the end.
            entity.hurtTime = 0;
        }
        try {
            super.render(entity, yaw, partialTick, pose, buffers, light);
        } finally {
            entity.deathTime = death;
            entity.hurtTime = hurt;
            model.dying = 0;
        }
    }

    @Override
    protected int getBlockLightLevel(T entity, BlockPos pos) {
        return Math.max(lit, super.getBlockLightLevel(entity, pos));
    }
}
