package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatData.Silent;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.Silence;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.combat.core.SilentStrike.Way;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.net.SilentKillPayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.DiesQuietly;
import dev.doomforge.foe.Open;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.murk.HeldBreath;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.network.PacketDistributor;

/** The silent strike and its trail, for real: whom it takes, what becomes of them and who is told. */
public final class ServerSilence {
    /** Blocks further that somebody may be here than where their player saw them. */
    private static final double SLACK = 2;
    private static final float DEADLY = 10_000;
    /** What a hard one feels of the blow itself; the rest is taken from it whatever it wears. */
    private static final float FELT = 1;
    /** After the contact, until the feet are on the ground. */
    private static final int SOFT_TICKS = 30;

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private ServerSilence() {
    }

    /** Whoever counts silent deaths. */
    @FunctionalInterface
    public interface Listener {
        /**
         * This player has killed somebody in silence.
         *
         * @param death which one of the trail it is, from 1 to 3: a whole trail has a single 1
         */
        void killed(ServerPlayer player, LivingEntity victim, int death);
    }

    /** For other parts of the mod. Register once, while the mod loads. It is called in the middle of the blow. */
    public static void listen(Listener listener) {
        LISTENERS.add(listener);
    }

    /**
     * Tells whoever chooses the strike of a press that it may be a silent one.
     *
     * @param foe      whom the player's own side said, or {@link Silence#NOBODY}
     * @param forgiven ticks that somebody may have been shouting for
     */
    static void read(ServerPlayer player, CombatData data, StrikeChoice.Facts facts, MoveTable table, int seq, int foe, int forgiven, long now) {
        data.nextSilent = find(player, data, seq, foe, forgiven, now);
        if (data.nextSilent != null && table.moves().contains(Move.SILENT)) {
            facts.unawareAt = 0;
            facts.moves.add(Move.SILENT);
            data.combo.reachesIn(data.nextSilent.ticks());
        }
    }

    private static Silent find(ServerPlayer player, CombatData data, int seq, int foe, int forgiven, long now) {
        if (foe < 0 || !Silence.works(player) || !(player.level().getEntity(foe) instanceof Mob mob) || !StrikeTargets.canStrike(player, mob)
                || !Alertness.unaware(mob, player, forgiven)) {
            return null;
        }
        boolean trail = data.trail.open(now, ServerConfig.combat().serverSlackTicks() + ServerDelay.trip(player));
        Way way = Silence.way(player, data, mob, Alertness.spent(mob), trail, SLACK, now);
        return way == null ? null : new Silent(seq, foe, way, Silence.ticks(player, mob, way));
    }

    /** One begins. Before its gesture is chosen. */
    static void starts(ServerPlayer player, CombatData data, int seq) {
        data.silent = data.nextSilent != null && data.nextSilent.seq() == seq ? data.nextSilent : null;
    }

    /** It has begun, and nothing has cut it yet. */
    static void begins(ServerPlayer player, CombatData data, long now) {
        if (data.silent == null) {
            return;
        }
        Way way = data.silent.way();
        if (way == Way.TRAIL) {
            data.trail.flies(now);
            Stamina.spend(player, Silence.cost(player, way));
        }
        if (way.flies()) {
            if (data.feet.stance(now) == Stance.LEDGE) {
                data.feet.endStance();
                MobilityAttachments.state(player).grip().letGo(now);
            }
            MobilityAttachments.state(player).fallsSoftly(now + data.silent.ticks() + SOFT_TICKS);
            holdUp(player);
        }
    }

    /** Every tick of the player. */
    static void tick(ServerPlayer player, CombatData data) {
        if (data.silences() && data.silent != null && data.silent.way().flies()) {
            holdUp(player);
        }
    }

    /** They fly: no fall is counted, so none hurts and none is heard. */
    private static void holdUp(ServerPlayer player) {
        player.resetFallDistance();
        player.connection.aboveGroundTickCount = 0;
    }

