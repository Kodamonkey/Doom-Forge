package dev.doomforge.foe;

import dev.doomforge.config.FoeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.FoeRules;
import dev.doomforge.foe.core.GroupTurns;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.pathfinder.Path;

/**
 * Whose turn it is to attack a player. A mob that wants to asks on every tick and strikes only while it has it;
 * {@link Strikes} gives the turn back by itself when the attack ends.
 */
public final class Turns {
    /** From this close on, a mob asks for the turn. */
    public static final double ASK_FROM = 9.5;
    static final int REST = 40;
    private static final int ARRIVE = 60;

    private Turns() {
    }

    static GroupTurns of(ServerPlayer player) {
        return player.getData(FoeAttachments.TURNS);
    }

    /**
     * Asks for the turn, or keeps it.
     *
     * @param arrived it is within reach already
     * @return whether it has the turn
     */
    public static boolean ask(Mob mob, ServerPlayer player, boolean arrived) {
        return of(player).ask(mob.getId(), distance(mob, player), angle(mob, player), arrived, now(mob), tuning(mob));
    }

    /** For whoever shoots from further away than a turn is given at: as if it stood at the edge. */
    public static boolean askFromAfar(Mob mob, ServerPlayer player) {
        return of(player).ask(mob.getId(), Math.min(distance(mob, player), ASK_FROM), angle(mob, player), true, now(mob), tuning(mob));
    }

    /** For a rival, on every tick of its fight: it always has one of the turns. */
    public static void claim(Mob mob, ServerPlayer player) {
        of(player).claim(mob.getId(), distance(mob, player), angle(mob, player), now(mob), tuning(mob));
    }

    public static boolean mustWait(Mob mob, ServerPlayer player) {
        return of(player).mustWait(mob.getId(), now(mob));
    }

    /** Somebody else has a face-off with this player, or it has just been made to step back. */
    static boolean barred(Mob mob, ServerPlayer player) {
        return of(player).barred(mob.getId(), now(mob));
    }

    /** Whether this attack, started now, would land far enough from everybody else's blows. */
    public static boolean clear(Mob mob, ServerPlayer player, Attack attack) {
        return !barred(mob, player) && of(player).fits(mob.getId(), now(mob) + attack.firstImpact(), now(mob) + attack.lastImpact(),
                FoeConfig.impactGap());
    }

    /** With the new core: this mob has a blow for whoever stands high, so the others stay. */
    public static void answersUp(Mob mob, ServerPlayer player) {
        if (ServerConfig.newCore() && Opponents.look(mob, player).high()) {
            of(player).answersUp(now(mob));
        }
    }

    /** With the new core: it has found no way to this player. If that is because they stand high, the group takes note. */
    static void noWay(Mob mob, ServerPlayer player) {
        if (ServerConfig.newCore() && !getsUp(mob) && Opponents.look(mob, player).high()) {
            of(player).noWayUp(now(mob));
        }
    }

    /** Looks for the way again while it keeps out of reach. */
    static void lookUp(Mob mob, ServerPlayer player) {
        Path path = mob.getNavigation().createPath(player, 0);
        if (path == null || !path.canReach()) {
            noWay(mob, player);
        }
    }

    /** It climbs or flies. */
    private static boolean getsUp(Mob mob) {
        return mob instanceof Spider || mob instanceof Blaze;
    }

    /**
     * Nobody of the group can do anything to this player, who stands high over this one: it keeps out of their reach. Not if it
     * climbs, or has something to shoot with.
     */
    static boolean covers(Mob mob, ServerPlayer player) {
        return of(player).covers(now(mob)) && !getsUp(mob) && !VanillaFoes.shoots(mob) && Opponents.look(mob, player).high();
    }

    /** It is about to strike this player, so a common hit hurts it but does not push it away. */
    static boolean steady(Mob mob) {
        return mob.getTarget() instanceof ServerPlayer player
                && FoeRules.steady(of(player).holds(mob.getId(), now(mob)), distance(mob, player));
    }

    static void started(Mob mob, ServerPlayer player, Attack attack) {
        of(player).started(mob.getId(), now(mob) + attack.firstImpact(), now(mob) + attack.lastImpact());
    }

    static void ended(Mob mob, ServerPlayer player, boolean cut) {
        if (cut) {
            of(player).cut(mob.getId(), now(mob));
        }
        of(player).release(mob.getId(), now(mob), REST);
    }

    /** From centre to centre, on the ground. */
    static double distance(Entity a, Entity b) {
        return Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
    }

    /** Where it stands around the player, in degrees. */
    private static double angle(Entity mob, Entity player) {
        return Math.atan2(mob.getZ() - player.getZ(), mob.getX() - player.getX()) * Mth.RAD_TO_DEG;
    }

    private static long now(Entity e) {
        return e.level().getGameTime();
    }

    private static GroupTurns.Tuning tuning(Entity e) {
        return new GroupTurns.Tuning(FoeConfig.turns(e.level().getDifficulty()), FoeConfig.impactGap(), REST, ARRIVE);
    }
}
