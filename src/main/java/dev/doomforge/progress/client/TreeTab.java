package dev.doomforge.progress.client;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.config.SagaConfig;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.AbilityTree;
import dev.doomforge.progress.core.Hold;
import dev.doomforge.progress.core.Purchase;
import dev.doomforge.progress.core.TreeLayout;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import dev.doomforge.sorcery.QuickChoice;
import dev.doomforge.sorcery.core.QuickSpells;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** The tree: metal running from the forge to each thing that can be learnt. */
final class TreeTab extends ForgeTab {
    private static final int TRY_KEY = GLFW.GLFW_KEY_T;
    private static final int HOLD_TICKS = 10;
    private static final int MELT_TICKS = 24;
    private static final int REFUSED_TICKS = 12;
    /** Half a rhombus. */
    private static final int REACH = 17;
    private static final int LABEL_ROOM = 13;
    private static final float WIDEST = 1.5F;
    /** How far the view can be moved past the end of the tree. */
    private static final int SPARE = 40;
    private static final int KEY_STEP = 16;
    private static final int RING_DOTS = 44;
    private static final int TIP_WIDTH = 176;
    /** Room of the sign between two keys. */
    private static final int PLUS = 10;

    private static final List<String> QUICK_KEYS = List.of("quick_1", "quick_2");

    private static final int NEAR = 0;
    private static final int OWNED = 1;
    private static final int LOCKED = 2;

    /** The metal between two nodes, in little squares. Only made again when the window changes. */
    private record Vein(Ability ability, float[] xs, float[] ys) {
    }

    /** A spark of something just learnt or melted down. */
    private static final class Spark {
        float x;
        float y;
        float dx;
        float dy;
        int left;
        int color;
    }

    private final Map<Ability, int[]> places = new EnumMap<>(Ability.class);
    private final List<Vein> veins = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final Hold learning = new Hold(HOLD_TICKS);
    private final HoldButton melt;
    private final HoldButton takeAll;
    private final HoldButton dropAll;

    private int centreX;
    private int centreY;
    private double panX;
    private double panY;
    private int panLimitX;
    private int panLimitY;
    /** Where the drawing starts, under the header. */
    private int top;
    private int viewWidth;
    private int viewHeight;

    @Nullable
    private Ability chosen;
    /** Chosen with the keys: the mouse does not take it away until it moves. */
    private boolean byKeys;
    private boolean dragging;
    @Nullable
    private Set<Ability> known;
    private int learntAgo = 100;
    private int refusedAgo = 100;
    @Nullable
    private Ability learnt;

    TreeTab(ForgeScreen screen) {
        super(screen);
        melt = new HoldButton(tr("melt"), GLFW.GLFW_KEY_R, MELT_TICKS, () -> ask(Action.MELT, 0, null));
        takeAll = new HoldButton(tr("take_all"), GLFW.GLFW_KEY_G, 1, () -> ask(Action.LEARN_ALL, 0, null));
        dropAll = new HoldButton(tr("drop_all"), GLFW.GLFW_KEY_X, 1, () -> ask(Action.FORGET_ALL, 0, null));
        buttons.add(melt);
        buttons.add(takeAll);
        buttons.add(dropAll);
    }

    int panX() {
        return (int) Math.round(panX);
    }

    int panY() {
        return (int) Math.round(panY);
    }

    // ---- Where everything goes

