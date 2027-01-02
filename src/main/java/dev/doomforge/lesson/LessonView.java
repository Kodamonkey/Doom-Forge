package dev.doomforge.lesson;

import dev.doomforge.lesson.core.Cause;
import dev.doomforge.lesson.core.Goal;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.lesson.core.LessonStep;
import dev.doomforge.lesson.core.Mark;
import dev.doomforge.lesson.core.Phase;
import dev.doomforge.lesson.core.Show;
import dev.doomforge.progress.core.Ability;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;

/**
 * What a player sees of the lesson that they are in. The server writes it, only its owner gets it, and it is never saved.
 *
 * @param lesson null while something is tried
 * @param tried  null in a lesson
 * @param row    of the table: what the shadow does is read from there
 * @param since  game time at which the phase began
 * @param warning of the blow of this step, in ticks: it may be longer than in the table by now
 * @param number of the step, for whoever reads it, out of {@code of}
 * @param far    the Mould waits for them to come nearer
 */
public record LessonView(@Nullable LessonPlan lesson, @Nullable Ability tried, Phase phase, int row, long since, int warning,
        int number, int of, List<Mark> marks, @Nullable Cause cause, boolean far) {
    private static final LessonView NONE = new LessonView(null, null, Phase.GREET, 0, 0, 0, 0, 0, List.of(), null, false);

    private static final StreamCodec<RegistryFriendlyByteBuf, LessonView> CODEC = StreamCodec.of(
            (buf, view) -> {
                buf.writeVarInt(index(view.lesson));
                buf.writeVarInt(index(view.tried));
                buf.writeEnum(view.phase);
                buf.writeVarInt(view.row);
                buf.writeVarLong(view.since);
                buf.writeVarInt(view.warning);
                buf.writeVarInt(view.number);
                buf.writeVarInt(view.of);
                buf.writeCollection(view.marks, (b, mark) -> b.writeEnum(mark));
                buf.writeVarInt(index(view.cause));
                buf.writeBoolean(view.far);
            },
            buf -> new LessonView(at(LessonPlan.values(), buf.readVarInt()), at(Ability.values(), buf.readVarInt()),
                    buf.readEnum(Phase.class), buf.readVarInt(), buf.readVarLong(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readList(b -> b.readEnum(Mark.class)), at(Cause.values(), buf.readVarInt()), buf.readBoolean()));

    private static final Supplier<AttachmentType<LessonView>> DATA = LessonModule.ATTACHMENTS.register("lesson_view",
            () -> AttachmentType.builder(() -> NONE).sync((holder, to) -> holder == to, CODEC).build());

    public LessonView {
        marks = List.copyOf(marks);
    }

    /** Loads the class, and with it what it registers. */
    static void register() {
    }

    private static int index(@Nullable Enum<?> value) {
        return value == null ? -1 : value.ordinal();
    }

    @Nullable
    private static <T> T at(T[] all, int index) {
        return index >= 0 && index < all.length ? all[index] : null;
    }

    /** On a client, only of its own player. */
    public static Optional<LessonView> of(Player player) {
        return Optional.ofNullable(player.getExistingDataOrNull(DATA)).filter(view -> view.lesson != null || view.tried != null);
    }

    /** Public for the playtest. */
    public static void show(ServerPlayer player, LessonView view) {
        if (!view.equals(player.getExistingDataOrNull(DATA))) {
            player.setData(DATA, view);
        }
    }

    static void hide(ServerPlayer player) {
        if (player.hasData(DATA)) {
            player.removeData(DATA);
        }
    }

    private Optional<LessonStep> step() {
        return lesson == null || row < 0 || row >= lesson.steps().size() ? Optional.empty() : Optional.of(lesson.steps().get(row));
    }

    public Optional<Goal> goal() {
        return step().map(LessonStep::goal);
    }

    /** What the shadow does in this step. */
    public Optional<Show> show() {
        return step().map(step -> Show.of(step.warned(warning)));
    }
}
