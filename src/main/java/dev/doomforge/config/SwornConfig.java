package dev.doomforge.config;

import dev.doomforge.DoomForge;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.OrenTuning;
import dev.doomforge.rival.core.PostureTuning;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.YsraTuning;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Oren and Ysra. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class SwornConfig {
    private static final OrenTuning O = OrenTuning.defaults();
    private static final YsraTuning Y = YsraTuning.defaults();
    private static final int STARE = 56;
    private static final int WAITS = 1200;

    private static ModConfigSpec.BooleanValue orenAppears;
    private static ModConfigSpec.BooleanValue ysraAppears;
    private static ModConfigSpec.IntValue salute;
    private static ModConfigSpec.IntValue waits;
    /** Read in the same order in which they were defined. */
    private static final RivalConfig.Values OREN = new RivalConfig.Values();
    private static final RivalConfig.Values YSRA = new RivalConfig.Values();

    private SwornConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("guardians");
        salute = b.comment("Ticks that Oren and Ysra look at whoever comes in before they fight.")
                .defineInRange("saluteTicks", STARE, 0, 200);

        b.push("oren");
        orenAppears = b.comment("The embers of the bastion wake Oren. Without him they never wake.").define("appears", true);
        KnightTuning k = O.knight();
        body(OREN.on(b), k.body());
        OREN.number("slashDamage", k.slashes().damage(), 0, 1000).number("lastOfFourDamage", O.four().lastDamage(), 0, 1000)
                .number("strongDamage", k.strong().damage(), 0, 1000).number("redDamage", k.strong().redDamage(), 0, 1000)
                .number("throughHisPlate", O.plate(), 0, 1)
                .number("posture", k.posture().max(), 1, 10_000).number("postureLostToParry", k.posture().parried(), 0, 10_000)
                .number("swearsAtHealth", O.oath().from(), 0, 1).ticks("oathTicks", O.oath().ticks())
                .rest("oathAgainAfter", O.oath().again()).ticks("oathWarning", O.oath().windup())
                .number("oathShockDamage", O.oath().damage(), 0, 1000)
                .number("oathPostureTimes", O.oath().postureTimes(), 1, 10).number("oathGuardTimes", O.oath().guardTimes(), 1, 10);
        b.pop();

        b.push("ysra");
        ysraAppears = b.comment("The embers of the tower wake Ysra. Without her they never wake.").define("appears", true);
        waits = b.comment("Ticks that she waits, as she is, for whoever has fallen from her tower.")
                .defineInRange("waitsTicks", WAITS, 100, 72_000);
        ArcanistTuning a = Y.arcanist();
        body(YSRA.on(b), a.body());
        YSRA.number("boltDamage", a.bolts().damage(), 0, 1000).number("chargedDamage", a.bolts().chargedDamage(), 0, 1000)
                .number("fanDamage", Y.fan().damage(), 0, 1000).number("fanDegrees", Y.fan().turn(), 5, 45)
                .number("repulsionDamage", a.repulsion().damage(), 0, 1000)
                .number("throughHerVeils", Y.veil(), 0, 1).ticks("blinkTicks", Y.blink().ticks())
                .rest("blinkEveryLeast", Y.blink().everyMin()).rest("blinkEveryMost", Y.blink().everyMax())
                .number("darkAtHealth", Y.dark().from(), 0, 1).ticks("darkWarning", Y.dark().windup());
        b.pop();
        b.pop();
    }

    private static void body(RivalConfig.Values v, RivalBody body) {
        v.number("health", body.health(), 1, 1024).number("armor", body.armor(), 0, 30)
                .number("speed", body.speed(), 0.5, 20).number("rushSpeed", body.rush(), 0.5, 20);
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static OrenTuning oren() {
        if (!loaded()) {
            return O;
        }
        RivalConfig.Reader r = OREN.reader();
        KnightTuning k = O.knight();
        KnightTuning.Slashes s = k.slashes();
        KnightTuning.Strong g = k.strong();
        PostureTuning p = k.posture();
        OrenTuning.Four f = O.four();
        OrenTuning.Oath o = O.oath();
        RivalBody body = new RivalBody(r.d(), r.d(), r.d(), r.d());
        float slash = r.f();
        OrenTuning.Four four = new OrenTuning.Four(f.lastWindup(), r.f(), f.recovery(), f.everyMin(), f.everyMax());
        KnightTuning.Strong strong = new KnightTuning.Strong(r.f(), g.quick(), g.slow(), g.recovery(), g.everyMin(),
                g.everyMax(), r.f(), g.redWindup(), g.redRecovery(), g.redShare());
        float plate = r.f();
        PostureTuning posture = new PostureTuning(r.f(), p.regenPerSecond(), p.regenDelay(), p.brokenTicks(), p.hit(),
                p.lastHit(), p.light(), p.heavy(), r.f(), p.guardedCritical(), p.critical(), p.repulsion(), p.bolt(),
                p.chargedBolt(), p.convergence());
        KnightTuning knight = k.withBody(body).withPosture(posture).withStrong(strong)
                .withSlashes(new KnightTuning.Slashes(s.reach(), s.lunge(), s.step(), slash, s.firstWindup(), s.nextWindup(),
                        s.recovery(), s.longest(), s.pauseMin(), s.pauseMax()));
        OrenTuning oren = new OrenTuning(knight, four, new OrenTuning.Oath(r.d(), r.i(), r.i(), r.i(), o.recovery(), r.f(), o.reach(),
                o.speed(), r.f(), r.f()), O.steady(), plate);
        return FoeConfig.highSweeps() ? oren.withHighSweep() : oren;
    }

    public static YsraTuning ysra() {
        if (!loaded()) {
            return Y;
        }
        RivalConfig.Reader r = YSRA.reader();
        ArcanistTuning a = Y.arcanist();
        ArcanistTuning.Bolts b = a.bolts();
        ArcanistTuning.Repulsion p = a.repulsion();
        YsraTuning.Fan f = Y.fan();
        YsraTuning.Blink l = Y.blink();
        RivalBody body = new RivalBody(r.d(), r.d(), r.d(), r.d());
        ArcanistTuning.Bolts bolts = new ArcanistTuning.Bolts(b.near(), b.far(), b.speed(), r.f(), b.windup(), b.recovery(),
                b.every(), r.f(), b.chargedWindup(), b.chargedRecovery(), b.chargedEveryMin(), b.chargedEveryMax());
        YsraTuning.Fan fan = new YsraTuning.Fan(r.f(), r.f(), f.windup(), f.recovery(), f.everyMin(), f.everyMax());
        ArcanistTuning.Repulsion repulsion = new ArcanistTuning.Repulsion(r.f(), p.windup(), p.recovery(), p.every(),
                p.within(), p.patience(), p.radius(), p.push(), p.lift());
        float veil = r.f();
        YsraTuning.Blink blink = new YsraTuning.Blink(r.i(), r.i(), r.i(), l.clear(), l.taken(), l.lost());
        return new YsraTuning(a.withBody(body).withBolts(bolts).withRepulsion(repulsion), fan, blink,
                new YsraTuning.Dark(r.d(), r.i(), Y.dark().recovery()), veil);
    }

    /** Whether the embers of a place may wake one of these. Anybody else is none of its business. */
    public static boolean wakes(ResourceLocation kind) {
        if (!loaded() || !kind.getNamespace().equals(DoomForge.MOD_ID)) {
            return true;
        }
        return switch (kind.getPath()) {
            case "oren" -> orenAppears.get();
            case "ysra" -> ysraAppears.get();
            default -> true;
        };
    }

    public static int salute() {
        return loaded() ? salute.get() : STARE;
    }

    public static int waits() {
        return loaded() ? waits.get() : WAITS;
    }
}
