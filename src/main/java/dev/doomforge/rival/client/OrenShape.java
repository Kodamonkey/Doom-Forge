package dev.doomforge.rival.client;

import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * The body of Oren: a great helm with a broken crown, one shoulder of iron, the banner of his oath over his head, a
 * tabard the colour of ash and a sword as long as he is, chained to his wrist. Painted by {@code tools/art/sworn.py}.
 */
final class OrenShape {
    private OrenShape() {
    }

    static LayerDefinition create() {
        return new Sculpt()
                .joint("hips", Sculpt.ROOT, 0, 12, 0)
                .box("belt", 0, 74, -5, -2, -3, 10, 4, 6, 0.1F)
                .joint("tabard_front", "hips", 0, 1.5F, -3.1F)
                .box("tabard", 92, 63, -3, 0, -0.5F, 6, 10, 1, 0)
                .joint("skirt_back", "hips", 0, 1.5F, 3.1F)
                .box("tabard_back", 94, 51, -4, 0, -0.5F, 8, 11, 1, 0)
                .joint("fauld_right", "hips", -5, 0, 0, 0, 0, 14)
                .box("fauld", 112, 51, -0.5F, 0, -3, 1, 6, 6, 0)
                .joint("fauld_left", "hips", 5, 0, 0, 0, 0, -14)
                .box("fauld", 112, 51, -0.5F, 0, -3, 1, 6, 6, 0)

                .joint("torso", "hips", 0, 0, 0)
                .box("mail", 0, 34, -4, -12, -2.5F, 8, 12, 5, 0)
                .box("cuirass", 88, 0, -5.5F, -13, -4, 11, 9, 8, 0)
                .box("plackart", 0, 84, -4.5F, -4.5F, -3, 9, 4, 6, 0.1F)
                .box("collar", 64, 74, -4.5F, -15, -3.5F, 9, 3, 7, 0)
                .joint("chain_front", "torso", 0, -8.5F, -4.4F, 0, 0, 33)
                .box("chain", 20, 104, -7, -1, -0.4F, 14, 2, 1, 0)
                .joint("cape", "torso", 0, -12.5F, 4.3F)
                .box("mantle", 0, 51, -6, 0, 0, 12, 11, 1, 0)
                .joint("cape_low", "cape", 0, 11, 0)
                .box("mantle_low", 26, 51, -6, 0, 0, 12, 11, 1, 0)
                .joint("pole", "torso", 3, -3, 6, -4, 0, 7)
                .box("pole", 0, 0, -0.5F, -30, -0.5F, 1, 33, 1, 0)
                .box("finial", 102, 94, -1, -34, -1, 2, 4, 2, 0)
                .joint("yard", "pole", 0, -28, -0.8F, 0, 0, -7)
                .box("yard", 50, 104, -7.5F, -0.5F, -0.5F, 14, 1, 1, 0)
                .joint("banner", "yard", -0.5F, 0.5F, 0)
                .box("banner", 0, 63, -6, 0, -0.5F, 12, 10, 1, 0)
                .joint("banner_low", "banner", 0, 10, 0)
                .box("banner_low", 30, 84, -6, 0, -0.5F, 12, 9, 1, 0)

                .joint("head", "torso", 0, -13, 0)
                .box("helm", 52, 0, -4.5F, -9.5F, -4.5F, 9, 10, 9, 0)
                .box("helm_top", 96, 74, -4, -10.8F, -4, 8, 2, 8, 0)
                .box("ridge", 106, 63, -1, -9.5F, -5.4F, 2, 10, 1, 0)
                .box("cheek", 32, 74, -5, -4, -5, 10, 4, 6, 0)
                .joint("crown", "head", 0, -9.4F, 0)
                .box("band", 70, 34, -5, -0.6F, -5, 10, 2, 10, 0)
                .box("point_high", 110, 94, -1, -5, -5.1F, 2, 5, 1, 0)
                .box("point", 0, 104, -5, -3.6F, -5, 1, 3, 2, 0)
                .box("point", 0, 104, 4, -3.6F, 3, 1, 3, 2, 0)
                .box("point", 0, 104, -5, -3.6F, 3, 1, 3, 2, 0)
                .box("point_low", 14, 104, 4, -2, -5, 1, 2, 2, 0)

                .joint("right_arm", "torso", -7, -10.5F, 0)
                .box("sleeve", 0, 94, -3, -2, -2, 4, 6, 4, 0.1F)
                .joint("pauldron_right", "right_arm", -1.5F, -2, 0, 0, 0, 9)
                .box("pauldron", 26, 34, -4.5F, -3, -4.5F, 9, 5, 9, 0)
                .box("pauldron_low", 56, 84, -4.2F, 2, -3.5F, 6, 3, 7, 0)
                .box("pauldron_rim", 76, 51, 1, -7, -3.5F, 2, 5, 7, 0)
                .joint("right_forearm", "right_arm", -1, 4, 0)
                .box("forearm", 102, 84, -2, 0, -2, 4, 6, 4, 0.05F)
                .box("gauntlet", 82, 84, -2.5F, 0.4F, -2.5F, 5, 5, 5, 0.1F)
                .box("shackle", 58, 94, -3, 0.6F, -3, 6, 2, 6, 0.1F)
                .joint("sword", "right_forearm", 0, 4.8F, 0)
                .box("grip", 52, 51, -0.5F, -0.5F, -3, 1, 1, 11, 0.2F)
                .box("pommel", 6, 104, -1, -1, 8, 2, 2, 2, 0.2F)
                .box("cross", 62, 34, -1, -5.5F, -5, 2, 11, 2, 0)
                .box("blade", 4, 0, -0.5F, -2.5F, -28, 1, 5, 23, 0)
                .box("tip", 16, 94, -0.5F, -2.5F, -33, 1, 5, 5, 0)
                .joint("links", "right_forearm", -2.4F, 1.8F, 0)
                .box("links", 28, 94, -1, 0, -0.5F, 2, 9, 1, 0)

                .joint("left_arm", "torso", 7, -10.5F, 0)
                .box("sleeve", 0, 94, -1, -2, -2, 4, 6, 4, 0.1F)
                .joint("pauldron_left", "left_arm", 1, -2, 0, 0, 0, -10)
                .box("spaulder", 26, 63, -3, -2, -3.5F, 6, 4, 7, 0)
                .box("spaulder_low", 82, 94, -1.4F, 2, -3, 4, 2, 6, 0)
                .joint("left_forearm", "left_arm", 1, 4, 0)
                .box("forearm", 102, 84, -2, 0, -2, 4, 6, 4, 0.05F)
                .box("gauntlet", 82, 84, -2.5F, 0.4F, -2.5F, 5, 5, 5, 0.1F)

                .joint("right_leg", "hips", -2.7F, 0, 0)
                .box("thigh", 72, 63, -2.5F, 0, -2.5F, 5, 6, 5, 0)
                .joint("right_shin", "right_leg", 0, 6, 0)
                .box("greave", 52, 63, -2.5F, 0, -2.8F, 5, 6, 5, 0.05F)
                .box("knee", 116, 94, -2, -1.8F, -3.5F, 4, 3, 2, 0)
                .box("sabaton", 34, 94, -2.5F, 4.1F, -4.4F, 5, 2, 7, 0)
                .joint("left_leg", "hips", 2.7F, 0, 0)
                .box("thigh", 72, 63, -2.5F, 0, -2.5F, 5, 6, 5, 0)
                .joint("left_shin", "left_leg", 0, 6, 0)
                .box("greave", 52, 63, -2.5F, 0, -2.8F, 5, 6, 5, 0.05F)
                .box("knee", 116, 94, -2, -1.8F, -3.5F, 4, 3, 2, 0)
                .box("sabaton", 34, 94, -2.5F, 4.1F, -4.4F, 5, 2, 7, 0)
                .bake(128, 128);
    }
}
