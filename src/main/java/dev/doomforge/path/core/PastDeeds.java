package dev.doomforge.path.core;

import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.ToIntFunction;

/** The deeds that what is saved of a player gives away, for whoever did them before there was an advancement. */
public final class PastDeeds {
    private PastDeeds() {
    }

    /**
     * @param forges how many forges they know
     * @param beaten how many of each kind of rival they have defeated, by what it is worth
     * @param deep  how many times they have beaten the last smith
     */
    public static Set<Deed> of(ProgressState state, int forges, ToIntFunction<EmberSource> beaten, int deep) {
        Set<Deed> done = EnumSet.noneOf(Deed.class);
        if (forges > 0 || state.times(EmberSource.FORGE) > 0) done.add(Deed.FORGE);
        if (!state.known().isEmpty()) done.add(Deed.ABILITY);
        if (state.known().size() == Ability.values().length) done.add(Deed.FULL_TREE);
        if (state.times(EmberSource.HEART) > 0) done.add(Deed.HEART);
        if (won(state, beaten, EmberSource.KNIGHT)) done.add(Deed.RUNE_KNIGHT);
        if (won(state, beaten, EmberSource.ARCANIST)) done.add(Deed.ARCANIST);
        if (state.has(Seal.OREN) || won(state, beaten, EmberSource.OREN)) done.add(Deed.OREN);
        if (state.has(Seal.YSRA) || won(state, beaten, EmberSource.YSRA)) done.add(Deed.YSRA);
        if (state.has(Seal.GORM) || won(state, beaten, EmberSource.GORM)) done.add(Deed.GORM);
        if (deep > 0) {
            done.add(Deed.DEEP_FORGE);
            done.add(Deed.VHAL);
        }
        if (deep > 1) done.add(Deed.ECHO);
        return done;
    }

    private static boolean won(ProgressState state, ToIntFunction<EmberSource> beaten, EmberSource source) {
        return state.times(source) > 0 || beaten.applyAsInt(source) > 0;
    }
}
