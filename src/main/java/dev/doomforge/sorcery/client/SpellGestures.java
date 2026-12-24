package dev.doomforge.sorcery.client;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.Spell;
import net.minecraft.client.player.LocalPlayer;

/** The body and hand movements of this player's spells. Other players' come from the server. */
final class SpellGestures {
    private SpellGestures() {
    }

    static void charge(LocalPlayer player, Spell spell) {
        PlayerAnimations.play(player.getId(), SpellClips.charge(spell), SpellClips.offHand(player));
    }

    static void cast(LocalPlayer player, Spell spell) {
        PlayerAnimations.play(player.getId(), SpellClips.cast(spell), SpellClips.offHand(player));
    }

    static void giveUp(LocalPlayer player, Spell spell) {
        PlayerAnimations.stop(player.getId(), SpellClips.charge(spell));
    }
}
