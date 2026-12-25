package dev.doomforge.path.core;

import java.util.Locale;

/** What the advancements of the road are given for. Their files call them by {@link #id}. */
public enum Deed {
    FORGE, ABILITY, PARRY, CRITICAL, HEART,
    RUNE_KNIGHT, ARCANIST, REVENGE,
    OREN, YSRA, GORM,
    FULL_TREE, FULL_TEMPER,
    DEEP_FORGE, VHAL, VHAL_DRY, ECHO,
    DASH_THROUGH, WALL_JUMP, GLIDE, PLUNGE, BOLT_RETURNED;

    public String id() { return name().toLowerCase(Locale.ROOT); }
}
