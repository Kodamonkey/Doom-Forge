package dev.doomforge.path;

import dev.doomforge.DoomForge;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.guide.core.NextStep;
import dev.doomforge.path.PlaceSearch.Found;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.path.core.Road;
import dev.doomforge.path.core.Road.Goal;
import dev.doomforge.path.core.Road.Step;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.GuideTargets;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.rival.ClavoBridge;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The guide ember follows the road from the first forge to what is left after the ending. Where a place is, is worked
 * out by the threads that make the land, for there may be hundreds of spots to ask about.
 */
public final class PathGuide implements GuideTargets {
    /** Ticks after which it says that it is still looking, and how often. */
    private static final int PATIENCE = 12;
    /** Blocks within which asking again is still the same question. */
    private static final int SAME_PLACE = 64;

    /** A step of the road: either the answer is there already or there is something to search. */
    private record Search(Step step, @Nullable PlaceSearch places, @Nullable Answer answer) {
    }

    private record Asked(Search search, ServerPlayer player, ServerLevel level, Consumer<Answer> then, BlockPos from, int since) {
        private boolean waits() {
            return player.isAlive() && !player.hasDisconnected() && player.level() == level;
        }
    }

    private record Look(Optional<Found> found, boolean there) {
    }

    /** Only touched in the server's thread. */
    private static final Map<UUID, Asked> ASKED = new HashMap<>();

    @Override
    public Answer next(ServerPlayer player) {
        Search search = begin(player);
        if (search.answer != null) {
            return search.answer;
        }
        Optional<Found> found;
        do {
            found = search.places.next();
        } while (found.isPresent() && !search.places.isThere(found.get()).join());
        return answer(player, search, found);
    }

    @Override
    public void ask(ServerPlayer player, Consumer<Answer> then) {
        Search search = begin(player);
        Asked before = ASKED.get(player.getUUID());
        if (before != null) {
            if (search.answer == null && before.waits() && before.search.step.equals(search.step)
                    && before.from.closerThan(player.blockPosition(), SAME_PLACE)) {
                return; // It is on it already: starting again would only make it take longer.
            }
            ASKED.remove(player.getUUID());
            before.search.places.cancel();
        }
        if (search.answer != null) {
            then.accept(search.answer);
            return;
        }
        Asked asked = new Asked(search, player, player.serverLevel(), then, player.blockPosition(), player.server.getTickCount());
        ASKED.put(player.getUUID(), asked);
        look(asked);
    }

    /** For the next place, away from the server's thread, and back to it with what there is. */
    private static void look(Asked asked) {
        PlaceSearch places = asked.search.places;
        MinecraftServer server = asked.player.server;
        CompletableFuture.supplyAsync(places::next, Util.backgroundExecutor())
                .thenComposeAsync(found -> found.isEmpty() ? CompletableFuture.completedFuture(new Look(found, true))
                        : places.isThere(found.get()).thenApply(there -> new Look(found, there)), server)
                .whenCompleteAsync((look, failure) -> {
                    if (ASKED.get(asked.player.getUUID()) != asked) {
                        return; // Asked again, or not there any more.
                    }
                    if (failure == null && !look.there) {
                        look(asked);
                        return;
                    }
                    ASKED.remove(asked.player.getUUID());
                    if (failure != null) {
                        DoomForge.LOGGER.error("The guide ember could not look for a place", failure);
                    }
                    asked.then.accept(answer(asked.player, asked.search, failure == null ? look.found : Optional.empty()));
                }, server);
    }

    static void onServerTick(ServerTickEvent.Post event) {
        if (ASKED.isEmpty()) {
            return;
        }
        ASKED.values().removeIf(asked -> {
            if (!asked.waits()) {
                asked.search.places.cancel();
                return true;
            }
            if ((event.getServer().getTickCount() - asked.since) % (PATIENCE * 2) == PATIENCE) {
                asked.player.displayClientMessage(Component.translatable("guide.doomforge.searching"), true);
            }
            return false;
        });
    }

