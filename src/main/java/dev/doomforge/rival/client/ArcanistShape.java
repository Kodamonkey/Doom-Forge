package dev.doomforge.rival.client;

import net.minecraft.client.model.geom.builders.LayerDefinition;

/** The body of an arcanist: a hood with nothing inside but two eyes, a torn robe with wide sleeves and a chained book. */
final class ArcanistShape {
    private ArcanistShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("sash", 58, 41, -4, -3, -2, 8, 3, 4, 0.55F)
                .joint("skirt_front", "hips", 0, -0.5F, -2.2F)
                .box("skirt_front", 54, 18, -4.5F, 0, -0.5F, 9, 11, 1, 0)
                .joint("skirt_back", "hips", 0, -0.5F, 2.2F)
                .box("skirt_back", 34, 18, -4.5F, 0, -0.5F, 9, 11, 1, 0)
                .joint("skirt_right", "hips", -4, -0.5F, 0, 0, 0, 5)
                .box("skirt_side", 60, 0, -0.5F, 0, -2.5F, 1, 11, 5, 0)
                .joint("skirt_left", "hips", 4, -0.5F, 0, 0, 0, -5)
                .box("skirt_side", 60, 0, -0.5F, 0, -2.5F, 1, 11, 5, 0)
                .joint("sash_end", "hips", -1.5F, -0.5F, -3)
                .box("sash_end", 110, 30, -1.5F, 0, -0.5F, 3, 9, 1, -0.1F)
                .joint("book", "hips", 4.8F, 0, -0.5F, 0, 0, -8)
                .box("book", 0, 30, -0.5F, 0, -2.5F, 2, 6, 5, 0)

                .joint("torso", "hips", 0, 0, 0)
                .box("robe", 36, 0, -4, -12, -2, 8, 12, 4, 0.2F)
                .box("mantle", 0, 18, -5.5F, -12.6F, -3, 11, 6, 6, 0)
                .box("clasp", 106, 41, -1.5F, -10.5F, -3.7F, 3, 3, 1, 0)
                .joint("cape", "torso", 0, -11, 2.8F)
                .box("cape", 98, 18, -5, 0, 0, 10, 10, 1, 0)
                .joint("cape_low", "cape", 0, 10, 0)
                .box("cape_low", 0, 41, -5, 0, 0, 10, 8, 1, 0)

                .joint("head", "torso", 0, -12, 0)
                .box("face", 72, 0, -3.5F, -7, -3.4F, 7, 7, 7, 0)
                .box("hood", 0, 0, -4.5F, -8.4F, -4.8F, 9, 9, 9, 0)
                .box("hood_rim", 14, 30, -2.5F, -9.3F, -5.4F, 5, 1, 9, 0)
                .joint("hood_back", "head", 0, -8, 3, -28, 0, 0)
                .box("hood_back", 74, 18, -3.5F, -0.6F, -1, 7, 6, 5, 0)
                .joint("hood_tip", "hood_back", 0, 0, 3.5F, -26, 0, 0)
                .box("hood_tip", 22, 41, -2, 0, -0.5F, 4, 4, 5, 0)

                .joint("right_arm", "torso", -5, -10, 0)
                .box("sleeve", 78, 30, -3, -2, -2, 4, 6, 4, 0.2F)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("cuff", 42, 30, -2.5F, -0.8F, -2.5F, 5, 5, 5, 0.1F)
                .box("cuff_low", 40, 41, -2.5F, 1.4F, 1.5F, 5, 4, 4, 0.2F)
                .box("hand", 82, 41, -1.5F, 4, -1.5F, 3, 3, 3, 0)
                .joint("left_arm", "torso", 5, -10, 0)
                .box("sleeve", 78, 30, -1, -2, -2, 4, 6, 4, 0.2F)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("cuff", 42, 30, -2.5F, -0.8F, -2.5F, 5, 5, 5, 0.1F)
                .box("cuff_low", 40, 41, -2.5F, 1.4F, 1.5F, 5, 4, 4, 0.2F)
                .box("hand", 82, 41, -1.5F, 4, -1.5F, 3, 3, 3, 0)

                .joint("right_leg", "hips", -2, 0, 0)
                .box("thigh", 94, 30, -2, 0, -2, 4, 6, 4, -0.1F)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("boot", 62, 30, -2, 0, -2, 4, 6, 4, 0)
                .box("toe", 94, 41, -2, 4, -3.5F, 4, 2, 2, 0)
                .joint("left_leg", "hips", 2, 0, 0)
                .box("thigh", 94, 30, -2, 0, -2, 4, 6, 4, -0.1F)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("boot", 62, 30, -2, 0, -2, 4, 6, 4, 0)
                .box("toe", 94, 41, -2, 4, -3.5F, 4, 2, 2, 0)
                .bake(128, 128);
    }
}