    /** Opens or closes the tree to fill the room there is; what does not fit even when closed is reached by moving. */
    void fit(int width, int height) {
        viewWidth = width;
        viewHeight = height;
        float sx = Mth.clamp((width - 2F * REACH - 20) / (TreeLayout.RIGHT - TreeLayout.LEFT), TreeLayout.TIGHTEST_X, WIDEST);
        float sy = Mth.clamp((height - 2F * REACH - LABEL_ROOM - 6) / (TreeLayout.BOTTOM - TreeLayout.TOP), TreeLayout.TIGHTEST_Y, WIDEST);
        places.clear();
        for (AbilityTree.Node node : AbilityTree.nodes()) {
            TreeLayout.Spot spot = TreeLayout.spot(node.ability());
            places.put(node.ability(), new int[] {Math.round(spot.x() * sx), Math.round(spot.y() * sy)});
        }
        int left = Math.round(TreeLayout.LEFT * sx) - REACH;
        int right = Math.round(TreeLayout.RIGHT * sx) + REACH;
        int up = Math.round(TreeLayout.TOP * sy) - REACH;
        int down = Math.round(TreeLayout.BOTTOM * sy) + REACH + LABEL_ROOM;
        centreX = width / 2 - (left + right) / 2;
        centreY = height / 2 - (up + down) / 2;
        int overX = Math.max(0, right - left - width);
        int overY = Math.max(0, down - up - height);
        panLimitX = overX / 2 + SPARE;
        panLimitY = overY / 2 + SPARE;
        panX = 0;
        panY = -overY / 2.0; // The forge in sight.
        veins.clear();
        for (AbilityTree.Node node : AbilityTree.nodes()) {
            veins.add(vein(node.ability()));
        }
    }

    private Vein vein(Ability ability) {
        Ability needs = AbilityTree.node(ability).needs();
        int[] from = needs == null ? new int[] {0, 0} : places.get(needs);
        int[] to = places.get(ability);
        double dx = to[0] - from[0];
        double dy = to[1] - from[1];
        double length = Math.hypot(dx, dy);
        int steps = Math.max(1, (int) (length / 2));
        float[] xs = new float[steps];
        float[] ys = new float[steps];
        double bend = (ability.ordinal() % 2 == 0 ? 1 : -1) * Math.min(6, length * 0.08);
        for (int i = 0; i < steps; i++) {
            double t = (i + 0.5) / steps;
            double off = Math.sin(t * Math.PI) * bend + Math.sin(t * 17 + ability.ordinal() * 2.1) * 1.3;
            xs[i] = Math.round(from[0] + dx * t - dy / length * off);
            ys[i] = Math.round(from[1] + dy * t + dx / length * off);
        }
        return new Vein(ability, xs, ys);
    }

    /** On the drawing, below the header. */
    private int screenX(Ability ability) {
        return centreX + panX() + places.get(ability)[0];
    }

    private int screenY(Ability ability, int top) {
        return top + centreY + panY() + places.get(ability)[1];
    }

    @Nullable
    private Ability under(Ui ui, int top) {
        for (Ability ability : places.keySet()) {
            if (Math.abs(ui.mouseX - screenX(ability)) + Math.abs(ui.mouseY - screenY(ability, top)) <= REACH) {
                return ability;
            }
        }
        return null;
    }

    private static int state(Ability ability) {
        if (Abilities.learnt(player(), ability)) {
            return OWNED;
        }
        Ability needs = AbilityTree.node(ability).needs();
        return needs == null || Abilities.learnt(player(), needs) ? NEAR : LOCKED;
    }

    /** What the server will answer, as far as this client knows. */
    private static Purchase check(Ability ability) {
        return Abilities.learnt(player(), ability) ? Purchase.OWNED
                : AbilityTree.check(progress().state().known(), progress().state().embers(), ability);
    }

    // ---- Drawing

    @Override
    void render(Ui ui, int top, int bottom) {
        this.top = top;
        if (!byKeys && !learning.held()) {
            chosen = ui.mouseY >= top && ui.mouseY < bottom ? under(ui, top) : null;
        }
        int x = centreX + panX();
        int y = top + centreY + panY();
        ui.glow(x, y, 190, 0xFF6A22, 0.5F + 0.1F * ui.pulse(50));
        for (Ability ability : places.keySet()) {
            int state = state(ability);
            if (state == OWNED) {
                ui.glow(screenX(ability), screenY(ability, top), 76, 0x2FD67E, 0.42F);
            } else if (state == NEAR) {
                ui.glow(screenX(ability), screenY(ability, top), 76, 0xFF7A2A, 0.18F + 0.34F * ui.pulse(30));
            }
        }
        renderVeins(ui, x, y);
        renderNames(ui, x, y);
        ui.hearth(x, y, screen.atForge() || !progress().forges().isEmpty());
        for (Ability ability : places.keySet()) {
            renderNode(ui, ability, screenX(ability), screenY(ability, top));
        }
        renderSparks(ui, x, y);
        if (chosen != null) {
            renderRing(ui, screenX(chosen), screenY(chosen, top));
            renderTip(ui, chosen, top, bottom);
        }
    }

