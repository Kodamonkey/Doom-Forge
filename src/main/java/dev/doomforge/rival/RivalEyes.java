package dev.doomforge.rival;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.foe.Opponents;
import dev.doomforge.rival.core.Senses;
import dev.doomforge.sorcery.FarnessField;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** What a rival sees of its opponent: only what is there for everybody to see. */
final class RivalEyes {
    /** What it can cover, in front of it: 120 degrees. */
    private static final double FRONT = 0.5;
    /** Half the width of a rival, which a blow does not need to cross. */
    private static final double HALF_BODY = 0.3;
    private static final double SAME_FLOOR = 1.5;
    private static final double WATCHED = 8;
    /** Something thrown that arrives in this many ticks. */
    private static final double SOON_TICKS = 7;
    private static final int LOOKS_EVERY = 2;

    private final Rival rival;
    private boolean incoming;
    /** The critical that struck it, by the tick in which it began. */
    private long struckBy = -1;

    RivalEyes(Rival rival) {
        this.rival = rival;
    }

    /** A critical has found it, so whoever made it has not missed. */
    void struckByCritical(ServerPlayer player) {
        struckBy = CombatAttachments.data(player).combo.hitStart();
    }

    /** @param clear its last blow did not have to wait for somebody else's */
    Senses look(LivingEntity target, boolean cornered, boolean clear) {
        int swing = 0;
        int lands = 0;
        double reach = 0;
        boolean careless = target.isUsingItem() && switch (target.getUseItem().getUseAnimation()) {
            case EAT, DRINK, BOW, CROSSBOW, SPEAR -> true;
            default -> false;
        };
        boolean shielded = false;
        if (target instanceof ServerPlayer player) {
            reach = player.entityInteractionRange() + CombatWeapons.tuning(player).reachBonus() + HALF_BODY;
            CombatData data = CombatAttachments.data(player);
            ComboState combo = data.combo;
            if (data.form.active()) {
                swing = Math.max(1, (int) (data.form.startedAt() & Integer.MAX_VALUE));
                lands = FormSpec.of(data.form.form()).contacts().getFirst().tick();
            } else if (combo.active()) {
                swing = Math.max(1, (int) (combo.hitStart() & Integer.MAX_VALUE));
                lands = combo.hit().impactTick();
                careless |= combo.hitIndex() == ComboState.CRITICAL && struckBy != combo.hitStart()
                        && player.level().getGameTime() - combo.hitStart() > lands + 1;
            }
            shielded = FarnessField.isUp(player);
        }
        if (rival.tickCount % LOOKS_EVERY == 0) {
            incoming = somethingComes();
        }
        return new Senses(apart(target), rival.getSensing().hasLineOfSight(target),
                inFront(target.position()), swing, lands, reach, careless, incoming, shielded, cornered, clear,
                Opponents.look(rival, target));
    }

    /** On the ground, unless they are higher or lower than a jump takes them. */
    private double apart(LivingEntity target) {
        double height = Math.max(0, Math.abs(target.getY() - rival.getY()) - SAME_FLOOR);
        return Math.hypot(Rival.distance(rival, target), height);
    }

    /** From where its body looks, not its head. */
    boolean inFront(Vec3 at) {
        Vec3 to = new Vec3(at.x - rival.getX(), 0, at.z - rival.getZ());
        if (to.lengthSqr() < 1.0E-4) {
            return true;
        }
        return Vec3.directionFromRotation(0, rival.getYRot()).dot(to.normalize()) >= FRONT - 1.0E-6;
    }

    private boolean somethingComes() {
        Vec3 chest = rival.getBoundingBox().getCenter();
        for (Projectile p : rival.level().getEntitiesOfClass(Projectile.class, rival.getBoundingBox().inflate(WATCHED),
                p -> p.getOwner() != rival && !rival.isOwnBolt(p) && !(p instanceof AbstractArrow a && a.inGround))) {
            Vec3 to = chest.subtract(p.position());
            Vec3 speed = p.getDeltaMovement();
            double closing = speed.lengthSqr() < 1.0E-4 ? 0 : to.dot(speed) / speed.lengthSqr();
            if (closing > 0 && closing < SOON_TICKS && to.subtract(speed.scale(closing)).lengthSqr() < 1.5
                    && inFront(p.position())) {
                return true;
            }
        }
        return false;
    }
}
