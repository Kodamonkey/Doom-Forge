package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.Defended;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.DefenseRule;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.SenseHooks;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Noise;
import dev.doomforge.mobility.server.DashInvulnerability;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.saga.Doing;
import dev.doomforge.sorcery.server.AegisDefense;
import dev.doomforge.sorcery.server.ServerFarness;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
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

    /** What would stop a blow that landed now, to be told later by {@link Strikes#seen}. Nothing is shown or heard. */
    public static Defended look(ServerPlayer defender, DamageSource source) {
        Defense by = choose(defender, source);
        return new Defended(by, by == Defense.PARRY ? ServerGuard.parriesNow(defender) : Parry.NONE);
    }

    /** What would stop this damage. Nothing is shown or heard. */
    public static Defense choose(LivingEntity defender, DamageSource source) {
        if (!(defender instanceof ServerPlayer player)) {
            return Defense.NONE;
        }
        Defended seen = Strikes.seen(player, source);
        if (seen != null) {
            return seen.by();
        }
        if (CombatAttachments.data(player).form.untouchable(player.level().getGameTime())
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return Defense.CROSSING;
        }
        boolean farness = ServerFarness.stops(player, source);
        boolean aegis = AegisDefense.stops(player, source);
        boolean dash = DashInvulnerability.blocks(player, source);
        boolean parry = ServerGuard.parries(player, source);
        boolean guard = ServerGuard.blocks(player, source);
        return ServerConfig.newCore() ? DefenseRule.withNewCore(farness, aegis, parry, dash, guard)
                : DefenseRule.first(farness, aegis, dash, parry, guard);
    }

    /** Game bus, lowest priority: other mods have their say first. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DamageSource source = event.getSource();
        Defense defense = choose(player, source);
        if (defense == Defense.NONE) {
            ServerGuard.hurt(player, source, event.getAmount());
            return;
        }
        event.setCanceled(true);
        Doing.stops(player, defense, source.getEntity());
        if (defense == Defense.PARRY || defense == Defense.GUARD) {
            SenseHooks.noise(player, Noise.STEEL);
        }
        switch (defense) {
            case FARNESS -> ServerFarness.showBlock(player, source);
            case AEGIS -> AegisDefense.showBlock(player, source);
            case PARRY -> ServerGuard.parry(player, source);
            case GUARD -> ServerGuard.block(player, source, event.getAmount());
            case DASH -> {
                Deeds.done(player, Deed.DASH_THROUGH);
                ServerForms.dodged(player, source);
            }
            case CROSSING, NONE -> {
            }
        }
    }
}
