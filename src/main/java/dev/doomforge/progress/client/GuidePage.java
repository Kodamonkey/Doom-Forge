package dev.doomforge.progress.client;

import dev.doomforge.DoomForge;
import dev.doomforge.guide.core.Piece;
import dev.doomforge.guide.core.Piece.Sign;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** A chapter of the quick guide laid out for a width: how tall it is, and how to draw the part of it in sight. */
final class GuidePage {
    private static final ResourceLocation MARKS = texture("gui/map_marks");
    private static final int MARK = 13;
    /** Room at the left of a paragraph for the drawing of what it is about. */
    private static final int ASIDE = 28;
    private static final int SLOT = 18;
    private static final int ARROW = 18;
    private static final int GAP = 5;
    private static final int PLUS = 9;
    /** Ticks that each thing that would do is shown in a recipe. */
    private static final int TURN = 25;
    // The colours of the two bars over the hearts.
    private static final int STAMINA = 0xFF4FC3F7;
    private static final int ESSENCE = 0xFF3DDC84;

    /** Something with a height, drawn from its upper left corner. */
    private interface Drawing {
        void draw(Ui ui, int x, int y);
    }

    private record Block(int height, Drawing drawing) {
    }

    private record Shape(int columns, List<Ingredient> parts, ItemStack result, boolean smelted) {
        int rows() {
            return smelted ? 1 : Math.max(1, Mth.positiveCeilDiv(parts.size(), columns));
        }

        int width() {
            return (smelted ? 2 : columns) * SLOT + ARROW + SLOT;
        }

        int height() {
            return rows() * SLOT;
        }
    }

    private final Font font;
    private final int width;
    private final List<Block> blocks = new ArrayList<>();
    /** Everything written in it and what did not fit, for the playtest. */
    private final StringBuilder written = new StringBuilder();
    private final List<String> tooWide = new ArrayList<>();
    private int height;
    /** What the mouse is over, if it is a thing. */
    @Nullable
    private ItemStack pointed;

    GuidePage(Font font, int width, List<Piece> pieces) {
        this.font = font;
        this.width = width;
        for (Piece piece : pieces) {
            switch (piece) {
                case Piece.Heading heading -> heading(GuideWords.words(heading.id()));
                case Piece.Lead lead -> lead(GuideWords.words(lead.id(), lead.args()));
                case Piece.Text text -> text(GuideWords.words(text.id(), text.args()));
                case Piece.Control control -> control(control);
                case Piece.Cue cue -> cue(cue.sign(), GuideWords.words(cue.id(), cue.args()));
                case Piece.Thing thing -> thing(thing);
            }
        }
    }

    int height() {
        return height;
    }

    String written() {
        return written.toString();
    }

    List<String> tooWide() {
        return tooWide;
    }

    @Nullable
    ItemStack pointed() {
        return pointed;
    }

    /** @param from first pixel of the page that is in sight; {@code tall}, how many are */
    void draw(Ui ui, int x, int y, int from, int tall) {
        pointed = null;
        int at = 0;
        for (Block block : blocks) {
            if (at + block.height > from && at < from + tall) {
                block.drawing.draw(ui, x, y + at - from);
            }
            at += block.height + GAP;
        }
    }

    // ---- The pieces

    private void add(int tall, Drawing drawing) {
        height += tall + (blocks.isEmpty() ? 0 : GAP);
        blocks.add(new Block(tall, drawing));
    }

    private List<FormattedCharSequence> lines(Component text, int w) {
        written.append(text.getString()).append('\n');
        List<FormattedCharSequence> lines = font.split(text, w);
        for (FormattedCharSequence line : lines) {
            if (font.width(line) > w) {
                tooWide.add(text.getString());
            }
        }
        return lines;
    }

    private static void draw(Ui ui, List<FormattedCharSequence> lines, int x, int y, int color) {
        for (int i = 0; i < lines.size(); i++) {
            ui.graphics.drawString(ui.font, lines.get(i), x, y + i * Ui.LINE, color, true);
        }
    }

    private void heading(Component text) {
        List<FormattedCharSequence> lines = lines(text, width);
        int above = blocks.isEmpty() ? 0 : 5;
        add(above + lines.size() * Ui.LINE + 3, (ui, x, y) -> {
            draw(ui, lines, x, y + above, Ui.ORANGE);
            Quads q = Quads.begin(ui.graphics);
            q.rect(x, y + above + lines.size() * Ui.LINE + 1, width, 1, 0xFF4A3A36);
            q.end();
        });
    }

    private void lead(Component text) {
        List<FormattedCharSequence> lines = lines(text, width - 28);
        int tall = lines.size() * Ui.LINE + 11;
        add(tall, (ui, x, y) -> {
            Quads q = Quads.begin(ui.graphics);
            q.rect(x, y, width, tall, 0xFFFF8A2B);
            q.gradient(x + 1, y + 1, width - 2, tall - 2, 0xFF43291F, 0xFF2A1A18);
            q.end();
            ui.ember(x + 7, y + tall / 2 - 5, true);
            draw(ui, lines, x + 22, y + 6, 0xFFFFE3B0);
        });
    }

