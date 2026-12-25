package dev.doomforge.progress.client;

import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;

/** One of the four pages of the forge's screen. Draws between the header and the footer; its buttons may go in the footer. */
abstract class ForgeTab {
    protected final ForgeScreen screen;
    protected final List<HoldButton> buttons = new ArrayList<>();

    ForgeTab(ForgeScreen screen) {
        this.screen = screen;
    }

    abstract void render(Ui ui, int top, int bottom);

    /** In the bar below. {@code left} and {@code right} are the room there is. */
    void renderFooter(Ui ui, int left, int right, int y) {
        if (!screen.atForge()) {
            note(ui, left, right, y, tr("only_looking"));
        }
    }

    /** Whether the reason of a refusal goes in the bar below. Over it, it could cover the button just pressed. */
    boolean footerIsFree() {
        return true;
    }

    /** A quiet line in the middle of the bar below, if there is room for it. */
    protected static void note(Ui ui, int left, int right, int y, Component text) {
        if (ui.font.width(text) <= right - left) {
            ui.centred(text, (left + right) / 2, y + 4, Ui.DIM);
        }
    }

    void tick() {
        buttons.forEach(HoldButton::tick);
    }

    boolean mouseClicked(Ui ui) {
        for (HoldButton button : buttons) {
            if (button.mouseClicked(ui)) {
                return true;
            }
        }
        return false;
    }

    void mouseDragged(double dx, double dy) {
    }

    void mouseMoved() {
    }

    void mouseScrolled(double amount) {
    }

    boolean keyPressed(int key) {
        for (HoldButton button : buttons) {
            if (button.keyPressed(key)) {
                return true;
            }
        }
        return false;
    }

    /** Whatever was being held no longer is. */
    void release() {
        buttons.forEach(HoldButton::release);
    }

    protected static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    /** Never kept: each packet brings a new one. */
    protected static PlayerProgress progress() {
        return ProgressAttachments.of(player());
    }

    protected void ask(Action action, int arg, @Nullable GlobalPos target) {
        screen.ask(action, arg, Optional.ofNullable(target));
    }

    protected static Component tr(String key, Object... args) {
        return Component.translatable("screen.doomforge." + key, args);
    }
}
