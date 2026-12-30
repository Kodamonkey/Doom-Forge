package dev.doomforge.mobility;

import dev.doomforge.mobility.core.Roll;
import dev.doomforge.mobility.core.StanceRules;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityEvent;

/** The body curled up in a roll or down in a slide, on both sides: under the high blows, with the eyes hardly lower. */
public final class LowBody {
    private static final float EYES = 1.27F;
    /** Where the eyes go under a ceiling that somebody crouching would touch: those of Minecraft's own crawl. */
    private static final float COVERED_EYES = 0.4F;
    /** Ticks. */
    private static final int AHEAD = 2;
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
            if (low) {
                player.setForcedPose(Pose.STANDING); // Under a ceiling Minecraft would turn it into a swimmer.
            } else {
                player.setForcedPose(null);
                if (covered(player)) {
                    player.setPose(Pose.SWIMMING); // It would come only after one more move, with the head in the ceiling.
                }
            }
        }
        fit(player);
    }

    /** Minecraft only works the box out again when the pose changes. */
    public static void fit(Player player) {
        float scale = player.getScale();
        boolean drawn = player.getBbHeight() == Roll.LOW_HEIGHT * scale;
        boolean fits = is(player) ? drawn && player.getEyeHeight() == eyes(player) * scale
                : !drawn || player.getDimensions(player.getPose()).height() <= Roll.LOW_HEIGHT * scale;
        if (!fits) {
            player.refreshDimensions();
        }
    }

    /** Also asked for while the player is being made, without any data yet. */
    public static void onSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player player && is(player)) {
            float scale = player.getScale();
            event.setNewSize(EntityDimensions.scalable(event.getNewSize().width(), Roll.LOW_HEIGHT * scale)
                    .withEyeHeight(eyes(player) * scale));
        }
    }

    private static float eyes(Player player) {
        boolean gap = StanceRules.of(MobilityAttachments.stance(player)).fitsGaps() ? inGap(player) : covered(player);
        return gap ? COVERED_EYES : EYES;
    }

    /** There is no room above for somebody crouching. */
    public static boolean covered(Player player) {
        return !fits(player, player.getDimensions(Pose.CROUCHING), Vec3.ZERO);
    }

    /** Covered, or about to be: the eyes have to be down before the head is in the stone. */
    public static boolean inGap(Player player) {
        if (covered(player)) {
            return true;
        }
        Vec3 step = player.level().isClientSide() ? new Vec3(player.getX() - player.xo, 0, player.getZ() - player.zo)
                : player.getKnownMovement().multiply(1, 0, 1);
        Vec3 way = step.scale(AHEAD);
        EntityDimensions crouching = player.getDimensions(Pose.CROUCHING);
        return !fits(player, crouching, way)
                && fits(player, EntityDimensions.scalable(crouching.width(), Roll.LOW_HEIGHT * player.getScale()), way);
    }

    private static boolean fits(Player player, EntityDimensions body, Vec3 way) {
        return player.level().noCollision(player, body.makeBoundingBox(player.position().add(way)).deflate(1.0E-7));
    }

    /** Where a strike is measured from. */
    public static Vec3 strikesFrom(Player player) {
        return is(player) && !covered(player) ? player.position().add(0, STANDING_EYES * player.getScale(), 0)
                : player.getEyePosition();
    }
}
