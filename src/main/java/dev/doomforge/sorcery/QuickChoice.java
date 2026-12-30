package dev.doomforge.sorcery;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.Skills;
import dev.doomforge.sorcery.core.QuickSpells;
import dev.doomforge.sorcery.core.Spell;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Which spells the two quick keys cast, as the player said at their last rest. Only with the new core and the saga. */
public final class QuickChoice {
    private QuickChoice() {
    }

    /** Whether it can be chosen at all. */
    public static boolean open() {
        return ServerConfig.newCore() && SagaConfig.enabled();
    }

    /** On a client, only for the local player. */
    public static QuickSpells of(Player player) {
        if (!open()) {
            return QuickSpells.USUAL;
        }
        Skills.Chosen chosen = SagaRecord.of(player).skills().chosen();
        return QuickSpells.of(chosen.first(), chosen.second());
    }

    public static List<Ability> abilities(Player player) {
        QuickSpells now = of(player);
        return List.of(SorceryFacts.ability(now.first()), SorceryFacts.ability(now.second()));
    }

    /** The spell that this ability teaches, or null. */
    @Nullable
    public static Spell spell(Ability ability) {
        for (Spell spell : Spell.values()) {
            if (SorceryFacts.ability(spell) == ability) {
                return spell;
            }
        }
        return null;
    }

    /** For the wire: a spell and a key in one number. */
    public static int pack(int key, Spell spell) {
        return spell.ordinal() * 2 + key;
    }

    /** At a forge. Any number may come here. @return whether it was done */
    public static boolean choose(ServerPlayer player, int packed) {
        if (!open() || packed < 0 || packed >= Spell.values().length * 2) {
            return false;
        }
        Spell spell = Spell.values()[packed / 2];
        if (!Abilities.has(player, SorceryFacts.ability(spell))) {
            return false;
        }
        QuickSpells next = of(player).with(packed % 2, spell);
        SagaRecord.change(player, saga -> saga.skills(old -> old.choosing(old.chosen().spells(next.name(0), next.name(1)))));
        return true;
    }
}
