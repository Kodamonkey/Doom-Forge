package dev.doomforge.folk.client;

import dev.doomforge.rival.client.Sculpt;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of Zarza: slight, with a red scarf and a braid over her shoulder, under a pack wider than she is, with a rolled
 * blanket, a staff that goes over her head and a small lantern. The pack is there twice: on her back, and on the ground when she
 * goes through it. Painted by {@code tools/art/folk.py}.
 */
final class ZarzaShape {
    private ZarzaShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 84, 37, -3.5F, -1.5F, -2, 7, 2, 4, 0.25F)
                .box("purse", 28, 45, -5, -0.6F, -1.5F, 2, 3, 3, 0)
                .joint("skirt_front", "hips", 0, 0.2F, -1.9F)
                .box("tunic_front", 0, 45, -3.5F, 0, -0.5F, 7, 5, 1, 0.1F)
                .joint("skirt_back", "hips", 0, 0.2F, 1.9F)
                .box("tunic_back", 56, 37, -3.5F, 0, -0.5F, 7, 6, 1, 0.1F)

                .joint("torso", "hips", 0, 0, 0)
                .box("chest", 94, 0, -3.5F, -12, -2, 7, 12, 4, 0)
                .box("scarf", 44, 27, -4, -13.2F, -3, 8, 3, 6, 0.1F)
                .joint("scarf_end", "torso", -2.2F, -10.6F, -2.8F, 0, 0, 6)
                .box("scarf_end", 110, 27, -1.5F, 0, -0.5F, 3, 8, 1, 0)
                .joint("braid", "torso", 3, -12.2F, -2.4F, 0, 0, -5)
                .box("braid", 116, 0, -1, 0, -1, 2, 10, 2, 0.1F)

                .joint("pack", "torso", 0, -11.4F, 2.1F)
                .box("bag", 68, 0, -4, 0, 0, 8, 11, 5, 0)
                .box("flap", 72, 27, -4, 0, 0, 8, 4, 5, 0.4F)
                .box("pocket", 106, 37, -3, 5.4F, 4.8F, 6, 4, 2, 0)
                .box("roll", 0, 37, -6, -3.8F, 0.8F, 12, 4, 4, 0)
                .joint("staff", "pack", -5, 0, 2.4F, 0, 0, -7)
                .box("staff", 0, 0, -0.5F, -14, -0.5F, 1, 26, 1, 0)
                .box("ribbon", 48, 45, -3, -12, 0, 3, 3, 0, 0)
                .joint("lantern", "pack", 5.4F, 3, 2.6F)
                .box("lantern", 72, 37, -1.5F, 1, -1.5F, 3, 4, 3, 0)
                .box("ring", 54, 45, -0.5F, 0, -0.5F, 1, 1, 1, 0)

                .joint("ground_pack", Sculpt.ROOT, 0, 13, -13)
                .box("bag", 68, 0, -4, 0, 0, 8, 11, 5, 0)
                .box("pocket", 106, 37, -3, 5.4F, -1.8F, 6, 4, 2, 0)
                .box("roll", 0, 37, -6, 7, 5, 12, 4, 4, 0)
                .joint("ground_flap", "ground_pack", 0, 0.4F, 0.4F, -96, 0, 0)
                .box("flap", 72, 27, -4, 0, -0.4F, 8, 4, 5, 0.4F)

                .joint("head", "torso", 0, -12.4F, 0)
                .box("face", 4, 0, -4, -8, -4, 8, 8, 8, 0)
                .box("hair", 36, 0, -4, -8, -4, 8, 8, 8, 0.45F)
                .joint("leaf", "head", 4.4F, -6.2F, -1, -24, 0, 12)
                .box("leaf", 48, 37, 0, -4, -1, 1, 5, 3, 0)

                .joint("right_arm", "torso", -4.4F, -10.5F, 0)
                .box("sleeve", 98, 27, -2.5F, -1.5F, -1.5F, 3, 6, 3, 0.2F)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("forearm", 32, 27, -1.5F, 0, -1.5F, 3, 7, 3, 0)
                .joint("food", "right_forearm", 0, 6.6F, 0)
                .box("apple", 16, 45, -1.5F, -1, -3, 3, 3, 3, 0)
                .joint("left_arm", "torso", 4.4F, -10.5F, 0)
                .box("sleeve", 98, 27, -0.5F, -1.5F, -1.5F, 3, 6, 3, 0.2F)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("forearm", 32, 27, -1.5F, 0, -1.5F, 3, 7, 3, 0)

                .joint("right_leg", "hips", -2, 0, 0)
                .box("thigh", 16, 27, -2, 0, -2, 4, 6, 4, -0.1F)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("shin", 0, 27, -2, 0, -2, 4, 6, 4, -0.15F)
                .box("boot", 32, 37, -2, 2, -2, 4, 4, 4, 0.2F)
                .box("toe", 38, 45, -2, 4, -3.2F, 4, 2, 1, 0.2F)
                .joint("left_leg", "hips", 2, 0, 0)
                .box("thigh", 16, 27, -2, 0, -2, 4, 6, 4, -0.1F)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("shin", 0, 27, -2, 0, -2, 4, 6, 4, -0.15F)
                .box("boot", 32, 37, -2, 2, -2, 4, 4, 4, 0.2F)
                .box("toe", 38, 45, -2, 4, -3.2F, 4, 2, 1, 0.2F)
                .bake(128, 128);
    }
}
