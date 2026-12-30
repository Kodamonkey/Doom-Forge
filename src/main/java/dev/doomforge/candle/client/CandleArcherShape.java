package dev.doomforge.candle.client;

import dev.doomforge.rival.client.Sculpt;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of the archer: thin, under a pointed hood and a cloak to the ankles, with a bow as long as its legs. Its candle is a
 * thin one over the hood. Painted by {@code tools/art/candle.py}.
 */
final class CandleArcherShape {
    private CandleArcherShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 62, 27, -3, -1.4F, -1.5F, 6, 2, 3, 0.3F)
                .joint("skirt_front", "hips", 0, 0, -1.7F)
                .box("skirt", 24, 27, -3, 0, -0.5F, 6, 6, 1, 0.1F)
                .joint("skirt_back", "hips", 0, 0, 1.7F)
                .box("skirt", 24, 27, -3, 0, -0.5F, 6, 6, 1, 0.1F)

                .joint("torso", "hips", 0, 0, 0)
                .box("jerkin", 0, 0, -3, -14, -1.5F, 6, 14, 3, 0.1F)
                .box("cowl", 30, 17, -4.5F, -14.6F, -2.5F, 9, 4, 5, 0)
                .joint("cape", "torso", 0, -13, 2)
                .box("cloak", 96, 0, -4, 0, 0, 8, 12, 1, 0)
                .joint("cape_low", "cape", 0, 12, 0)
                .box("cloak_low", 0, 17, -4, 0, 0, 8, 9, 1, 0)
                .joint("quiver", "torso", -1, -9, 3.6F, 0, 0, 24)
                .box("quiver", 118, 0, -1.5F, -5, -1, 3, 10, 2, 0)
                .box("feathers", 80, 27, -1.5F, -8, -1, 3, 3, 2, -0.1F)

                .joint("head", "torso", 0, -14.2F, 0)
                .box("face", 72, 0, -3, -7, -3, 6, 7, 6, 0)
                .box("hood", 18, 0, -3.5F, -8, -3.5F, 7, 9, 7, 0.25F)
                .joint("peak", "head", 0, -7.6F, 1, -38, 0, 0)
                .box("peak", 92, 17, -2, -5, -2, 4, 5, 4, 0)
                .joint("candle", "head", 0, -8, -2.6F)
                .box("wax", 38, 27, -0.5F, -6, -0.5F, 1, 6, 1, 0.25F)
                .joint("flame", "candle", 0, -6.3F, 0)
                .box("flame", 54, 27, -1, -4, -1, 2, 4, 2, -0.2F)

                .joint("right_arm", "torso", -4, -12, 0)
                .box("sleeve", 0, 27, -2, -1.5F, -1.5F, 3, 6, 3, 0.15F)
                .joint("right_forearm", "right_arm", -0.5F, 4.4F, 0)
                .box("forearm", 18, 17, -1.5F, -0.5F, -1.5F, 3, 7, 3, -0.1F)
                .joint("weapon", "right_forearm", 0, 5.6F, 0)
                .box("grip", 100, 27, -0.5F, -0.5F, -1, 1, 1, 3, 0.1F)
                .box("knife", 76, 17, -0.5F, -1, -8, 1, 2, 7, -0.1F)

                .joint("left_arm", "torso", 4, -12, 0)
                .box("sleeve", 0, 27, -1, -1.5F, -1.5F, 3, 6, 3, 0.15F)
                .joint("left_forearm", "left_arm", 0.5F, 4.4F, 0)
                .box("forearm", 18, 17, -1.5F, -0.5F, -1.5F, 3, 7, 3, -0.1F)
                .joint("bow", "left_forearm", 0, 6, 0)
                .box("bow_grip", 42, 27, -0.5F, -0.5F, -2.5F, 1, 1, 5, 0.25F)
                .joint("limb_up", "bow", 0, 0, -2.4F, -18, 0, 0)
                .box("limb", 58, 17, -0.5F, -0.5F, -8, 1, 1, 8, 0.1F)
                .joint("limb_up_end", "limb_up", 0, 0, -7.8F, 26, 0, 0)
                .box("limb_end", 90, 27, -0.5F, -0.5F, -4, 1, 1, 4, 0)
                .joint("limb_low", "bow", 0, 0, 2.4F, 18, 180, 0)
                .box("limb", 58, 17, -0.5F, -0.5F, -8, 1, 1, 8, 0.1F)
                .joint("limb_low_end", "limb_low", 0, 0, -7.8F, 26, 0, 0)
                .box("limb_end", 90, 27, -0.5F, -0.5F, -4, 1, 1, 4, 0)
                .joint("string_up", "bow", 0, -2.2F, -12)
                .box("string", 46, 0, -0.5F, -0.5F, 0, 1, 1, 12, -0.38F)
                .joint("string_low", "bow", 0, -2.2F, 12, 0, 180, 0)
                .box("string", 46, 0, -0.5F, -0.5F, 0, 1, 1, 12, -0.38F)
                .joint("arrow", "bow", 0, -2, 0)
                .box("shaft", 114, 0, -0.5F, -1, -0.5F, 1, 12, 1, -0.3F)
                .box("arrow_head", 108, 27, -0.5F, 11, -0.5F, 1, 2, 1, 0.1F)

                .joint("right_leg", "hips", -1.6F, 0, 0)
                .box("thigh", 12, 27, -1.5F, 0, -1.5F, 3, 6, 3, 0)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("shin", 108, 17, -1.5F, 0, -1.5F, 3, 6, 3, 0.05F)
                .joint("left_leg", "hips", 1.6F, 0, 0)
                .box("thigh", 12, 27, -1.5F, 0, -1.5F, 3, 6, 3, 0)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("shin", 108, 17, -1.5F, 0, -1.5F, 3, 6, 3, 0.05F)
                .bake(128, 128);
    }
}
