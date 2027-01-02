package dev.doomforge.rival.client;

import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of Clavo: a barrel of polished plate on thin legs, a bucket of a helmet that has gone crooked, a feather that broke long
 * ago, one shoulder twice as big as the other, a moustache, and a sword as wide as it is short.
 */
final class ClavoShape {
    private ClavoShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 36, 49, -4.5F, -1.5F, -3, 9, 3, 6, 0.3F)
                .box("buckle", 20, 75, -1.5F, -1.5F, -3.9F, 3, 3, 1, 0.1F)
                .joint("tasset_right", "hips", -2.4F, 1.2F, -2.9F, 0, 0, 0)
                .box("flap_blue", 62, 68, -2.1F, 0, -0.5F, 4, 6, 1, 0)
                .joint("tasset_left", "hips", 2.4F, 1.2F, -2.9F, 0, 0, 0)
                .box("flap_gold", 72, 68, -1.9F, 0, -0.5F, 4, 6, 1, 0)
                .joint("skirt_back", "hips", 0, 1, 2.8F)
                .box("skirt", 24, 68, -4.5F, 0, -0.5F, 9, 6, 1, 0)
                .joint("scabbard", "hips", 5.2F, 1, -1, -48, 0, -8)
                .box("scabbard", 36, 0, -0.5F, -2, -3, 1, 4, 13, 0.2F)
                .joint("sheathed", "scabbard", 0, 0, -3)
                .box("cross", 74, 37, -1, -4.5F, -1.5F, 2, 9, 2, 0)
                .box("grip_short", 82, 68, -0.5F, -0.5F, -6, 1, 1, 5, 0.3F)
                .box("pommel", 106, 68, -1.5F, -1.5F, -8.5F, 3, 3, 3, -0.2F)

                .joint("torso", "hips", 0, 0, 0)
                .box("tabard", 32, 22, -4.5F, -8, -3.5F, 9, 8, 7, 0.35F)
                .box("chest", 44, 37, -4.5F, -12, -3, 9, 5, 6, 0.1F)
                .box("paunch", 44, 68, -3.5F, -6.6F, -5, 7, 5, 2, 0.1F)
                .box("ruff", 66, 49, -4, -13.2F, -3.5F, 8, 2, 7, 0.2F)
                .joint("cape", "torso", 0, -11.5F, 3.4F)
                .box("cape", 54, 59, -4.5F, 0, 0, 9, 7, 1, 0)
                .joint("cape_low", "cape", 0, 7, 0)
                .box("cape_low", 0, 75, -4.5F, 0, 0, 9, 4, 1, 0)

                .joint("head", "torso", 0, -12.4F, 0)
                .box("face", 64, 22, -3.5F, -7, -3.5F, 7, 7, 7, 0)
                .box("nose", 28, 75, -1, -3.6F, -5.3F, 2, 2, 2, 0)
                .joint("whisker_right", "head", -0.2F, -1.4F, -4.1F, 0, 12, 10)
                .box("whisker", 40, 75, -5, -1, -0.5F, 5, 2, 1, 0)
                .joint("curl_right", "whisker_right", -4.6F, -0.4F, 0, 0, 0, -18)
                .box("curl", 36, 75, -0.8F, -2.6F, -0.5F, 1, 3, 1, 0)
                .joint("whisker_left", "head", 0.2F, -1.4F, -4.1F, 0, -12, -10)
                .box("whisker", 40, 75, 0, -1, -0.5F, 5, 2, 1, 0)
                .joint("curl_left", "whisker_left", 4.6F, -0.4F, 0, 0, 0, 18)
                .box("curl", 36, 75, -0.2F, -2.6F, -0.5F, 1, 3, 1, 0)
                .joint("helm", "head", 0, -6.4F, 0, -4, 9, 13)
                .box("bucket", 64, 0, -4.5F, -4, -4.5F, 9, 7, 9, 0)
                .box("rim", 0, 37, -5.5F, 2.4F, -5.5F, 11, 1, 11, 0)
                .box("lid", 0, 68, -3, -5.2F, -3, 6, 1, 6, 0.2F)
                .joint("plume", "helm", 0, -5, 1.6F, -16, 0, 0)
                .box("plume", 16, 49, -1, -7, -1.5F, 2, 7, 3, 0)
                .joint("plume_tip", "plume", 0, -6.4F, 0, 122, 0, 24)
                .box("plume_tip", 26, 49, -1, -7, -1.5F, 2, 7, 3, -0.1F)

                .joint("right_arm", "torso", -5.6F, -10, 0)
                .box("sleeve_gold", 0, 49, -3, -2, -2, 4, 6, 4, 0.2F)
                .joint("pauldron_right", "right_arm", -1.6F, -2, 0, 0, 0, 10)
                .box("globe", 0, 22, -4, -3.5F, -4, 8, 7, 8, 0)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("forearm", 116, 49, -1.5F, 0, -1.5F, 3, 6, 3, 0)
                .box("glove", 96, 49, -2.5F, 2.2F, -2.5F, 5, 4, 5, -0.1F)
                .joint("sword", "right_forearm", 0, 4.8F, 0)
                .box("grip", 74, 59, -0.5F, -0.5F, -3, 1, 1, 7, 0.3F)
                .box("pommel", 106, 68, -1.5F, -1.5F, 3.5F, 3, 3, 3, -0.2F)
                .box("cross", 74, 37, -1, -4.5F, -4, 2, 9, 2, 0)
                .box("blade", 0, 0, -0.5F, -2.5F, -21, 1, 5, 17, 0)
                .box("tip", 24, 59, -0.5F, -2.5F, -25, 1, 5, 4, 0)

                .joint("left_arm", "torso", 5.6F, -10, 0)
                .box("sleeve_blue", 104, 37, -1, -2, -2, 4, 6, 4, 0.2F)
                .joint("pauldron_left", "left_arm", 1.2F, -2, 0, 0, 0, -8)
                .box("cap", 34, 59, -2.6F, -1.2F, -2.5F, 5, 3, 5, 0)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("forearm", 116, 49, -1.5F, 0, -1.5F, 3, 6, 3, 0)
                .box("glove", 96, 49, -2.5F, 2.2F, -2.5F, 5, 4, 5, -0.1F)

                .joint("right_leg", "hips", -2.3F, 0, 0)
                .box("hose_blue", 0, 59, -1.5F, 0, -1.5F, 3, 6, 3, 0.1F)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("shin_blue", 90, 59, -1.5F, 0, -1.5F, 3, 5, 3, 0)
                .box("boot", 82, 37, -2, 3, -4, 4, 3, 7, 0)
                .joint("left_leg", "hips", 2.3F, 0, 0)
                .box("hose_gold", 12, 59, -1.5F, 0, -1.5F, 3, 6, 3, 0.1F)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("shin_gold", 102, 59, -1.5F, 0, -1.5F, 3, 5, 3, 0)
                .box("kneecap", 94, 68, -2, -2, -3, 4, 4, 2, 0)
                .box("boot", 82, 37, -2, 3, -4, 4, 3, 7, 0)
                .bake(128, 128);
    }
}
