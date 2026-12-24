package dev.doomforge.anim.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;

/** Rebuilds Minecraft's player and armor meshes with limbs that bend. The rest is taken as it is. */
final class JointedMesh {
    private static final List<String> OTHER_PLAYER_PARTS = List.of("head", "hat", "body", "ear", "cloak", "jacket");
    private static final List<String> OTHER_ARMOR_PARTS = List.of("head", "hat", "body");
    private static final float OVERLAY = 0.25F;
    /** Minecraft makes the legs of an armor this much thinner than the rest, so they do not flicker. */
    private static final float LEG_ARMOR_SHRINK = 0.1F;

    private JointedMesh() {
    }

    static ModelPart player(ModelPart root, boolean slim) {
        Map<String, ModelPart> parts = keep(root, OTHER_PLAYER_PARTS);
        int width = slim ? 3 : 4;
        float rightEdge = slim ? -2 : -3;
        put(parts, root, "right_arm", new Limb.Cut(40, 16, rightEdge, -2, width, 0, false, 64));
        put(parts, root, "left_arm", new Limb.Cut(32, 48, -1, -2, width, 0, false, 64));
        put(parts, root, "right_sleeve", new Limb.Cut(40, 32, rightEdge, -2, width, OVERLAY, false, 64));
        put(parts, root, "left_sleeve", new Limb.Cut(48, 48, -1, -2, width, OVERLAY, false, 64));
        put(parts, root, "right_leg", new Limb.Cut(0, 16, -2, 0, 4, 0, false, 64));
        put(parts, root, "left_leg", new Limb.Cut(16, 48, -2, 0, 4, 0, false, 64));
        put(parts, root, "right_pants", new Limb.Cut(0, 32, -2, 0, 4, OVERLAY, false, 64));
        put(parts, root, "left_pants", new Limb.Cut(0, 48, -2, 0, 4, OVERLAY, false, 64));
        return new ModelPart(List.of(), parts);
    }

    /** {@code grow} is 1 for the outer armor and 0.5 for leggings. */
    static ModelPart armor(ModelPart root, float grow) {
        Map<String, ModelPart> parts = keep(root, OTHER_ARMOR_PARTS);
        put(parts, root, "right_arm", new Limb.Cut(40, 16, -3, -2, 4, grow, false, 32));
        put(parts, root, "left_arm", new Limb.Cut(40, 16, -1, -2, 4, grow, true, 32));
        put(parts, root, "right_leg", new Limb.Cut(0, 16, -2, 0, 4, grow - LEG_ARMOR_SHRINK, false, 32));
        put(parts, root, "left_leg", new Limb.Cut(0, 16, -2, 0, 4, grow - LEG_ARMOR_SHRINK, true, 32));
        return new ModelPart(List.of(), parts);
    }

    private static Map<String, ModelPart> keep(ModelPart root, List<String> names) {
        Map<String, ModelPart> parts = new HashMap<>();
        for (String name : names) {
            parts.put(name, root.getChild(name));
        }
        return parts;
    }

    private static void put(Map<String, ModelPart> parts, ModelPart root, String name, Limb.Cut cut) {
        parts.put(name, Limb.build(root.getChild(name).getInitialPose(), cut));
    }
}