    static void onServerStopping(ServerStoppingEvent event) {
        ASKED.values().forEach(asked -> asked.search.places.cancel());
        ASKED.clear();
    }

    @Override
    public NextStep step(ServerPlayer player) {
        return allowed(player.server, road(player).goal());
    }

    /** As far as this world allows that goal. */
    private static NextStep allowed(MinecraftServer server, Goal goal) {
        return NextStep.of(goal, hasRuins(server), MurkConfig.enabled());
    }

    private static Step road(ServerPlayer player) {
        PlayerProgress progress = ProgressAttachments.of(player);
        boolean lit = progress.forges().stream().anyMatch(f -> Forges.burns(player.server, f));
        return Road.next(progress.state(), lit, DeepAttachments.of(player).victories() > 0);
    }

    private static boolean hasRuins(MinecraftServer server) {
        return server.getWorldData().worldGenOptions().generateStructures();
    }

    private static Search begin(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        Optional<GlobalPos> duel = ClavoBridge.pointsAt(player);
        if (duel.isPresent()) {
            return new Search(Road.echo(), null, Answer.to(Component.translatable("guide.doomforge.clavo"), duel.get()));
        }
        PlayerProgress progress = ProgressAttachments.of(player);
        if (player.level() != overworld) {
            return new Search(Road.echo(), null, Answer.nothing(Component.translatable("guide.doomforge.other_dimension")));
        }
        Step step = road(player);
        if (step.legs().isEmpty()) {
            return new Search(step, null, ownForge(player, step.goal()));
        }
        if (step.goal() == Goal.HEART && allowed(player.server, step.goal()) != NextStep.HEART) {
            return new Search(step, null, ownForge(player, Goal.ECHO));
        }
        if (!hasRuins(player.server)) {
            return new Search(step, null, Answer.nothing(Component.translatable("guide.doomforge.no_structures")));
        }
        return new Search(step, new PlaceSearch(overworld, player.blockPosition(), RANGE, step.legs(),
                (kind, place) -> kind != PlaceKind.FORGE && ClearedPlaces.isCleared(overworld, kind, place),
                progress.forges().stream().filter(f -> f.dimension() == overworld.dimension()).map(GlobalPos::pos).toList()), null);
    }

    /** @param ruin exactly where it stands */
    static boolean knows(PlayerProgress progress, ServerLevel level, BlockPos ruin) {
        return progress.forges().stream().anyMatch(f -> f.dimension() == level.dimension() && Places.isForgeOf(ruin, f.pos()));
    }

    private static Answer answer(ServerPlayer player, Search search, Optional<Found> found) {
        return found.map(f -> Answer.to(Component.translatable("guide.doomforge." + f.kind().id()),
                GlobalPos.of(player.level().dimension(), f.at()))).orElseGet(() -> nothing(player, search.step.goal()));
    }

    private static Answer nothing(ServerPlayer player, Goal goal) {
        return switch (goal) {
            case FORGE -> Answer.nothing(Component.translatable("guide.doomforge.no_forge", RANGE));
            case HEART -> ownForge(player, Goal.ECHO);
            default -> Answer.nothing(Component.translatable("guide.doomforge.no_guardian", RANGE));
        };
    }

    /** The nearest that still burns, or one in another dimension if there is no other. */
    private static Answer ownForge(ServerPlayer player, Goal goal) {
        Optional<GlobalPos> nearest = ProgressAttachments.of(player).forges().stream()
                .filter(f -> Forges.burns(player.server, f))
                .min(Comparator.comparingDouble(f -> f.dimension() == player.level().dimension()
                        ? f.pos().distSqr(player.blockPosition()) : Double.MAX_VALUE));
        return nearest.map(f -> Answer.to(Component.translatable(goal == Goal.DOOR ? "guide.doomforge.door" : "guide.doomforge.echo"), f))
                .orElseGet(() -> Answer.nothing(Component.translatable("guide.doomforge.no_forge", RANGE)));
    }
}
