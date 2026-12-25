package dev.doomforge.murk.core;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** The fog of a whole world: large blotches at random, none near the spawn. Immutable, safe to ask from any thread. */
public final class MurkField implements Mist {
    /** Blocks from one crest of the noise to the next. Blotches come out some 200 to 500 blocks wide. */
    private static final double WIDE = 620;
    private static final double MIDDLE = 210;
    private static final double FINE = 60;
    private static final double MIDDLE_WEIGHT = 0.3;
    private static final double FINE_WEIGHT = 0.07;
    /** Of the noise, not of the ground: an edge is some twenty blocks wide. */
    private static final double EDGE = 0.06;
    /** Blocks past the safe radius until the fog is as thick as it would be. */
    private static final double SAFE_FADE = 60;
    private static final double WAVE = 5;
    private static final double WAVE_LENGTH = 70;
    private static final int SAMPLES = 64;
    /** Far apart and off the lattice, so that each sample says something new. */
    private static final double SAMPLE_STEP = 397.3;

    private final long seed;
    private final FieldShape shape;
    private final double spawnX;
    private final double spawnZ;
    private final MurkNoise wide;
    private final MurkNoise middle;
    private final MurkNoise fine;
    private final MurkNoise wave;
    private final double threshold;

    /** @param seed what {@link #seedOf} gives, never the world's own */
    public MurkField(long seed, FieldShape shape, double spawnX, double spawnZ) {
        this.seed = seed;
        this.shape = shape;
        this.spawnX = spawnX;
        this.spawnZ = spawnZ;
        wide = new MurkNoise(MurkNoise.scramble(seed + 1));
        middle = new MurkNoise(MurkNoise.scramble(seed + 2));
        fine = new MurkNoise(MurkNoise.scramble(seed + 3));
        wave = new MurkNoise(MurkNoise.scramble(seed + 4));
        threshold = threshold();
    }

    /** Clients get this one: from it nobody can work out the seed of the world and with it its secrets. */
    public static long seedOf(long worldSeed) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update("doomforge:murk".getBytes(StandardCharsets.UTF_8));
            digest.update(ByteBuffer.allocate(Long.BYTES).putLong(worldSeed).array());
            return ByteBuffer.wrap(digest.digest()).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every Java has SHA-256", e);
        }
    }

    /** The height of the noise that leaves the wanted share of the map above it. */
    private double threshold() {
        double[] found = new double[SAMPLES * SAMPLES];
        for (int i = 0; i < found.length; i++) {
            found[i] = noise((i % SAMPLES - SAMPLES / 2) * SAMPLE_STEP, (i / SAMPLES - SAMPLES / 2) * SAMPLE_STEP);
        }
        Arrays.sort(found);
        return found[(int) Math.max(0, Math.min(found.length - 1, (1 - shape.share()) * found.length))];
    }

    private double noise(double x, double z) {
        return wide.at(x / WIDE, z / WIDE) + MIDDLE_WEIGHT * middle.at(x / MIDDLE, z / MIDDLE)
                + FINE_WEIGHT * fine.at(x / FINE, z / FINE);
    }

    @Override
    public double cover(double x, double z) {
        double dx = x - spawnX;
        double dz = z - spawnZ;
        double away = Math.sqrt(dx * dx + dz * dz);
        if (away <= shape.safeRadius() || shape.share() <= 0) {
            return 0;
        }
        double cover = Smooth.step(threshold - EDGE, threshold + EDGE, noise(x, z));
        return away >= shape.safeRadius() + SAFE_FADE ? cover
                : cover * Smooth.step(shape.safeRadius(), shape.safeRadius() + SAFE_FADE, away);
    }

    @Override
    public double ceiling(double x, double z, double cover) {
        return shape.top() + WAVE * wave.at(x / WAVE_LENGTH, z / WAVE_LENGTH) - DOME * (1 - cover);
    }

    @Override
    public double floor() {
        return shape.floor();
    }

    @Override
    public double highest() {
        return shape.top() + WAVE;
    }

    public long seed() {
        return seed;
    }

    public FieldShape shape() {
        return shape;
    }

    public double spawnX() {
        return spawnX;
    }

    public double spawnZ() {
        return spawnZ;
    }
}
