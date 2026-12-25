package dev.doomforge.sorcery;

import dev.doomforge.DoomForge;
import dev.doomforge.sorcery.core.Spell;
import java.util.Locale;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/** Names of the spell gestures, and which hand makes them. */
public final class SpellClips {
    private SpellClips() {
    }

    /** The clip of the key being held: a loop, ended by the cast or by giving up. */
    public static String charge(Spell spell) {
        return id(spell) + "_charge";
    }

    /** The clip of the spell being released. */
    public static String cast(Spell spell) {
        return id(spell) + "_cast";
    }

    /** Whether the first clip is the release of the spell that the second one holds. */
    public static boolean releases(String castClip, String chargeClip) {
        for (Spell spell : Spell.values()) {
            if (cast(spell).equals(castClip) && charge(spell).equals(chargeClip)) {
                return true;
            }
        }
        return false;
    }

    /** The main hand if it is free, else the other one. */
    public static boolean offHand(Player player) {
        return !player.getMainHandItem().isEmpty();
    }

    /** Whether the hand that casts is the left one. */
    public static boolean leftHand(Player player) {
        return offHand(player) == (player.getMainArm() == HumanoidArm.RIGHT);
    }

    private static String id(Spell spell) {
        return DoomForge.MOD_ID + ":" + spell.name().toLowerCase(Locale.ROOT);
    }
}
