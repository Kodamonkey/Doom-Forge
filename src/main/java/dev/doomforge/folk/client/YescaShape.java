package dev.doomforge.folk.client;

import dev.doomforge.rival.client.Sculpt;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of Yesca: broad, in a leather apron to the knee, with a glove up to one elbow and nothing on the other arm, and a bun
 * whose tips are embers. Her hammer is in her hand or at her belt, and the tongs only while she works. Painted by
 * {@code tools/art/folk.py}.
 */
final class YescaShape {
    private YescaShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 74, 28, -4.5F, -1.6F, -2.5F, 9, 2, 5, 0.2F)
                .box("tinderbox", 80, 37, 2.6F, -1, -4.6F, 3, 3, 2, 0)
                .joint("skirt_front", "hips", 0, 0.3F, -2.4F)
                .box("apron_low", 0, 28, -4.5F, 0, -0.5F, 9, 8, 1, 0.1F)
                .joint("skirt_back", "hips", 0, 0.3F, 2.3F)
                .box("skirt", 30, 37, -4.5F, 0, -0.5F, 9, 5, 1, 0)
                .joint("belt_hammer", "hips", -5.6F, 2, 0, 78, 0, 0)
                .box("handle", 92, 0, -0.5F, -0.5F, -9, 1, 1, 11, 0)
                .box("hammer", 62, 28, -1.5F, -2.5F, -1, 3, 5, 3, 0)

                .joint("torso", "hips", 0, 0, 0)
                .box("chest", 0, 0, -4.5F, -12, -2.5F, 9, 12, 5, 0)
                .box("apron", 56, 17, -3.5F, -9.6F, -3, 7, 9, 1, 0.1F)
                .box("kerchief", 36, 28, -3.5F, -13, -3, 7, 2, 6, 0.1F)

                .joint("head", "torso", 0, -12.4F, 0)
                .box("face", 28, 0, -4, -8, -4, 8, 8, 8, 0)
                .box("hair", 60, 0, -4, -8, -4, 8, 8, 8, 0.45F)
                .joint("goggles", "head", 0, -7.3F, -4.3F, -20, 0, 0)
                .box("lens", 100, 37, -3.4F, -1, -1, 3, 2, 1, 0.15F)
                .box("lens", 100, 37, 0.4F, -1, -1, 3, 2, 1, 0.15F)
                .joint("bun", "head", 0, -6.6F, 3.4F, -42, 0, 0)
                .box("bun", 104, 17, -3, -4, -2.5F, 6, 4, 5, 0)
                .box("tuft", 66, 37, -2, -6, -1, 4, 2, 3, 0)

                .joint("right_arm", "torso", -5.4F, -10.5F, 0)
                .box("sleeve", 20, 28, -3, -1.5F, -2, 4, 5, 4, 0.25F)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("forearm", 24, 17, -2, -0.5F, -2, 4, 7, 4, -0.15F)
                .joint("tool", "right_forearm", 0, 5.4F, 0)
                .box("handle", 92, 0, -0.5F, -0.5F, -9, 1, 1, 11, 0)
                .box("hammer", 62, 28, -1.5F, -2.5F, -10.5F, 3, 5, 3, 0)
                .joint("food", "right_forearm", 0, 6.4F, 0)
                .box("bread", 0, 37, -1.5F, -1, -4, 3, 2, 5, 0)
                .joint("left_arm", "torso", 5.4F, -10.5F, 0)
                .box("sleeve", 20, 28, -1, -1.5F, -2, 4, 5, 4, 0.25F)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("glove", 40, 17, -2, 0, -2, 4, 7, 4, 0.3F)
                .box("cuff", 50, 37, -2, -1, -2, 4, 2, 4, 0.7F)
                .joint("tongs", "left_forearm", 0, 5.4F, 0)
                .box("tongs", 0, 17, -1, -0.5F, -8, 2, 1, 10, 0)
                .box("iron", 16, 37, -1, -1, -12, 2, 2, 5, 0)

                .joint("right_leg", "hips", -2.2F, 0, 0)
                .box("thigh", 88, 17, -2, 0, -2, 4, 6, 4, 0.1F)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("shin", 72, 17, -2, 0, -2, 4, 6, 4, 0)
                .box("boot", 102, 28, -2, 3, -2, 4, 3, 4, 0.35F)
                .box("toe", 90, 37, -2, 4, -3.2F, 4, 2, 1, 0.3F)
                .joint("left_leg", "hips", 2.2F, 0, 0)
                .box("thigh", 88, 17, -2, 0, -2, 4, 6, 4, 0.1F)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("shin", 72, 17, -2, 0, -2, 4, 6, 4, 0)
                .box("boot", 102, 28, -2, 3, -2, 4, 3, 4, 0.35F)
                .box("toe", 90, 37, -2, 4, -3.2F, 4, 2, 1, 0.3F)
                .bake(128, 128);
    }
}
