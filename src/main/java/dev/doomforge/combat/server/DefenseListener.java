package dev.doomforge.combat.server;

import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.DefenseRule;
import dev.doomforge.mobility.server.DashInvulnerability;
import dev.doomforge.sorcery.server.AegisDefense;
import dev.doomforge.sorcery.server.ServerFarness;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The only place that decides whether a defence stops incoming damage. A second listener would depend on the
 * order they were registered in, and nothing would tell when it is the wrong one.
 */
public final class DefenseListener {
    private DefenseListener() {
    }

    /** What would stop this damage. Nothing is shown or heard. */
    public static Defense choose(LivingEntity defender, DamageSource source) {
        if (!(defender instanceof ServerPlayer player)) {
            return Defense.NONE;
        }
        return DefenseRule.first(ServerFarness.stops(player, source), AegisDefense.stops(player, source),
                DashInvulnerability.blocks(player, source));
    }

    /** Game bus, lowest priority: other mods have their say first. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Defense defense = choose(event.getEntity(), event.getSource());
        if (defense == Defense.NONE) {
            return;
        }
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer player) {
            if (defense == Defense.FARNESS) {
                ServerFarness.showBlock(player, event.getSource());
            } else if (defense == Defense.AEGIS) {
                AegisDefense.showBlock(player, event.getSource());
            }
        }
    }
}
