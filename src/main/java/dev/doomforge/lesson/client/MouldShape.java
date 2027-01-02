package dev.doomforge.lesson.client;

import dev.doomforge.rival.client.Sculpt;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of the Mould: somebody of ash, without a face and with their hair tied in a knot, holding a practice sword that
 * has six strokes drawn on it, and one of them is missing. Painted by {@code tools/art/mould.py}.
 */
final class MouldShape {
    private MouldShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("rope", 104, 16, -4, -1.6F, -2, 8, 2, 4, 0.4F)
                .joint("skirt_front", "hips", 0, 0, -2.1F)
                .box("rag", 86, 16, -4, 0, -0.5F, 8, 6, 1, 0.15F)
                .joint("skirt_back", "hips", 0, 0, 2.1F)
                .box("rag", 86, 16, -4, 0, -0.5F, 8, 6, 1, 0.15F)

                .joint("torso", "hips", 0, 0, 0)
                .box("trunk", 62, 0, -4, -12, -2, 8, 12, 4, 0)
                .box("chest", 0, 16, -4, -12, -2.5F, 8, 6, 5, 0.3F)

                .joint("head", "torso", 0, -12.2F, 0)
                .box("blank", 0, 0, -4, -8, -4, 8, 8, 8, -0.25F)
                .box("scalp", 86, 0, -4, -8, -4, 8, 4, 8, 0.15F)
                .joint("knot", "head", 0, -6.5F, 4.4F, -14, 0, 0)
                .box("bun", 0, 27, -1.5F, -1.5F, -0.5F, 3, 3, 3, 0.2F)

                .joint("right_arm", "torso", -5, -10, 0)
                .box("upper_arm", 72, 16, -2, -2, -2, 3, 6, 4, 0)
                .joint("right_forearm", "right_arm", -0.5F, 4, 0)
                .box("lower_arm", 26, 16, -1.5F, -1, -2, 3, 7, 4, -0.15F)
                .joint("weapon", "right_forearm", 0, 5, 0)
                .box("grip", 12, 27, -0.5F, -0.5F, -1.5F, 1, 1, 5, 0.15F)
                .box("cross", 24, 27, -0.5F, -2, -2.5F, 1, 4, 1, 0.2F)
                .box("blade", 32, 0, -0.5F, -1, -16.5F, 1, 2, 14, 0)

                .joint("left_arm", "torso", 5, -10, 0)
                .box("upper_arm", 72, 16, -1, -2, -2, 3, 6, 4, 0)
                .joint("left_forearm", "left_arm", 0.5F, 4, 0)
                .box("lower_arm", 26, 16, -1.5F, -1, -2, 3, 7, 4, -0.15F)

                .joint("right_leg", "hips", -2, 0, 0)
                .box("thigh", 56, 16, -2, 0, -2, 4, 6, 4, 0)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("shin", 40, 16, -2, 0, -2, 4, 6, 4, -0.1F)
                .joint("left_leg", "hips", 2, 0, 0)
                .box("thigh", 56, 16, -2, 0, -2, 4, 6, 4, 0)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("shin", 40, 16, -2, 0, -2, 4, 6, 4, -0.1F)
                .bake(128, 128);
    }
}
