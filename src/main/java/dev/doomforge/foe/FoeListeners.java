package dev.doomforge.foe;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Game bus. Runs the blows and the staggers of every creature, and what they forbid meanwhile. */
final class FoeListeners {
    private FoeListeners() {
    }

    static void onTickPre(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide) {
            Stagger.tick(entity);
            Strikes strikes = Strikes.existing(entity);
            if (strikes != null) {
                strikes.tick();
            }
            if (entity instanceof Mob mob) {
                Blindness.tick(mob);
            }
        }
    }

    static void onTickPost(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide) {
            Strikes strikes = Strikes.existing(mob);
            if (strikes != null) {
                strikes.afterTick();
            }
        }
    }

    static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Mob mob
                && mob.getType().is(VanillaFoes.WARNS)) {
            WarnedMelee.addTo(mob);
        }
    }

    /** Whoever is about to strike is hurt by a common hit but keeps its place. */
    static void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide && !Stagger.active(mob)) {
            Strikes strikes = Strikes.existing(mob);
            if (strikes != null && (strikes.busy() || Turns.steady(mob))) {
                event.setCanceled(true);
            }
        }
    }

    /** A staggered creature hurts nobody by touching them either. */
    static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker && Stagger.active(attacker)
                && !event.getSource().is(DamageTypes.THORNS)) {
            event.setCanceled(true);
        }
    }

    static void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        LivingEntity entity = event.getEntityLiving();
        Strikes strikes = Strikes.existing(entity);
        if (Stagger.active(entity) || strikes != null && strikes.busy()) {
            event.setCanceled(true);
        }
    }
}
