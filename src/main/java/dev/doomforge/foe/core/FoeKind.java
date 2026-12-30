package dev.doomforge.foe.core;

/**
 * How each kind of Minecraft monster strikes (fights design, 8.1 and 8.2).
 */
public enum FoeKind {
    ZOMBIE("zombie", 14, 16, Blow.STEP, 0, true, true),
    BABY("baby", 9, 12, Blow.STEP, 0, false, true),
    ZOMBIFIED_PIGLIN("zombifiedPiglin", 12, 14, Blow.STEP, 0, true, false),
    SKELETON("skeleton", 11, 14, Blow.STEP, 0, true, false),
    WITHER_SKELETON("witherSkeleton", 12, 16, Blow.STEP, 0.75, true, false),
    SPIDER_BITE("spiderBite", 9, 12, Blow.STEP, 0, false, true),
    SPIDER_LEAP("spiderLeap", 12, 16, 0, 0, false, true),
    /** Its recovery is the one of the second slash; the first has none. */
    VINDICATOR("vindicator", 10, 20, Blow.STEP, 0, false, false),
    PIGLIN("piglin", 11, 14, Blow.STEP, 0, false, false),
    PIGLIN_BRUTE("piglinBrute", 16, 20, Blow.STEP, 0, false, false),
    HOGLIN("hoglin", 14, 22, 2, 0, false, false),
    ENDERMAN("enderman", 9, 14, Blow.STEP, 0, false, false),
    MITE("mite", 9, 8, Blow.STEP, 0, true, true),
    RAVAGER("ravager", 16, 20, Blow.STEP, 0, false, false),
    BLAZE("blaze", 12, 14, Blow.STEP, 0, false, false),
    /** A monster of another mod that somebody added to the tag. */
    OTHER("other", 14, 16, Blow.STEP, 0, false, false);

    /** Of the vindicator's own damage, in each of its two slashes. */
    public static final float SLASH_SHARE = 0.6f;
    /** What the wide swing of a zombie warns on top of the usual one. */
    private static final int WIDER_WARNS = 2;

    private final String configName;
    private final int windup;
    private final int recovery;
    private final double advance;
    private final double extraReach;
    private final boolean hurried;
    private final boolean boosted;

    FoeKind(String configName, int windup, int recovery, double advance, double extraReach, boolean hurried,
            boolean boosted) {
        this.configName = configName;
        this.windup = windup;
        this.recovery = recovery;
        this.advance = advance;
        this.extraReach = extraReach;
        this.hurried = hurried;
        this.boosted = boosted;
    }

    public String configName() { return configName; }

    public int windup() { return windup; }

    public int recovery() { return recovery; }

    public double advance() { return advance; }

    /** Blocks it reaches further than Minecraft lets it. */
    public double extraReach() { return extraReach; }

    /** Slow in Minecraft: it approaches faster. */
    public boolean hurried() { return hurried; }

    /** Weak in Minecraft: it hits harder, now that its blow can be avoided. */
    public boolean boosted() { return boosted; }

    /** Its attack with this timing. {@code reach} is from centre to centre. */
    public Attack attack(int windup, int recovery, double reach) {
        return switch (this) {
            case SPIDER_LEAP -> Attack.of(Blow.of("spider_leap", windup, recovery, reach).leap(0.8, 0.4, 30));
            case VINDICATOR -> Attack.of(Blow.of("vindicator_first", windup, 0, reach).factor(SLASH_SHARE),
                    Blow.of("vindicator_second", windup, recovery, reach).factor(SLASH_SHARE));
            default -> Attack.of(Blow.of(blowId(), windup, recovery, reach).advance(advance));
        };
    }

    /**
     * The same with the high sweeps: whoever rolls or slides goes under them.
     *
     * @param wide it is the turn of the odd one of a zombie. The others always strike in the same way
     */
    public Attack sweeping(int windup, int recovery, double reach, boolean wide) {
        Attack usual = attack(windup, recovery, reach);
        return switch (this) {
            case ZOMBIE -> wide ? Attack.of(high("zombie_wide", windup + WIDER_WARNS, recovery, reach, 140)) : usual;
            case WITHER_SKELETON -> Attack.of(high("wither_sweep", windup, recovery, reach, 130));
            case VINDICATOR -> {
                Blow second = usual.blows().getLast();
                yield Attack.of(usual.blows().getFirst(), second.shape(second.shape().above(BlowShape.HIGH_SWEEP)));
            }
            default -> usual;
        };
    }

    private Blow high(String id, int windup, int recovery, double reach, double degrees) {
        return Blow.of(id, windup, recovery, reach).advance(advance)
                .shape(BlowShape.cone(reach, degrees).above(BlowShape.HIGH_SWEEP));
    }

    private String blowId() {
        return switch (this) {
            case ZOMBIE, BABY, ZOMBIFIED_PIGLIN -> "zombie_swing";
            case SKELETON, WITHER_SKELETON -> "skeleton_slash";
            case SPIDER_BITE -> "spider_bite";
            case PIGLIN -> "piglin_chop";
            case PIGLIN_BRUTE -> "brute_smash";
            case HOGLIN -> "hoglin_ram";
            case ENDERMAN -> "enderman_claw";
            case MITE -> "mite_lunge";
            case RAVAGER -> "ravager_bite";
            case BLAZE -> "blaze_burst";
            default -> "strike";
        };
    }
}
