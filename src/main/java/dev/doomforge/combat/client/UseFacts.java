package dev.doomforge.combat.client;

import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.UseOrder;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.StrikePhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** What the local player's use button finds around them, for {@link UseOrder}. */
final class UseFacts {
    /** Further away than this nobody is looked for. */
    private static final double LOOK = 16;

    private UseFacts() {
    }

    /**
     * @param offHand   the other hand has something to use
     * @param minecraft there is something under the crosshair that the button uses
     */
    static UseOrder.Facts read(Minecraft mc, LocalPlayer player, boolean offHand, boolean minecraft) {
        UseOrder.Facts facts = new UseOrder.Facts();
        facts.armed = CombatWeapons.isComboWeapon(player.getMainHandItem());
        facts.offHand = offHand;
        facts.block = minecraft;
        facts.crouching = player.isSecondaryUseActive();
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(LOOK),
                e -> e != player && e.isAlive() && isFoe(e))) {
            FoeMove move = FoeMove.of(e);
            facts.warned |= move != null && move.target() == player.getId() && move.phase(e, 0) == StrikePhase.WINDUP;
            double distance = e.distanceTo(player);
            if (distance < facts.foeAt && player.hasLineOfSight(e)) {
                facts.foeAt = distance;
            }
        }
        return facts;
    }

    static boolean isFoe(LivingEntity e) {
        return e instanceof Enemy || e instanceof Player other && !other.isSpectator() || e instanceof Mob mob && mob.isAggressive();
    }
}
