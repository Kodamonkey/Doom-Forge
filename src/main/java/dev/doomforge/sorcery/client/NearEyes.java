package dev.doomforge.sorcery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Specks that appear between two who fight: each of them sees them from a different place, and neither is to be blinded. */
final class NearEyes {
    private NearEyes() {
    }

    /** {@code size}, or less if from the camera of this game it would look wider than {@code share} of how far it is. */
    static float cap(float size, double x, double y, double z, float share) {
        Vec3 eyes = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return Math.min(size, share * (float) Math.sqrt(eyes.distanceToSqr(x, y, z)));
    }
}