    private void renderVeins(Ui ui, int x, int y) {
        Quads q = Quads.begin(ui.graphics);
        for (Vein vein : veins) {
            for (int i = 0; i < vein.xs.length; i++) {
                q.rect(x + vein.xs[i] - 4, y + vein.ys[i] - 4, 8, 8, 0xFF0C090D);
            }
        }
        for (Vein vein : veins) {
            for (int i = 0; i < vein.xs.length; i++) {
                q.rect(x + vein.xs[i] - 3, y + vein.ys[i] - 3, 6, 6, 0xFF2B2329);
            }
        }
        // The ones that shine, last: where they meet, the light wins.
        for (int pass : new int[] {LOCKED, NEAR, OWNED}) {
            for (Vein vein : veins) {
                if (state(vein.ability) == pass) {
                    renderMetal(ui, q, vein, pass, x, y);
                }
            }
        }
        q.end();
    }

    private static void renderMetal(Ui ui, Quads q, Vein vein, int state, int x, int y) {
        for (int i = 0; i < vein.xs.length; i++) {
            float px = x + vein.xs[i];
            float py = y + vein.ys[i];
            float flow = 0.5F + 0.5F * Mth.sin(i * 0.42F - ui.time * 0.17F + 1.4F * Mth.sin(i * 0.13F + ui.time * 0.04F));
            switch (state) {
                case OWNED -> {
                    q.rect(px - 2, py - 2, 4, 4, Ui.mix(flow, 0xFF178A52, 0xFF45DD8D));
                    q.rect(px - 1, py - 1, 2, 2, Ui.mix(flow, 0xFF58E79A, 0xFFE6FFF0));
                }
                case NEAR -> {
                    q.rect(px - 2, py - 2, 4, 4, Ui.mix(flow, 0xFF9E2A10, 0xFFFF8428));
                    q.rect(px - 1, py - 1, 2, 2, Ui.mix(flow, 0xFFF0641C, 0xFFFFE394));
                }
                default -> q.rect(px - 1, py - 1, 2, 2, Ui.mix(flow, 0xFF3A2A30, 0xFF5B332E));
            }
        }
    }

    private void renderNames(Ui ui, int x, int y) {
        int[] wall = places.get(Ability.WALL_JUMP);
        // Over the far half of its branch: the twin blades one passes above the near half.
        ui.centred(tr("branch.movement"), x + (wall[0] + places.get(Ability.ASH_GLIDE)[0]) / 2,
                y + places.get(Ability.AIR_DASH)[1] - 32, Ui.DIM);
        int[] aegis = places.get(Ability.AEGIS);
        ui.centred(tr("branch.magic"), x + aegis[0], y + places.get(Ability.REPULSION)[1] - 32, Ui.DIM);
        int[] plunge = places.get(Ability.PLUNGE);
        ui.text(tr("branch.sword"), x + places.get(Ability.STEADY_PULSE)[0] + 24, y + plunge[1] - 4, Ui.DIM);
        int[] storm = places.get(Ability.EDGE_STORM); // Above its end: to its left a small window has no room.
        ui.centred(tr("branch.twin_blades"), x + (storm[0] + places.get(Ability.COUNTER_EDGE)[0]) / 2, y + storm[1] - REACH - 11, Ui.DIM);
        int[] flask = places.get(Ability.DEEP_FLASK);
        ui.centred(tr("branch.fire"), x + flask[0], y + flask[1] + REACH + 3, Ui.DIM);
    }

