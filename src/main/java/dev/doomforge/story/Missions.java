package dev.doomforge.story;

import dev.doomforge.config.StoryConfig;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.PlayerSaga;
import dev.doomforge.story.core.Mission;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** How far each player is in each mission. None can be failed, and nothing ever takes one back. */
public final class Missions {
    private Missions() {
    }

    /** Nothing if it has not begun. On a client, only the local player's is true. */
    public static Optional<Mission> of(Player player, String mission) {
        return Mission.of(SagaRecord.of(player).story(), mission);
    }

    public static boolean reached(Player player, String mission, Mission stage) {
        return stage.reached(SagaRecord.of(player).story(), mission);
    }

    /** At least this far. Again, or while there is no story, it changes nothing. */
    public static void reach(ServerPlayer player, String mission, Mission stage) {
        if (StoryConfig.enabled() && !reached(player, mission, stage)) {
            SagaRecord.change(player, saga -> reaching(saga, mission, stage));
        }
    }

    private static PlayerSaga reaching(PlayerSaga saga, String mission, Mission stage) {
        return saga.story(story -> stage.reach(story, mission));
    }
}