    private void text(Component text) {
        List<FormattedCharSequence> lines = lines(text, width);
        add(lines.size() * Ui.LINE, (ui, x, y) -> draw(ui, lines, x, y, Ui.BONE));
    }

    /** Its name, its keys at the right or under it, and what it does. */
    private void control(Piece.Control control) {
        Component name = Component.translatable(control.name());
        List<Component> keys = control.keys().stream().filter(GuideWords::isSet).map(GuideWords::keyName).toList();
        boolean set = keys.size() == control.keys().size();
        MutableComponent about = Component.translatable(control.how());
        if (!control.learnt()) {
            about.append(" ").append(GuideWords.words("screen.not_learnt").copy().withColor(0xA86A45));
        }
        if (!set) {
            about.append(" ").append(GuideWords.words("screen.set_a_key").copy().withColor(Ui.RED & 0xFFFFFF));
        }
        int inner = width - 10;
        written.append(name.getString()).append('\n');
        keys.forEach(key -> written.append(key.getString()).append('\n'));
        int keysWide = keys.stream().mapToInt(key -> Ui.keyWidth(font, key) + PLUS).sum() - PLUS;
        boolean under = set && font.width(name) + 8 + keysWide > inner;
        if (font.width(name) > inner || keysWide > inner) {
            tooWide.add(name.getString());
        }
        List<FormattedCharSequence> lines = lines(about, inner);
        int first = under ? 27 : 15;
        int tall = 4 + first + lines.size() * Ui.LINE + 2;
        add(tall, (ui, x, y) -> {
            Quads q = Quads.begin(ui.graphics);
            q.rect(x, y, width, tall, 0xFF372D33);
            q.gradient(x + 1, y + 1, width - 2, tall - 2, 0xFF1F1A20, 0xFF151217);
            q.end();
            ui.text(name, x + 5, y + 6, control.learnt() ? Ui.BONE : Ui.DIM);
            if (set) {
                int at = under ? x + 5 : x + width - 5 - keysWide;
                for (int i = 0; i < keys.size(); i++) {
                    if (i > 0) {
                        ui.text("+", at - PLUS + 2, y + (under ? 19 : 6), Ui.ASH);
                    }
                    at += ui.keycap(keys.get(i), at, y + (under ? 17 : 4), control.learnt()) + PLUS;
                }
            }
            draw(ui, lines, x + 5, y + 4 + first, control.learnt() ? Ui.ASH : Ui.DIM);
        });
    }

    private void cue(Sign sign, Component text) {
        List<FormattedCharSequence> lines = lines(text, width - ASIDE);
        int tall = Math.max(24, lines.size() * Ui.LINE);
        add(tall, (ui, x, y) -> {
            sign(ui, sign, x + 11, y + 12);
            draw(ui, lines, x + ASIDE, y + (tall - lines.size() * Ui.LINE) / 2 + 1, Ui.BONE);
        });
    }