    private void renderNode(Ui ui, Ability ability, int x, int y) {
        int state = state(ability);
        ui.frame(state == OWNED ? Ui.Frame.OWNED : state == NEAR ? Ui.Frame.NEAR : Ui.Frame.COLD, x, y);
        if (state == NEAR) {
            // The orange border beats: brighter if it can be paid for.
            boolean paid = check(ability) == Purchase.OK;
            Quads q = Quads.beginGlowing(ui.graphics);
            int light = Ui.withAlpha(0xFFFFB45A, (paid ? 0.75F : 0.3F) * ui.pulse(30));
            for (int i = 0; i <= REACH - 1; i++) {
                q.rect(x - i, y - (REACH - 1) + i, 1, 1, light);
                q.rect(x + i, y - (REACH - 1) + i, 1, 1, light);
                q.rect(x - i, y + (REACH - 1) - i, 1, 1, light);
                q.rect(x + i, y + (REACH - 1) - i, 1, 1, light);
            }
            q.end();
        }
        ui.icon(ability.ordinal(), x - 8, y - 8, state != LOCKED);
        int key = state == OWNED && goesOnKey(ability) ? QuickChoice.of(player()).keyOf(QuickChoice.spell(ability)) : QuickSpells.NONE;
        if (key != QuickSpells.NONE) {
            ui.keycap(modKey(QUICK_KEYS.get(key)), x + 5, y + 5, true);
        }
        if (ability == learnt && learntAgo < 14) {
            float t = (learntAgo + ui.partial) / 14;
            ui.glow(x, y, 60 + (int) (90 * t), 0xC8FFD8, 1 - t);
        }
        if (ability == chosen) {
            ui.frame(Ui.Frame.CHOSEN, x, y);
        }
    }

    /** The ring that fills while the button is held. */
    private void renderRing(Ui ui, int x, int y) {
        float full = learning.progress(ui.partial);
        if (full <= 0) {
            return;
        }
        Quads q = Quads.begin(ui.graphics);
        for (int i = 0; i < RING_DOTS; i++) {
            float angle = i * Mth.TWO_PI / RING_DOTS - Mth.HALF_PI;
            q.rect(Math.round(x + Mth.cos(angle) * 23) - 2, Math.round(y + Mth.sin(angle) * 23) - 2, 4, 4, 0xFF0C090D);
        }
        for (int i = 0; i < RING_DOTS; i++) {
            float angle = i * Mth.TWO_PI / RING_DOTS - Mth.HALF_PI;
            boolean filled = i < full * RING_DOTS;
            boolean tip = filled && i + 2 >= full * RING_DOTS;
            q.rect(Math.round(x + Mth.cos(angle) * 23) - 1, Math.round(y + Mth.sin(angle) * 23) - 1, 2, 2,
                    tip ? 0xFFFFF6D8 : filled ? 0xFFFFA338 : 0xFF4A3630);
        }
        q.end();
        ui.glow(x, y, 80, 0xFFB04A, full * 0.8F);
    }

    private void renderSparks(Ui ui, int x, int y) {
        if (sparks.isEmpty()) {
            return;
        }
        Quads q = Quads.beginGlowing(ui.graphics);
        for (Spark s : sparks) {
            q.rect(Math.round(x + s.x + s.dx * ui.partial), Math.round(y + s.y + s.dy * ui.partial), 2, 2,
                    Ui.withAlpha(s.color, s.left / 14F));
        }
        q.end();
    }

