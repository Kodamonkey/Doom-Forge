package dev.doomforge.progress.client;

import dev.doomforge.guide.core.Book;
import dev.doomforge.guide.core.Chapter;
import dev.doomforge.guide.core.GuideFacts;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import dev.doomforge.progress.net.NextStepPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** The quick guide: its chapters at the left and what the chosen one says at the right. The same at a forge and far from one. */
final class GuideTab extends ForgeTab {
    private static final int ROW = 20;
    private static final int WIDEST = 480;
    /** Between the frame of the page and what is written in it. */
    private static final int AIR = 9;
    private static final int WHEEL = 24;
    private static final int STROKE = 30;
    /** Ticks between looks at what has changed, and between questions to the server. */
    private static final int LOOK_EVERY = 10;
    private static final int ASK_EVERY = 60;

    /** Where they left it. The first time, what comes next. */
    private static Chapter chapter = Chapter.NEXT;

    private int age;
    @Nullable
    private NextStepPayload told;
    @Nullable
    private GuideFacts shown;
    @Nullable
    private GuidePage page;
    /** It has to be laid out again before it is next drawn. */
    private boolean stale;
    private int pageWidth;
    private int scroll;
    private int listLeft;
    private int listTop;
    private int listWidth;
    private int barLeft;
    private int visible = 1;
    private boolean dragging;
    private double dragged;

    GuideTab(ForgeScreen screen) {
        super(screen);
    }

    /** For the next world, or the next player. */
    static void forget() {
        chapter = Chapter.NEXT;
    }

    void onAnswer(NextStepPayload answer) {
        told = answer;
        stale = true;
    }

    @Override
    void tick() {
        super.tick();
        if (age % ASK_EVERY == 0) {
            ask(Action.WHAT_NEXT, 0, null);
        }
        if (++age % LOOK_EVERY == 0 && !GuideWords.facts(player(), told).equals(shown)) {
            stale = true;
        }
    }

    private GuidePage page(Ui ui, int width) {
        if (page == null || stale || pageWidth != width) {
            stale = false;
            shown = GuideWords.facts(player(), told);
            page = new GuidePage(ui.font, width, Book.page(chapter, shown));
            pageWidth = width;
        }
        return page;
    }

    private static Component title(Chapter chapter) {
        return GuideWords.words("chapter." + chapter.id());
    }

    @Override
    void render(Ui ui, int top, int bottom) {
        int block = Math.min(ui.width - 10, WIDEST);
        int widest = Arrays.stream(Chapter.values()).mapToInt(c -> ui.font.width(title(c))).max().orElse(0);
        listWidth = Math.min(widest + 14, block * 2 / 5);
        listLeft = (ui.width - block) / 2;
        listTop = top + 7;
        for (Chapter each : Chapter.values()) {
            renderRow(ui, each, listTop + each.ordinal() * ROW);
        }
        int left = listLeft + listWidth + 6;
        int width = block - listWidth - 6;
        int tall = bottom - top - 14;
        ui.panel(left, listTop, width, tall);
        visible = tall - AIR * 2;
        // The bar has its own place even when it is not needed, so that nothing moves from chapter to chapter.
        GuidePage now = page(ui, width - AIR * 2 - 5);
        scroll = Mth.clamp(scroll, 0, hidden(now));
        ui.clip(left + 3, listTop + AIR - 3, left + width - 3, listTop + tall - AIR + 3);
        now.draw(ui, left + AIR, listTop + AIR, scroll, visible);
        ui.unclip();
        barLeft = left + width - AIR;
        if (hidden(now) > 0) {
            renderBar(ui, now, listTop + AIR);
        }
    }

    private int hidden(GuidePage now) {
        return Math.max(0, now.height() - visible);
    }

    private void renderBar(Ui ui, GuidePage now, int top) {
        float size = Math.max(12, (float) visible * visible / now.height());
        float at = top + (visible - size) * scroll / hidden(now);
        boolean over = dragging || ui.mouseIn(barLeft - 3, top, 8, visible);
        Quads q = Quads.begin(ui.graphics);
        q.rect(barLeft, top, 3, visible, 0xFF2B2329);
        q.rect(barLeft, at, 3, size, over ? 0xFFFFC45A : 0xFFFF8A2B);
        if (scroll < hidden(now)) {
            // There is more below.
            int color = Ui.withAlpha(0xFFFF9A3C, 0.45F + 0.55F * ui.pulse(36));
            for (int i = 0; i < 4; i++) {
                q.rect(barLeft - 2 + i, top + visible + i, 7 - i * 2, 1, color);
            }
        }
        q.end();
    }

