package dev.doomforge.sorcery.core;

import java.util.Arrays;

/** Per-caster sorcery data: essence, regen pause, cooldowns, the aegis window, Farness and the Arcane Edge. Mutable. */
public final class SorceryState {
    private float essence;
    private int regenDelay;
    private final int[] cooldowns;
    private int aegisTicks;
    private Vec aegisFacing;
    private boolean farnessUp;
    private int edgeTicks;
    private int castCount;

    /** Sanitizes anything stored or received: NaN, negatives, wrong list length, non-finite directions. */
    public SorceryState(float essence, int regenDelay, int[] cooldowns, int aegisTicks, Vec aegisFacing,
            boolean farnessUp, int edgeTicks) {
        this.essence = Float.isNaN(essence) ? 0f : Math.max(0f, essence);
        this.regenDelay = Math.max(0, regenDelay);
        this.cooldowns = new int[Spell.values().length];
        for (int i = 0; i < this.cooldowns.length && cooldowns != null && i < cooldowns.length; i++) {
            this.cooldowns[i] = Math.max(0, cooldowns[i]);
        }
        this.aegisTicks = Math.max(0, aegisTicks);
        this.aegisFacing = aegisFacing != null && aegisFacing.isFinite() ? aegisFacing : Vec.ZERO;
        this.farnessUp = farnessUp;
        this.edgeTicks = Math.max(0, edgeTicks);
    }

    /** With no light on the blade. */
    public SorceryState(float essence, int regenDelay, int[] cooldowns, int aegisTicks, Vec aegisFacing,
            boolean farnessUp) {
        this(essence, regenDelay, cooldowns, aegisTicks, aegisFacing, farnessUp, 0);
    }

    /** With Farness down too, as every state read from disk. */
    public SorceryState(float essence, int regenDelay, int[] cooldowns, int aegisTicks, Vec aegisFacing) {
        this(essence, regenDelay, cooldowns, aegisTicks, aegisFacing, false);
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

    /** True while the barrier is held up: it drinks essence and nothing gets close. */
    public boolean farnessUp() { return farnessUp; }

    /** Ticks of the Arcane Edge left. */
    public int edgeTicks() { return edgeTicks; }

    public boolean edgeActive() { return edgeTicks > 0; }

    /** Casts booked on this instance. Neither saved nor synced: only good for noticing a new cast. */
    public int castCount() { return castCount; }

    /**
     * One game tick: cooldowns, aegis and the edge count down; then Farness drinks, and falls when nothing is left,
     * or regen waits for its pause or adds essence.
     */
    public void tick(SorceryTuning t) {
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) cooldowns[i]--;
        }
        if (aegisTicks > 0) aegisTicks--;
        if (edgeTicks > 0) edgeTicks--;
        if (farnessUp) {
            essence = Math.max(0f, essence - t.farness().costPerSecond() / 20f);
            // A crumb of rounding must not buy another tick.
            if (essence < 1e-3f) {
                essence = 0f;
                dropFarness(t);
            }
        } else if (regenDelay > 0) {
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

    public void lightEdge(SorceryTuning t) { edgeTicks = t.edge().durationTicks(); }

    /** Its cooldown goes on as it was. */
    public void putOutEdge() { edgeTicks = 0; }

    public void raiseFarness() { farnessUp = true; }

    /** Its cooldown and the regen pause count from here, not from when it was raised. */
    public void dropFarness(SorceryTuning t) {
        if (!farnessUp) return;
        farnessUp = false;
        cooldowns[Spell.FARNESS.ordinal()] = t.cooldownTicks(Spell.FARNESS);
        regenDelay = t.regenDelayTicks();
    }

    /** Lowers essence to a (possibly smaller) maximum, e.g. after a config change. */
    public void clampTo(SorceryTuning t) {
        essence = Math.min(essence, t.maxEssence());
    }

    public void setEssence(float value) {
        essence = Float.isNaN(value) ? 0f : Math.max(0f, value);
    }

    /** Essence won back: never past the maximum, and never less than there was. */
    public void addEssence(float amount, SorceryTuning t) {
        essence = Math.max(essence, Math.min(t.maxEssence(), essence + Math.max(0f, amount)));
    }
}
