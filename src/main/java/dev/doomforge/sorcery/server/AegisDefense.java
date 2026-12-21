package dev.doomforge.sorcery.server;

import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.AegisGeometry;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.AegisHit;
import dev.doomforge.sorcery.core.AegisRule;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Vec;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The aegis stopping damage from the front. It does not look at Epic Fight's movement lock: the
 * shield keeps working while the player attacks (D-038).
 */
public final class AegisDefense {
    /** How far from the body centre, at most, the block signal appears. */
    private static final double SIGNAL_DISTANCE = 0.8;

    private AegisDefense() {
    }

    /** Decides whether the aegis stops this damage and, if it does, plays the block signal. */
    public static boolean tryBlock(ServerPlayer player, DamageSource source) {
        SorceryState state = SorceryAttachments.state(player);
        if (!state.aegisActive()) {
            return false;
        }
        Vec toSource = AegisGeometry.fromBodyCentre(player, reference(source));
        AegisHit hit = new AegisHit(
                source.getEntity() == player,
                toSource,
                source.is(DamageTypeTags.IS_EXPLOSION),
                unblockable(source));
        if (!AegisRule.blocks(true, state.aegisFacing(), hit, ServerConfig.sorcery().aegisConeDegrees())) {
            return false;
        }
        SpellEffects.aegisBlockSignal(player, signalPoint(player.getBoundingBox().getCenter(), toSource));
        return true;
    }

    /**
     * Fallback for players without an Epic Fight patch. Registered at LOWEST so that Epic Fight's
     * own listener (normal priority) runs first and still records a "missed" hit for the attacker.
     */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && tryBlock(player, event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** The direct entity's bounding-box centre when there is one, else the source position (may be null). */
    @Nullable
    private static Vec3 reference(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return direct != null ? direct.getBoundingBox().getCenter() : source.getSourcePosition();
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
                || EpicFightBridge.bypassesDodge(source)
                || EpicFightBridge.isUnblockable(source);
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
