package dev.doomforge.sorcery.core;

import java.util.Arrays;

/** Per-caster sorcery data: essence, regen pause, cooldowns and the aegis window. Mutable. */
public final class SorceryState {
    private float essence;
    private int regenDelay;
    private final int[] cooldowns;
    private int aegisTicks;
    private Vec aegisFacing;
    private int castCount;

    /** Sanitizes anything stored or received: NaN, negatives, wrong list length, non-finite directions. */
    public SorceryState(float essence, int regenDelay, int[] cooldowns, int aegisTicks, Vec aegisFacing) {
        this.essence = Float.isNaN(essence) ? 0f : Math.max(0f, essence);
        this.regenDelay = Math.max(0, regenDelay);
        this.cooldowns = new int[Spell.values().length];
        for (int i = 0; i < this.cooldowns.length && cooldowns != null && i < cooldowns.length; i++) {
            this.cooldowns[i] = Math.max(0, cooldowns[i]);
        }
        this.aegisTicks = Math.max(0, aegisTicks);
        this.aegisFacing = aegisFacing != null && aegisFacing.isFinite() ? aegisFacing : Vec.ZERO;
    }

    public static SorceryState full(SorceryTuning t) {
        return new SorceryState(t.maxEssence(), 0, new int[Spell.values().length], 0, Vec.ZERO);
    }

    public float essence() { return essence; }

    public int regenDelay() { return regenDelay; }

    public int cooldown(Spell spell) { return cooldowns[spell.ordinal()]; }

    public int[] cooldownsCopy() { return Arrays.copyOf(cooldowns, cooldowns.length); }

    public int aegisTicks() { return aegisTicks; }

    public boolean aegisActive() { return aegisTicks > 0; }

    public Vec aegisFacing() { return aegisFacing; }

    /** Casts booked on this instance. Neither saved nor synced: only good for noticing a new cast. */
    public int castCount() { return castCount; }

    /** One game tick: cooldowns and aegis count down, then regen waits for its pause or adds essence. */
    public void tick(SorceryTuning t) {
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) cooldowns[i]--;
        }
        if (aegisTicks > 0) aegisTicks--;
        if (regenDelay > 0) {
            regenDelay--;
        } else {
            essence = Math.min(t.maxEssence(), essence + t.regenPerSecond() / 20f);
        }
    }

    /** Charges a cast: pays the cost, pauses regen and starts the spell's cooldown. */
    public void record(Spell spell, float cost, SorceryTuning t) {
        essence = Math.max(0f, essence - cost);
        regenDelay = t.regenDelayTicks();
        cooldowns[spell.ordinal()] = t.cooldownTicks(spell);
        castCount++;
    }

    public void startAegis(Vec facing, SorceryTuning t) {
        aegisFacing = facing.normalized();
        aegisTicks = t.aegisTicks();
    }

    /** Lowers essence to a (possibly smaller) maximum, e.g. after a config change. */
    public void clampTo(SorceryTuning t) {
        essence = Math.min(essence, t.maxEssence());
    }

    public void setEssence(float value) {
        essence = Float.isNaN(value) ? 0f : Math.max(0f, value);
    }
}
