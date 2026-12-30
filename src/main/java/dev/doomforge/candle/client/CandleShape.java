package dev.doomforge.candle.client;

import dev.doomforge.rival.client.Sculpt;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of a common soldier of the candle: bareheaded, in a short tunic, with one thick candle on its forehead and a short
 * curved sword. Painted by {@code tools/art/candle.py}.
 */
final class CandleShape {
    private CandleShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 98, 16, -4, -1.6F, -2, 8, 2, 4, 0.35F)
                .joint("skirt_front", "hips", 0, 0, -2.1F)
                .box("tunic_low", 0, 26, -4, 0, -0.5F, 8, 5, 1, 0.15F)
                .joint("skirt_back", "hips", 0, 0, 2.1F)
                .box("tunic_low", 0, 26, -4, 0, -0.5F, 8, 5, 1, 0.15F)

                .joint("torso", "hips", 0, 0, 0)
                .box("tunic", 32, 0, -4, -12, -2, 8, 12, 4, 0.1F)
                .box("collar", 48, 16, -4.5F, -13, -2.5F, 9, 3, 5, 0.1F)

                .joint("head", "torso", 0, -12.4F, 0)
                .box("face", 0, 0, -4, -8, -4, 8, 8, 8, 0)
                .box("band", 92, 0, -4, -7.4F, -4, 8, 2, 8, 0.4F)
                .joint("candle", "head", 0, -6.4F, -4.4F)
                .box("socket", 52, 26, -1.5F, -1, -1.5F, 3, 2, 2, 0.15F)
                .box("wax", 90, 16, -1, -7, -1.5F, 2, 6, 2, 0.15F)
                .joint("flame", "candle", 0, -7.3F, -0.5F)
                .box("flame", 30, 26, -1, -4, -1, 2, 4, 2, 0)

                .joint("right_arm", "torso", -5, -10, 0)
                .box("sleeve", 32, 16, -3, -2, -2, 4, 5, 4, 0.2F)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("forearm", 76, 0, -2, -1, -2, 4, 7, 4, -0.15F)
                .joint("weapon", "right_forearm", 0, 5, 0)
                .box("grip", 18, 26, -0.5F, -0.5F, -2, 1, 1, 5, 0.15F)
                .box("cross", 46, 26, -1, -2, -3, 2, 4, 1, 0)
                .box("blade", 56, 0, -0.5F, -1, -12, 1, 2, 9, 0)
                .joint("curve", "weapon", 0, 0, -11.6F, 14, 0, 0)
                .box("point", 76, 16, -0.5F, -1, -6, 1, 2, 6, 0)

                .joint("left_arm", "torso", 5, -10, 0)
                .box("sleeve", 32, 16, -1, -2, -2, 4, 5, 4, 0.2F)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("forearm", 76, 0, -2, -1, -2, 4, 7, 4, -0.15F)
                .joint("stub", "left_forearm", 0, 6, 0)
                .box("wax_stub", 38, 26, -1, -2, -1, 2, 4, 2, 0)

                .joint("right_leg", "hips", -2, 0, 0)
                .box("thigh", 16, 16, -2, 0, -2, 4, 6, 4, 0)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("shin", 0, 16, -2, 0, -2, 4, 6, 4, -0.05F)
                .joint("left_leg", "hips", 2, 0, 0)
                .box("thigh", 16, 16, -2, 0, -2, 4, 6, 4, 0)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("shin", 0, 16, -2, 0, -2, 4, 6, 4, -0.05F)
                .bake(128, 128);
    }
}
