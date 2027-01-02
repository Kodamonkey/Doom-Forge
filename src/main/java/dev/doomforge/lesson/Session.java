package dev.doomforge.lesson;

import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.lesson.core.Cause;
import dev.doomforge.lesson.core.Goal;
import dev.doomforge.lesson.core.LessonEngine;
import dev.doomforge.lesson.core.LessonEngine.News;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.lesson.core.LessonStep;
import dev.doomforge.lesson.core.Need;
import dev.doomforge.lesson.core.Phase;
import dev.doomforge.lesson.core.Show;
import dev.doomforge.lesson.core.Sign;
import dev.doomforge.lesson.core.Sign.Answer;
import dev.doomforge.lesson.core.Stage;
import dev.doomforge.lesson.core.Swing;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.Roll;
import dev.doomforge.place.PlaceBlocks;
import dev.doomforge.place.Places;
import dev.doomforge.place.core.AnvilRoom;
import dev.doomforge.place.core.Part;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.core.Act;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.story.net.LinePayload;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** A player alone with the Mould in a room of the Small Anvil: one lesson, or a node of the tree that they are trying. */
final class Session {
    /** Ids of the two blows of the Mould: its poses go by them. */
    static final String SLASH = "mould_slash";
    static final String SWEEP = "mould_sweep";

    private static final double REACH = 3.2;
    private static final double WIDE = 140;
    private static final float DAMAGE = 5;
    private static final int REST = 12;
    /** Between two of its blows, once it has recovered. */
    private static final int PAUSE = 24;
    private static final int TRY_WARNING = 22;
    private static final int TRY_PAUSE = 70;
    /** How far past its reach it begins, for whoever has to come through or under it. */
    private static final double COMES_FROM = 1.3;
    /** For whoever still sees their screen load. */
    private static final int ARRIVES = 20;
    /** Where somebody watches from, if neither they nor the shadow need the room: near enough to see it well. */
    private static final double WATCHES_FROM = 5.5;
    private static final int PASSED_TICKS = 26;
    private static final int OVER_TICKS = 60;
    /** A moment for the eyes before what they do cuts the show short. */
    private static final int WATCHES = 8;
    private static final int LINE_TICKS = 60;
    /** Longer than this without a blow and without spending anything, whoever tries something is fresh again. */
    private static final int FRESH_AFTER = 60;
    private static final int I_FRAMES = 9;
    private static final int LEAPS_WITH = 14;
    private static final int DASH_TICKS = 6;
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final ServerPlayer player;
    private final AnvilRoom room;
    @Nullable
    private final LessonEngine engine;
    @Nullable
    private final Ability tried;
    private final Hands hands;
    private Mould mould;

    private Phase phase;
    private long since;
    private Show show;
    /** It waits for the Mould to be on its feet. */
    private boolean showing;
    private boolean far;

    private long nextBlow;
    private long blowBegan;
    private boolean shown;
    private boolean sweepNext;
    @Nullable
    private Answer answered;
    private boolean stepped;
    private long quietSince;

    /** Ground under their feet on this side of the hole, and when they left it. */
    private boolean near;
    private long leftAt;
    private int hole;

    private Session(ServerPlayer player, AnvilRoom room, @Nullable LessonEngine engine, @Nullable Ability tried) {
        this.player = player;
        this.room = room;
        this.engine = engine;
        this.tried = tried;
        hands = new Hands(player);
    }

    static Session lesson(ServerPlayer player, AnvilRoom room, LessonPlan plan, int from) {
        Session session = new Session(player, room, new LessonEngine(plan, from, Need::met), null);
        session.begin(Phase.GREET);
        return session;
    }

    static Session tries(ServerPlayer player, AnvilRoom room, Ability ability) {
        Session session = new Session(player, room, null, ability);
        session.begin(Phase.TRY);
        session.build(Stage.of(ability));
        session.nextBlow = session.now() + TRY_PAUSE;
        return session;
    }

