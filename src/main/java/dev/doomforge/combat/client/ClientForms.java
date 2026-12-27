package dev.doomforge.combat.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.ImpactKind;
import dev.doomforge.combat.core.twinblades.CounterStep;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormChoice;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.net.FormPayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.sorcery.client.ClientSorcery;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.twinblades.TwinBladesSounds;
import dev.doomforge.twinblades.client.TwinBladesBody;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The forms of the twin blades branch for the local player: which one a click from behind the guard gives, and where it takes
 * the body. {@link ClientCombat} drives it. For whoever has learnt none, every click goes on to the combo.
 */
public final class ClientForms {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** How long a click is kept while a form, a dash or a recovery does not let it out. */
    private static final int KEPT_TICKS = 6;
    /** An enemy further than this has left: nobody is taken after it. */
    private static final double LOST = 8;
    /** How far the storm sees the enemy it follows. */
    private static final double FOLLOWS = 5;
    /** What Minecraft pulls down with each tick: enough to stay on the floor. */
    private static final double ON_FLOOR = -0.0784;
    private static final double LEVEL = 0.05;

    private static long keptAt = NEVER;
    /** Where the counter in progress began. */
    private static Vec3 from = Vec3.ZERO;
    /** The form moves the player in this tick, and not the keys. */
    private static boolean moves;

    private ClientForms() {
    }

    /** Before the clicks of this tick are looked at, so that the next strike may come on the last one of a form. */
    static void tick(LocalPlayer player, CombatData data, Set<ComboFlag> flags, long now) {
        FormRun run = data.form;
        if (!run.active()) {
            return;
        }
        if (Forms.stops(flags)) {
            stop(player, data, now);
            return;
        }
        FormSpec spec = FormSpec.of(run.form());
        TwinBladesSounds.tick(player, run.form(), now - run.startedAt());
        for (FormRun.Step step : run.tick(now)) {
            if (step.ended() || run.form() == Form.WIND_BLADE) {
                continue; // The cut of air is felt where it flies.
            }
            if (spec.crossing() > 0) {
                brake(player);
            }
            boolean small = step.contact() < spec.contacts().size() - 1;
            for (LivingEntity one : Forms.reached(player, spec, Forms.living(player.level(), data.formFoe), ClientCombat::isRival)) {
                Impact.landed(small ? ImpactKind.LIGHT : ImpactKind.FINISHER, one);
            }
        }
    }

    /**
     * @param pressed there is a new click in this tick
     * @return whether there is a click for the combo: this one, or one that was kept in vain
     */
    static boolean press(LocalPlayer player, CombatData data, Set<ComboFlag> flags, boolean pressed, long now) {
        if (data.form.active()) {
            if (pressed) {
                keptAt = now;
            }
            return false;
        }
        if (!pressed && now - keptAt > KEPT_TICKS) {
            return false;
        }
        FormChoice.Facts facts = facts(player, data, flags, now);
        Optional<Form> form = facts == null ? Optional.empty() : FormChoice.choose(facts);
        if (form.isEmpty()) {
            keptAt = NEVER;
            return true;
        }
        if (data.combo.owes(now) || flags.contains(ComboFlag.DASHING)) {
            if (pressed) {
                keptAt = now;
            }
            return false;
        }
        keptAt = NEVER;
        if (FormChoice.pays(form.get(), facts)) {
            start(player, data, form.get(), now);
        }
        return false;
    }

    /** Null if a click cannot give a form now, whatever is around. */
    private static FormChoice.Facts facts(LocalPlayer player, CombatData data, Set<ComboFlag> flags, long now) {
        if (!data.guard.held() || data.combo.active() || data.combo.buffered() || Forms.stops(flags)) {
            return null;
        }
        Set<Form> known = Forms.known(player);
        if (known.isEmpty() || data.guard.broken(now)
                || GuardState.busy(CombatFacts.readForGuard(player, ClientSorcery.holdingSpell(), now), GuardConfig.guard())) {
            return null;
        }
        boolean full = ClientCombat.streakFull(player, data, now);
        return Forms.facts(player, data, known, true, full, Stamina.state(player).amount(),
                Forms.firstAt(player, ClientCombat::isRival), now);
    }

    private static void start(LocalPlayer player, CombatData data, Form form, long now) {
        FormSpec spec = FormSpec.of(form);
        int seq = ClientCombat.nextSeq();
        ClientCombat.forgetHold();
        MobilityAttachments.state(player).endIFrames(player.level().getGameTime());
        // Shown now; the server says the same a moment later.
        Stamina.state(player).spend(spec.stamina(), Stamina.tuning(player));
        if (spec.spendsStreak()) {
            data.spentStreak.spend(now, seq);
        }
        data.form.start(now, form, seq);
        data.strikesBegun.begins(seq);
        data.formFoe = -1;
        if (spec.crossing() > 0 || spec.follow() > 0) {
            ClientMobility.halt();
        }
        if (form == Form.COUNTER_EDGE) {
            data.formFoe = data.defendedBy;
            data.forgetDefence();
            from = player.position();
            LivingEntity foe = Forms.living(player.level(), data.formFoe);
            Vec at = foe == null ? null : Forms.landing(player, from, foe).at();
            TwinBladesBody.backEdge(at == null ? player.getYRot() : facing(foe.getX() - at.x(), foe.getZ() - at.z(), player.getYRot()));
        } else {
            TwinBladesBody.play(Forms.clip(form));
        }
        TwinBladesSounds.tick(player, form, 0);
        // Minecraft only reports a hotbar change next tick, and the server would judge the form by the old item.
        player.connection.send(new ServerboundSetCarriedItemPacket(player.getInventory().selected));
        PacketDistributor.sendToServer(new FormPayload(seq, form));
    }

