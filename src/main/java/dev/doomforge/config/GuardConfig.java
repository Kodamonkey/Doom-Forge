package dev.doomforge.config;

import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.WeaponKind;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Guard, parry, streak and critical; inside the combat section. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class GuardConfig {
    private static final double DEFAULT_FIRM_DISCOUNT = 0.3;
    private static final int DEFAULT_STEADY_TICKS = 2;

    private static ModConfigSpec.BooleanValue guardEnabled;
    private static ModConfigSpec.IntValue raiseTicks;
    private static ModConfigSpec.DoubleValue coneDegrees;
    private static ModConfigSpec.DoubleValue costShare;
    private static ModConfigSpec.DoubleValue minCost;
    private static ModConfigSpec.IntValue breakTicks;
    private static ModConfigSpec.IntValue parryTicks;
    private static ModConfigSpec.IntValue missedPressTicks;
    private static ModConfigSpec.IntValue parriedPressTicks;
    private static ModConfigSpec.IntValue staggerTicks;
    private static ModConfigSpec.IntValue bounceTicks;
    private static ModConfigSpec.IntValue cutTicks;
    private static ModConfigSpec.DoubleValue firmDiscount;
    private static ModConfigSpec.IntValue steadyTicks;

    private static ModConfigSpec.IntValue streakHits;
    private static ModConfigSpec.IntValue streakTicks;
    private static ModConfigSpec.IntValue criticalImpact;
    private static ModConfigSpec.IntValue criticalDuration;
    private static ModConfigSpec.DoubleValue criticalDamage;
    private static ModConfigSpec.DoubleValue criticalKnockback;
    private static ModConfigSpec.DoubleValue criticalOthers;
    private static ModConfigSpec.DoubleValue criticalCost;
    private static ModConfigSpec.IntValue criticalStagger;
    private static ModConfigSpec.DoubleValue deepDamage;
    private static ModConfigSpec.DoubleValue deepStamina;

    private GuardConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        GuardTuning g = GuardTuning.defaults();
        guardEnabled = b.comment("Guard and parry with the use button while a combo weapon is held. Off: the button works as in Minecraft.")
                .define("guardEnabled", g.enabled());
        raiseTicks = b.comment("Ticks from the press until the guard stops blows. The parry does not wait for it.")
                .defineInRange("guardRaiseTicks", g.raiseTicks(), 0, 20);
        coneDegrees = b.comment("Full width in degrees of the front that guard and parry cover.")
                .defineInRange("guardConeDegrees", g.coneDegrees(), 0.0, 360.0);
        costShare = b.comment("Stamina a stopped blow costs, as a share of its damage without the world's difficulty.")
                .defineInRange("guardCost", (double) g.costShare(), 0.0, 10.0);
        minCost = b.comment("The least stamina a stopped blow costs.")
                .defineInRange("guardMinCost", (double) g.minCost(), 0.0, 100.0);
        breakTicks = b.comment("Ticks without guard or parry after a blow that the stamina could not pay.")
                .defineInRange("guardBreakTicks", g.breakTicks(), 0, 200);
        parryTicks = b.comment("A blow that lands up to this many ticks after the press is parried.")
                .defineInRange("parryTicks", g.parryTicks(), 0, 20);
        missedPressTicks = b.comment("Ticks after a press that parried nothing until another press can parry.")
                .defineInRange("parryWaitAfterMiss", g.missedPressTicks(), 0, 200);
        parriedPressTicks = b.comment("Ticks after a press that did parry until another press can parry.")
                .defineInRange("parryWaitAfterParry", g.parriedPressTicks(), 0, 200);
        staggerTicks = b.comment("Ticks that whoever was parried stays staggered.")
                .defineInRange("parryStaggerTicks", g.staggerTicks(), 0, 200);
        bounceTicks = b.comment("Ticks added to the recovery of a hit that bounces off a rival's guard.")
                .defineInRange("bouncedHitTicks", g.bounceTicks(), 0, 100);
        cutTicks = b.comment("Ticks added to the recovery of a hit that a rival parried. As long without guard and barely walking.")
                .defineInRange("parriedHitTicks", g.cutTicks(), 0, 100);
        firmDiscount = b.comment("Firm guard: share of the guard's cost it saves.")
                .defineInRange("firmGuardDiscount", DEFAULT_FIRM_DISCOUNT, 0.0, 1.0);
        steadyTicks = b.comment("Steady pulse: ticks it adds to the parry.")
                .defineInRange("steadyPulseTicks", DEFAULT_STEADY_TICKS, 0, 20);

        CriticalTuning c = CriticalTuning.defaults();
        streakHits = b.comment("Hits in a row that charge the critical.")
                .defineInRange("streakHits", c.streakHits(), 1, 10);
        streakTicks = b.comment("Ticks without connecting a hit after which the streak is lost.")
                .defineInRange("streakTicks", c.streakTicks(), 1, 400);
        criticalImpact = b.comment("Tick of the critical on which it lands. Always before its duration ends.")
                .defineInRange("criticalImpact", c.hit().impactTick(), 0, 40);
        criticalDuration = b.comment("Total ticks of the critical.")
                .defineInRange("criticalDuration", c.hit().durationTicks(), 1, 60);
        criticalDamage = b.comment("Damage of the critical, as a share of the weapon's damage.")
                .defineInRange("criticalDamage", (double) c.hit().damageFraction(), 0.0, 10.0);
        criticalKnockback = b.comment("Knockback of the critical, before enchantments.")
                .defineInRange("criticalKnockback", (double) c.hit().knockback(), 0.0, 5.0);
        criticalOthers = b.comment("Share of the critical's damage dealt to the targets that are not aimed at.")
                .defineInRange("criticalSecondaryDamage", (double) c.othersShare(), 0.0, 1.0);
        criticalCost = b.comment("Stamina the critical takes when it starts.")
                .defineInRange("criticalCost", (double) c.cost(), 0.0, 100.0);
        criticalStagger = b.comment("Ticks that the critical and the repulsion stagger an ordinary mob.")
                .defineInRange("criticalStaggerTicks", c.staggerTicks(), 0, 200);
        deepDamage = b.comment("Deep finish: damage of the critical, times this.")
                .defineInRange("deepFinishDamage", (double) c.deepDamage(), 1.0, 10.0);
        deepStamina = b.comment("Deep finish: stamina given back when the critical connects.")
                .defineInRange("deepFinishStamina", (double) c.deepStamina(), 0.0, 100.0);
    }

    /** The guard stays off with the combo: without it the weapons are Minecraft's. */
    public static GuardTuning guard() {
        if (!ServerConfig.SPEC.isLoaded()) {
            return GuardTuning.defaults();
        }
        GuardTuning guard = new GuardTuning(guardEnabled.get() && ServerConfig.combat().enabled(), raiseTicks.get(), coneDegrees.get(),
                costShare.get().floatValue(), minCost.get().floatValue(), breakTicks.get(), parryTicks.get(),
                missedPressTicks.get(), parriedPressTicks.get(), staggerTicks.get(), bounceTicks.get(), cutTicks.get(),
                ServerConfig.combat().serverSlackTicks());
        return ServerConfig.newCore() ? guard.withNewCore() : guard;
    }

    /** The critical as this kind of weapon plays it. */
    public static CriticalTuning critical(WeaponKind kind) {
        CriticalTuning c = CriticalTuning.defaults();
        if (ServerConfig.SPEC.isLoaded()) {
            c = new CriticalTuning(streakHits.get(), streakTicks.get(), new HitSpec(criticalImpact.get(),
                    criticalDuration.get(), criticalDamage.get().floatValue(), criticalKnockback.get().floatValue()),
                    criticalOthers.get().floatValue(), criticalCost.get().floatValue(), criticalStagger.get(),
                    deepDamage.get().floatValue(), deepStamina.get().floatValue());
        }
        return new CriticalTuning(c.streakHits(), c.streakTicks(), ServerConfig.profile(kind).apply(c.hit()),
                c.othersShare(), c.cost(), c.staggerTicks(), c.deepDamage(), c.deepStamina());
    }

    /** Share of the guard's cost that a firm guard saves. */
    public static float firmDiscount() {
        return ServerConfig.SPEC.isLoaded() ? firmDiscount.get().floatValue() : (float) DEFAULT_FIRM_DISCOUNT;
    }

    /** Ticks that a steady pulse adds to the parry. */
    public static int steadyTicks() {
        return ServerConfig.SPEC.isLoaded() ? steadyTicks.get() : DEFAULT_STEADY_TICKS;
    }
}
