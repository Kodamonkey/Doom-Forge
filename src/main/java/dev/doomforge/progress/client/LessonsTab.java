package dev.doomforge.progress.client;

import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.core.Lessons;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** The lessons of the Small Anvil: what each one is about, which ones are done, and the way into them. */
final class LessonsTab extends ForgeTab {
    private static final int HOLD_TICKS = 10;
    private static final int ROW = 26;
    private static final LessonPlan[] ALL = LessonPlan.values();

    private final HoldButton enter;
    private final HoldButton know;
    private LessonPlan chosen;
    private int listLeft;
    private int listTop;
    private int listWidth;

    LessonsTab(ForgeScreen screen) {
        super(screen);
        enter = new HoldButton(tr("lessons.enter"), GLFW.GLFW_KEY_ENTER, HOLD_TICKS, () -> ask(Action.LESSON, chosen.ordinal(), null));
        know = new HoldButton(tr("lessons.know"), GLFW.GLFW_KEY_J, HOLD_TICKS, () -> ask(Action.KNOW_LESSON, chosen.ordinal(), null));
        buttons.add(enter);
        buttons.add(know);
        // The one that waits for an answer, or the first that they lack.
        chosen = ALL[0];
        for (int i = ALL.length - 1; i >= 0; i--) {
            if (!answered(ALL[i])) {
                chosen = ALL[i];
            }
        }
        for (LessonPlan plan : ALL) {
            if (waits(plan)) {
                chosen = plan;
            }
        }
        look();
    }

    private static Lessons lessons() {
        return SagaRecord.of(player()).lessons();
    }

    private static boolean answered(LessonPlan plan) {
        return lessons().done().contains(plan.id()) || lessons().skipped().contains(plan.id());
    }

    private static boolean waits(LessonPlan plan) {
        return lessons().offered().contains(plan.id()) && !answered(plan);
    }

    /** One has been offered to them and they have not answered. */
    static boolean anyWaits() {
        return !lessons().caughtUp();
    }

    @Override
    void tick() {
        super.tick();
        look();
    }

    private void look() {
        enter.setEnabled(screen.atForge());
        know.setEnabled(screen.atForge() && !answered(chosen));
    }

    @Override
    void render(Ui ui, int top, int bottom) {
        int block = Math.min(ui.width - 20, 440);
        int left = (ui.width - block) / 2;
        listWidth = block * 2 / 5;
        listLeft = left;
        listTop = top + Math.max(6, (bottom - top - ALL.length * ROW) / 2 - 10);
        for (int i = 0; i < ALL.length; i++) {
            renderRow(ui, ALL[i], left, listTop + i * ROW);
        }
        int x = left + listWidth + 12;
        int w = left + block - x;
        int inner = w - 18;
        Component about = Component.translatable("lesson.doomforge." + chosen.id() + ".about");
        int lines = ui.font.split(about, inner).size();
        int h = ALL.length * ROW - 3;
        ui.panel(x, listTop, w, h);
        ui.cropped(name(chosen), x + 9, listTop + 9, inner, Ui.GOLD);
        ui.paragraph(about, x + 9, listTop + 22, inner, Ui.BONE);
        int room = listTop + h - HoldButton.HEIGHT - 9;
        Component place = tr("lessons.about");
        if (listTop + 22 + lines * Ui.LINE + 6 + ui.font.split(place, inner).size() * Ui.LINE <= room) {
            ui.paragraph(place, x + 9, listTop + 22 + lines * Ui.LINE + 6, inner, Ui.ASH);
        }
        int half = (inner - 6) / 2;
        int wide = Math.max(half, know.widthIn(ui));
        enter.render(ui, x + 9, room, inner - 6 - wide);
        know.render(ui, x + 9 + inner - wide, room, wide);
    }

    private void renderRow(Ui ui, LessonPlan plan, int x, int y) {
        boolean on = plan == chosen;
        boolean over = ui.mouseIn(x, y, listWidth, ROW - 3);
        boolean waits = waits(plan);
        Quads q = Quads.begin(ui.graphics);
        q.rect(x, y, listWidth, ROW - 3, on ? 0xFFFF8A2B : over ? 0xFF6E5347 : 0xFF372D33);
        q.gradient(x + 1, y + 1, listWidth - 2, ROW - 5, on ? 0xFF43291F : 0xFF1F1A20, on ? 0xFF2A1A18 : 0xFF151217);
        q.end();
        if (waits) {
            ui.glow(x + 10, y + 11, 30, 0xFF7A2A, 0.3F + 0.3F * ui.pulse(30));
        }
        ui.ember(x + 6, y + 7, waits || answered(plan));
        ui.cropped(name(plan), x + 20, y + 3, listWidth - 25, on ? Ui.GOLD : Ui.BONE);
        ui.cropped(state(plan), x + 20, y + 13, listWidth - 25, answered(plan) ? Ui.GREEN : waits ? Ui.ORANGE : Ui.ASH);
    }

    private static Component name(LessonPlan plan) {
        return Component.translatable("lesson.doomforge." + plan.id());
    }

    private static Component state(LessonPlan plan) {
        if (lessons().done().contains(plan.id())) {
            return tr("lessons.done");
        }
        if (lessons().skipped().contains(plan.id())) {
            return tr("lessons.known");
        }
        if (waits(plan)) {
            return tr("lessons.waits");
        }
        return tr(lessons().steps().containsKey(plan.id()) ? "lessons.half" : "lessons.new");
    }

    @Override
    boolean mouseClicked(Ui ui) {
        if (super.mouseClicked(ui)) {
            return true;
        }
        for (int i = 0; i < ALL.length; i++) {
            if (ui.mouseIn(listLeft, listTop + i * ROW, listWidth, ROW - 3)) {
                choose(i);
                return true;
            }
        }
        return false;
    }

    @Override
    boolean keyPressed(int key) {
        int step = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        if (step != 0) {
            choose(Mth.clamp(chosen.ordinal() + step, 0, ALL.length - 1));
            return true;
        }
        return super.keyPressed(key == GLFW.GLFW_KEY_SPACE ? GLFW.GLFW_KEY_ENTER : key);
    }

    private void choose(int index) {
        release();
        chosen = ALL[index];
        look();
        ForgeScreen.sound(SoundEvents.CHAIN_STEP, 1.2F, 0.35F);
    }
}