    ServerPlayer pupil() {
        return player;
    }

    AnvilRoom room() {
        return room;
    }

    @Nullable
    LessonEngine engine() {
        return engine;
    }

    private long now() {
        return player.level().getGameTime();
    }

    private ServerLevel level() {
        return player.serverLevel();
    }

    private void begin(Phase first) {
        mould = new Mould(LessonEntities.MOULD.get(), level());
        mould.teach(this);
        mould.moveTo(room.middleX() + 0.5, AnvilRoom.FLOOR + 1, room.middleZ() + 0.5, 0, 0);
        mould.yBodyRot = mould.yHeadRot = 0;
        mould.setTarget(player);
        level().addFreshEntity(mould);
        turn(first);
        Belongings.refresh(player);
    }

    /** The lesson ends, whoever asks. What it put in the room goes with it. */
    void end() {
        mould.discard();
        LessonView.hide(player);
        if (Places.is(player.level())) {
            PlaceBlocks.restore(level(), room);
        }
    }

    private void turn(Phase next) {
        phase = next;
        since = now();
        tell();
    }

    private void tell() {
        boolean passed = phase == Phase.PASSED; // The engine is already at the next one.
        LessonView.show(player, engine == null
                ? new LessonView(null, tried, phase, 0, since, 0, 0, 0, List.of(), null, false)
                : new LessonView(engine.plan(), null, phase, engine.row(), since, engine.warning(),
                        engine.number() - (passed ? 1 : 0), engine.of(), passed ? List.of() : engine.marks(), phase == Phase.PLAY || phase == Phase.SHOW ? engine.cause() : null, far));
    }

    // Each tick.

    /** @return false once it is over and they have to go */
    boolean tick() {
        if (mould.isRemoved()) { // By a command. Without it nothing goes on.
            return false;
        }
        long now = now();
        List<Sign> signs = hands.read(now);
        long at = now - since;
        switch (phase) {
            case GREET -> {
                if (player.isChangingDimension()) {
                    since = now;
                } else if (at == ARRIVES) {
                    mould.greet();
                } else if (at >= ARRIVES + Mould.WRIST_TICKS) {
                    show();
                }
            }
            case SHOW -> shows(now, at);
            case PLAY -> {
                for (Sign sign : signs) {
                    heed(engine.see(sign, now));
                }
                if (phase == Phase.PLAY) {
                    watchHole(now);
                }
                if (phase == Phase.PLAY) {
                    heed(engine.see(new Sign.Tick(), now));
                }
                if (phase == Phase.PLAY) {
                    attack(now);
                    tell();
                }
            }
            case PASSED -> {
                if (at >= PASSED_TICKS) {
                    show();
                }
            }
            case DONE, PUT_OFF -> {
                return at < OVER_TICKS;
            }
            case TRY -> tryOut(now);
        }
        return true;
    }

    private void shows(long now, long at) {
        if (!showing) {
            Strikes.of(mould).cut();
            showing = Strikes.of(mould).ready();
            since = now;
            tell();
        } else if (at == show.warns()) {
            swing(show.lands() - show.warns(), true);
        } else if (at >= show.ticks() || at > WATCHES && hands.moved()) {
            play();
        }
    }

    private void show() {
        show = Show.of(engine.step().warned(engine.warning()));
        showing = false;
        openHole(engine.gap());
        // Back to where it is all seen from, and where the step begins.
        place();
        turn(Phase.SHOW);
        if (engine.failures() == 0 && carriesEmber()) {
            LinePayload.say(player, Component.translatable("saga.doomforge.who.ember"),
                    Component.translatable("lesson.doomforge." + engine.plan().id() + ".ember"), LINE_TICKS, null);
        }
    }

    private boolean carriesEmber() {
        return player.getInventory().contains(stack -> stack.is(ProgressRegistry.GUIDE_EMBER.get()));
    }