    private void thing(Piece.Thing thing) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ours(thing.item())));
        List<FormattedCharSequence> lines = lines(GuideWords.words(thing.id(), thing.args()), width - ASIDE);
        int tall = Math.max(22, lines.size() * Ui.LINE);
        add(tall, (ui, x, y) -> {
            slot(ui, stack, x + 2, y + 1);
            draw(ui, lines, x + ASIDE, y + (tall - lines.size() * Ui.LINE) / 2 + 1, Ui.BONE);
        });
        recipes(thing.recipes());
    }

    private static ResourceLocation ours(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, name);
    }

    private static ResourceLocation texture(String name) {
        return ours("textures/" + name + ".png");
    }

    // ---- Recipes

    /** As many in a row as fit. One that a data pack has taken away is not shown. */
    private void recipes(List<String> names) {
        List<Shape> row = new ArrayList<>();
        int used = 0;
        for (String name : names) {
            Shape shape = shape(name);
            if (shape == null) {
                continue;
            }
            if (!row.isEmpty() && used + shape.width() > width - ASIDE) {
                recipeRow(List.copyOf(row));
                row.clear();
                used = 0;
            }
            row.add(shape);
            used += shape.width() + 12;
        }
        if (!row.isEmpty()) {
            recipeRow(List.copyOf(row));
        }
    }

    @Nullable
    private static Shape shape(String name) {
        Level level = Minecraft.getInstance().level;
        RecipeHolder<?> holder = level == null ? null : level.getRecipeManager().byKey(ours(name)).orElse(null);
        if (holder == null) {
            return null;
        }
        Recipe<?> recipe = holder.value();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        List<Ingredient> parts = recipe.getIngredients();
        if (recipe instanceof AbstractCookingRecipe) {
            return new Shape(1, parts, result, true);
        }
        return new Shape(recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : parts.size() > 4 ? 3 : parts.size() > 1 ? 2 : 1,
                parts, result, false);
    }

    private void recipeRow(List<Shape> shapes) {
        int tall = shapes.stream().mapToInt(Shape::height).max().orElse(0);
        for (Shape shape : shapes) {
            if (shape.width() > width - ASIDE) {
                tooWide.add(shape.result.getHoverName().getString());
            }
        }
        add(tall + 2, (ui, x, y) -> {
            int at = x + ASIDE;
            for (Shape shape : shapes) {
                recipe(ui, shape, at, y + (tall - shape.height()) / 2);
                at += shape.width() + 12;
            }
        });
    }

    private void recipe(Ui ui, Shape shape, int x, int y) {
        int turn = (int) (ui.time / TURN);
        int wide = shape.smelted ? 1 : shape.columns;
        for (int i = 0; i < shape.rows() * wide; i++) {
            ItemStack[] would = i < shape.parts.size() ? shape.parts.get(i).getItems() : new ItemStack[0];
            slot(ui, would.length == 0 ? ItemStack.EMPTY : would[turn % would.length], x + i % wide * SLOT, y + i / wide * SLOT);
        }
        int at = x + wide * SLOT;
        if (shape.smelted) {
            slot(ui, new ItemStack(Items.FURNACE), at, y);
            at += SLOT;
        }
        int middle = y + shape.height() / 2;
        Quads q = Quads.begin(ui.graphics);
        q.rect(at + 4, middle - 1, 6, 2, Ui.ASH);
        for (int i = 0; i < 4; i++) {
            q.rect(at + 10 + i, middle - 4 + i, 1, 8 - i * 2, Ui.ASH);
        }
        q.end();
        slot(ui, shape.result, at + ARROW, middle - SLOT / 2);
    }

    private void slot(Ui ui, ItemStack stack, int x, int y) {
        boolean over = ui.mouseIn(x, y, SLOT, SLOT);
        Quads q = Quads.begin(ui.graphics);
        q.rect(x, y, SLOT, SLOT, over ? 0xFF8A6A50 : 0xFF372D33);
        q.rect(x + 1, y + 1, SLOT - 2, SLOT - 2, 0xFF151217);
        q.end();
        if (!stack.isEmpty()) {
            ui.graphics.renderItem(stack, x + 1, y + 1);
            if (stack.getCount() > 1) {
                ui.graphics.renderItemDecorations(ui.font, stack, x + 1, y + 1);
            }
            if (over) {
                pointed = stack;
            }
        }
    }

    // ---- What is seen in a fight

    /** Around a point, in a square of 22. */
    private static void sign(Ui ui, Sign sign, int x, int y) {
        Quads q = Quads.begin(ui.graphics);
        q.rect(x - 11, y - 11, 22, 22, 0xFF372D33);
        q.rect(x - 10, y - 10, 20, 20, 0xFF151217);
        q.end();
        switch (sign) {
            case PLAIN -> ui.picture(texture("foe/threat_person"), x - 8, y - 8, 16, 16, 0, 16, 16, 16, 16, 0xFFE9C8);
            case STRONG -> ui.picture(texture("foe/strong"), x - 10, y - 10, 20, 20, 0, 32, 32, 32, 32, 0xFFFFFF);
            case UNSTOPPABLE -> ui.picture(texture("foe/unstoppable"), x - 10, y - 10, 20, 20, 0, 32, 32, 32, 32, 0xFFFFFF);
            case MAGIC -> ui.picture(texture("foe/magic"), x - 10, y - 10, 20, 20, 0, 64, 64, 64, 64, 0xFFFFFF);
            case BOW -> {
                ui.picture(texture("foe/threat_bow"), x - 8, y - 8, 16, 16, 0, 16, 16, 16, 16, 0xFFE9C8);
                ui.picture(texture("foe/glint"), x - 2, y - 9, 12, 12, 0, 16, 16, 16, 16, 0xFFFFFF);
            }
            case ARC -> ui.picture(texture("foe/threat_arc"), x - 10, y - 3, 20, 6, 0, 96, 28, 96, 28, 0xFF5A46);
            case STAMINA -> bar(ui, x, y, STAMINA);
            case ESSENCE -> bar(ui, x, y, ESSENCE);
            case STREAK -> {
                for (int i = -1; i <= 1; i++) {
                    ui.graphics.blitSprite(ours("hud/streak_full"), x - 4 + i * 6, y - 4, 9, 9);
                }
            }
            case TOMBSTONE -> ui.picture(MARKS, x - 6, y - 6, MARK, MARK, 0, MARK, MARK, 128, 128, 0xFFFFFF);
            case RIVAL -> ui.picture(MARKS, x - 6, y - 6, MARK, MARK, 2 * MARK, MARK, MARK, 128, 128, 0xFFFFFF);
            case EMBERS -> ui.picture(texture("block/ember_trap_heap_armed"), x - 8, y - 8, 16, 16, 0, 16, 16, 16, 128, 0xFFFFFF);
        }
    }

    private static void bar(Ui ui, int x, int y, int color) {
        Quads q = Quads.begin(ui.graphics);
        q.rect(x - 9, y - 3, 18, 5, 0xFF000000);
        q.rect(x - 8, y - 2, 16, 3, 0xFF3A3A3A);
        q.rect(x - 8, y - 2, 12, 3, color);
        q.end();
    }
}
