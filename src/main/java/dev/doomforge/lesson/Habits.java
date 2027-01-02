package dev.doomforge.lesson;

import dev.doomforge.DoomForge;
import dev.doomforge.config.LessonConfig;
import dev.doomforge.lesson.core.GuardLog;
import dev.doomforge.lesson.core.LessonOffers;
import dev.doomforge.lesson.core.LessonOffers.Facts;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.Act;
import dev.doomforge.story.StoryRunner;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** How somebody has been fighting since they joined, out of any lesson. From that, which one is offered to them when they rest. */
final class Habits {
    private static final Supplier<AttachmentType<Habits>> DATA = LessonModule.ATTACHMENTS.register("lesson_habits",
            () -> AttachmentType.builder(() -> new Habits()).build());
    /** What a world from before the lessons remembers of each move. */
    private static final Map<LessonPlan, String> ADVANCEMENTS = new EnumMap<>(Map.of(
            LessonPlan.DASH, "dash_through", LessonPlan.PARRY, "parry", LessonPlan.CRITICAL, "critical"));

    private final GuardLog guards = new GuardLog();
    /** Ticks of play in this world when it began to be counted. */
    private long since = -1;
    /** The same, when the one that waits for an answer was offered. Nobody remembers it after leaving. */
    private long offered;

    private Habits() {
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    private static long played(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
    }

    private static Habits of(ServerPlayer player) {
        Habits habits = player.getData(DATA);
        if (habits.since < 0) {
            habits.since = Math.max(0, played(player) - player.tickCount);
        }
        return habits;
    }

    /** As if they had just joined. */
    static void reset(ServerPlayer player) {
        player.removeData(DATA);
        of(player).since = played(player);
    }

    static void onAct(ServerPlayer player, Act act) {
        if (!LessonConfig.open()) {
            return;
        }
        GuardLog guards = of(player).guards;
        switch (act.kind()) {
            case PARRY, JUST_PARRY -> guards.add(true);
            case GUARD -> {
                // Playing with it while alone says nothing.
                if (act.useful() || Forges.chased(player)) {
                    guards.add(act.useful());
                }
            }
            default -> {
            }
        }
        LessonPlan used = act.useful() ? taught(act) : null;
        if (used != null && !SagaRecord.of(player).lessons().used().contains(used.id())) {
            SagaRecord.change(player, saga -> saga.lessons(was -> was.using(Set.of(used.id()))));
        }
    }

    /** What it takes to do that. */
    @Nullable
    private static LessonPlan taught(Act act) {
        return switch (act.kind()) {
            case CHAIN -> act.onBeat() ? LessonPlan.BEAT : null;
            case DASH, JUST_STEP -> LessonPlan.DASH;
            case ROLL, TUMBLE -> LessonPlan.ROLL;
            case PARRY, JUST_PARRY -> LessonPlan.PARRY;
            case CRITICAL, BREAK -> LessonPlan.CRITICAL;
            default -> null;
        };
    }

    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LessonConfig.open() && !Belongings.kept(player)
                && event.getSource().getEntity() instanceof LivingEntity killer && !(killer instanceof Player)) {
            String kind = BuiltInRegistries.ENTITY_TYPE.getKey(killer.getType()).toString();
            SagaRecord.change(player, saga -> saga.lessons(was -> was.dying(kind)));
        }
    }

    static void onClone(PlayerEvent.Clone event) {
        Habits before = event.getOriginal().getExistingDataOrNull(DATA);
        if (before != null) {
            event.getEntity().setData(DATA, before);
        }
    }

    /** After whatever the saga had for them at this rest. */
    static void onRest(ServerPlayer player, BlockPos forge) {
        if (!LessonConfig.open() || player.isCreative()) {
            return;
        }
        if (!SagaRecord.of(player).lessons().caughtUp()) {
            if (!LessonOffers.hasHadTheirSay(played(player) - of(player).offered)) {
                return;
            }
            // They rested again without an answer. That is one too, and nothing else waits for it.
            SagaRecord.change(player, saga -> saga.lessons(was -> was.withdrawing()));
            return;
        }
        if (StoryRunner.listening(player)) {
            return;
        }
        remember(player);
        var lessons = SagaRecord.of(player).lessons();
        Habits habits = of(player);
        long played = played(player);
        Map<LessonPlan, Long> idle = new EnumMap<>(LessonPlan.class);
        for (LessonPlan plan : LessonPlan.values()) {
            idle.put(plan, played - habits.since);
        }
        int deaths = lessons.deaths().values().stream().mapToInt(Integer::intValue).max().orElse(0);
        LessonOffers.next(new Facts(played, deaths, habits.guards.bad(), idle), lessons).ifPresent(plan -> {
            habits.guards.clear();
            habits.offered = played;
            SagaRecord.change(player, saga -> saga.lessons(was -> {
                var offered = was.offering(plan.id());
                return deaths >= LessonOffers.DEATHS ? offered.forgettingDeaths() : offered;
            }));
            // Not as a place: the forge would drop it as it opens, which is at once.
            NoticePayload.send(player, NoticePayload.Kind.GIFT,
                    Component.translatable("notice.doomforge.lesson", Component.translatable("lesson.doomforge." + plan.id())),
                    Component.translatable("notice.doomforge.lesson.detail"));
        });
    }

    private static void remember(ServerPlayer player) {
        Set<String> used = new LinkedHashSet<>();
        ADVANCEMENTS.forEach((plan, name) -> {
            AdvancementHolder advancement = player.server.getAdvancements()
                    .get(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "path/" + name));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                used.add(plan.id());
            }
        });
        if (!SagaRecord.of(player).lessons().used().containsAll(used)) {
            SagaRecord.change(player, saga -> saga.lessons(was -> was.using(used)));
        }
    }
}