    private void place() {
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        // The dash needs its run, and from nearer the shadow that rolls leaves the view.
        boolean closer = engine != null && engine.plan() != LessonPlan.DASH && engine.plan() != LessonPlan.ROLL;
        double away = closer ? WATCHES_FROM : AnvilRoom.ARRIVAL;
        player.connection.teleport(room.middleX() + 0.5, AnvilRoom.FLOOR + 1, room.middleZ() + 0.5 + away, AnvilRoom.ARRIVAL_YAW, 0);
        near = true;
    }

    private void play() {
        Strikes.of(mould).cut();
        engine.again();
        Belongings.refresh(player);
        answered = null;
        nextBlow = now() + PAUSE;
        turn(Phase.PLAY);
    }

    private void heed(News news) {
        switch (news) {
            case NOTHING, CLOSER -> {
            }
            case FAILED -> Belongings.refresh(player);
            case SHOW -> show();
            case STEP -> {
                spark();
                Belongings.refresh(player);
                openHole(0);
                turn(Phase.PASSED);
            }
            case DONE -> {
                spark();
                Lessons.done(player, engine.plan());
                openHole(0);
                turn(Phase.DONE);
            }
            case PUT_OFF -> turn(Phase.PUT_OFF);
        }
    }

    private void spark() {
        level().playSound(null, mould, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.45F, 1.7F);
        level().sendParticles(ProgressRegistry.EMBER.get(), mould.getX(), mould.getY(0.7), mould.getZ(), 24, 0.25, 0.35, 0.25, 0.09);
    }

    // The blows of the Mould.

    private void attack(long now) {
        LessonStep step = engine.step();
        boolean strikes = step.swing() != Swing.NONE;
        boolean parries = strikes && engine.plan() != LessonPlan.DASH && engine.plan() != LessonPlan.ROLL;
        double away = Math.sqrt(mould.distanceToSqr(player.getX(), mould.getY(), player.getZ()));
        boolean comes = away <= (parries ? REACH - 0.2 : REACH + COMES_FROM);
        far = strikes && !comes && !Strikes.of(mould).busy();
        if (!Strikes.of(mould).ready()) {
            nextBlow = Math.max(nextBlow, now + PAUSE / 2);
        }
        if (strikes && comes && now >= nextBlow && Strikes.of(mould).ready()) {
            swing(engine.warning(), false);
        }
    }

    /** @param harmless only to be looked at */
    private void swing(int warning, boolean harmless) {
        boolean sweep = phase == Phase.TRY ? sweepNext : engine.step().swing() == Swing.SWEEP;
        BlowShape shape = BlowShape.cone(REACH, WIDE);
        // It is drawn as it is, but it goes over the head of anybody.
        BlowShape drawn = sweep ? shape.above(harmless ? 100 : BlowShape.HIGH_SWEEP) : harmless ? BlowShape.none() : shape;
        Blow blow = Blow.of(sweep ? SWEEP : SLASH, warning, REST, REACH).shape(drawn).advance(0).damage(DAMAGE);
        shown = harmless;
        answered = null;
        stepped = false;
        blowBegan = now();
        Strikes.of(mould).start(Attack.of(blow), player);
    }

    /** What they have just done, as it is told to everybody: only what answers a blow matters here. */
    void onAct(Act act) {
        if (!act.whom().contains(mould.getId())) {
            return;
        }
        switch (act.kind()) {
            case PARRY -> answered = Answer.PARRIED;
            case JUST_PARRY -> answered = Answer.JUST_PARRIED;
            case GUARD -> answered = Answer.BLOCKED;
            case JUST_STEP -> stepped = true;
            default -> {
            }
        }
    }

    /** One of its blows has landed, and all that had to come of it has. */
    void onBlow(Blow blow, boolean hurt) {
        long now = now();
        nextBlow = now + PAUSE;
        quietSince = now;
        if (shown || phase != Phase.PLAY) {
            return;
        }
        Answer answer = answer(hurt, now);
        Cause why = answer == Answer.HURT ? why(now) : null;
        Belongings.refresh(player);
        heed(engine.see(new Sign.Blow(answer, why), now));
    }

