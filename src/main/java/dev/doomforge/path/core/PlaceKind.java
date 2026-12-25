package dev.doomforge.path.core;

import dev.doomforge.progress.core.Seal;
import java.util.Locale;
import java.util.Optional;

/** The places a road leads to, each a structure of this mod. */
public enum PlaceKind {
    FORGE("fallen_forge", 64), BASTION("fallen_bastion", 64), TOWER("veiled_tower", 64),
    /** Its guardian is deep inside, far from the gate. */
    FOUNDRY("sunken_foundry", 144),
    HEART("heart_hollow", 64);

    private final String structure;
    private final int around;

    PlaceKind(String structure, int around) {
        this.structure = structure;
        this.around = around;
    }

    /** The name of the structure, without the mod's. */
    public String structure() { return structure; }

    /**
     * What is within this many blocks of one, in each axis, belongs to it: two of a kind are always farther apart.
     * Except forges, which may be neighbours.
     */
    public int around() { return around; }

    /** Where the guardian of this seal lives. */
    public static PlaceKind of(Seal seal) {
        return switch (seal) {
            case OREN -> BASTION;
            case YSRA -> TOWER;
            case GORM -> FOUNDRY;
        };
    }

    /** The seal won there, if any is. */
    public Optional<Seal> seal() {
        return switch (this) {
            case BASTION -> Optional.of(Seal.OREN);
            case TOWER -> Optional.of(Seal.YSRA);
            case FOUNDRY -> Optional.of(Seal.GORM);
            case FORGE, HEART -> Optional.empty();
        };
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static Optional<PlaceKind> byId(String id) {
        for (PlaceKind kind : values()) {
            if (kind.id().equals(id)) return Optional.of(kind);
        }
        return Optional.empty();
    }
}
