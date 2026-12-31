package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.ServerConfig;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** What the sword is heard doing: every slash, whether or not it connects, and every guard. */
public final class CombatSounds {
    public static final SoundEvent SLASH = SoundEvents.PLAYER_ATTACK_SWEEP;
    public static final float SLASH_VOLUME = 0.6F;
    private static final float[] SLASH_PITCH = {1.0F, 1.1F, 0.9F};

    private static final float CRITICAL_PITCH = 0.75F;

    /** A sound with how loud and how high it is played. */
    public record Cue(SoundEvent sound, float volume, float pitch) {
        /** For everyone near. Server side. */
        public void play(ServerLevel level, Vec3 at) {
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
        }
    }

    /** A blow on the raised guard: a dull clank, not the wood of a shield nor the aegis. */
    public static final Cue GUARD = new Cue(SoundEvents.IRON_GOLEM_HURT, 0.7F, 1.5F);
    /** A parry: a clear ring that nothing else makes. */
    public static final List<Cue> PARRY = List.of(new Cue(SoundEvents.ANVIL_LAND, 0.45F, 1.9F),
            new Cue(SoundEvents.TRIDENT_HIT, 0.9F, 1.5F));
    /** The same with a sharper ring. */
    public static final List<Cue> PERFECT_PARRY = List.of(PARRY.getFirst(), new Cue(SoundEvents.TRIDENT_HIT, 0.9F, 2.0F));
    public static final Cue GUARD_BREAK = new Cue(SoundEvents.SHIELD_BREAK, 1.0F, 0.7F);
    /** The player's own blade thrown back. */
    public static final Cue BOUNCE = new Cue(SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 1.3F);
    /** The streak is full; only its owner hears it. */
    public static final Cue CHARGED = new Cue(SoundEvents.TRIDENT_RETURN, 0.7F, 1.7F);
    public static final Cue CRITICAL_HIT = new Cue(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.8F);

    /** Somebody dies without a sound: hardly the edge, and what leaves them. */
    public static final List<Cue> SILENT = List.of(new Cue(SoundEvents.PLAYER_ATTACK_CRIT, 0.25F, 0.8F),
            new Cue(SoundEvents.SOUL_ESCAPE.value(), 0.8F, 1.0F));

    private CombatSounds() {
    }

    /** With the new core the blade is heard cutting the air a tick before it lands, and not as it does. */
    public static boolean whistles(ComboState combo, long now) {
        return ServerConfig.newCore() && combo.active() && combo.move() != Move.SILENT && now - combo.hitStart() == combo.hit().whistleTick();
    }

    /** Each hit of the combo has its own pitch; a heavy blade sounds deeper and a light one sharper. */
    public static float slashPitch(int hit, WeaponKind kind) {
        float weight = switch (kind) {
            case NORMAL -> 1.0F;
            case HEAVY -> 0.7F;
            case LIGHT -> 1.35F;
        };
        return weight * (hit == ComboState.CRITICAL ? CRITICAL_PITCH : SLASH_PITCH[Math.floorMod(hit, SLASH_PITCH.length)]);
    }
}
