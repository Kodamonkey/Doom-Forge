package dev.doomforge.rival.client;

import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of Ysra: veils the colour of ash from a tall headdress to the floor, lace over the face with two green eyes
 * behind it, five long needles at her back and nothing under the gown. Painted by {@code tools/art/sworn.py}.
 */
final class YsraShape {
    private YsraShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("waist", 78, 46, -3, -3, -2, 6, 3, 4, 0.1F)
                .box("girdle", 52, 46, -4, -0.8F, -2.5F, 8, 2, 5, 0.1F)
                .box("gown", 94, 20, -4.5F, 1, -3, 9, 6, 6, 0)
                .joint("skirt_front", "hips", 0, 6, -2.6F)
                .box("skirt", 0, 34, -6, 0, -0.5F, 12, 11, 1, 0)
                .joint("skirt_back", "hips", 0, 6, 2.6F)
                .box("train", 80, 0, -6.5F, 0, -0.5F, 13, 14, 1, 0)
                .joint("skirt_right", "hips", -4.2F, 6, 0, 0, 0, 16)
                .box("skirt_side", 0, 0, -0.5F, 0, -4.5F, 1, 11, 9, 0)
                .joint("skirt_left", "hips", 4.2F, 6, 0, 0, 0, -16)
                .box("skirt_side", 0, 0, -0.5F, 0, -4.5F, 1, 11, 9, 0)

                .joint("torso", "hips", 0, 0, 0)
                .box("bodice", 24, 20, -3.5F, -12, -2, 7, 10, 4, 0.1F)
                .box("yoke", 70, 34, -5, -12.8F, -3, 10, 4, 6, 0)
                .box("brooch", 12, 56, -1.5F, -10.4F, -3.7F, 3, 4, 1, 0)
                .joint("wing_right", "torso", -4, -11.6F, 0, 0, 0, 24)
                .box("wing", 98, 46, -4.5F, -1.5F, -2.5F, 5, 2, 5, 0)
                .joint("wing_left", "torso", 4, -11.6F, 0, 0, 0, -24)
                .box("wing", 98, 46, -0.5F, -1.5F, -2.5F, 5, 2, 5, 0)
                .joint("cape", "torso", 0, -12, 2.9F)
                .box("veil_back", 70, 20, -5.5F, 0, 0, 11, 12, 1, 0)
                .joint("cape_low", "cape", 0, 12, 0)
                .box("veil_low", 0, 20, -5.5F, 0, 0, 11, 13, 1, 0)

                .joint("halo", "torso", 0, -10, 4.8F)
                .box("hub", 26, 56, -1.5F, -1.5F, -0.5F, 3, 3, 1, 0)
                .joint("needle_1", "halo", 0, 0, 0)
                .box("needle", 76, 0, -0.5F, -21, -0.5F, 1, 15, 1, 0)
                .box("eye", 20, 56, -1, -6, -0.5F, 2, 4, 1, 0)
                .joint("needle_2", "halo", 0, 0, 0)
                .box("needle", 76, 0, -0.5F, -21, -0.5F, 1, 15, 1, 0)
                .box("eye", 20, 56, -1, -6, -0.5F, 2, 4, 1, 0)
                .joint("needle_3", "halo", 0, 0, 0)
                .box("needle", 76, 0, -0.5F, -21, -0.5F, 1, 15, 1, 0)
                .box("eye", 20, 56, -1, -6, -0.5F, 2, 4, 1, 0)
                .joint("needle_4", "halo", 0, 0, 0)
                .box("needle", 76, 0, -0.5F, -21, -0.5F, 1, 15, 1, 0)
                .box("eye", 20, 56, -1, -6, -0.5F, 2, 4, 1, 0)
                .joint("needle_5", "halo", 0, 0, 0)
                .box("needle", 76, 0, -0.5F, -21, -0.5F, 1, 15, 1, 0)
                .box("eye", 20, 56, -1, -6, -0.5F, 2, 4, 1, 0)

                .joint("head", "torso", 0, -12.4F, 0)
                .box("neck", 0, 56, -1.5F, -1, -1.5F, 3, 2, 3, 0)
                .box("face", 46, 20, -3, -7, -3, 6, 7, 6, 0)
                .box("shroud", 34, 0, -3.5F, -8, -3.5F, 7, 9, 7, 0.15F)
                .box("diadem", 38, 34, -4, -8.4F, -4.1F, 8, 2, 8, 0.05F)
                .joint("lace", "head", 0, -6.4F, -4, -4, 0, 0)
                .box("lace", 0, 46, -3.5F, 0, -0.5F, 7, 9, 1, 0)
                .joint("veil_right", "head", -4, -7, 0.4F, 0, 0, 5)
                .box("veil_side", 20, 0, -0.5F, 0, -3, 1, 13, 6, 0)
                .joint("veil_left", "head", 4, -7, 0.4F, 0, 0, -5)
                .box("veil_side", 20, 0, -0.5F, 0, -3, 1, 13, 6, 0)
                .joint("peak", "head", 0, -8, 0.4F, -24, 0, 0)
                .box("peak", 102, 34, -2.5F, -5, -2.5F, 5, 5, 5, 0)
                .box("peak_high", 40, 46, -1.5F, -10, -1.5F, 3, 5, 3, 0)
                .joint("veil_high", "peak", 0, -9.4F, 1.4F, 30, 0, 0)
                .box("veil_high", 62, 0, -3, 0, -0.5F, 6, 15, 1, 0)

                .joint("right_arm", "torso", -4.6F, -10.5F, 0)
                .box("sleeve", 28, 46, -2.5F, -1.5F, -1.5F, 3, 6, 3, 0.2F)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("cuff", 16, 46, -1.5F, 0, -1.5F, 3, 6, 3, 0.35F)
                .box("hand", 118, 46, -1, 6, -1, 2, 4, 2, 0)
                .joint("fall_right", "right_forearm", 0, 3.5F, 0)
                .box("sleeve_fall", 26, 34, -2.5F, 0, -0.5F, 5, 11, 1, 0)
                .joint("left_arm", "torso", 4.6F, -10.5F, 0)
                .box("sleeve", 28, 46, -0.5F, -1.5F, -1.5F, 3, 6, 3, 0.2F)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("cuff", 16, 46, -1.5F, 0, -1.5F, 3, 6, 3, 0.35F)
                .box("hand", 118, 46, -1, 6, -1, 2, 4, 2, 0)
                .joint("fall_left", "left_forearm", 0, 3.5F, 0)
                .box("sleeve_fall", 26, 34, -2.5F, 0, -0.5F, 5, 11, 1, 0)

                .joint("right_leg", "hips", -2, 0, 0)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .joint("left_leg", "hips", 2, 0, 0)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .bake(128, 128);
    }
}
