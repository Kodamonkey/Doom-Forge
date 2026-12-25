package dev.doomforge.progress.client;

import dev.doomforge.gear.GearItems;
import dev.doomforge.progress.Tempers;
import dev.doomforge.progress.core.Tempering;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** The anvil: a weapon from the inventory, what the next level gives and what it costs. */
final class TemperTab extends ForgeTab {
    private static final int HOLD_TICKS = 14;
    private static final int CELL = 22;
    private static final int LIST_LEFT = 12;

    private final HoldButton temper;
    /** Slots of the inventory with a weapon that can be tempered. */
    private final List<Integer> slots = new ArrayList<>();
    private int slot = -1;
    private ItemStack ingot = ItemStack.EMPTY;
    private int ingots;
    private double damageNow;
    private double damageNext;
    private int level;
    private int struckAgo = 100;
    private int listTop;
    private int rows = 1;

    TemperTab(ForgeScreen screen) {
        super(screen);
        temper = new HoldButton(tr("temper"), GLFW.GLFW_KEY_ENTER, HOLD_TICKS, () -> ask(Action.TEMPER, slot, null));
        buttons.add(temper);
        look();
    }

    @Override
    void tick() {
        super.tick();
        struckAgo++;
        look();
    }

    /** Reads the inventory again. */
    private void look() {
        Inventory inventory = player().getInventory();
        slots.clear();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (Tempers.canTemper(inventory.getItem(i))) {
                slots.add(i);
            }
        }
        int before = slot;
        if (!slots.contains(slot)) {
            slot = slots.contains(inventory.selected) ? inventory.selected : slots.isEmpty() ? -1 : slots.getFirst();
        }
        if (ingot.isEmpty()) {
            ingot = new ItemStack(GearItems.VESPERITE_INGOT.get());
        }
        ingots = inventory.countItem(GearItems.VESPERITE_INGOT.get());
        if (slot < 0) {
            temper.setEnabled(false);
            return;
        }
        ItemStack weapon = inventory.getItem(slot);
        int now = Tempers.level(weapon);
        if (before == slot && now > level) {
            struckAgo = 0;
        }
        level = now;
        damageNow = damage(weapon);
        damageNext = level < Tempering.MAX_LEVEL ? damage(Tempers.at(weapon, level + 1)) : damageNow;
        temper.setEnabled(screen.atForge() && level < Tempering.MAX_LEVEL
                && (player().hasInfiniteMaterials() || ingots >= Tempering.cost(level)));
    }

    /** As the weapon's own tooltip counts it. */
    private static double damage(ItemStack weapon) {
        double[] sum = {player().getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 0};
        weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) {
                sum[modifier.operation() == AttributeModifier.Operation.ADD_VALUE ? 0 : 1] += modifier.amount();
            }
        });
        return sum[0] * (1 + sum[1]);
    }

    @Override
    void render(Ui ui, int top, int bottom) {
        if (slot < 0) {
            ui.anvil(ui.width / 2 - 24, (top + bottom) / 2 - 30);
            ui.centredParagraph(tr("temper.nothing"), ui.width / 2, (top + bottom) / 2, ui.width - 60, Ui.ASH);
            return;
        }
        renderList(ui, top, bottom);
        int left = LIST_LEFT + CELL * columns() + 6;
        renderAnvil(ui, (left + ui.width) / 2, ui.width - left - 12, top, bottom);
    }

    private int columns() {
        return (slots.size() + rows - 1) / rows;
    }

    private void renderList(Ui ui, int top, int bottom) {
        rows = Math.max(1, (bottom - top - 16) / CELL);
        listTop = top + (bottom - top - Math.min(rows, slots.size()) * CELL) / 2;
        Inventory inventory = player().getInventory();
        for (int i = 0; i < slots.size(); i++) {
            int x = LIST_LEFT + i / rows * CELL;
            int y = listTop + i % rows * CELL;
            boolean chosen = slots.get(i) == slot;
            Quads q = Quads.begin(ui.graphics);
            q.rect(x, y, 20, 20, chosen ? 0xFFFF9A3C : ui.mouseIn(x, y, 20, 20) ? 0xFF8A7468 : 0xFF3C3238);
            q.rect(x + 1, y + 1, 18, 18, chosen ? 0xFF3A2620 : 0xFF17131A);
            q.end();
            ItemStack stack = inventory.getItem(slots.get(i));
            ui.graphics.renderItem(stack, x + 2, y + 2);
            if (Tempers.level(stack) > 0) {
                String plus = "+" + Tempers.level(stack);
                ui.graphics.pose().pushPose();
                ui.graphics.pose().translate(0, 0, 200);
                ui.text(plus, x + 20 - ui.font.width(plus), y + 11, Ui.GOLD);
                ui.graphics.pose().popPose();
            }
        }
    }

    private void renderAnvil(Ui ui, int x, int room, int top, int bottom) {
        ItemStack weapon = player().getInventory().getItem(slot);
        boolean full = level >= Tempering.MAX_LEVEL;
        int y = top + Math.max(4, (bottom - top - 176) / 2);
        float heat = Mth.clamp(1 - (struckAgo + ui.partial) / 24F, 0, 1);
        ui.glow(x, y + 38, 150 + (int) (50 * heat), 0xFF6A22, 0.35F + 0.08F * ui.pulse(46) + 0.5F * heat);
        ui.anvil(x - 24, y + 54);
        ui.graphics.pose().pushPose();
        ui.graphics.pose().translate(x - 24, y + 6 - 4 * Mth.sin(heat * Mth.PI), 0);
        ui.graphics.pose().scale(3, 3, 1);
        ui.graphics.renderItem(weapon, 0, 0);
        ui.graphics.pose().popPose();
        if (heat > 0) {
            renderBlow(ui, x, y + 50, heat);
        }
        y += 78;
        Component name = weapon.getHoverName();
        if (ui.font.width(name) <= room) {
            ui.centred(name, x, y, Ui.GOLD);
        } else {
            ui.cropped(name, x - room / 2, y, room, Ui.GOLD);
        }
        y += 14;
        renderPips(ui, x, y);
        y += 16;
        Component damage = full ? tr("temper.damage", number(damageNow))
                : tr("temper.damage_next", number(damageNow), number(damageNext));
        ui.centred(damage, x, y, Ui.BONE);
        y += 14;
        if (full) {
            ui.centred(tr("temper.full"), x, y + 6, Ui.GREEN);
            return;
        }
        int cost = Tempering.cost(level);
        boolean enough = ingots >= cost || player().hasInfiniteMaterials();
        Component price = tr("temper.cost", cost, ingots);
        int w = ui.font.width(price) + 20;
        ui.graphics.renderItem(ingot, x - w / 2, y - 2);
        ui.text(price, x - w / 2 + 20, y + 3, enough ? Ui.BONE : Ui.RED);
        y += 20;
        int width = Math.max(90, temper.widthIn(ui) + 20);
        temper.render(ui, x - width / 2, y, width);
    }

    /** One rhombus for each level. */
    private void renderPips(Ui ui, int x, int y) {
        Quads q = Quads.begin(ui.graphics);
        for (int i = 0; i < Tempering.MAX_LEVEL; i++) {
            int cx = x + (i - 2) * 16;
            boolean won = i < level;
            boolean next = i == level;
            int rim = won ? 0xFFFFC857 : next ? Ui.mix(ui.pulse(30), 0xFF6A3A26, 0xFFFF8A2B) : 0xFF4A3F45;
            int heart = won ? 0xFFFF7A22 : 0xFF17131A;
            for (int r = -5; r <= 5; r++) {
                int half = 5 - Math.abs(r);
                q.rect(cx - half, y + 5 + r, half * 2 + 1, 1, rim);
            }
            for (int r = -3; r <= 3; r++) {
                int half = 3 - Math.abs(r);
                q.rect(cx - half, y + 5 + r, half * 2 + 1, 1, heart);
            }
        }
        q.end();
    }

    /** The sparks of the hammer, a sum of the time since it fell. */
    private static void renderBlow(Ui ui, int x, int y, float heat) {
        Quads q = Quads.beginGlowing(ui.graphics);
        float t = 1 - heat;
        for (int i = 0; i < 40; i++) {
            float angle = Mth.PI * (0.05F + 0.9F * Ui.scatter(i));
            float far = (40 + 70 * Ui.scatter(i + 100)) * (1 - (1 - t) * (1 - t));
            q.rect(Math.round(x + Mth.cos(angle) * far), Math.round(y - Mth.sin(angle) * far * 0.7F + 60 * t * t), 2, 2,
                    Ui.withAlpha(i % 3 == 0 ? 0xFFFFF0B8 : 0xFFFF9A3C, heat * 1.4F));
        }
        q.end();
    }

    private static String number(double damage) {
        String text = String.format(Locale.ROOT, "%.1f", damage);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    @Override
    boolean mouseClicked(Ui ui) {
        for (int i = 0; i < slots.size(); i++) {
            if (ui.mouseIn(LIST_LEFT + i / rows * CELL, listTop + i % rows * CELL, 20, 20)) {
                choose(i);
                return true;
            }
        }
        return super.mouseClicked(ui);
    }

    @Override
    boolean keyPressed(int key) {
        int step = switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_LEFT -> -1;
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT -> 1;
            default -> 0;
        };
        if (step != 0 && !slots.isEmpty()) {
            choose(Math.floorMod(slots.indexOf(slot) + step, slots.size()));
            return true;
        }
        return super.keyPressed(key == GLFW.GLFW_KEY_SPACE ? GLFW.GLFW_KEY_ENTER : key);
    }

    private void choose(int index) {
        release();
        slot = slots.get(index);
        level = Tempering.MAX_LEVEL; // Another weapon with more levels is not a blow of the hammer.
        look();
        ForgeScreen.sound(SoundEvents.CHAIN_STEP, 1.2F, 0.35F);
    }
}
