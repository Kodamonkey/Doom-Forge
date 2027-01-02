package dev.doomforge.saga;

import dev.doomforge.config.SagaConfig;
import dev.doomforge.config.StoryConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.lesson.Lessons;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.saga.core.Arrival;
import dev.doomforge.saga.core.ArrivalQueue;
import dev.doomforge.saga.core.ArrivalQueue.Facts;
import dev.doomforge.saga.core.Delivery;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.saga.core.PlayerSaga;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** What a player missed reaches them when they rest at a forge, one {@link Arrival} each time. */
public final class Arrivals {
    /** Who tells it. Once somebody comes to the fire in person, they do, and end with {@link Arrivals#finish}. */
    @FunctionalInterface
    public interface Teller {
        void arrive(ServerPlayer player, Arrival arrival, BlockPos forge);
    }

    /** Without anybody to tell it, they simply know it. */
    private static Teller teller = (player, arrival, forge) -> finish(player, arrival);

    private Arrivals() {
    }

    /** Register once, while the mod loads. */
    public static void setTeller(Teller newTeller) {
        teller = newTeller;
    }

    static void onRest(ServerPlayer player, BlockPos forge) {
        if (!SagaConfig.enabled()) {
            return;
        }
        SagaRecord.open(player);
        next(player).ifPresent(arrival -> teller.arrive(player, arrival, forge));
        turnPage(player);
    }

    /** What comes at their next rest. Nothing if they are owed nothing, or while a lesson waits. */
    public static Optional<Arrival> next(ServerPlayer player) {
        return SagaConfig.enabled() ? ArrivalQueue.next(facts(player)) : Optional.empty();
    }

    /** They have lived it: gives what of it they lacked. Not before the scene is over, or leaving halfway would skip it. */
    public static void finish(ServerPlayer player, Arrival arrival) {
        Gifts.give(player, arrival.missing(SagaRecord.of(player).skills().gifts(), Delivery.NOW));
        turnPage(player);
    }

    private static void turnPage(ServerPlayer player) {
        if (SagaRecord.of(player).story().chapter() == 1 && ArrivalQueue.emptied(facts(player))) {
            SagaRecord.change(player, saga -> saga.story(story -> story.reaching(2)));
        }
    }

    /** Without scenes nobody waits at the start of the road, so it is as if all had come late. */
    private static Facts facts(ServerPlayer player) {
        PlayerSaga saga = SagaRecord.of(player);
        Set<Gift> had = EnumSet.noneOf(Gift.class);
        had.addAll(saga.skills().gifts());
        had.addAll(SagaConfig.closed());
        return new Facts(Delivery.NOW, SagaWorld.chapter(player.server), saga.story().late() || !StoryConfig.enabled(),
                DeepAttachments.of(player).victories() > 0, ProgressAttachments.of(player).state().seals(), had,
                Lessons.caughtUp(player));
    }
}
