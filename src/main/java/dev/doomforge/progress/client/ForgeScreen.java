package dev.doomforge.progress.client;

import dev.doomforge.config.LessonConfig;
import dev.doomforge.guide.core.Chapter;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.net.ForgeRequestPayload;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The forge seen from inside: the tree, tempering, travelling, the way down, the quick guide and the lessons. Opened at a lit
 * forge, everything works; opened with its key anywhere else, everything can be looked at.
 *
 * <p>It is drawn on whole pixels at its own zoom, so that on a large screen with a small interface it does not end
 * up as a stamp in a corner. The smallest room it is made for is Minecraft's own minimum, 320 by 240.
 */
public final class ForgeScreen extends Screen {
    private static final int ROOMY_WIDTH = 560;
    private static final int ROOMY_HEIGHT = 320;
    private static final int HEADER = 24;
    private static final int FOOTER = 22;
    private static final int COMPLAINT_TICKS = 70;
    private static final int EMBERS = 110;

    private enum Page {
        TREE, TEMPER, TRAVEL, DESCEND, GUIDE,
        /** Only where there are any. */
        LESSONS
    }

    private final Ui ui = new Ui();
    /** Null when it was opened far from a forge, or once the player has moved away from it. */
    @Nullable
    private BlockPos forge;
    private final TreeTab tree;
    private final GuideTab guide;
    private final List<ForgeTab> tabs;
    private final List<Page> pages;
    private Page page = Page.TREE;
    private int ticks;
    @Nullable
    private Component complaint;
    private int complaintLeft;

    public ForgeScreen(@Nullable BlockPos forge) {
        super(Component.translatable("screen.doomforge.title"));
        this.forge = forge;
        // After the forge: they ask for it as they are made.
        tree = new TreeTab(this);
        guide = new GuideTab(this);
        tabs = List.of(tree, new TemperTab(this), new TravelTab(this), new DescendTab(this), guide, new LessonsTab(this));
        pages = LessonConfig.open() ? List.of(Page.values()) : List.of(Page.TREE, Page.TEMPER, Page.TRAVEL, Page.DESCEND, Page.GUIDE);
        Notices.dropPlaces();
    }

    /** Whether something can be done here, and not only looked at. */
    public boolean atForge() {
        return forge != null;
    }

    @Nullable
    BlockPos forge() {
        return forge;
    }

    Ui ui() {
        return ui;
    }

    GuideTab guide() {
        return guide;
    }

    @Override
    protected void init() {
        ui.zoom = Math.max(1, Math.min(width / ROOMY_WIDTH, height / ROOMY_HEIGHT));
        ui.width = width / ui.zoom;
        ui.height = height / ui.zoom;
        ui.font = font;
        tree.fit(ui.width, ui.height - HEADER - FOOTER);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        ticks++;
        if (forge != null && !stillAt(forge)) {
            forge = null;
        }
        if (complaintLeft > 0) {
            complaintLeft--;
        }
        current().tick();
    }

    private boolean stillAt(BlockPos pos) {
        return minecraft.player.canInteractWithBlock(pos, 4) && ForgeBlock.isLit(minecraft.level.getBlockState(pos));
    }

    private ForgeTab current() {
        return tabs.get(page.ordinal());
    }

    void ask(Action action, int arg, Optional<GlobalPos> target) {
        PacketDistributor.sendToServer(new ForgeRequestPayload(action, forge == null ? BlockPos.ZERO : forge, arg, target));
    }

    /** Says why something could not be done, over the footer. */
    void complain(Component why) {
        complaint = why;
        complaintLeft = COMPLAINT_TICKS;
        current().release();
    }

    /** That reason has been read: something else is asked for. */
    void hush() {
        complaintLeft = 0;
    }