    /** Something has cut it. Whoever it was for has felt somebody there. */
    static void cut(ServerPlayer player, CombatData data) {
        if (data.silent != null && player.level().getEntity(data.silent.foe()) instanceof Mob mob && mob.isAlive()) {
            Alertness.suspect(mob, player, Awareness.FULL);
        }
        data.silent = null;
    }

    /** The contact. Whether it took somebody was settled by the click: a shout since then does not save them. */
    static void land(ServerPlayer player, CombatData data, long now) {
        Silent silent = data.silent;
        data.silent = null;
        if (silent == null || !(player.level().getEntity(silent.foe()) instanceof Mob mob) || !mob.isAlive()
                || !Silence.reaches(player, mob, SLACK) || !CommonHooks.onPlayerAttackTarget(player, mob)) {
            return;
        }
        if (silent.way().flies()) {
            holdUp(player);
        }
        float taken = Silence.kills(mob) ? kill(player, data, mob, now) : wound(player, mob);
        if (taken < 0) {
            return;
        }
        data.feet.hit();
        Doing.reaches(player, What.STRIKE, mob);
        player.setLastHurtMob(mob);
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(taken * 10));
        StrikeExecutor.wearWeapon(player, player.getMainHandItem(), mob);
        player.causeFoodExhaustion(0.1F);
    }

    /**
     * Whoever a plunge comes down on, if they have not found the player out and it is one of those that die of this. The
     * landing is as loud as ever.
     *
     * @return the health it took, or -1 if this one is struck like any other
     */
    static float crushes(ServerPlayer player, CombatData data, LivingEntity target, long now) {
        if (!Silence.works(player) || !(target instanceof Mob mob) || !Alertness.obeys(mob) || !Alertness.unaware(mob, player, 0)
                || !Silence.kills(mob)) {
            return -1;
        }
        data.killsQuietly = true;
        try {
            return CommonHooks.onPlayerAttackTarget(player, mob) ? kill(player, data, mob, now) : -1;
        } finally {
            data.killsQuietly = false;
        }
    }

    private static float kill(ServerPlayer player, CombatData data, Mob mob, long now) {
        ServerLevel level = player.serverLevel();
        float before = mob.getHealth();
        boolean mute = mob.isSilent();
        hush(mob, true, true);
        mob.hurt(CombatDamage.strike(level, player), DEADLY);
        if (mob.isAlive()) {
            hush(mob, mute, false); // Something protects it.
            return -1;
        }
        CombatSounds.SILENT.forEach(cue -> cue.play(level, mob.position()));
        int death = data.trail.killed(now);
        PacketDistributor.sendToPlayer(player, new SilentKillPayload(death));
        HeldBreath.killedQuietly(player);
        LISTENERS.forEach(listener -> listener.killed(player, mob, death));
        return before;
    }

    private static void hush(Mob mob, boolean mute, boolean dies) {
        mob.setSilent(mute);
        if (mob instanceof DiesQuietly loud) {
            loud.dieQuietly(dies);
        }
    }

    /** One of the hard ones: it is hurt, open for a while, and from now on it fights. */
    private static float wound(ServerPlayer player, Mob mob) {
        float before = mob.getHealth();
        float left = SilentStrike.left(before, mob.getMaxHealth());
        Alertness.strikeQuietly(mob);
        Open.set(mob, SilentStrike.OPEN_TICKS, false);
        mob.hurt(CombatDamage.strike(player.serverLevel(), player), Math.min(FELT, before / 2));
        mob.setHealth(Math.min(mob.getHealth(), left));
        CombatSounds.SILENT.getFirst().play(player.serverLevel(), mob.position());
        Alertness.reveal(mob, player);
        return before - mob.getHealth();
    }

    /** Somebody has found this player out. After a silent death, and with nobody else fighting them, the streak is full. */
    public static void onFound(Mob by, ServerPlayer player) {
        CombatData data = CombatAttachments.data(player);
        long now = player.level().getGameTime();
        if (Silence.works(player) && !Alertness.othersFight(player, by) && data.trail.seen(now)) {
            data.streak.charge(now, ServerGuard.critical(player));
            ServerCombat.showStreak(player);
        }
    }
}
