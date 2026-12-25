package dev.doomforge.ruin.core;

import java.util.List;
import java.util.Optional;

/**
 * A whole ruin, drawn before there is a world to put it in. The same seed always draws the same one, so each chunk
 * can draw it again and keep only its part.
 */
public final class RuinPlan {
    private final RuinKind kind;
    private final Canvas canvas;
    private final List<Mark> marks;
    private final Stage stage;

    RuinPlan(RuinKind kind, Canvas canvas, List<Mark> marks, Stage stage) {
        this.kind = kind;
        this.canvas = canvas;
        this.marks = List.copyOf(marks);
        this.stage = stage;
    }

    /** @param quarters how far to turn it: as drawn, its entrance looks south */
    public static RuinPlan draw(RuinKind kind, long seed, int quarters) {
        return drawn(kind, seed).turned(quarters);
    }

    private static RuinPlan drawn(RuinKind kind, long seed) {
        return switch (kind) {
            case FALLEN_FORGE -> FallenForge.draw(seed);
            case FALLEN_BASTION -> FallenBastion.draw(seed);
            case VEILED_TOWER -> VeiledTower.draw(seed);
            case HEART_HOLLOW -> HeartHollow.draw(seed);
        };
    }

    private RuinPlan turned(int quarters) {
        return new RuinPlan(kind, canvas.turned(quarters), marks.stream().map(m -> m.turned(quarters)).toList(),
                stage == null ? null : stage.turned(quarters));
    }

    public RuinKind kind() {
        return kind;
    }

    public Canvas canvas() {
        return canvas;
    }

    public List<Mark> marks() {
        return marks;
    }

    public List<Mark> marks(Mark.Kind wanted) {
        return marks.stream().filter(m -> m.kind() == wanted).toList();
    }

    /** Where its guardian fights, if it has one. */
    public Optional<Stage> stage() {
        return Optional.ofNullable(stage);
    }
}