    private Answer answer(boolean hurt, long now) {
        if (answered != null) {
            return answered;
        }
        if (hurt) {
            return Answer.HURT;
        }
        boolean reached = mould.distanceToSqr(player.getX(), mould.getY(), player.getZ()) <= (REACH + 0.3) * (REACH + 0.3);
        if (stepped || reached && now - hands.dashedAt() <= I_FRAMES) {
            return Answer.THROUGH;
        }
        return reached && (LowBody.is(player) || now - hands.rolledAt() <= Roll.TICKS) ? Answer.UNDER : Answer.AWAY;
    }

    /** Of the move that the step asks for: none, too soon or too late. */
    private Cause why(long now) {
        long pressed = switch (engine.plan()) {
            case DASH -> hands.dashedAt();
            case ROLL -> hands.rolledAt();
            default -> hands.guardedAt();
        };
        if (pressed >= blowBegan && pressed < now) {
            return Cause.EARLY;
        }
        return tired() ? Cause.TIRED : Cause.LATE;
    }

    private boolean tired() {
        float cost = switch (engine.plan()) {
            case DASH -> ServerConfig.tuning().cost(MobilityMove.DASH);
            case ROLL -> ServerConfig.tuning().cost(MobilityMove.ROLL);
            case CRITICAL -> GuardConfig.critical(CombatWeapons.kind(player.getMainHandItem())).cost();
            case BEAT, PARRY -> 0;
        };
        return cost > 0 && Stamina.state(player).amount() < cost;
    }

    // The hole.

    private void openHole(int blocks) {
        if (blocks == hole) {
            return;
        }
        PlaceBlocks.restore(level(), room);
        hole = blocks;
        build(Stage.hole(blocks));
    }

    private void build(Map<Stage.Cell, Part> stage) {
        stage.forEach((at, part) -> level().setBlock(new BlockPos(room.middleX() + at.east(), AnvilRoom.FLOOR + at.up(),
                room.middleZ() + at.south()), PlaceBlocks.state(part), QUIETLY));
    }

    private double away() {
        return player.getZ() - (room.middleZ() + 0.5);
    }

    private void watchHole(long now) {
        if (hole == 0) {
            return;
        }
        boolean fell = player.getY() < AnvilRoom.FLOOR + 0.6;
        boolean over = Stage.overHole(hole, away());
        if (player.onGround() && !fell && !over && away() > Show.HOLE_FROM) {
            near = true;
            leftAt = now;
        } else if (near && (fell || player.onGround() && away() <= Show.HOLE_FROM + 0.3)) {
            near = false;
            boolean dashed = hands.dashedAt() >= leftAt - LEAPS_WITH;
            heed(engine.see(new Sign.Leap(!fell && dashed, fell && dashed && hands.dashedAt() + DASH_TICKS < leftAt ? Cause.EARLY
                    : !dashed && tired() ? Cause.TIRED : Cause.LATE), now));
            if (phase == Phase.PLAY) {
                place();
            }
        } else if (fell) {
            place(); // From the other side, looking around.
        }
    }

    // Trying a node of the tree.

    private void tryOut(long now) {
        if (hole == 0 && player.getY() < AnvilRoom.FLOOR + 0.6) {
            place();
        }
        if (hands.moved()) {
            quietSince = now;
        }
        if (now - quietSince == FRESH_AFTER) {
            Belongings.refresh(player);
        }
        if (now >= nextBlow && Strikes.of(mould).ready()
                && mould.distanceToSqr(player.getX(), mould.getY(), player.getZ()) <= REACH * REACH) {
            swing(TRY_WARNING, false);
            sweepNext = !sweepNext;
            nextBlow = now + TRY_WARNING + TRY_PAUSE;
        }
    }
}
