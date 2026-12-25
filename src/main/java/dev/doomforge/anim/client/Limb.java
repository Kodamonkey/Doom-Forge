package dev.doomforge.anim.client;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;

/**
 * An arm or a leg with an elbow or a knee. It is Minecraft's own part, with the same skin on it, cut in
 * half: the upper half stays in the part, the lower one hangs from it. Unbent it looks exactly the same.
 */
public final class Limb {
    private static final String LOWER = "lower";
    private static final String JOINT = "joint";
    /** Pixels from the top of a limb to its elbow or knee, and from there to the end. */
    private static final int HALF = 6;
    /** The piece that fills the gap of a bent joint is a hair thinner, so that it never flickers. */
    private static final float JOINT_SHRINK = 0.02F;
    /** From here on what grows is armor and not the outer layer of the skin. */
    private static final float ARMOR = 0.4F;
    private static final Set<Direction> SIDES = EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);

    public final ModelPart part;
    public final ModelPart lower;
    private final ModelPart joint;

    /** For a part made by {@link #build}. */
    public Limb(ModelPart part) {
        this.part = part;
        this.lower = part.getChild(LOWER);
        this.joint = part.getChild(JOINT);
    }

    /**
     * How a limb is cut from the skin or armor texture.
     *
     * @param u      where its texture starts, as Minecraft gives it for the whole limb; also {@code v}
     * @param left   its left edge, from the shoulder or hip
     * @param top    its upper edge: -2 for arms, 0 for legs
     * @param grow   how much thicker than the skin on every side
     * @param mirror the texture is that of the other side, flipped
     */
    public record Cut(int u, int v, float left, float top, int width, float grow, boolean mirror, int textureHeight) {
    }

    public static ModelPart build(PartPose pose, Cut c) {
        float middle = c.left + c.width / 2.0F;
        PartPose bend = PartPose.offset(middle, c.top + HALF, 0.0F);
        // Growing only at the far end: half the growth, plus a shift of as much, leaves the joint's edge alone.
        float half = c.grow / 2.0F;
        List<ModelPart.Cube> upper = new ArrayList<>();
        upper.add(cube(c, c.v, c.left, c.top - half, HALF, c.grow, half, with(Direction.DOWN)));
        List<ModelPart.Cube> forearm = new ArrayList<>();
        forearm.add(cube(c, c.v + HALF, c.left - middle, half, HALF, c.grow, half, SIDES));
        // The palm or the sole is drawn next to the shoulder's top in the texture.
        forearm.add(cube(c, c.v, c.left - middle, half, HALF, c.grow, half, EnumSet.of(Direction.UP)));
        // Only the skin closes the ends of the filler: sleeves and armor are see-through in places, and there they are loose plates.
        // An armor's sleeve ends right over the elbow: its last row would be left as a ring in the air.
        List<ModelPart.Cube> filler = c.grow >= ARMOR && c.top < 0 ? List.of() : List.of(cube(c, c.v + HALF - 2, c.left - middle, -2.0F, 4,
                c.grow - JOINT_SHRINK, -JOINT_SHRINK, c.grow > 0 ? SIDES : EnumSet.allOf(Direction.class)));

        ModelPart limb = new ModelPart(upper, Map.of(LOWER, posed(forearm, bend), JOINT, posed(filler, bend)));
        limb.setInitialPose(pose);
        limb.loadPose(pose);
        return limb;
    }

    private static Set<Direction> with(Direction end) {
        Set<Direction> faces = EnumSet.copyOf(SIDES);
        faces.add(end);
        return faces;
    }

    private static ModelPart posed(List<ModelPart.Cube> cubes, PartPose pose) {
        ModelPart part = new ModelPart(cubes, Map.of());
        part.setInitialPose(pose);
        part.loadPose(pose);
        return part;
    }

    private static ModelPart.Cube cube(Cut c, int v, float x, float y, int height, float grow, float growY,
            Set<Direction> faces) {
        return new ModelPart.Cube(c.u, v, x, y, -2.0F, c.width, height, 4.0F, grow, growY, grow, c.mirror,
                64.0F, c.textureHeight, faces);
    }

    /** Turns the lower half about the joint, in radians, on top of the limb's own turn. */
    public void bend(float x, float y, float z) {
        lower.setRotation(x, y, z);
        joint.setRotation(x / 2, y / 2, z / 2);
        joint.visible = x != 0 || y != 0 || z != 0;
    }

    /** Takes the whole pose of another limb: a sleeve or an armor piece over the arm. */
    public void copyFrom(Limb other) {
        part.copyFrom(other.part);
        bend(other.lower.xRot, other.lower.yRot, other.lower.zRot);
    }
}
