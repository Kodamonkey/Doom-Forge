package dev.doomforge.progress.client;

import dev.doomforge.progress.Forges;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.lwjgl.glfw.GLFW;

/** Every forge this player has lit, on a list and on a chart, to walk through the fire to another. */
final class TravelTab extends ForgeTab {
    private static final int HOLD_TICKS = 14;
    private static final int ROW = 26;

    /** One line of the list. {@code blocks} is -1 in another dimension. */
    private record Place(GlobalPos at, Component name, int blocks, boolean here) {
    }

    private final HoldButton travel;
    private List<Place> places = List.of();
    @Nullable
    private GlobalPos chosen;
    private int scroll;
    private int listLeft;
    private int listTop;
    private int listWidth;
    private int shown = 1;

    TravelTab(ForgeScreen screen) {
        super(screen);
        travel = new HoldButton(tr("travel"), GLFW.GLFW_KEY_ENTER, HOLD_TICKS, () -> ask(Action.TRAVEL, 0, chosen));
        buttons.add(travel);
        look();
    }

    @Override
    void tick() {
        super.tick();
        look();
    }

    private void look() {
        LocalPlayer player = player();
        ResourceKey<Level> dimension = player.level().dimension();
        List<Place> found = new ArrayList<>();
        for (GlobalPos at : progress().forges()) {
            boolean same = at.dimension() == dimension;
            int blocks = same ? (int) Math.hypot(at.pos().getX() + 0.5 - player.getX(), at.pos().getZ() + 0.5 - player.getZ()) : -1;
            found.add(new Place(at, Forges.shortName(at.pos()), blocks, same && at.pos().equals(screen.forge())));
        }
        // Nearest first; the other dimensions, at the end.
        found.sort(Comparator.comparingInt(p -> p.blocks < 0 ? Integer.MAX_VALUE : p.blocks));
        places = found;
        if (index() < 0) {
            chosen = places.stream().filter(p -> !p.here).findFirst().map(Place::at).orElse(null);
        }
        travel.setEnabled(screen.atForge() && index() >= 0 && !places.get(index()).here);
    }

