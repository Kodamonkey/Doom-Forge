package dev.doomforge.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.guide.core.Chapter;
import dev.doomforge.guide.core.NextStep;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.murk.Murk;
import dev.doomforge.path.PathModule;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.Hint;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.client.ClientProgress;
import dev.doomforge.progress.client.ForgeScreen;
import dev.doomforge.progress.client.ProgressKeys;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.sorcery.SorceryDamage;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.lwjgl.glfw.GLFW;

/** The quick guide in the screen of the forge: what it says to each player, and whether it can be read. */
final class GuideScenes {
    private static final int[][] WINDOWS = {{640, 480}, {854, 480}, {1600, 900}};

    private final Playtest t;
    private final ProgressScenes forge;
    /** What was left below the window in the picture before. */
    private int last;

    GuideScenes(Playtest t) {
        this.t = t;
        forge = new ProgressScenes(t);
    }

    List<Scene> all() {
        return Scene.tagged("historia", "c0", List.of(start(), middle(), light(), keys(), sizes("en_us"), sizes("es_es"), pages(),
                wide(), mouse(), keyboard(), newCombat().tags("c1"),
                combatOff(), guardOff().tags("c1"), dash(), critical(), keeps(), comeBack(), murkOff(), hint(), oldPlayer(),
                land(), noRuins(), ending()));
    }

    // ---- What the scenes share

    private ForgeScreen screen() {
        return forge.screen();
    }

    private String text() {
        return screen().guideText();
    }

    /** Words of the guide as they are read in the language of now, up to the first thing that the game fills in. */
    private static String words(String id) {
        return I18n.get("book.doomforge." + id, "\u0000", "\u0000", "\u0000", "\u0000").split("\u0000")[0];
    }

    private boolean says(String id) {
        return text().contains(words(id));
    }

    private void says(String what, String id) {
        t.check(what, says(id), text().lines().findFirst().orElse(""));
    }