    private void renderTip(Ui ui, Ability ability, int top, int bottom) {
        int w = Math.min(TIP_WIDTH, ui.width - 12);
        int inner = w - 18;
        Purchase check = check(ability);
        Component about = Component.translatable("ability.doomforge." + id(ability) + ".about");
        List<Component> keys = keys(ability);
        int aboutLines = ui.font.split(about, inner).size();
        int keyRows = 1 + (keysWidth(ui, keys) > inner ? keys.size() - 1 : 0);
        boolean quick = goesOnKey(ability) && check == Purchase.OWNED;
        // The quick keys already say that it is learnt, and the card with both would cover the rhombus.
        Component verdict = quick && ProgressConfig.enabled() ? null : verdict(ability, check);
        int verdictLines = verdict == null ? 0 : ui.font.split(verdict, inner).size();
        Component quickly = tr(screen.atForge() ? "quick" : "quick.at_forge");
        int quickWidth = quick ? inner - keysWidth(ui, QUICK_KEYS.stream().map(TreeTab::modKey).toList()) + 4 : inner;
        int quickLines = quick ? ui.font.split(quickly, quickWidth).size() : 0;
        boolean tries = canTry(ability);
        int h = 9 + 13 + aboutLines * Ui.LINE + 5 + 15 * keyRows + verdictLines * Ui.LINE + 7 + (tries ? 18 : 0)
                + (quick ? 4 + Math.max(15, quickLines * Ui.LINE) : 0);

        int nodeX = screenX(ability);
        int nodeY = screenY(ability, top);
        // To its right, its left, above or below: wherever it hides the least of the tree.
        int gap = REACH + 10;
        int[] xs = {nodeX + gap, nodeX - gap - w, nodeX - w / 2, nodeX - w / 2};
        int[] ys = {nodeY - h / 2, nodeY - h / 2, nodeY - gap - h, nodeY + gap};
        int highest = top + 3 + (Notices.smallShows() ? Notices.SMALL + 3 : 0);
        int x = 0;
        int y = 0;
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < xs.length; i++) {
            int tryX = Mth.clamp(xs[i], 4, ui.width - 4 - w);
            int tryY = Mth.clamp(ys[i], highest, Math.max(highest, bottom - 3 - h));
            int hidden = hidden(ability, tryX, tryY, w, h, top);
            if (hidden < least) {
                least = hidden;
                x = tryX;
                y = tryY;
            }
        }