    static void sound(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /** Where a node of the tree is on the window, in the units of Minecraft's interface. For the playtest. */
    public int[] place(Ability ability) {
        return tree.place(ability);
    }

    /** What is pressed for it, as this player has it set; empty if it works by itself. */
    public static List<Component> keys(Ability ability) {
        return TreeTab.keys(ability);
    }

    // The guide, for the playtest too.

    /** The chapter in sight, or null on another page. */
    @Nullable
    public Chapter guideChapter() {
        return page == Page.GUIDE ? guide.chapter() : null;
    }

    public String guideText() {
        return guide.written();
    }

    /** What is cut or does not fit, on the guide or in the names of the pages. */
    public List<String> guideFaults() {
        List<String> faults = guide.tooWide(ui);
        int x = 4;
        for (Page p : pages) {
            x += tabWidth(p);
        }
        if (x > ui.width - 30 - font.width(Integer.toString(progress().state().embers()))) {
            faults.add("the names of the pages");
        }
        return faults;
    }

    /** Pixels of the page still below the window. */
    public int guideBelow() {
        return guide.below();
    }

    /** Where a chapter is on the list, in the units of Minecraft's interface. */
    public int[] guidePlace(Chapter chapter) {
        int[] at = guide.place(chapter);
        return new int[] {at[0] * ui.zoom, at[1] * ui.zoom};
    }

    // ---- Drawing

    /** Its own, opaque: the world would only distract, and its blur costs. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float partial = minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        ui.graphics = graphics;
        ui.mouseX = mouseX / ui.zoom;
        ui.mouseY = mouseY / ui.zoom;
        ui.partial = partial;
        ui.time = ticks + partial;
        graphics.pose().pushPose();
        graphics.pose().scale(ui.zoom, ui.zoom, 1);
        renderRoom();
        int bottom = ui.height - FOOTER;
        ui.clip(0, HEADER, ui.width, bottom);
        current().render(ui, HEADER, bottom);
        ui.unclip();
        renderHeader();
        renderFooter(bottom);
        if (page == Page.TREE) {
            Notices.renderSmall(ui, HEADER + 3);
        }
        graphics.pose().popPose();
    }

    private void renderRoom() {
        int shiftX = page == Page.TREE ? -tree.panX() / 2 : 0;
        int shiftY = page == Page.TREE ? -tree.panY() / 2 : 0;
        ui.wall(0, 0, ui.width, ui.height, shiftX, shiftY);
        ui.glow(ui.width / 2, ui.height, (int) (ui.width * 1.3), 0x9C2E10, 0.42F + 0.05F * ui.pulse(90));
        Quads dark = Quads.begin(ui.graphics);
        dark.gradient(0, 0, ui.width, ui.height * 0.55F, 0xD0050407, 0x00050407);
        dark.end();
        renderEmbers();
    }

    /** Embers rising: each one is a sum of the time, so there is nothing to keep or to move. */
    private void renderEmbers() {
        Quads q = Quads.beginGlowing(ui.graphics);
        int tall = ui.height + 20;
        for (int i = 0; i < EMBERS; i++) {
            float seed = Ui.scatter(i);
            float other = Ui.scatter(i + 500);
            float up = Mth.frac(other + ui.time * (0.0022F + seed * 0.0035F));
            float x = Ui.scatter(i + 900) * ui.width + Mth.sin(ui.time * 0.03F + i) * (4 + 9 * up);
            float glow = (1 - up * up) * (0.65F + 0.35F * Mth.sin(ui.time * 0.21F + i * 2.4F));
            int size = i % 3 == 0 ? 2 : 1;
            q.rect((int) x, (int) (ui.height + 6 - up * tall), size, size,
                    Ui.withAlpha(i % 3 == 0 ? 0xFFFFC45A : 0xFFFF6A22, glow));
        }
        q.end();
    }

    private void renderHeader() {
        Quads q = Quads.begin(ui.graphics);
        q.gradient(0, 0, ui.width, HEADER - 1, 0xF20E0B10, 0xF21A1519);
        q.rect(0, HEADER - 1, ui.width, 1, 0xFF4A3A36);
        q.end();
        int x = 4;
        for (Page p : pages) {
            Component name = tabName(p);
            int w = tabWidth(p);
            boolean open = p == page;
            boolean over = ui.mouseIn(x, 0, w, HEADER);
            if (open) {
                Quads light = Quads.begin(ui.graphics);
                light.gradient(x, 0, w, HEADER - 1, 0x00FF7A2A, 0x50FF7A2A);
                light.rect(x + 3, HEADER - 2, w - 6, 2, 0xFFFF9A3C);
                light.end();
            }
            boolean calls = p == Page.LESSONS && !open && LessonsTab.anyWaits();
            if (calls) {
                ui.glow(x + w / 2, 11, w, 0xFF7A2A, 0.25F + 0.25F * ui.pulse(30));
            }
            ui.centred(name, x + w / 2, 8, open ? 0xFFFFE3B0 : over ? Ui.BONE : calls ? Ui.ORANGE : Ui.ASH);
            x += w;
        }
        String count = Integer.toString(progress().state().embers());
        int left = ui.width - 8 - ui.font.width(count);
        ui.text(count, left, 8, Ui.GOLD);
        ui.glow(left - 8, 11, 26, 0xFF7A2A, 0.35F + 0.2F * ui.pulse(40));
        ui.ember(left - 13, 7, progress().state().embers() > 0);
    }

    private static Component tabName(Page page) {
        return Component.translatable("screen.doomforge.tab." + page.name().toLowerCase(Locale.ROOT));
    }

    private int tabWidth(Page page) {
        return font.width(tabName(page)) + (ui.width >= 400 ? 22 : pages.contains(Page.LESSONS) ? 9 : 14);
    }

    private void renderFooter(int y) {
        Quads q = Quads.begin(ui.graphics);
        q.gradient(0, y, ui.width, FOOTER, 0xF21A1519, 0xF20E0B10);
        q.rect(0, y, ui.width, 1, 0xFF4A3A36);
        q.end();
        boolean refused = complaint != null && complaintLeft > 0;
        ForgeTab.Room room = current().renderButtons(ui, new ForgeTab.Room(6, ui.width - 6), y + 3);
        // Over the bar it covers what is there, so only what does not fit in it goes there.
        boolean inside = refused && font.split(complaint, Math.max(1, room.width() - 16)).size() <= 2;
        if (!inside) {
            current().renderFooter(ui, room.left(), room.right(), y + 3);
        }
        if (refused) {
            float alpha = Math.min(1, (complaintLeft - ui.partial) / 10F);
            int middle = inside ? room.middle() : ui.width / 2;
            int w = Math.min(inside ? room.width() : ui.width - 20, font.width(complaint) + 20);
            int lines = font.split(complaint, w - 16).size();
            // In the bar two lines fit exactly.
            int air = inside && lines > 1 ? 1 : 4;
            int h = lines * Ui.LINE + air * 2;
            int top = inside ? ui.height - h - Math.max(0, FOOTER - h) / 2 : y - h - 4;
            if (alpha > 0.05F) {
                ui.graphics.pose().pushPose();
                ui.graphics.pose().translate(0, 0, 300);
                Quads box = Quads.begin(ui.graphics);
                box.rect(middle - w / 2F, top, w, h, Ui.withAlpha(0xFFB23A1E, alpha));
                box.rect(middle - w / 2F + 1, top + 1, w - 2, h - 2, Ui.withAlpha(0xFF1C1014, alpha * 0.96F));
                box.end();
                ui.centredParagraph(complaint, middle, top + air + 1, w - 16, Ui.withAlpha(0xFFFFB49A, alpha));
                ui.graphics.pose().popPose();
            }
        }
    }

    private PlayerProgress progress() {
        return ProgressAttachments.of(minecraft.player);
    }

    // ---- Mouse and keys

    private void readMouse(double x, double y) {
        ui.mouseX = (int) (x / ui.zoom);
        ui.mouseY = (int) (y / ui.zoom);
    }

    private void turnTo(Page to) {
        if (to != page) {
            current().release();
            page = to;
            complaintLeft = 0;
            sound(SoundEvents.BOOK_PAGE_TURN, 0.8F, 0.6F);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        readMouse(mouseX, mouseY);
        if (ui.mouseY < HEADER) {
            int x = 4;
            for (Page p : pages) {
                int w = tabWidth(p);
                if (ui.mouseIn(x, 0, w, HEADER)) {
                    turnTo(p);
                }
                x += w;
            }
            return true;
        }
        current().mouseClicked(ui);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            current().release();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        readMouse(mouseX, mouseY);
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            current().mouseDragged(dragX / ui.zoom, dragY / ui.zoom);
        }
        return true;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        readMouse(mouseX, mouseY);
        current().mouseMoved();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        current().mouseScrolled(scrollY);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        // Before the arrows, which Minecraft would use to go from button to button.
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + pages.size()) {
            turnTo(pages.get(key - GLFW.GLFW_KEY_1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            turnTo(pages.get(Math.floorMod(pages.indexOf(page) + (hasShiftDown() ? -1 : 1), pages.size())));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || ProgressKeys.TREE.matches(key, scanCode)
                || minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return current().keyPressed(key);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        current().release();
        return true;
    }

    /** For the title that the narrator reads. */
    @Override
    public Component getNarrationMessage() {
        return forge == null ? title : Component.empty().append(title).append(". ").append(Forges.name(forge));
    }
}
