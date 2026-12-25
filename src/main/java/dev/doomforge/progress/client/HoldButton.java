package dev.doomforge.progress.client;

import dev.doomforge.progress.core.Hold;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A button that does its thing after being held for a moment, with the mouse or with its key, filling like a mould. */
final class HoldButton {
    static final int HEIGHT = 16;
    private static final int PADDING = 7;

    private final Component label;
    /** GLFW code, which for letters is the letter. Shown before the label if it is one. */
    private final int key;
    private final Hold hold;
    private final Runnable action;
    private boolean enabled = true;
    private int x;
    private int y;
    private int width;

    HoldButton(Component label, int key, int ticks, Runnable action) {
        this.label = label;
        this.key = key;
        this.hold = new Hold(ticks);
        this.action = action;
    }

    int widthIn(Ui ui) {
        return ui.font.width(label) + PADDING * 2 + (hasLetter() ? ui.font.width(letter()) + 7 : 0);
    }

    private boolean hasLetter() {
        return key >= 'A' && key <= 'Z';
    }

    private String letter() {
        return String.valueOf((char) key);
    }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            hold.release();
        }
    }

    void render(Ui ui, int x, int y, int width) {
        this.x = x;
        this.y = y;
        this.width = width;
        boolean over = enabled && ui.mouseIn(x, y, width, HEIGHT);
        float full = hold.progress(ui.partial);
        Quads q = Quads.begin(ui.graphics);
        q.rect(x, y, width, HEIGHT, 0xFF0B090D);
        q.rect(x + 1, y + 1, width - 2, HEIGHT - 2, enabled ? over ? 0xFF6E5347 : 0xFF4A3D42 : 0xFF2A262C);
        q.gradient(x + 2, y + 2, width - 4, HEIGHT - 4, enabled ? over ? 0xFF3A2A27 : 0xFF2A2329 : 0xFF19171C, 0xFF151217);
        if (full > 0) {
            q.gradient(x + 2, y + 2, (width - 4) * full, HEIGHT - 4, 0xFFFFB13D, 0xFFC4431A);
        }
        q.end();
        int left = x + (width - widthIn(ui)) / 2 + PADDING;
        int color = enabled ? over || full > 0 ? 0xFFFFF1D6 : Ui.BONE : Ui.DIM;
        if (hasLetter()) {
            ui.text(letter(), left, y + 4, enabled ? Ui.ORANGE : Ui.DIM);
            left += ui.font.width(letter()) + 7;
        }
        ui.text(label, left, y + 4, color);
    }

    boolean mouseClicked(Ui ui) {
        if (!ui.mouseIn(x, y, width, HEIGHT)) {
            return false;
        }
        press();
        return true;
    }

    boolean keyPressed(int code) {
        if (code != key) {
            return false;
        }
        if (!hold.held()) {
            press();
        }
        return true;
    }

    private void press() {
        if (enabled) {
            hold.press();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, 0.7F, 0.4F));
        }
    }

    void release() {
        hold.release();
    }

    void tick() {
        if (hold.tick()) {
            action.run();
        }
    }
}
