package dev.doomforge.progress;

import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Where the guide ember should point. */
@FunctionalInterface
public interface GuideTargets {
    /** How far it looks, in blocks. */
    int RANGE = 6000;

    /** On the server, when the ember is used. */
    Answer next(ServerPlayer player);

    /**
     * What the ember says.
     *
     * @param text the name of the goal or, without a target, the whole sentence that explains why there is none
     */
    record Answer(Component text, @Nullable GlobalPos target) {
        public static Answer to(Component goal, GlobalPos target) {
            return new Answer(goal, target);
        }

        public static Answer nothing(Component why) {
            return new Answer(why, null);
        }
    }
}
