package dev.doomforge.sorcery.server;

import dev.doomforge.combat.DamageTags;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.AegisGeometry;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.AegisHit;
import dev.doomforge.sorcery.core.AegisRule;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Vec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.Vec3;

/**
 * The aegis stopping damage from the front, also while the player attacks (D-038). When it counts:
 * {@code DefenseListener}.
 */
public final class AegisDefense {
    /** How far from the body centre, at most, the block signal appears. */
    private static final double SIGNAL_DISTANCE = 0.8;

    private AegisDefense() {
    }

    public static boolean stops(ServerPlayer player, DamageSource source) {
        SorceryState state = SorceryAttachments.state(player);
        if (!state.aegisActive()) {
            return false;
        }
        Vec toSource = AegisGeometry.fromBodyCentre(player, AegisGeometry.damageOrigin(source));
        AegisHit hit = new AegisHit(
                source.getEntity() == player,
                toSource,
                source.is(DamageTypeTags.IS_EXPLOSION),
                unblockable(source));
        return AegisRule.blocks(true, state.aegisFacing(), hit, ServerConfig.sorcery().aegisConeDegrees());
    }

    /** The signal of a hit it stopped, on the side it came from. */
    public static void showBlock(ServerPlayer player, DamageSource source) {
        Vec toSource = AegisGeometry.fromBodyCentre(player, AegisGeometry.damageOrigin(source));
        SpellEffects.aegisBlockSignal(player, signalPoint(player.getBoundingBox().getCenter(), toSource));
    }

    /**
     * Vanilla's {@code bypasses_shield} includes {@code bypasses_armor}, which holds {@code magic} and
     * {@code indirect_magic}; the design lists those as blocked when they have an origin (witch potions,
     * evoker fangs, the guardian beam), so they are let back in here (D-041). Magic with no origin, such
     * as a potion effect ticking, still passes because it has no direction.
     */
    private static boolean unblockable(DamageSource source) {
        boolean vanillaMagic = source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
        return (source.is(DamageTypeTags.BYPASSES_SHIELD) && !vanillaMagic)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTags.BYPASS_DODGE)
                || source.is(DamageTags.UNBLOCKABLE);
    }

    /** Between the body centre and the source, no farther than {@link #SIGNAL_DISTANCE}. */
    private static Vec3 signalPoint(Vec3 centre, Vec toSource) {
        double length = toSource.length();
        if (length < 1.0E-6) {
            return centre;
        }
        double k = Math.min(length, SIGNAL_DISTANCE) / length;
        return centre.add(toSource.x() * k, toSource.y() * k, toSource.z() * k);
    }
}
