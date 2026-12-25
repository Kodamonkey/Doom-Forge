package dev.doomforge.progress.client;

import dev.doomforge.progress.Progress;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The door of the Deep Forge and the three seals that open it. */
final class DescendTab extends ForgeTab {
    private static final int HOLD_TICKS = 24;
    private static final int APART = 78;

    private final HoldButton descend;

    DescendTab(ForgeScreen screen) {
        super(screen);
        descend = new HoldButton(tr("descend"), GLFW.GLFW_KEY_ENTER, HOLD_TICKS, () -> ask(Action.DESCEND, 0, null));
        buttons.add(descend);
    }

    @Override
    void render(Ui ui, int top, int bottom) {
        ProgressState state = progress().state();
        boolean open = state.doorOpen();
        descend.setEnabled(screen.atForge() && open);
        int x = ui.width / 2;
        int spare = Math.max(0, bottom - top - 190);
        int y = top + 3 + spare / 3;

        for (Seal seal : Seal.values()) {
            int sx = x + (seal.ordinal() - 1) * Math.min(APART, ui.width / 4);
            boolean won = state.has(seal);
            if (won) {
                ui.glow(sx, y + 16, 64, 0xFFA040, 0.4F + 0.15F * ui.pulse(50 + seal.ordinal() * 7));
            }
            ui.seal(seal, sx - 16, y, won);
            ui.centred(Progress.sealName(seal), sx, y + 34, won ? Ui.GOLD : Ui.DIM);
        }
        y += 48 + spare / 6;
        if (open) {
            ui.glow(x, y + 60, 210, 0xFF6A22, 0.6F + 0.2F * ui.pulse(60));
        }
        ui.gate(x - Ui.GATE_WIDTH / 2, y, open);
        y += Ui.GATE_HEIGHT + 4;
        Component line = open ? Progress.gate().invitation(player())
                : tr("descend.closed", state.seals().size(), Seal.values().length);
        y += ui.centredParagraph(line, x, y, ui.width - 40, open ? Ui.BONE : Ui.ASH) + 3;
        int w = Math.max(100, descend.widthIn(ui) + 20);
        descend.render(ui, x - w / 2, Math.min(y, bottom - HoldButton.HEIGHT - 3), w);
    }

    @Override
    boolean keyPressed(int key) {
        return super.keyPressed(key == GLFW.GLFW_KEY_SPACE ? GLFW.GLFW_KEY_ENTER : key);
    }
}
