package dev.doomforge.progress;

import dev.doomforge.guide.core.NextStep;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Where the guide ember should point. */
@FunctionalInterface
public interface GuideTargets {
    /** How far it looks, in blocks. */
    int RANGE = 6000;

    /** On the server. Takes as long as it needs. */
    Answer next(ServerPlayer player);

    /** The same without making the world wait: the answer may come some ticks later, or never if they leave. */
    default void ask(ServerPlayer player, Consumer<Answer> then) {
        then.accept(next(player));
    }

    /** Only what comes next, for the quick guide: nothing is searched. */
    default NextStep step(ServerPlayer player) {
        return NextStep.NO_RUINS;
    }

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
