package dev.doomforge.saga;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.saga.core.Node;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** The only place that answers whether a player can do one of the eight moves of the knots. As {@link Gifts}. */
public final class Nodes {
    private Nodes() {
    }

    /** Whether they can do it now: learnt, and awake. Never while the saga is off. */
    public static boolean has(Player player, Node node) {
        return learnt(player, node)
                && node.awake(ability -> Abilities.has(player, ability), gift -> Gifts.has(player, gift));
    }

    /** Theirs for ever, though it may be asleep now. */
    public static boolean learnt(Player player, Node node) {
        return SagaConfig.enabled() && (!ProgressConfig.enabled() || SagaRecord.of(player).skills().has(node));
    }

    /** For ever. False if they had learnt it. Whoever cuts the knot tells it. */
    public static boolean learn(ServerPlayer player, Node node) {
        if (!SagaConfig.enabled() || SagaRecord.of(player).skills().has(node)) {
            return false;
        }
        SagaRecord.change(player, saga -> saga.skills(skills -> skills.with(node)));
        WorldSaves.soon(player.server);
        return true;
    }
}
