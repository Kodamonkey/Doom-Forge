package dev.doomforge.murk;

import dev.doomforge.murk.core.BreathTuning;
import dev.doomforge.murk.core.Clearings;
import dev.doomforge.murk.core.Mist;
import javax.annotation.Nullable;

/**
 * What one side knows about the fog. Every level has the same one, for the breath is the player's, wherever they
 * are. Immutable: any change puts another in its place. A client goes by this and not by the settings of the
 * server, which it only gets once, when it joins.
 *
 * @param mist    null while nobody has said where the fog of the Overworld is
 * @param enabled whether there is any fog
 */
public record MurkView(@Nullable Mist mist, Clearings clearings, boolean golden, boolean enabled, BreathTuning breath) {
    public static final MurkView NONE = new MurkView(null, Clearings.NONE, false, false, BreathTuning.defaults());

    double at(double x, double y, double z) {
        if (mist == null) {
            return 0;
        }
        double fog = mist.at(x, y, z);
        return fog == 0 ? 0 : fog * clearings.left(x, y, z);
    }
}
