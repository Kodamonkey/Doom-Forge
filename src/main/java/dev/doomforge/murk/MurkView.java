package dev.doomforge.murk;

import dev.doomforge.murk.core.Clearings;
import dev.doomforge.murk.core.Mist;
import javax.annotation.Nullable;

/**
 * What one side knows about the fog of a level. Immutable: any change puts another in its place.
 *
 * @param mist null while nobody has said where the fog is
 */
public record MurkView(@Nullable Mist mist, Clearings clearings, boolean golden) {
    public static final MurkView NONE = new MurkView(null, Clearings.NONE, false);

    double at(double x, double y, double z) {
        if (mist == null) {
            return 0;
        }
        double fog = mist.at(x, y, z);
        return fog == 0 ? 0 : fog * clearings.left(x, y, z);
    }
}