    private void turnTo(Chapter chapter) {
        int[] at = screen().guidePlace(chapter);
        t.mc.screen.mouseClicked(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        t.mc.screen.mouseReleased(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        away();
    }

    /** The pointer out of the way of the pictures. */
    private void away() {
        t.point(1, t.mc.getWindow().getGuiScaledHeight() - 2.0);
    }

    /** With its key far from any forge, and its page chosen. */
    private Scene open(String name) {
        return new Scene(name).at(0, () -> t.tap(ProgressKeys.TREE)).at(3, () -> {
            forge.stroke(GLFW.GLFW_KEY_5);
            away();
        });
    }

    /** The world of the scenes is flat and was made without structures; here it says that it has them. */
    private void ruins(boolean on) {
        try {
            var field = WorldOptions.class.getDeclaredField("generateStructures");
            field.setAccessible(true);
            field.setBoolean(t.mc.getSingleplayerServer().getWorldData().worldGenOptions(), on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void progress(Consumer<PlayerProgress> change) {
        t.server(p -> {
            PlayerProgress progress = new PlayerProgress();
            change.accept(progress);
            p.setData(ProgressAttachments.PROGRESS, progress);
            ProgressAttachments.sync(p);
            return null;
        });
    }

    private void won(boolean finished) {
        t.server(p -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt("victories", finished ? 1 : 0);
            p.setData(DeepAttachments.DEEDS, DeepAttachments.read(tag));
            p.syncData(DeepAttachments.DEEDS);
            return null;
        });
    }

    private BlockPos fire() {
        return BlockPos.containing(t.x, t.y, t.z + 2);
    }

    private void light(boolean lit) {
        t.server(p -> p.serverLevel().setBlockAndUpdate(fire(),
                ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, lit)));
    }

    /** A picture of each chapter, as it opens and at its end. */
    private int chapters(Scene scene, int from, String name) {
        int at = from;
        for (Chapter chapter : Chapter.values()) {
            scene.at(at, () -> turnTo(chapter)).at(at + 3, () -> {
                t.check(name + chapter.id() + " fits", screen().guideFaults().isEmpty(), screen().guideFaults());
                t.shot(name + chapter.id());
            }).at(at + 5, () -> forge.stroke(GLFW.GLFW_KEY_END)).at(at + 8, () -> {
                t.check(name + chapter.id() + " can be read to its end", screen().guideBelow() == 0, screen().guideBelow());
                t.shot(name + chapter.id() + "-end");
            });
            at += 11;
        }
        return at;
    }

    // ---- What it says

    /** The first minute: nothing lit, nothing learnt. */
    private Scene start() {
        Scene scene = open("guide-start").at(-10, () -> {
            ruins(true);
            progress(p -> { });
        }).at(6, () -> {
            t.check("it opens on what comes next", screen().guideChapter() == Chapter.NEXT, screen().guideChapter());
            t.check("far from a forge", !screen().atForge(), "");
        }).at(14, () -> {
            says("first, a forge", "next.forge");
            t.check("in words with its key", text().contains(t.mc.options.keyUse.getTranslatedKeyMessage().getString()), "");
            t.check("nothing to spend yet", !says("next.unspent"), "");
        });
        int end = chapters(scene, 16, "");
        return scene.at(end, () -> turnTo(Chapter.CONTROLS)).at(end + 3, () -> {
            says("what is not learnt says so", "screen.not_learnt");
            t.check("no technique of light weapons", !says("controls.light"), "");
            t.check("nothing of the new combat", !says("new.roll") && !text().contains(I18n.get("book.doomforge.new.quick_1")), "");
        }).at(end + 4, this::end);
    }

    private void end() {
        ruins(false);
        forge.close();
    }

    /** At a forge, with one seal, two embers left and some abilities. */
    private Scene middle() {
        Scene scene = forge.atForge("guide-middle").at(-10, () -> {
            ruins(true);
            progress(p -> {
                p.addForge(GlobalPos.of(Level.OVERWORLD, fire()));
                p.state().award(EmberSource.FORGE);
                p.state().award(EmberSource.HEART);
                p.state().setKnown(List.of(Ability.DOUBLE_JUMP, Ability.BOLT));
                p.state().award(EmberSource.OREN);
                p.state().grant(Seal.OREN);
            });
        }).at(1, () -> {
            forge.stroke(GLFW.GLFW_KEY_5);
            away();
        }).at(10, () -> {
            t.check("at a forge", screen().atForge(), "");
            says("then, the guardians", "next.guardian");
            says("and how to travel", "next.travel");
            says("the embers left", "next.unspent");
            t.check("nobody is named that they have not met", Stream.of("Vhal", "Ysra", "Gorm").noneMatch(text()::contains), "");
        });
        int end = chapters(scene, 12, "");
        return scene.at(end, () -> {
            for (Chapter chapter : Chapter.values()) {
                turnTo(chapter);
            }
        }).at(end + 2, this::end);
    }

    /** Learning one technique brings all of them to the controls. */
    private Scene light() {
        return open("guide-light").at(-10, () -> t.knowOnly(Ability.DOUBLE_EDGE, Ability.WIND_BLADE)).at(5, () -> turnTo(Chapter.CONTROLS))
                .at(8, () -> {
                    says("now they are there", "controls.light");
                    t.check("by their names", text().contains(I18n.get("ability.doomforge.wind_blade"))
                            && text().contains(I18n.get("ability.doomforge.edge_storm")), "");
                    for (int i = 0; i < 18; i++) {
                        t.mc.screen.mouseScrolled(200, 100, 0, -1);
                    }
                }).shots(t, 11).at(13, forge::close);
    }

    /** The keys are those of the player: one changed, another with none. */
    private Scene keys() {
        InputConstants.Key[] before = new InputConstants.Key[2];
        return open("guide-keys").at(-10, () -> {
            before[0] = MobilityKeys.DASH.getKey();
            before[1] = SorceryKeys.BOLT.getKey();
            MobilityKeys.DASH.setKey(InputConstants.getKey("key.mouse.4"));
            SorceryKeys.BOLT.setKey(InputConstants.UNKNOWN);
            KeyMapping.resetMapping();
        }).at(5, () -> turnTo(Chapter.CONTROLS)).at(8, () -> {
            t.check("the changed one", text().contains(MobilityKeys.DASH.getTranslatedKeyMessage().getString())
                    && !text().contains("Left Control"), MobilityKeys.DASH.getTranslatedKeyMessage().getString());
            says("the one without a key says so", "screen.set_a_key");
            t.shot("changed");
        }).at(10, () -> {
            for (int i = 0; i < 14; i++) {
                t.mc.screen.mouseScrolled(200, 100, 0, -1);
            }
        }).at(13, () -> t.shot("without")).at(15, () -> turnTo(Chapter.FIGHT)).at(18, () -> {
            t.check("also inside the sentences", text().contains(MobilityKeys.DASH.getTranslatedKeyMessage().getString()), "");
            t.shot("sentence");
        }).at(20, () -> {
            MobilityKeys.DASH.setKey(before[0]);
            SorceryKeys.BOLT.setKey(before[1]);
            KeyMapping.resetMapping();
            forge.close();
        });
    }

    // ---- Whether it can be read

    /** Every chapter in the three windows, with everything it can say. */
    private Scene sizes(String language) {
        Scene scene = open("guide-sizes-" + language).at(-10, () -> {
            ruins(true);
            forge.language(language);
            progress(p -> {
                p.addForge(GlobalPos.of(Level.OVERWORLD, fire()));
                p.state().award(EmberSource.FORGE);
                p.state().setKnown(List.of(Ability.DOUBLE_EDGE));
            });
        });
        int at = 6;
        for (int[] window : WINDOWS) {
            scene.at(at, () -> t.mc.getWindow().setWindowed(window[0], window[1]));
            at = chapters(scene, at + 8, window[0] + "-");
        }
        return scene.at(at, () -> {
            forge.language("en_us");
            t.mc.getWindow().setWindowed(854, 480);
            end();
        }).at(at + 6, () -> { });
    }

    /** The longest language in the smallest window, read from top to bottom. */
    private Scene pages() {
        Scene scene = open("guide-pages").at(-10, () -> {
            ruins(true);
            forge.language("es_es");
            t.knowOnly(Ability.DOUBLE_EDGE, Ability.WIND_BLADE);
        }).at(5, () -> t.mc.getWindow().setWindowed(640, 480));
        int at = 12;
        for (Chapter chapter : List.of(Chapter.CONTROLS, Chapter.FIGHT, Chapter.MATERIALS, Chapter.MURK)) {
            scene.at(at, () -> turnTo(chapter));
            for (int i = 0; i < 8; i++) {
                String name = chapter.id() + "-" + i;
                scene.at(at + 3, () -> {
                    if (name.endsWith("-0") || screen().guideBelow() != last) { // Not the end over and over.
                        t.shot(name);
                    }
                    last = screen().guideBelow();
                }).at(at + 5, () -> forge.stroke(GLFW.GLFW_KEY_PAGE_DOWN));
                at += 4;
            }
            at += 3;
        }
        return scene.at(at, () -> {
            forge.language("en_us");
            t.mc.getWindow().setWindowed(854, 480);
            end();
        }).at(at + 6, () -> { });
    }

    /** The five names above in the smallest window, with a large number of embers, on the other pages too. */
    private Scene wide() {
        Scene scene = open("guide-tabs").at(-10, () -> {
            forge.language("es_es");
            forge.embers(12);
        }).at(5, () -> t.mc.getWindow().setWindowed(640, 480));
        for (int i = 0; i < 5; i++) {
            int key = GLFW.GLFW_KEY_1 + i;
            scene.at(12 + i * 6, () -> forge.stroke(key)).at(15 + i * 6, () -> {
                t.check("the guide only on its page", screen().guideChapter() != null == (key == GLFW.GLFW_KEY_5), screen().guideChapter());
                t.shot("page-" + (key - GLFW.GLFW_KEY_0));
            });
        }
        return scene.at(44, () -> {
            t.check("the names fit", screen().guideFaults().isEmpty(), screen().guideFaults());
            forge.language("en_us");
            t.mc.getWindow().setWindowed(854, 480);
            forge.close();
        }).at(50, () -> { });
    }

    private Scene mouse() {
        int[] below = new int[1];
        return new Scene("guide-mouse").at(0, () -> t.tap(ProgressKeys.TREE)).at(4, () -> {
            // The last of the names above.
            for (int x = 4; x < t.mc.getWindow().getGuiScaledWidth() && screen().guideChapter() == null; x += 8) {
                t.mc.screen.mouseClicked(x, 8, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            }
            t.check("a click on its name opens it", screen().guideChapter() == Chapter.NEXT, screen().guideChapter());
        }).at(7, () -> {
            turnTo(Chapter.MATERIALS);
            t.check("a click changes the chapter", screen().guideChapter() == Chapter.MATERIALS, screen().guideChapter());
        }).at(10, () -> {
            below[0] = screen().guideBelow();
            t.mc.screen.mouseScrolled(200, 100, 0, -1);
            t.check("the wheel goes down", below[0] > 0 && screen().guideBelow() < below[0], below[0] + " " + screen().guideBelow());
            t.mc.screen.mouseScrolled(200, 100, 0, 1);
            t.check("and up again", screen().guideBelow() == below[0], screen().guideBelow());
            for (int i = 0; i < 9; i++) {
                t.mc.screen.mouseScrolled(200, 100, 0, -1);
            }
        }).at(12, () -> {
            // Over the first recipe in sight, whatever it is: the bar below says its name.
            t.point(t.mc.getWindow().getGuiScaledWidth() / 2.0 - 20, 120);
        }).at(15, () -> t.shot("recipe")).at(17, () -> {
            int right = (t.mc.getWindow().getGuiScaledWidth() + Math.min(t.mc.getWindow().getGuiScaledWidth() - 10, 480)) / 2 - 8;
            t.mc.screen.mouseClicked(right, 200, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            t.mc.screen.mouseDragged(right, 400, GLFW.GLFW_MOUSE_BUTTON_LEFT, 0, 200);
            t.mc.screen.mouseReleased(right, 400, GLFW.GLFW_MOUSE_BUTTON_LEFT);
            t.check("the bar is dragged to the end", screen().guideBelow() == 0, screen().guideBelow());
        }).at(20, () -> t.shot("dragged")).at(22, () -> forge.stroke(GLFW.GLFW_KEY_ESCAPE)).at(24, () -> t.tap(ProgressKeys.TREE)).at(28, () -> {
            t.check("K still opens on the tree", screen().guideChapter() == null, screen().guideChapter());
            forge.stroke(GLFW.GLFW_KEY_5);
            t.check("and the guide where it was left", screen().guideChapter() == Chapter.MATERIALS, screen().guideChapter());
            forge.close();
        });
    }

    private Scene keyboard() {
        int[] below = new int[1];
        return open("guide-keyboard").at(6, () -> {
            for (Chapter chapter : Chapter.values()) {
                t.check("the arrows go through the chapters", screen().guideChapter() == chapter, screen().guideChapter());
                forge.stroke(GLFW.GLFW_KEY_DOWN);
            }
            t.check("and stop at the last", screen().guideChapter() == Chapter.MURK, screen().guideChapter());
            forge.stroke(GLFW.GLFW_KEY_UP);
        }).at(9, () -> {
            below[0] = screen().guideBelow();
            forge.stroke(GLFW.GLFW_KEY_S);
            t.check("S goes down", below[0] > 0 && screen().guideBelow() < below[0], screen().guideBelow());
            forge.stroke(GLFW.GLFW_KEY_W);
            t.check("W goes up", screen().guideBelow() == below[0], screen().guideBelow());
            for (int i = 0; i < 20; i++) {
                forge.stroke(GLFW.GLFW_KEY_PAGE_DOWN);
            }
            t.check("page down reaches the end", screen().guideBelow() == 0, screen().guideBelow());
            forge.stroke(GLFW.GLFW_KEY_HOME);
            t.check("home goes back", screen().guideBelow() == below[0], screen().guideBelow());
            forge.stroke(GLFW.GLFW_KEY_TAB);
            t.check("tab goes on to the first page", screen().guideChapter() == null, "");
            forge.stroke(GLFW.GLFW_KEY_5);
            forge.stroke(GLFW.GLFW_KEY_K);
        }).at(11, () -> t.check("K closes it", t.mc.screen == null, t.mc.screen));
    }

    // ---- What depends on the world

    private Scene newCombat() {
        return open("guide-new-combat").at(-10, () -> {
            ArenaSettings.newCore(true);
            t.knowOnly(Ability.BOLT);
        }).at(5, () -> turnTo(Chapter.CONTROLS)).at(8, () -> {
            says("the roll", "new.roll");
            t.check("and its key", text().contains(t.mc.options.keyShift.getTranslatedKeyMessage().getString()), "");
            says("the quick spells", "new.quick_1");
        }).shots(t, 9).at(11, () -> forge.stroke(GLFW.GLFW_KEY_END)).shots(t, 14).at(16, () -> turnTo(Chapter.FIGHT)).at(19, () -> {
            says("the beat", "new.fight.beat");
            forge.stroke(GLFW.GLFW_KEY_PAGE_DOWN);
        }).shots(t, 22).at(24, () -> forge.stroke(GLFW.GLFW_KEY_PAGE_DOWN)).shots(t, 26)
                .at(28, () -> forge.stroke(GLFW.GLFW_KEY_END)).shots(t, 30).at(32, () -> {
            ArenaSettings.newCore(false);
            forge.close();
        });
    }

    /** What must not be read in the pages that teach to fight. */
    private int neverSays(Scene scene, int from, String... names) {
        int at = from;
        for (Chapter chapter : List.of(Chapter.CONTROLS, Chapter.FIGHT, Chapter.ABILITIES)) {
            scene.at(at, () -> turnTo(chapter)).at(at + 3, () -> {
                for (String name : names) {
                    t.check(chapter.id() + " does not say: " + name, !text().isEmpty() && !text().contains(name), "");
                }
            });
            at += 4;
        }
        return at;
    }

    private Scene combatOff() {
        Scene scene = open("guide-combat-off").at(-10, () -> {
            ArenaSettings.combat(false);
            t.knowOnly(Ability.values());
        }).at(5, () -> turnTo(Chapter.FIGHT)).at(8, () -> {
            says("the dash is still there", "fight.dash");
            t.check("the chain is not", !says("fight.chain"), "");
            says("the monsters strike without warning", "fight.warned.few");
        }).shots(t, 9).at(11, () -> forge.stroke(GLFW.GLFW_KEY_END)).at(13, () -> t.shot("end"))
                .at(15, () -> turnTo(Chapter.CONTROLS)).at(17, () -> {
            for (int i = 0; i < 9; i++) {
                t.mc.screen.mouseScrolled(200, 100, 0, -1);
            }
        }).at(19, () -> t.shot("controls"));
        int end = neverSays(scene, 21, "Guard", "parry", "critical", "Plunge", "Wind Blade");
        return scene.at(end, () -> {
            ArenaSettings.combat(true);
            forge.close();
        });
    }

    private Scene guardOff() {
        Scene scene = open("guide-guard-off").at(-10, () -> {
            ArenaSettings.guard(false);
            ArenaSettings.newCore(true);
            t.knowOnly(Ability.values());
        }).at(5, () -> turnTo(Chapter.FIGHT)).at(8, () -> {
            says("the chain is still there", "fight.chain");
            says("and how else to open an enemy", "new.fight.open.no_guard");
            says("the monsters do warn", "fight.warned");
        }).shots(t, 9).at(11, () -> forge.stroke(GLFW.GLFW_KEY_END)).at(13, () -> t.shot("end"));
        int end = neverSays(scene, 15, "Guard", "parry", "Parry", "Wind Blade");
        return scene.at(end, () -> {
            ArenaSettings.guard(true);
            ArenaSettings.newCore(false);
            forge.close();
        });
    }

    /** What it says of the moment in which a dash begins. */
    private Scene dash() {
        return new Scene("guide-dash-is-true").at(0, () -> t.tap(MobilityKeys.DASH)).at(2, () -> {
            var foe = t.spawn(EntityType.HUSK, 6, 0, false);
            hurts("no blow", false, p -> p.damageSources().mobAttack(foe));
            hurts("no arrow", false, p -> p.damageSources().arrow(new Arrow(p.level(), foe, new ItemStack(Items.ARROW), null), foe));
            hurts("nor the magic warned of in violet", false, p -> SorceryDamage.arcane(p.level(), foe));
            hurts("a potion or the fangs of an evoker, yes", true, p -> p.damageSources().indirectMagic(foe, foe));
            hurts("an explosion, yes", true, p -> p.damageSources().explosion(foe, foe));
        });
    }

    private void hurts(String what, boolean expected, Function<ServerPlayer, DamageSource> blow) {
        boolean hurt = t.server(p -> {
            p.invulnerableTime = 0;
            return p.hurt(blow.apply(p), 1);
        });
        t.check(what, hurt == expected, hurt);
    }

    /** The number is that of a sword, and grows for whoever has learnt it. */
    private Scene critical() {
        return open("guide-critical").at(-10, () -> t.knowOnly()).at(5, () -> turnTo(Chapter.FIGHT)).at(8, () -> {
            t.check("twice", text().contains(criticalOf("2")), "");
            t.knowOnly(Ability.DEEP_FINISH);
        }).until(9, "three times with the deep finish", 60, () -> text().contains(criticalOf("3")))
                .at(9, () -> forge.stroke(GLFW.GLFW_KEY_PAGE_DOWN)).shots(t, 12).at(14, forge::close);
    }

    private String criticalOf(String times) {
        return I18n.get("book.doomforge.fight.critical", "3", t.mc.options.keyAttack.getTranslatedKeyMessage().getString(), times);
    }

    private void keepInventory(boolean on) {
        t.server(p -> {
            p.server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(on, p.server);
            return null;
        });
    }

    /** Only the server knows that nothing is lost there, and the page learns it while it is open. */
    private Scene keeps() {
        return open("guide-keep-inventory").at(5, () -> turnTo(Chapter.MURK)).at(8, () -> {
            says("a tombstone", "death.tombstone");
            says("and where, after a guardian", "death.guardian");
            keepInventory(true);
        }).until(9, "nothing is lost here", 140, () -> says("death.nothing")).at(10, () -> {
            t.check("so no tombstone", !says("death.tombstone") && !says("death.guardian") && !says("death.map"), "");
            forge.stroke(GLFW.GLFW_KEY_END);
        }).at(12, () -> t.shot("kept")).at(14, () -> {
            keepInventory(false);
            forge.close();
        });
    }

    /** Where whoever dies would appear now, or null for the start of the world. */
    private Vec3 back() {
        return t.server(p -> {
            var to = p.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
            return to.missingRespawnBlock() || p.getRespawnPosition() == null ? null : to.pos();
        });
    }

    /** What it says of where they come back, in the order in which it says it. */
    private Scene comeBack() {
        BlockPos[] bed = new BlockPos[1];
        return open("guide-come-back").at(-10, () -> {
            light(true);
            t.server(p -> Forges.rest(p, fire()));
            Vec3 at = back();
            t.check("at the forge where they rested", at != null && at.distanceTo(Vec3.atBottomCenterOf(fire())) < 3, at);
            light(false);
            t.check("not if it has gone out", back() == null, back());
            light(true);
            bed[0] = fire().offset(-6, 0, -2);
            t.server(p -> {
                BlockState half = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST);
                p.serverLevel().setBlockAndUpdate(bed[0], half.setValue(BedBlock.PART, BedPart.HEAD));
                p.serverLevel().setBlockAndUpdate(bed[0].east(), half.setValue(BedBlock.PART, BedPart.FOOT));
                Vec3 before = p.position();
                p.setPos(Vec3.atBottomCenterOf(bed[0].south()));
                p.startSleepInBed(bed[0]);
                if (p.isSleeping()) {
                    p.stopSleepInBed(true, true);
                }
                p.setPos(before);
                return null;
            });
            at = back();
            t.check("at the bed, once they have used one", at != null && at.distanceTo(Vec3.atBottomCenterOf(bed[0])) < 3, at);
        }).at(5, () -> turnTo(Chapter.MURK)).at(8, () -> {
            says("so it says", "death.back");
            forge.stroke(GLFW.GLFW_KEY_END);
        }).at(11, () -> t.shot("back")).at(13, () -> {
            t.server(p -> {
                p.serverLevel().removeBlock(bed[0], false);
                p.serverLevel().removeBlock(bed[0].east(), false);
                p.serverLevel().removeBlock(fire(), false);
                p.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
                return null;
            });
            forge.close();
        });
    }

    /** After the ending, in a world without fog: nobody is sent to look for a heart. */
    private Scene murkOff() {
        return open("guide-murk-off").at(-10, () -> {
            ArenaSettings.murk(false);
            ruins(true);
            light(true);
            progress(p -> {
                p.addForge(GlobalPos.of(Level.OVERWORLD, fire()));
                for (Seal seal : Seal.values()) {
                    p.state().grant(seal);
                }
            });
            won(true);
            agree(NextStep.ECHO, List.of("echo"));
        }).until(10, "the way down again", 100, () -> says("next.echo")).at(11, () -> {
            says("and how to travel", "next.travel");
            t.check("no hearts", !says("next.heart"), "");
            t.shot("echo");
        }).at(13, () -> turnTo(Chapter.MURK)).at(16, () -> {
            says("there is no Murk", "murk.none");
            t.shot("none");
        }).at(18, () -> {
            ArenaSettings.murk(true);
            t.server(p -> p.serverLevel().removeBlock(fire(), false));
            won(false);
            end();
        });
    }

    // ---- The hint

    private boolean told() {
        return t.server(p -> PlayerPath.of(p).told().contains(Hint.GUIDE));
    }

    /** Somebody who has just arrived. */
    private Scene hint() {
        return new Scene("guide-hint").at(-10, () -> {
            t.pitch = 0;
            t.server(p -> p.removeData(PlayerPath.DATA));
        }).until(1, "they are told", 100, this::told).shots(t, 20).at(22, () -> {
            ClientProgress.clear();
            t.check("only that", t.server(p -> PlayerPath.of(p).told().equals(java.util.Set.of(Hint.GUIDE))), "");
        }).at(60, () -> t.shot("not-again"));
    }

    /** Somebody who was playing long before there was a guide. */
    private Scene oldPlayer() {
        return new Scene("guide-old-player").at(-10, () -> {
            t.pitch = 0;
            t.server(p -> {
                p.removeData(PlayerPath.DATA);
                ProgressAttachments.of(p).state().award(EmberSource.FORGE);
                PathModule.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
                return null;
            });
        }).until(1, "they are told too", 100, this::told).shots(t, 20).at(22, () -> t.check("and nothing else is left to tell, but how the forms come out",
                t.server(p -> PlayerPath.of(p).told().equals(EnumSet.complementOf(EnumSet.of(Hint.FORMS)))), ""));
    }

    // ---- The same rule as the ember

    /** What the ember says and what the guide says, for the same player at the same moment. */
    private void agree(NextStep expected, List<String> ember) {
        String said = t.server(p -> Progress.guide().next(p).text().getContents() instanceof TranslatableContents words ? words.getKey() : "");
        NextStep step = t.server((ServerPlayer p) -> Progress.guide().step(p));
        t.check("the ember and the guide agree: " + expected, step == expected
                && ember.stream().anyMatch(e -> said.equals("guide.doomforge." + e)), step + " " + said);
    }

    /** In a real landscape, from the first minute to after the ending. */
    private Scene land() {
        return new Scene("guide-land").inTerrain().at(-10, () -> {
            progress(p -> { });
            agree(NextStep.FORGE, List.of("forge"));
        }).at(0, () -> {
            light(true);
            progress(p -> p.addForge(GlobalPos.of(Level.OVERWORLD, fire())));
            agree(NextStep.GUARDIAN, List.of("bastion", "tower", "foundry"));
        }).at(2, () -> {
            progress(p -> {
                p.addForge(GlobalPos.of(Level.OVERWORLD, fire()));
                p.state().setKnown(List.of());
                for (Seal seal : Seal.values()) {
                    p.state().grant(seal);
                }
            });
            agree(NextStep.DOOR, List.of("door"));
        }).at(4, () -> {
            won(true);
            // With no heart within reach the ember goes on to the echo; only the search can tell.
            agree(NextStep.HEART, List.of("heart", "echo"));
        }).at(6, () -> t.tap(ProgressKeys.TREE)).at(9, () -> forge.stroke(GLFW.GLFW_KEY_5))
                // While the land loads there are many ticks to a frame, and nothing is written before it is drawn.
                .until(16, "and so does the screen", 200, () -> says("next.heart")).at(16, () -> t.shot("heart")).at(18, () -> {
            light(false);
            agree(NextStep.FORGE, List.of("forge"));
        }).until(20, "the screen follows when the forge goes out", 100, () -> says("next.forge_again")).at(21, () -> t.shot("gone-out")).at(23, () -> {
            t.server(p -> p.serverLevel().removeBlock(fire(), false));
            won(false);
            forge.close();
        });
    }

    private Scene noRuins() {
        return open("guide-no-ruins").at(-10, () -> progress(p -> { })).at(14, () -> {
            says("nobody is sent to look for what is not there", "next.no_ruins");
            agree(NextStep.NO_RUINS, List.of("no_structures"));
            t.shot("no-ruins");
        }).at(16, () -> forge.close());
    }

    /** The door, and what is left after it. The last scene: the Murk stays golden. */
    private Scene ending() {
        return open("guide-ending").at(-10, () -> {
            ruins(true);
            light(true);
            progress(p -> {
                p.addForge(GlobalPos.of(Level.OVERWORLD, fire()));
                p.state().award(EmberSource.OREN);
                for (Seal seal : Seal.values()) {
                    p.state().grant(seal);
                }
            });
        }).at(14, () -> {
            says("the way down", "next.door");
            t.check("without saying who waits", !text().contains("Vhal"), "");
            t.shot("door");
        }).at(16, () -> turnTo(Chapter.ABILITIES)).at(19, () -> t.check("nor that he gives anything", !says("abilities.last"), ""))
                .at(20, () -> {
                    won(true);
                    t.server(p -> {
                        Murk.turnGolden(p.server);
                        return null;
                    });
                    turnTo(Chapter.NEXT);
                }).until(21, "the hearts that are left", 100, () -> says("next.heart")).at(22, () -> t.shot("hearts"))
                .at(24, () -> forge.change(p -> {
                    for (int i = 0; i < EmberSource.HEART.times(); i++) {
                        p.state().award(EmberSource.HEART);
                    }
                })).until(25, "and then the way down again", 140, () -> says("next.echo")).at(26, () -> t.shot("echo"))
                .at(28, () -> turnTo(Chapter.MURK)).at(31, () -> {
                    says("the Murk harms nobody", "murk.golden");
                    says("and what a heart is", "murk.heart.golden");
                    t.shot("golden");
                }).at(33, () -> turnTo(Chapter.ABILITIES)).at(36, () -> {
                    says("what the ending gave", "abilities.last");
                    t.shot("abilities");
                }).at(38, () -> {
                    t.server(p -> p.serverLevel().removeBlock(fire(), false));
                    won(false);
                    end();
                });
    }
}
