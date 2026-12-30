package dev.doomforge.config;

import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.rival.core.PostureTuning;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.SpawnRule;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The knight, the arcanist, the guardians and the revenge. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class RivalConfig {
    private static final KnightTuning K = KnightTuning.defaults();
    private static final ArcanistTuning A = ArcanistTuning.defaults();
    private static final Moods.Tuning M = Moods.Tuning.defaults();
    private static final SpawnRule S = SpawnRule.defaults();
    private static final double TICKS_PER_MINUTE = 1200;

    private static ModConfigSpec.BooleanValue knightAppears;
    private static ModConfigSpec.BooleanValue arcanistAppears;
    private static ModConfigSpec.BooleanValue knightReturns;
    private static ModConfigSpec.BooleanValue arcanistReturns;
    private static ModConfigSpec.DoubleValue minutesApart;
    private static ModConfigSpec.DoubleValue chance;
    private static ModConfigSpec.IntValue stare;
    private static ModConfigSpec.IntValue unreachable;
    private static ModConfigSpec.DoubleValue leash;
    /** Read in the same order in which they were defined. */
    private static final Values KNIGHT = new Values();
    private static final Values ARCANIST = new Values();

    private RivalConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("rivals");
        minutesApart = b.comment("Minutes between two rivals that come to the same player by themselves, at least.")
                .defineInRange("minutesApart", S.gap() / TICKS_PER_MINUTE, 0, 10_000);
        chance = b.comment("Chance that one comes, asked every 20 seconds once those minutes have passed.")
                .defineInRange("chance", S.chance(), 0, 1);
        stare = b.comment("Ticks that a rival looks at whoever it meets before it fights.")
                .defineInRange("stareTicks", M.stare(), 0, 200);
        unreachable = b.comment("Ticks without a way to its opponent after which it hides and heals.")
                .defineInRange("unreachableTicks", M.unreachable(), 20, 6000);
        leash = b.comment("Blocks that a rival that waits for its revenge goes after you before it lets you go. Backing off itself does not count.")
                .defineInRange("revengeLeash", M.leash(), 12, 64);

        b.push("knight");
        knightAppears = b.comment("Rune knights come by themselves.").define("appears", true);
        knightReturns = b.comment("The knight that kills a player waits there for them.").define("revenge", true);
        body(KNIGHT.on(b), K.body());
        KNIGHT.number("slashDamage", K.slashes().damage(), 0, 1000).ticks("slashWarning", K.slashes().firstWindup())
                .ticks("nextSlashWarning", K.slashes().nextWindup()).ticks("slashRest", K.slashes().recovery())
                .count("longestChain", K.slashes().longest(), 1, 10)
                .rest("pauseLeast", K.slashes().pauseMin()).rest("pauseMost", K.slashes().pauseMax())
                .number("strongDamage", K.strong().damage(), 0, 1000).ticks("strongWarningQuick", K.strong().quick())
                .ticks("strongWarningSlow", K.strong().slow()).ticks("strongRest", K.strong().recovery())
                .rest("strongEveryLeast", K.strong().everyMin()).rest("strongEveryMost", K.strong().everyMax())
                .number("redDamage", K.strong().redDamage(), 0, 1000).ticks("redWarning", K.strong().redWindup())
                .ticks("redRest", K.strong().redRecovery()).number("redShare", K.strong().redShare(), 0, 0.5)
                .number("punishDamage", K.punish().damage(), 0, 1000).ticks("punishWarning", K.punish().windup())
                .number("guardChance", K.guard().chance(), 0, 1).number("guardLearning", K.guard().learning(), 0, 1)
                .number("stepChance", K.guard().stepChance(), 0, 1).ticks("guardLongest", K.guard().longest())
                .count("blocksToReply", K.guard().blocksToReply(), 1, 100)
                .number("shineChance", K.shine().chance(), 0, 1).ticks("shineTicks", K.shine().ticks())
                .ticks("shineParriesFrom", K.shine().parryFrom()).rest("shineEvery", K.shine().every())
                .number("posture", K.posture().max(), 1, 10_000)
                .number("posturePerSecond", K.posture().regenPerSecond(), 0, 1000)
                .ticks("brokenTicks", K.posture().brokenTicks())
                .number("postureLostToParry", K.posture().parried(), 0, 10_000);
        b.pop();

        b.push("arcanist");
        arcanistAppears = b.comment("Renegade arcanists come by themselves.").define("appears", true);
        arcanistReturns = b.comment("The arcanist that kills a player waits there for them.").define("revenge", true);
        body(ARCANIST.on(b), A.body());
        ARCANIST.number("near", A.bolts().near(), 2, 32).number("far", A.bolts().far(), 2, 32)
                .number("boltSpeed", A.bolts().speed(), 0.1, 5).number("boltDamage", A.bolts().damage(), 0, 1000)
                .ticks("boltWarning", A.bolts().windup()).rest("boltEvery", A.bolts().every())
                .number("chargedDamage", A.bolts().chargedDamage(), 0, 1000)
                .ticks("chargedWarning", A.bolts().chargedWindup())
                .rest("chargedEveryLeast", A.bolts().chargedEveryMin()).rest("chargedEveryMost", A.bolts().chargedEveryMax())
                .ticks("aegisTicks", A.aegis().ticks()).rest("aegisEvery", A.aegis().every())
                .number("repulsionDamage", A.repulsion().damage(), 0, 1000)
                .ticks("repulsionWarning", A.repulsion().windup()).rest("repulsionEvery", A.repulsion().every())
                .count("leapAfterHits", A.escape().hits(), 1, 100).rest("leapEvery", A.escape().every())
                .number("stepChance", A.escape().stepChance(), 0, 1).rest("stepEvery", A.escape().stepEvery())
                .number("palmDamage", A.palm().damage(), 0, 1000).ticks("palmWarning", A.palm().windup());
        b.pop();
        b.pop();
    }

    private static void body(Values v, RivalBody body) {
        v.number("health", body.health(), 1, 1024).number("armor", body.armor(), 0, 30)
                .number("speed", body.speed(), 0.5, 20).number("rushSpeed", body.rush(), 0.5, 20);
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static KnightTuning knight() {
        if (!loaded()) {
            return K;
        }
        Reader r = KNIGHT.reader();
        RivalBody body = new RivalBody(r.d(), r.d(), r.d(), r.d());
        KnightTuning.Slashes s = K.slashes();
        KnightTuning.Slashes slashes = new KnightTuning.Slashes(s.reach(), s.lunge(), s.step(), r.f(), r.i(), r.i(), r.i(),
                r.i(), r.i(), r.i());
        KnightTuning.Strong strong = new KnightTuning.Strong(r.f(), r.i(), r.i(), r.i(), r.i(), r.i(), r.f(), r.i(), r.i(), r.d());
        KnightTuning.Punish p = K.punish();
        KnightTuning.Punish punish = new KnightTuning.Punish(r.f(), r.i(), p.recovery(), p.within(), p.every());
        KnightTuning.Guard g = K.guard();
        KnightTuning.Guard guard = new KnightTuning.Guard(g.within(), r.d(), r.d(), r.d(), g.stepEvery(), r.i(), r.i());
        KnightTuning.Shine shine = new KnightTuning.Shine(r.d(), r.i(), r.i(), r.i(), K.shine().replyWindup());
        PostureTuning o = K.posture();
        PostureTuning posture = new PostureTuning(r.f(), r.f(), o.regenDelay(), r.i(), o.hit(), o.lastHit(), o.light(),
                o.heavy(), r.f(), o.guardedCritical(), o.critical(), o.repulsion(), o.bolt(), o.chargedBolt(), o.convergence());
        KnightTuning knight = new KnightTuning(body, posture, slashes, strong, punish, guard, shine);
        if (!ServerConfig.newCore()) {
            return knight;
        }
        return FoeConfig.highSweeps() ? knight.withNewCore() : knight.withNewCore().withSweep(0);
    }

    public static ArcanistTuning arcanist() {
        if (!loaded()) {
            return A;
        }
        Reader r = ARCANIST.reader();
        RivalBody body = new RivalBody(r.d(), r.d(), r.d(), r.d());
        ArcanistTuning.Bolts b = A.bolts();
        ArcanistTuning.Bolts bolts = new ArcanistTuning.Bolts(r.d(), r.d(), r.d(), r.f(), r.i(), b.recovery(), r.i(),
                r.f(), r.i(), b.chargedRecovery(), r.i(), r.i());
        ArcanistTuning.Aegis aegis = new ArcanistTuning.Aegis(r.i(), r.i(), A.aegis().within());
        ArcanistTuning.Repulsion p = A.repulsion();
        ArcanistTuning.Repulsion repulsion = new ArcanistTuning.Repulsion(r.f(), r.i(), p.recovery(), r.i(), p.within(),
                p.patience(), p.radius(), p.push(), p.lift());
        ArcanistTuning.Escape escape = new ArcanistTuning.Escape(r.i(), r.i(), r.d(), r.i());
        ArcanistTuning.Palm palm = new ArcanistTuning.Palm(r.f(), r.i(), A.palm().recovery(), A.palm().reach());
        return new ArcanistTuning(body, bolts, aegis, repulsion, escape, palm);
    }

    public static boolean knightAppears() {
        return !loaded() || knightAppears.get();
    }

    public static boolean arcanistAppears() {
        return !loaded() || arcanistAppears.get();
    }

    public static boolean knightReturns() {
        return !loaded() || knightReturns.get();
    }

    public static boolean arcanistReturns() {
        return !loaded() || arcanistReturns.get();
    }

    public static SpawnRule spawning() {
        return loaded() ? new SpawnRule(Math.round(minutesApart.get() * TICKS_PER_MINUTE), chance.get()) : S;
    }

    public static Moods.Tuning moods() {
        return loaded() ? new Moods.Tuning(stare.get(), unreachable.get(), leash.get()) : M;
    }

    /** The numbers of one rival or guardian: defined one after another, and read back in that same order. */
    static final class Values {
        private final List<DoubleSupplier> all = new ArrayList<>();
        private ModConfigSpec.Builder builder;

        Values on(ModConfigSpec.Builder b) {
            builder = b;
            all.clear();
            return this;
        }

        Values number(String name, double standard, double least, double most) {
            all.add(builder.defineInRange(name, standard, least, most)::get);
            return this;
        }

        Values count(String name, int standard, int least, int most) {
            all.add(builder.defineInRange(name, standard, least, most)::get);
            return this;
        }

        /** How long something lasts or warns: never less than a tick. */
        Values ticks(String name, int standard) {
            return count(name, standard, 1, 1200);
        }

        /** A wait between two of the same. */
        Values rest(String name, int standard) {
            return count(name, standard, 0, 72_000);
        }

        Reader reader() {
            return new Reader(all.iterator());
        }
    }

    record Reader(Iterator<DoubleSupplier> left) {
        double d() {
            return left.next().getAsDouble();
        }

        float f() {
            return (float) d();
        }

        int i() {
            return (int) Math.round(d());
        }
    }
}