    private int index() {
        for (int i = 0; i < places.size(); i++) {
            if (places.get(i).at.equals(chosen)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    void render(Ui ui, int top, int bottom) {
        if (places.isEmpty()) {
            ui.centredParagraph(tr("travel.nothing"), ui.width / 2, (top + bottom) / 2 - 10, ui.width - 60, Ui.ASH);
            return;
        }
        int chart = Mth.clamp(Math.min(ui.width * 2 / 5, bottom - top - 44), 96, 230);
        int block = Math.min(ui.width - 20, 270 + 16 + chart);
        int left = (ui.width - block) / 2;
        listWidth = block - chart - 14;
        listTop = top + 12;
        shown = Math.max(1, (bottom - 8 - listTop) / ROW);
        scroll = Mth.clamp(scroll, 0, Math.max(0, places.size() - shown));
        listLeft = left;
        for (int i = scroll; i < Math.min(places.size(), scroll + shown); i++) {
            renderRow(ui, places.get(i), left, listTop + (i - scroll) * ROW);
        }
        if (places.size() > shown) {
            Quads q = Quads.begin(ui.graphics);
            int tall = shown * ROW - 3;
            q.rect(left - 5, listTop, 2, tall, 0xFF2B2329);
            q.rect(left - 5, listTop + (float) tall * scroll / places.size(), 2, (float) tall * shown / places.size(), 0xFFFF8A2B);
            q.end();
        }
        int chartX = left + listWidth + 14;
        renderChart(ui, chartX, listTop, chart);
        int w = Math.min(chart, Math.max(90, travel.widthIn(ui) + 16));
        travel.render(ui, chartX + (chart - w) / 2, listTop + chart + 7, w);
    }

    private void renderRow(Ui ui, Place place, int x, int y) {
        boolean on = place.at.equals(chosen);
        boolean over = ui.mouseIn(x, y, listWidth, ROW - 3);
        Quads q = Quads.begin(ui.graphics);
        q.rect(x, y, listWidth, ROW - 3, on ? 0xFFFF8A2B : over ? 0xFF6E5347 : 0xFF372D33);
        q.gradient(x + 1, y + 1, listWidth - 2, ROW - 5, on ? 0xFF43291F : 0xFF1F1A20, on ? 0xFF2A1A18 : 0xFF151217);
        q.end();
        ui.ember(x + 6, y + 7, true);
        ui.cropped(place.name, x + 20, y + 3, listWidth - 25, on ? Ui.GOLD : Ui.BONE);
        ui.cropped(where(place), x + 20, y + 13, listWidth - 25, place.here ? Ui.GREEN : Ui.ASH);
    }

    private static Component where(Place place) {
        if (place.here) {
            return tr("travel.here");
        }
        return place.blocks >= 0 ? tr("travel.blocks", place.blocks) : dimension(place.at);
    }

    /** Known by the game's own names; another mod's dimension is called by its identifier. */
    private static Component dimension(GlobalPos at) {
        String id = at.dimension().location().toLanguageKey("dimension");
        return Component.translatableWithFallback("screen.doomforge." + id, at.dimension().location().getPath());
    }

    /** North above, as on any map, and the player in the middle. */
    private void renderChart(Ui ui, int x, int y, int size) {
        ui.panel(x, y, size, size);
        int cx = x + size / 2;
        int cy = y + size / 2;
        int reach = size / 2 - 16;
        int farthest = 32;
        for (Place place : places) {
            farthest = Math.max(farthest, place.blocks);
        }
        LocalPlayer player = player();
        Quads q = Quads.begin(ui.graphics);
        for (int ring = 1; ring <= 2; ring++) {
            int dots = 24 * ring;
            for (int i = 0; i < dots; i++) {
                float a = i * Mth.TWO_PI / dots;
                q.rect(Math.round(cx + Mth.cos(a) * reach * ring / 2), Math.round(cy + Mth.sin(a) * reach * ring / 2), 1, 1, 0xFF54464B);
            }
        }
        for (Place place : places) {
            if (place.blocks < 0) {
                continue;
            }
            double dx = place.at.pos().getX() + 0.5 - player.getX();
            double dz = place.at.pos().getZ() + 0.5 - player.getZ();
            int px = cx + (int) Math.round(dx / farthest * reach);
            int py = cy + (int) Math.round(dz / farthest * reach);
            if (place.at.equals(chosen)) {
                // A trail of embers from here to there.
                int steps = (int) Math.hypot(px - cx, py - cy) / 5;
                for (int i = 1; i < steps; i++) {
                    float t = Mth.frac(i / (float) steps + ui.time * 0.01F);
                    q.rect(Math.round(cx + (px - cx) * t), Math.round(cy + (py - cy) * t), 1, 1, 0xFFFF8A2B);
                }
                diamond(q, px, py, 5, Ui.mix(ui.pulse(26), 0xFFFF8A2B, 0xFFFFE3A0));
            }
            diamond(q, px, py, 3, place.here ? 0xFF5BE89A : 0xFFFFA338);
        }
        diamond(q, cx, cy, 1, 0xFFFFFFFF);
        q.end();
        ui.centred(tr("travel.north"), cx, y + 5, Ui.ASH);
    }

    private static void diamond(Quads q, int x, int y, int size, int color) {
        for (int r = -size; r <= size; r++) {
            int half = size - Math.abs(r);
            q.rect(x - half, y + r, half * 2 + 1, 1, color);
        }
    }

    @Override
    boolean mouseClicked(Ui ui) {
        if (super.mouseClicked(ui)) {
            return true;
        }
        for (int i = scroll; i < Math.min(places.size(), scroll + shown); i++) {
            if (ui.mouseIn(listLeft, listTop + (i - scroll) * ROW, listWidth, ROW - 3)) {
                choose(i);
                return true;
            }
        }
        return false;
    }

    @Override
    void mouseScrolled(double amount) {
        scroll -= (int) Math.signum(amount);
    }

    @Override
    boolean keyPressed(int key) {
        int step = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        if (step != 0 && !places.isEmpty()) {
            int next = Mth.clamp(index() + step, 0, places.size() - 1);
            choose(next);
            scroll = Mth.clamp(scroll, next - shown + 1, next);
            return true;
        }
        return super.keyPressed(key == GLFW.GLFW_KEY_SPACE ? GLFW.GLFW_KEY_ENTER : key);
    }

    private void choose(int index) {
        release();
        chosen = places.get(index).at;
        look();
        ForgeScreen.sound(SoundEvents.CHAIN_STEP, 1.2F, 0.35F);
    }
}
