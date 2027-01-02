package dev.doomforge.story;

import dev.doomforge.story.core.Line;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * What a scene has besides words: who has a body, what each cue does and what comes after. One for each time that a scene is
 * played. Everything is called on the server thread.
 */
public interface Stage {
    /** Only voices. */
    Stage VOICES = new Stage() {
    };

    /** The body of this speaker, or null if they are only a voice or are not here now. Asked every tick. */
    @Nullable
    default Entity who(String speaker) {
        return null;
    }

    /** What is shown as their name. */
    default Component name(String speaker) {
        return Component.translatable("saga.doomforge.who." + speaker);
    }

    /** What is shown of this line: for one that has something to fill in. */
    default Component words(Line line) {
        return Component.translatable(line.key());
    }

    /** What is already true when it begins, for the rows that depend on it. */
    default Set<String> facts() {
        return Set.of();
    }

    default void cue(String cue, StoryScene scene) {
    }

    /** Of those who are there when it ends, whether they have seen it. Whoever came in the middle may have theirs still to come. */
    default boolean isOverFor(ServerPlayer player) {
        return true;
    }

    /**
     * It ended, and has been written down. This is the moment to give what it gives.
     *
     * @param fresh those who saw it for the first time, whoever began it first: only they are given anything. Somebody who had
     *              seen it may be there again with a friend, and is paid once. Empty if nobody new stayed until the end
     */
    default void over(StoryScene scene, List<ServerPlayer> fresh) {
    }

    /** Everybody left before the end: undo what the cues did, for it will begin again from the start. */
    default void left(StoryScene scene) {
    }
}
