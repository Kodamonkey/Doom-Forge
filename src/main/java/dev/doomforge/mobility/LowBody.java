package dev.doomforge.mobility;

import dev.doomforge.mobility.core.Roll;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityEvent;

/** The body curled up in a roll, on both sides: under the high blows, with the eyes hardly lower. */
public final class LowBody {
    private static final float EYES = 1.27F;
    /** Its strikes still come from the height of somebody standing. */
    private static final double STANDING_EYES = 1.62;

    private LowBody() {
    }

    public static boolean is(Player player) {
        return Boolean.TRUE.equals(player.getExistingDataOrNull(MobilityAttachments.LOW_BODY.get()));
    }

    public static void set(Player player, boolean low) {
        if (is(player) != low) {
            player.setData(MobilityAttachments.LOW_BODY, low);
        }
        fit(player);
    }

    /** Minecraft only works the box out again when the pose changes. */
    public static void fit(Player player) {
        float scale = player.getScale();
        boolean drawn = player.getBbHeight() == Roll.LOW_HEIGHT * scale && player.getEyeHeight() == EYES * scale;
        if (drawn != is(player)) {
            player.refreshDimensions();
        }
    }

    /** Also asked for while the player is being made, without any data yet. */
    public static void onSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player player && is(player)) {
            float scale = player.getScale();
            event.setNewSize(EntityDimensions.scalable(event.getNewSize().width(), Roll.LOW_HEIGHT * scale).withEyeHeight(EYES * scale));
        }
    }

    /** Where a strike is measured from. */
    public static Vec3 strikesFrom(Player player) {
        return is(player) ? player.position().add(0, STANDING_EYES * player.getScale(), 0) : player.getEyePosition();
    }
}
