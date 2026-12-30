package dev.doomforge.saga;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.DelayMeter;
import dev.doomforge.combat.core.Lift;
import dev.doomforge.combat.server.Blows;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.PerfectStep;
import dev.doomforge.mobility.core.Roll;
import dev.doomforge.saga.core.Act;
import dev.doomforge.saga.core.OpenAct;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.core.Spell;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What each player is doing whose outcome is not known yet. It is told to {@link Acts} once, when nothing else can come of
 * it: that is how a blade that cuts for five ticks through five enemies is one act. Combat, magic and movement only say here
 * what happens, in a line each. Nothing is told of a strike that was cut before its contact.
 */
public final class Doing {
    /** One of each at a time. */
    public enum What {
        STRIKE, FORM, PLUNGE,
        /** A spell that is over in the tick in which it begins. */
        BURST,
        AEGIS, FARNESS, EDGE, STEP, TUMBLE, GUARD
    }

    public static final Supplier<AttachmentType<Doing>> DATA = SagaRecord.REGISTRY.register("doing",
            () -> AttachmentType.builder(() -> new Doing()).build());

    private final Map<What, OpenAct> open = new EnumMap<>(What.class);

    private Doing() {
        for (What what : What.values()) {
            open.put(what, new OpenAct());
        }
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    private static OpenAct of(ServerPlayer player, What what) {
        return player.getData(DATA).open.get(what);
    }

    private static long now(Entity who) {
        return who.level().getGameTime();
    }

    // What anybody may say. Of whoever is not a player nothing is told.

    /** The last one of these is over. */
    public static void begins(Entity who, What what, Act.Kind kind, boolean onBeat) {
        if (who instanceof ServerPlayer player) {
            over(player, what);
            if (SagaConfig.enabled()) {
                of(player, what).begin(kind, now(player), onBeat);
            }
        }
    }

    /** It begins, unless it has: for what strikes several times. */
    public static void goesOn(ServerPlayer player, What what, Act.Kind kind) {
        if (!of(player, what).isOpen()) {
            begins(player, what, kind, false);
        }
    }

    /** It hurts or moves this one. */
    public static void reaches(Entity who, What what, Entity target) {
        if (!(who instanceof ServerPlayer player)) {
            return;
        }
        OpenAct act = of(player, what);
        reach(player, act, target);
        if (what == What.STRIKE || what == What.FORM || what == What.PLUNGE) {
            reaches(player, What.EDGE, target); // The light goes with every blow of the blade.
        } else if (what == What.EDGE && act.useful()) {
            over(player, what);
        }
    }

    static void reach(ServerPlayer player, OpenAct act, Entity target) {
        Entity body = target instanceof PartEntity<?> part ? part.getParent() : target;
        act.reaches(body.getId(), body instanceof LivingEntity living && Blows.isRival(player, living), now(player));
    }

    /** Nothing else comes of it. */
    public static void over(Entity who, What what) {
        if (who instanceof ServerPlayer player) {
            Act act = of(player, what).end();
            if (act != null) {
                Acts.on(player, act);
            }
        }
    }

    // What only one place says.

    /** The jump key came late: the strike that has just landed is a lift. */
    public static void lifts(ServerPlayer player) {
        of(player, What.STRIKE).becomes(Act.Kind.LIFT);
    }

    /** A form begins. The guard was up for it, and not for a blow. */
    public static void forms(ServerPlayer player) {
        over(player, What.FORM);
        if (CombatAttachments.data(player).guard.held()) {
            of(player, What.GUARD).end();
        }
    }

    /** The guard goes up. With the button already up again, a blow may still be parried for so many ticks. */
    public static void guards(ServerPlayer player, int parries) {
        begins(player, What.GUARD, Act.Kind.GUARD, false);
        of(player, What.GUARD).waitUntil(now(player) + parries + late());
    }

    /** It has begun, and is paid. */
    public static void moves(ServerPlayer player, MobilityMove move) {
        switch (move) {
            case DASH -> {
                begins(player, What.STEP, Act.Kind.STEP, false);
                of(player, What.STEP).waitUntil(now(player) + PerfectStep.TICKS + late());
            }
            case ROLL -> {
                begins(player, What.TUMBLE, Act.Kind.TUMBLE, false);
                of(player, What.TUMBLE).waitUntil(now(player) + Roll.TICKS + late());
            }
            case GLIDE -> tell(player, Act.Kind.GLIDE, null, false);
            case DOUBLE_JUMP, WALL_JUMP, PLUNGE, SLIDE, LEDGE, CLIMB_UP, LEDGE_JUMP, VAULT -> {
            }
        }
    }

    /** With the new core a blow waits for whoever sees it from far away. */
    private static int late() {
        return ServerConfig.newCore() ? DelayMeter.AT_MOST : 0;
    }

    /** One that lasts and not one that flies: those are told by {@link ThrownAct}. */
    public static void casts(ServerPlayer player, Spell spell) {
        switch (spell) {
            case AEGIS -> begins(player, What.AEGIS, Act.Kind.AEGIS, false);
            case FARNESS -> begins(player, What.FARNESS, Act.Kind.FARNESS, false);
            case ARCANE_EDGE -> begins(player, What.EDGE, Act.Kind.EDGE, false);
            case BOLT, REPULSION, CONVERGENCE -> {
            }
        }
    }

    /** One of these has kept something away from the player. A guard and a parry say so with {@link #tell}. */
    public static void stops(Entity who, Defense by, @Nullable Entity from) {
        if (!(who instanceof ServerPlayer player)) {
            return;
        }
        switch (by) {
            case AEGIS -> serves(player, What.AEGIS, from, true);
            case FARNESS -> serves(player, What.FARNESS, from, true);
            case DASH -> serves(player, What.STEP, from, false); // Whether it was perfect is known a moment later.
            case GUARD, PARRY, CROSSING, NONE -> {
            }
        }
    }

    private static void serves(ServerPlayer player, What what, @Nullable Entity from, boolean over) {
        OpenAct act = of(player, what);
        act.serves(now(player));
        if (from != null) {
            act.reaches(from.getId(), true, now(player));
        }
        if (over) {
            over(player, what);
        }
    }

    /** A blow of this one has gone over the player, who was low. */
    public static void ducks(ServerPlayer player, Entity from) {
        serves(player, What.TUMBLE, from, false);
    }

    /** The dash was a perfect step. */
    public static void steps(ServerPlayer player, Entity from) {
        of(player, What.STEP).becomes(Act.Kind.JUST_STEP);
        serves(player, What.STEP, from, true);
    }

    /** The guard or a parry has stopped a blow of this one: the press was worth something. */
    public static void guards(ServerPlayer player, Act.Kind kind, Entity from, boolean held) {
        of(player, What.GUARD).end();
        tell(player, kind, from, held);
    }

    /** Something with no more to it. */
    public static void tell(ServerPlayer player, Act.Kind kind, @Nullable Entity whom, boolean useful) {
        Acts.on(player, new Act(kind, now(player), whom == null ? List.of() : List.of(whom.getId()), useful, false));
    }

    /** At the end of the player's tick: what cannot give anything else is told. */
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(DATA)) {
            return;
        }
        long now = now(player);
        CombatData data = CombatAttachments.data(player);
        // The jump key may still make a lift of it.
        boolean lifts = ServerConfig.newCore() && Lift.inTime(data.combo, now, ServerConfig.combat().serverSlackTicks());
        overUnless(player, What.STRIKE, data.combo.cutsOn(now) || data.combo.landed() && lifts);
        overUnless(player, What.FORM, data.form.active() || data.form.owes());
        MobilityState feet = MobilityAttachments.state(player);
        overUnless(player, What.PLUNGE, feet.plunging());
        overUnless(player, What.AEGIS, SorceryAttachments.state(player).aegisActive());
        overUnless(player, What.FARNESS, FarnessField.isUp(player));
        overUnless(player, What.EDGE, SorceryAttachments.edgeLit(player));
        OpenAct step = of(player, What.STEP);
        if (feet.invulnerableAt(now)) {
            step.waitUntil(now + late());
        }
        overUnless(player, What.STEP, !step.due(now));
        overUnless(player, What.TUMBLE, !of(player, What.TUMBLE).due(now));
        overUnless(player, What.GUARD, data.guard.held() || !of(player, What.GUARD).due(now));
    }

    private static void overUnless(ServerPlayer player, What what, boolean goesOn) {
        if (!goesOn) {
            over(player, what);
        }
    }
}