        ui.graphics.pose().pushPose();
        float refused = Mth.clamp(1 - (refusedAgo + ui.partial) / REFUSED_TICKS, 0, 1);
        ui.graphics.pose().translate(Math.round(Mth.sin(refusedAgo + ui.partial) * 4 * refused), 0, 200);
        ui.panel(x, y, w, h);
        int left = x + 9;
        int line = y + 9;
        boolean owned = check == Purchase.OWNED;
        int cost = AbilityTree.node(ability).cost();
        String price = Integer.toString(cost);
        ui.cropped(name(ability), left, line, inner - 24, owned ? Ui.GREEN : Ui.GOLD);
        ui.text(price, x + w - 9 - ui.font.width(price), line, check == Purchase.POOR ? Ui.RED : Ui.BONE);
        ui.ember(x + w - 9 - ui.font.width(price) - 11, line - 1, true);
        line += 13;
        line += ui.paragraph(about, left, line, inner, Ui.BONE) + 5;
        if (keys.isEmpty()) {
            ui.text(tr("always_on"), left, line + 2, Ui.ASH);
        } else {
            int at = left;
            for (int i = 0; i < keys.size(); i++) {
                if (i > 0) {
                    ui.text("+", at, line + 2, Ui.ASH);
                    at += PLUS;
                    if (keyRows > 1) {
                        at = left;
                        line += 15;
                    }
                }
                at += ui.keycap(keys.get(i), at, line, true) + 4;
            }
        }
        line += 15;
        int color = owned ? Ui.GREEN : check == Purchase.OK ? Ui.ORANGE : Ui.RED;
        if (verdict != null) {
            line += ui.paragraph(verdict, left, line, inner, Ui.mix(refused, color, 0xFFFFFFFF));
        }
        if (tries) {
            int after = ui.keycap(Component.literal("T"), left, line + 2, true);
            ui.text(tr("try"), left + after + 5, line + 4, Ui.BONE);
            line += 18;
        }
        if (quick) {
            int now = QuickChoice.of(player()).keyOf(QuickChoice.spell(ability));
            int at = left;
            line += 4;
            for (int key = 0; key < QUICK_KEYS.size(); key++) {
                at += ui.keycap(modKey(QUICK_KEYS.get(key)), at, line, key == now) + 4;
            }
            ui.paragraph(quickly, at + 2, line + (quickLines > 1 ? -1 : 2), quickWidth, Ui.ASH);
        }
        ui.graphics.pose().popPose();
    }

    /** In the Small Anvil, before paying for it. */
    private boolean canTry(Ability ability) {
        return SagaConfig.enabled() && screen.atForge() && !Abilities.learnt(player(), ability);
    }

    /** Whether the player may put it on one of the quick keys. */
    private static boolean goesOnKey(Ability ability) {
        return QuickChoice.open() && QuickChoice.spell(ability) != null;
    }

    /** @return whether that was one of the quick keys, with a spell of the player's chosen */
    private boolean putOnKey(int key) {
        if (chosen == null || !screen.atForge() || !goesOnKey(chosen) || !Abilities.learnt(player(), chosen)) {
            return false;
        }
        for (int i = 0; i < QUICK_KEYS.size(); i++) {
            KeyMapping quick = mapping(QUICK_KEYS.get(i));
            if (quick != null && quick.matches(key, 0)) {
                learning.release();
                byKeys = true;
                ask(Action.QUICK_SPELL, QuickChoice.pack(i, QuickChoice.spell(chosen)), null);
                return true;
            }
        }
        return false;
    }

    /** How many of the others a panel there would cover, and above all it must not cover the chosen one, or as little as it can. */
    private int hidden(Ability chosen, int x, int y, int w, int h, int top) {
        int count = 0;
        for (Ability ability : places.keySet()) {
            int nodeX = screenX(ability);
            int nodeY = screenY(ability, top);
            if (nodeX > x - REACH + 4 && nodeX < x + w + REACH - 4 && nodeY > y - REACH + 4 && nodeY < y + h + REACH - 4) {
                count += ability == chosen ? 100 + Math.min(Math.min(x + w - nodeX, nodeX - x), Math.min(y + h - nodeY, nodeY - y)) + REACH : 1;
            }
        }
        return count;
    }

    /** In one row, with what joins them. */
    private static int keysWidth(Ui ui, List<Component> keys) {
        return keys.stream().mapToInt(key -> Ui.keyWidth(ui.font, key) + 4 + PLUS).sum() - 4 - PLUS;
    }

    private Component verdict(Ability ability, Purchase check) {
        return switch (check) {
            case OWNED -> tr(ProgressConfig.enabled() ? "learnt" : "tree_off");
            case LOCKED -> tr("needs", name(AbilityTree.node(ability).needs()));
            case POOR -> {
                int missing = AbilityTree.node(ability).cost() - progress().state().embers();
                yield missing == 1 ? tr("missing_one") : tr("missing", missing);
            }
            case OK -> tr(screen.atForge() ? "hold_to_learn" : "learn_at_forge");
        };
    }

    private static String id(Ability ability) {
        return ability.name().toLowerCase(Locale.ROOT);
    }

    private static Component name(Ability ability) {
        return Component.translatable("ability.doomforge." + id(ability));
    }

    /** The keys it is used with, as the player has them set. Two of them, both at once: the first is held. */
    static List<Component> keys(Ability ability) {
        var options = Minecraft.getInstance().options;
        return switch (ability) {
            case DOUBLE_JUMP, WALL_JUMP, ASH_GLIDE -> List.of(options.keyJump.getTranslatedKeyMessage());
            case AIR_DASH -> List.of(modKey("dash"));
            case FIRM_GUARD, STEADY_PULSE -> List.of(options.keyUse.getTranslatedKeyMessage());
            case PLUNGE, DEEP_FINISH -> List.of(options.keyAttack.getTranslatedKeyMessage());
            case ARCANE_EDGE -> List.of(modKey("arcane_edge"));
            case BOLT -> List.of(modKey("arcane_bolt"));
            case REPULSION -> List.of(modKey("repulsion"));
            case AEGIS -> List.of(modKey("aegis"));
            case FARNESS -> List.of(modKey("farness"));
            case CONVERGENCE -> List.of(modKey("convergence"));
            case WIND_BLADE, STEEL_CROSS, COUNTER_EDGE, EDGE_STORM -> List.of(options.keyUse.getTranslatedKeyMessage(),
                    options.keyAttack.getTranslatedKeyMessage());
            case LONG_BREATH, ESSENCE_WELL, DEEP_FLASK, DOUBLE_EDGE -> List.of();
        };
    }

    /** By name, so that nothing here depends on the part of the mod that adds each one. */
    private static Component modKey(String name) {
        KeyMapping key = mapping(name);
        return key == null ? Component.literal("H") : key.getTranslatedKeyMessage(); // The Arcane Edge, while nobody has added its key.
    }

    @Nullable
    private static KeyMapping mapping(String name) {
        for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
            if (key.getName().equals("key.doomforge." + name)) {
                return key;
            }
        }
        return null;
    }

    @Override
    Room renderButtons(Ui ui, Room room, int y) {
        int left = room.left();
        int right = room.right();
        boolean creative = player().isCreative();
        takeAll.setEnabled(creative);
        dropAll.setEnabled(creative);
        melt.setEnabled(screen.atForge() && ProgressConfig.enabled() && !progress().state().known().isEmpty());
        if (screen.atForge()) {
            int w = melt.widthIn(ui);
            melt.render(ui, left, y, w);
            left += w + 6;
        }
        if (creative) {
            int w = dropAll.widthIn(ui);
            dropAll.render(ui, right - w, y, w);
            right -= w + 4;
            w = takeAll.widthIn(ui);
            takeAll.render(ui, right - w, y, w);
            right -= w + 6;
        }
        return new Room(left, right);
    }

    @Override
    void renderFooter(Ui ui, int left, int right, int y) {
        Component how = tr(!ProgressConfig.enabled() ? "tree_off" : screen.atForge() ? "how_to" : "only_looking");
        boolean cut = ProgressConfig.enabled() && screen.atForge() && ui.font.width(how) > right - left;
        note(ui, left, right, y, cut ? tr("how_to_short") : how);
    }

    // ---- What moves

    @Override
    void tick() {
        super.tick();
        learntAgo++;
        refusedAgo++;
        for (Spark s : sparks) {
            s.x += s.dx;
            s.y += s.dy;
            s.dx *= 0.9F;
            s.dy = s.dy * 0.9F + 0.12F;
            s.left--;
        }
        sparks.removeIf(s -> s.left <= 0);
        if (learning.held() && chosen != null && learning.tick()) {
            ask(Action.LEARN, chosen.ordinal(), null);
        } else if (!learning.held()) {
            learning.tick();
        } else if (chosen != null) {
            // Each tick of the hold, a little higher.
            ForgeScreen.sound(SoundEvents.CHAIN_PLACE, 0.6F + learning.progress(1) * 0.7F, 0.25F);
        }
        noticeChanges();
    }

    /** What the server has granted or taken since the last tick shows on the tree, whoever asked for it. */
    private void noticeChanges() {
        Set<Ability> now = EnumSet.noneOf(Ability.class);
        now.addAll(progress().state().known());
        if (known != null && !known.equals(now)) {
            for (Ability ability : Ability.values()) {
                if (now.contains(ability) && !known.contains(ability)) {
                    burst(ability, 0xFF7DFFB4, now.size() - known.size() > 1 ? 10 : 34);
                    learnt = ability;
                    learntAgo = 0;
                } else if (known.contains(ability) && !now.contains(ability)) {
                    burst(ability, 0xFFFF8A2B, 14);
                }
            }
        }
        known = now;
    }

    private void burst(Ability ability, int color, int count) {
        var random = player().getRandom();
        for (int i = 0; i < count; i++) {
            Spark s = new Spark();
            float angle = random.nextFloat() * Mth.TWO_PI;
            float speed = 1 + random.nextFloat() * 4.5F;
            s.x = places.get(ability)[0];
            s.y = places.get(ability)[1];
            s.dx = Mth.cos(angle) * speed;
            s.dy = Mth.sin(angle) * speed;
            s.left = 10 + random.nextInt(16);
            s.color = i % 3 == 0 ? 0xFFFFE9B0 : color;
            sparks.add(s);
        }
    }

    // ---- Mouse and keys

    @Override
    boolean mouseClicked(Ui ui) {
        if (super.mouseClicked(ui)) {
            return true;
        }
        if (ui.mouseY >= top + viewHeight) {
            return false;
        }
        byKeys = false;
        chosen = under(ui, top);
        if (chosen == null) {
            dragging = true;
        } else {
            press();
        }
        return true;
    }

    /** Starts to learn the chosen one, or says at once why it cannot be. */
    private void press() {
        screen.hush();
        Purchase check = check(chosen);
        if (check == Purchase.OK && screen.atForge()) {
            learning.press();
        } else if (check != Purchase.OWNED) {
            ForgeScreen.sound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.3F);
            refusedAgo = 0; // The panel already says why: it shakes its head.
        }
    }

    @Override
    void release() {
        super.release();
        learning.release();
        dragging = false;
    }

    @Override
    void mouseMoved() {
        byKeys = false;
        if (learning.held() && chosen != under(screen.ui(), top)) {
            learning.release();
        }
    }

    @Override
    void mouseDragged(double dx, double dy) {
        if (dragging) {
            move(dx, dy);
        }
    }

    private void move(double dx, double dy) {
        panX = Mth.clamp(panX + dx, -panLimitX, panLimitX);
        panY = Mth.clamp(panY + dy, -panLimitY, panLimitY);
    }

    @Override
    void mouseScrolled(double amount) {
        move(0, amount * KEY_STEP);
    }

    @Override
    boolean keyPressed(int key) {
        if (putOnKey(key)) {
            return true;
        }
        TreeLayout.Way way = switch (key) {
            case GLFW.GLFW_KEY_LEFT -> TreeLayout.Way.LEFT;
            case GLFW.GLFW_KEY_RIGHT -> TreeLayout.Way.RIGHT;
            case GLFW.GLFW_KEY_UP -> TreeLayout.Way.UP;
            case GLFW.GLFW_KEY_DOWN -> TreeLayout.Way.DOWN;
            default -> null;
        };
        if (way != null) {
            choose(way);
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_A -> move(KEY_STEP, 0);
            case GLFW.GLFW_KEY_D -> move(-KEY_STEP, 0);
            case GLFW.GLFW_KEY_W -> move(0, KEY_STEP);
            case GLFW.GLFW_KEY_S -> move(0, -KEY_STEP);
            case TRY_KEY -> {
                if (chosen != null && canTry(chosen)) {
                    learning.release();
                    ask(Action.TRY, chosen.ordinal(), null);
                }
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (chosen != null && !learning.held()) {
                    byKeys = true;
                    press();
                }
            }
            default -> {
                return super.keyPressed(key);
            }
        }
        return true;
    }

    private void choose(TreeLayout.Way way) {
        learning.release();
        Ability next = chosen == null ? switch (way) {
            case LEFT -> Ability.DOUBLE_JUMP;
            case RIGHT -> Ability.BOLT;
            case UP -> Ability.FIRM_GUARD;
            case DOWN -> Ability.DEEP_FLASK;
        } : TreeLayout.towards(chosen, way);
        byKeys = true;
        if (next == null) {
            return;
        }
        chosen = next;
        ForgeScreen.sound(SoundEvents.CHAIN_STEP, 1.2F, 0.35F);
        // Brought into view if it was not.
        int x = screenX(next);
        int y = screenY(next, 0);
        int margin = REACH + 6;
        move(Math.max(0, margin - x) - Math.max(0, x - (viewWidth - margin)),
                Math.max(0, margin - y) - Math.max(0, y - (viewHeight - margin)));
    }

    /** Where it is on the window, in the units of Minecraft's interface. */
    int[] place(Ability ability) {
        int zoom = screen.ui().zoom;
        return new int[] {screenX(ability) * zoom, screenY(ability, top) * zoom};
    }
}