    private void renderRow(Ui ui, Chapter each, int y) {
        boolean on = each == chapter;
        boolean over = ui.mouseIn(listLeft, y, listWidth, ROW - 3);
        Quads q = Quads.begin(ui.graphics);
        q.rect(listLeft, y, listWidth, ROW - 3, on ? 0xFFFF8A2B : over ? 0xFF6E5347 : 0xFF372D33);
        q.gradient(listLeft + 1, y + 1, listWidth - 2, ROW - 5, on ? 0xFF43291F : 0xFF1F1A20, on ? 0xFF2A1A18 : 0xFF151217);
        q.end();
        ui.cropped(title(each), listLeft + 6, y + 5, listWidth - 10, on ? Ui.GOLD : over ? 0xFFFFFFFF : Ui.BONE);
    }

    /** What the mouse is over, by name. If nothing, how to move about. */
    @Override
    void renderFooter(Ui ui, int left, int right, int y) {
        ItemStack pointed = page == null ? null : page.pointed();
        if (pointed != null) {
            ui.centred(pointed.getHoverName(), (left + right) / 2, y + 4, Ui.GOLD);
            return;
        }
        Component how = GuideWords.words("screen.how_to");
        note(ui, left, right, y, ui.font.width(how) <= right - left ? how : GuideWords.words("screen.how_to_short"));
    }

    @Override
    boolean mouseClicked(Ui ui) {
        for (Chapter each : Chapter.values()) {
            if (ui.mouseIn(listLeft, listTop + each.ordinal() * ROW, listWidth, ROW - 3)) {
                turnTo(each);
                return true;
            }
        }
        if (page != null && hidden(page) > 0 && ui.mouseIn(barLeft - 4, listTop + AIR, 10, visible)) {
            dragging = true;
            dragged = (double) (ui.mouseY - listTop - AIR) / visible * page.height() - visible / 2.0;
            scroll = Mth.clamp((int) dragged, 0, hidden(page));
            dragged = scroll;
            return true;
        }
        return super.mouseClicked(ui);
    }

    @Override
    void mouseDragged(double dx, double dy) {
        if (dragging && page != null) {
            dragged += dy * page.height() / visible;
            scroll = Mth.clamp((int) dragged, 0, hidden(page));
        }
    }

    @Override
    void mouseScrolled(double amount) {
        move((int) Math.round(-amount * WHEEL));
    }

    @Override
    boolean keyPressed(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_LEFT -> turnTo(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT -> turnTo(1);
            case GLFW.GLFW_KEY_W -> move(-STROKE);
            case GLFW.GLFW_KEY_S -> move(STROKE);
            case GLFW.GLFW_KEY_PAGE_UP -> move(-visible + Ui.LINE);
            case GLFW.GLFW_KEY_PAGE_DOWN, GLFW.GLFW_KEY_SPACE -> move(visible - Ui.LINE);
            case GLFW.GLFW_KEY_HOME -> scroll = 0;
            case GLFW.GLFW_KEY_END -> move(Short.MAX_VALUE);
            default -> {
                return super.keyPressed(key);
            }
        }
        return true;
    }

    @Override
    void release() {
        super.release();
        dragging = false;
    }

    /** Drawing it again keeps it within the page. */
    private void move(int pixels) {
        scroll = Mth.clamp(scroll + pixels, 0, page == null ? 0 : hidden(page));
    }

    private void turnTo(int step) {
        turnTo(Chapter.values()[Mth.clamp(chapter.ordinal() + step, 0, Chapter.values().length - 1)]);
    }

    private void turnTo(Chapter to) {
        if (to != chapter) {
            chapter = to;
            scroll = 0;
            stale = true;
            ForgeScreen.sound(SoundEvents.BOOK_PAGE_TURN, 1.1F, 0.45F);
        }
    }

    // ---- For the playtest

    Chapter chapter() {
        return chapter;
    }

    /** Everything the page says, also what is out of sight. Empty until it has been drawn. */
    String written() {
        return page == null ? "" : page.written();
    }

    /** What does not fit in its place, by name. */
    List<String> tooWide(Ui ui) {
        List<String> all = new ArrayList<>(page == null ? List.of("not drawn") : page.tooWide());
        for (Chapter each : Chapter.values()) {
            if (ui.font.width(title(each)) > listWidth - 10) {
                all.add(title(each).getString());
            }
        }
        return all;
    }

    /** Pixels of the page still below. */
    int below() {
        return page == null ? 0 : hidden(page) - scroll;
    }

    int[] place(Chapter each) {
        return new int[] {listLeft + listWidth / 2, listTop + each.ordinal() * ROW + ROW / 2 - 2};
    }
}