    private static float facing(double x, double z, float otherwise) {
        return x * x + z * z < 1.0E-6 ? otherwise : (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90;
    }

    /** Whether a dash, a roll or a new press of the guard may come out now. Those asked for before wait. */
    public static boolean lets(LocalPlayer player) {
        FormRun run = CombatAttachments.data(player).form;
        return !run.active() || run.canCut(AnimClock.ticks());
    }

    /** Whether the player goes through an enemy, which no spell cuts: one asked for meanwhile waits for the blow. */
    public static boolean crosses(LocalPlayer player) {
        return CombatAttachments.data(player).form.crosses(AnimClock.ticks());
    }

    /** Something that a form {@link #lets} begins in its place. */
    public static void cut(LocalPlayer player) {
        stop(player, CombatAttachments.data(player), AnimClock.ticks());
    }

    static void stop(LocalPlayer player, CombatData data, long now) {
        if (data.form.active()) {
            if (data.form.crosses(now)) {
                brake(player); // Or they would slide on at the speed of the crossing.
                if (before(player, Forms.living(player.level(), data.formFoe))) {
                    TwinBladesBody.giveUpTurn(); // It was to look at the enemy from the other side.
                }
            }
            PlayerAnimations.stop(player.getId(), Forms.clip(data.form.form()));
            data.cutForm(now);
        }
    }

    /** Whether the player is not past whoever they were going through. */
    private static boolean before(LocalPlayer player, @Nullable LivingEntity foe) {
        return foe == null || foe.position().subtract(player.position()).dot(foe.position().subtract(from)) > 0;
    }

    private static void brake(LocalPlayer player) {
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
    }

    /** The server did not let this form begin, or has cut it. */
    static void refused(LocalPlayer player, CombatData data, int seq) {
        if (data.form.active() && data.form.seq() == seq) {
            stop(player, data, AnimClock.ticks());
        }
    }

    /**
     * Somebody threw back the form or the hit that the press {@code seq} started. Whatever is in progress by now stops,
     * and the next strike waits {@code ticks} more than what was left of the one that was thrown back.
     */
    static void thrownBack(CombatData data, long now, int ticks, int seq) {
        int debt = data.formDebt(now);
        data.form.stop();
        data.second.cancel();
        if (data.form.knows(seq)) {
            data.combo.interruptAfter(Math.min(data.form.endOf(seq), now + CombatData.FORM_DEBT_TICKS), ticks);
        } else {
            // With the new core the server names the form that it stops: this one never began there.
            data.combo.interrupt(now, ServerConfig.newCore() ? ticks : ticks + debt, seq);
        }
    }

    /** The form moves the player and not the keys. */
    public static boolean moves() {
        return moves;
    }

    /** Once per tick, after the feet have been read and before the body moves. */
    public static void step(LocalPlayer player, Input input) {
        moves = false;
        CombatData data = CombatAttachments.data(player);
        if (!data.form.active()) {
            return;
        }
        FormSpec spec = FormSpec.of(data.form.form());
        long tick = AnimClock.ticks() - data.form.startedAt();
        if (tick <= spec.crossing()) {
            cross(player, input, data, (int) (spec.crossing() - tick + 1));
        } else if (spec.follow() > 0) {
            follow(player, input, spec);
        }
    }

    /** Through the enemy, wherever it is by now, and to a place where the body fits. */
    private static void cross(LocalPlayer player, Input input, CombatData data, int ticksLeft) {
        moves = true;
        ClientMobility.holdStill(input);
        input.jumping = false;
        LivingEntity foe = Forms.living(player.level(), data.formFoe);
        Vec3 here = player.position();
        if (foe == null || foe.position().distanceTo(from) > LOST) {
            brake(player);
            return;
        }
        Vec at = Forms.landing(player, from, foe).at();
        Vec way = CounterStep.stride(new Vec(here.x, here.y, here.z), at, ticksLeft);
        double climb = at.y() - here.y;
        // Up at once, or the edge of the block would stop the feet; down only at the end, for the same reason.
        double y = climb > LEVEL ? climb : climb < -LEVEL ? ticksLeft == 1 ? climb : 0 : player.onGround() ? ON_FLOOR : 0;
        player.setDeltaMovement(way.x(), y, way.z());
        player.resetFallDistance();
    }

    /** Step by step after the enemy in front. With nobody there the player walks as they like. */
    private static void follow(LocalPlayer player, Input input, FormSpec spec) {
        LivingEntity foe = Forms.first(player, FOLLOWS, ClientCombat::isRival);
        if (foe == null || !ClientCombat.isRival(foe)) {
            return;
        }
        moves = true;
        ClientMobility.holdStill(input);
        input.jumping = false;
        if (player.hurtTime > 0 || !player.onGround()) {
            return; // A blow still pushes.
        }
        AABB box = foe.getBoundingBox();
        double x = Mth.clamp(player.getX(), box.minX, box.maxX) - player.getX();
        double z = Mth.clamp(player.getZ(), box.minZ, box.maxZ) - player.getZ();
        double away = Math.hypot(x, z);
        double step = away < 1.0E-4 ? 0 : spec.advance(away) / away;
        AABB next = player.getBoundingBox().move(x * step, 0, z * step).expandTowards(0, -1.01, 0);
        if (player.level().noCollision(player, next)) {
            step = 0; // An edge.
        }
        player.setDeltaMovement(x * step, player.getDeltaMovement().y, z * step);
    }

    static void forget() {
        keptAt = NEVER;
        moves = false;
    }
}
