package dev.doomforge.foe.client;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * On a model that shows the blows of its mob by itself. The bodies of all others are leaned as a whole, which is all
 * that can be done with a model nobody knows. Read the blow with {@link dev.doomforge.foe.FoeMove#of} in
 * {@code setupAnim}.
 */
public interface PosesBlows {
    /**
     * Where the light of a strong, unstoppable or magic blow appears, in blocks from the feet: to its right, up and
     * ahead. Null for the usual place.
     */
    @Nullable
    default Vector3f cueSpot(LivingEntity entity) {
        return null;
    }
}
