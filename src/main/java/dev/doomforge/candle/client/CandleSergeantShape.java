package dev.doomforge.candle.client;

import dev.doomforge.rival.client.Sculpt;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of the sergeant: broad, in a long coat with iron on its shoulders, a crown of three candles, a staff longer than
 * itself and a bell that is at its belt until it rings. Painted by {@code tools/art/candle.py}.
 */
final class CandleSergeantShape {
    private CandleSergeantShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 86, 43, -5, -1.8F, -2.5F, 10, 2, 5, 0.35F)
                .joint("belt_bell", "hips", 5, 0.6F, -2)
                .box("bell", 18, 53, -1.5F, 0, -1.5F, 3, 3, 3, 0.2F)
                .joint("skirt_front", "hips", 0, 0, -2.6F)
                .box("coat_low", 76, 31, -5, 0, -0.5F, 10, 9, 1, 0.1F)
                .joint("skirt_back", "hips", 0, 0, 2.6F)
                .box("coat_low", 76, 31, -5, 0, -0.5F, 10, 9, 1, 0.1F)

                .joint("torso", "hips", 0, 0, 0)
                .box("coat", 62, 0, -5, -12, -2.5F, 10, 12, 5, 0.1F)
                .box("plate", 60, 43, -4, -11.4F, -3.2F, 8, 7, 1, 0.1F)
                .box("collar", 32, 43, -4, -13.6F, -3, 8, 3, 6, 0.1F)

                .joint("head", "torso", 0, -12.6F, 0)
                .box("face", 92, 0, -4, -8, -4, 8, 8, 8, 0)
                .box("beard", 0, 53, -3.5F, -2.4F, -4.8F, 7, 5, 2, 0)
                .joint("crown", "head", 0, -6.8F, 0)
                .box("crown", 0, 31, -4.5F, -2, -4.5F, 9, 3, 9, 0.1F)
                .joint("candle", "crown", 0, -1.6F, -4)
                .box("wax", 78, 43, -1, -6, -1, 2, 6, 2, 0.1F)
                .joint("flame", "candle", 0, -6.2F, 0)
                .box("flame", 42, 53, -1, -4, -1, 2, 4, 2, 0)
                .joint("candle_right", "crown", -4, -1.6F, 0, 0, 0, -10)
                .box("wax_short", 50, 53, -1, -4, -1, 2, 4, 2, 0.1F)
                .joint("flame_right", "candle_right", 0, -4.2F, 0)
                .box("flame", 42, 53, -1, -4, -1, 2, 4, 2, 0)
                .joint("candle_left", "crown", 4, -1.6F, 0, 0, 0, 10)
                .box("wax_short", 50, 53, -1, -4, -1, 2, 4, 2, 0.1F)
                .joint("flame_left", "candle_left", 0, -4.2F, 0)
                .box("flame", 42, 53, -1, -4, -1, 2, 4, 2, 0)

                .joint("right_arm", "torso", -6, -10, 0)
                .box("sleeve", 0, 43, -3, -2, -2, 4, 6, 4, 0.3F)
                .joint("pauldron_right", "right_arm", -1, -2, 0, 0, 0, 8)
                .box("pauldron", 52, 31, -3, -1.5F, -3, 6, 4, 6, 0)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("forearm", 36, 31, -2, -0.5F, -2, 4, 7, 4, 0.05F)
                .joint("weapon", "right_forearm", 0, 5, 0)
                .box("staff", 0, 0, -0.5F, -0.5F, -19, 1, 1, 30, 0.2F)
                .box("ferrule", 30, 53, -1, -1, -22, 2, 2, 4, 0.1F)
                .box("ferrule", 30, 53, -1, -1, 9, 2, 2, 4, 0.1F)

                .joint("left_arm", "torso", 6, -10, 0)
                .box("sleeve", 0, 43, -1, -2, -2, 4, 6, 4, 0.3F)
                .joint("pauldron_left", "left_arm", 1, -2, 0, 0, 0, -8)
                .box("pauldron", 52, 31, -3, -1.5F, -3, 6, 4, 6, 0)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("forearm", 36, 31, -2, -0.5F, -2, 4, 7, 4, 0.05F)
                .joint("hand_bell", "left_forearm", 0, 6, 0)
                .box("bell_handle", 74, 53, -0.5F, 0, -0.5F, 1, 3, 1, 0.1F)
                .box("bell", 18, 53, -1.5F, 3, -1.5F, 3, 3, 3, 0.2F)
                .box("bell_mouth", 58, 53, -2, 6, -2, 4, 1, 4, 0.2F)

                .joint("right_leg", "hips", -2.4F, 0, 0)
                .box("thigh", 16, 43, -2, 0, -2, 4, 6, 4, 0.1F)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("boot", 98, 31, -2, 0, -2, 4, 6, 4, 0.2F)
                .joint("left_leg", "hips", 2.4F, 0, 0)
                .box("thigh", 16, 43, -2, 0, -2, 4, 6, 4, 0.1F)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("boot", 98, 31, -2, 0, -2, 4, 6, 4, 0.2F)
                .bake(128, 128);
    }
}
