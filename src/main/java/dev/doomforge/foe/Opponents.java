package dev.doomforge.foe;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.foe.core.Foe;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.sorcery.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** What a mob can tell of whoever it fights, and how big it is itself. Server side. */
public final class Opponents {
    private Opponents() {
    }

    public static Foe look(Mob mob, LivingEntity target) {
        double up = target.getY() - mob.getY();
        boolean behind = behind(mob, target);
        if (!(target instanceof ServerPlayer player)) {
            return new Foe(Foe.PLAIN.feet(), up, behind, 0, target.isBlocking(), false);
        }
        return new Foe(MobilityAttachments.stance(player), up, behind, Exposure.of(player).still(),
                player.isBlocking() || CombatAttachments.data(player).guard.stance(),
                SorceryAttachments.charge(player).spell() != null);
    }

    private static boolean behind(Mob mob, LivingEntity target) {
        Vec3 to = target.position().subtract(mob.position());
        return Vec3.directionFromRotation(0, mob.getYRot()).dot(new Vec3(to.x, 0, to.z)) < 0;
    }

    public static FoeRank rank(Mob mob) {
        FoeRank own = mob instanceof MakesBlows m ? m.rank() : null;
        return own != null ? own : FoeRank.of(mob.getMaxHealth(), mob instanceof ReactsToBlows);
    }
}
