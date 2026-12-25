package dev.doomforge.grave;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Where a tombstone stands: the middle of its foot.
 *
 * @param floating nothing holds it up, so it hangs there
 */
public record GraveSpot(ResourceKey<Level> dimension, Vec3 at, boolean floating) {
}
