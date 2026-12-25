package dev.doomforge.sorcery;

import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.core.CastFlag;
import dev.doomforge.sorcery.core.Spell;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.entity.player.Player;

/** Reads the facts about a player that block casting. Works on both sides. */
public final class SorceryFacts {
    private SorceryFacts() {
    }

    /** What stops this player from casting this spell. The only place that asks whether it has been learnt. */
    public static Set<CastFlag> read(Player player, Spell spell) {
        Set<CastFlag> flags = EnumSet.noneOf(CastFlag.class);
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            flags.add(CastFlag.BAD_STATE);
        }
        if (player.isUsingItem()) {
            flags.add(CastFlag.USING_ITEM);
        }
        if (!Abilities.has(player, ability(spell))) {
            flags.add(CastFlag.NOT_LEARNED);
        }
        if (spell == Spell.ARCANE_EDGE && !CombatWeapons.isComboWeapon(player.getMainHandItem())) {
            flags.add(CastFlag.NO_WEAPON);
        }
        return flags;
    }

    public static Ability ability(Spell spell) {
        return switch (spell) {
            case BOLT -> Ability.BOLT;
            case AEGIS -> Ability.AEGIS;
            case REPULSION -> Ability.REPULSION;
            case FARNESS -> Ability.FARNESS;
            case CONVERGENCE -> Ability.CONVERGENCE;
            case ARCANE_EDGE -> Ability.ARCANE_EDGE;
        };
    }
}
