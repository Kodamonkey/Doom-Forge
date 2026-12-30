package dev.doomforge.rival.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Writes a model down as a list of joints, each with its boxes. {@code tools/art/rival.py} reads the same list out of
 * the source, so keep one call for each joint or box, with plain numbers.
 */
public final class Sculpt {
    public static final String ROOT = "";

    private record Joint(String name, String in, PartPose pose, CubeListBuilder boxes) {}

    private final List<Joint> joints = new ArrayList<>();

    /** A joint hanging from another one, which must come before it. */
    public Sculpt joint(String name, String in, float x, float y, float z) {
        return joint(name, in, x, y, z, 0, 0, 0);
    }

    /** With a turn of its own, in degrees. */
    public Sculpt joint(String name, String in, float x, float y, float z, float turnX, float turnY, float turnZ) {
        float rad = (float) (Math.PI / 180);
        joints.add(new Joint(name, in, PartPose.offsetAndRotation(x, y, z, turnX * rad, turnY * rad, turnZ * rad),
                CubeListBuilder.create()));
        return this;
    }

    /**
     * A box of the last joint.
     *
     * @param name what it is, for the painter
     * @param u    where its texture begins; also {@code v}
     * @param grow pixels thicker on every side without more texture
     */
    public Sculpt box(String name, int u, int v, float x, float y, float z, int wide, int high, int deep, float grow) {
        joints.getLast().boxes.texOffs(u, v).addBox(name, x, y, z, wide, high, deep, new CubeDeformation(grow));
        return this;
    }

    public LayerDefinition bake(int width, int height) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> made = new HashMap<>();
        made.put(ROOT, mesh.getRoot());
        for (Joint j : joints) {
            made.put(j.name, made.get(j.in).addOrReplaceChild(j.name, j.boxes, j.pose));
        }
        return LayerDefinition.create(mesh, width, height);
    }
}
