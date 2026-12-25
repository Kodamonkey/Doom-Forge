package dev.doomforge.bestiary.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Builds the bodies. {@code tools/art/bestiary.py} reads these same lines to paint each box, so they keep one form:
 * a part is {@code part(parent, "name", x, y, z, turns in degrees, boxes)}, each box goes on its own line, and the
 * comment after it says what it is made of.
 */
final class Shapes {
    private Shapes() {
    }

    static PartDefinition part(PartDefinition parent, String name, float x, float y, float z, float rx, float ry,
            float rz, float[]... boxes) {
        CubeListBuilder cubes = CubeListBuilder.create();
        for (float[] b : boxes) {
            cubes.texOffs((int) b[0], (int) b[1]).addBox(b[2], b[3], b[4], b[5], b[6], b[7]);
        }
        return parent.addOrReplaceChild(name, cubes, PartPose.offsetAndRotation(x, y, z, rx * Mth.DEG_TO_RAD,
                ry * Mth.DEG_TO_RAD, rz * Mth.DEG_TO_RAD));
    }

    /** Its place in the texture, a corner and its size. */
    static float[] box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return new float[] {u, v, x, y, z, w, h, d};
    }
}
