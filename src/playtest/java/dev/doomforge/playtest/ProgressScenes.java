package dev.doomforge.playtest;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.gear.GearItems;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.progress.DeepGate;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.Forges;
import dev.doomforge.progress.GuideTargets;
import dev.doomforge.progress.Keepsakes;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.Tempers;
import dev.doomforge.progress.client.ForgeScreen;
import dev.doomforge.progress.client.ProgressKeys;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.ForgeRequestPayload;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import dev.doomforge.sorcery.server.ServerSorcery;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** The tree, the forges, the flask and tempering. */
final class ProgressScenes {
    /** From two blocks away, the pitch that looks at the middle of a forge. */
    private static final float AT_FORGE = 32;

    private final Playtest t;
    private Husk enemy;
    private float before;
    private Vec3 from;
    private boolean descended;

    ProgressScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("poder", "c0", List.of(start(), light(), smoke(), glow(), buy(), keys(), melt(), sizes(), spanish(), look(), creative(),
                flask(), flaskCut(), flaskEmpty(), temper(), temperName(), travel().tags("mundo"), travelTab().tags("mundo"),
                chased().tags("mundo"), descend().tags("mundo"),
                death(), destroyed().tags("mundo"), spawns().tags("mundo"), forgotten().tags("mundo"), spells(), farnessTaken(),
                maximums(), guide().tags("mundo"), guideNothing().tags("mundo"), off()));
    }

    // ---- What the scenes share

    private BlockPos forge() {
        return BlockPos.containing(t.x, t.y, t.z + 2);
    }

    private void put(BlockPos pos, boolean lit) {
        t.server(p -> p.serverLevel().setBlockAndUpdate(pos,
                ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, lit)));
    }

    void change(Consumer<PlayerProgress> change) {
        t.server(p -> {
            change.accept(ProgressAttachments.of(p));
            ProgressAttachments.sync(p);
            return null;
        });
    }

    /** Embers as if from so many forges and hearts. */
    void embers(int count) {
        change(progress -> {
            for (int i = 0; i < count; i++) {
                progress.state().award(i < 6 ? EmberSource.FORGE : EmberSource.HEART);
            }
        });
    }

    /** As the player has it on the server. */
    boolean knows(Ability ability) {
        return t.server(p -> ProgressAttachments.of(p).state().knows(ability));
    }

    int embersLeft() {
        return t.server(p -> ProgressAttachments.of(p).state().embers());
    }

    private void use() {
        t.tap(t.mc.options.keyUse);
    }

    /** A lit forge in front, its screen open on the last tick of the wait. */
    Scene atForge(String name) {
        return new Scene(name).at(-11, () -> {
            put(forge(), true);
            // One they already know, or the screen would wait.
            change(p -> p.addForge(GlobalPos.of(t.mc.level.dimension(), forge())));
            t.pitch = AT_FORGE;
        }).at(-4, this::use);
    }

    ForgeScreen screen() {
        return (ForgeScreen) t.mc.screen;
    }

    void hold(int key) {
        t.mc.screen.keyPressed(key, 0, 0);
    }

    void letGo(int key) {
        if (t.mc.screen != null) { // The key may have closed it.
            t.mc.screen.keyReleased(key, 0, 0);
        }
    }

    void stroke(int key) {
        hold(key);
        letGo(key);
    }

    private void point(Ability ability) {
        int[] place = screen().place(ability);
        t.point(place[0], place[1]);
    }

    void click(Ability ability) {
        point(ability);
        int[] place = screen().place(ability);
        t.mc.screen.mouseClicked(place[0], place[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    void unclick() {
        t.mc.screen.mouseReleased(0, 0, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    void close() {
        t.mc.setScreen(null);
    }

    private int count(Item item) {
        return t.server(p -> p.getInventory().countItem(item));
    }

    // ---- Forges

    /** What joining a world for the first time gives, also an old one. */
    private Scene start() {
        return new Scene("progress-start").at(0, () -> {
            t.server(p -> {
                Keepsakes.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
                return null;
            });
            t.check("the guide ember is given", count(ProgressRegistry.GUIDE_EMBER.get()) == 1, "");
            t.server(p -> {
                Keepsakes.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
                return null;
            });
            t.check("only one, however many times they join", count(ProgressRegistry.GUIDE_EMBER.get()) == 1, "");
        }).shots(t, 30).at(80, () -> { });
    }

    private Scene light() {
        return new Scene("progress-light").at(-11, () -> {
            t.knowOnly();
            put(forge(), false);
            t.pitch = 20;
            t.server(p -> {
                p.setHealth(5);
                return null;
            });
        }).shots(t, 40).at(44, () -> {
            t.pitch = AT_FORGE;
        }).at(46, this::use).at(49, () -> {
            t.check("it catches fire", t.server(p -> ForgeBlock.isLit(p.serverLevel().getBlockState(forge()))), "");
            t.check("it heals", t.server(p -> p.getHealth()) == 20, t.server(p -> p.getHealth()));
            t.check("the first ember", embersLeft() == 1, embersLeft());
            t.check("the flask, full", count(ProgressRegistry.EMBER_FLASK.get()) == 1
                    && t.server(p -> EmberFlaskItem.charges(p)) == 3, t.server(p -> EmberFlaskItem.charges(p)));
            t.check("this is where they come back to", forge().equals(t.server(ServerPlayer::getRespawnPosition)),
                    t.server(ServerPlayer::getRespawnPosition));
            t.check("the client knows it too", ProgressAttachments.of(t.player()).state().embers() == 1, "");
            t.check("the screen waits for the fire to be seen", t.mc.screen == null, t.mc.screen);
            t.pitch = 20;
        }).shots(t, 50, 56, 66).at(104, () -> t.check("and then opens", t.mc.screen instanceof ForgeScreen, t.mc.screen))
                .shots(t, 106, 125).at(170, this::close).at(174, () -> t.pitch = AT_FORGE).at(176, this::use).at(180, () -> {
                    t.check("the second time it opens at once", t.mc.screen instanceof ForgeScreen, t.mc.screen);
                    t.check("and gives no more embers", embersLeft() == 1, embersLeft());
                    close();
                });
    }

    /** The column over a cold forge, from as far as the pictures' render distance allows. */
    private Scene smoke() {
        BlockPos[] far = new BlockPos[1];
        return new Scene("progress-smoke").at(-11, () -> {
            far[0] = BlockPos.containing(t.x + 8, t.y, t.z + 50);
            put(far[0], false);
            t.pitch = -14;
        }).shots(t, 60, 300).at(302, () -> t.server(p -> {
            p.serverLevel().setDayTime(18000);
            return null;
        })).shots(t, 340).at(342, () -> t.server(p -> p.serverLevel().removeBlock(far[0], false)));
    }

    /** From near, cold and lit, by day and by night. */
    private Scene glow() {
        return new Scene("progress-forge").at(-11, () -> {
            put(forge(), false);
            t.view(CameraType.THIRD_PERSON_BACK);
            t.orbit(35, 22, 3.2);
        }).shots(t, 20).at(22, () -> put(forge(), true)).shots(t, 40).at(42, () -> t.server(p -> {
            p.serverLevel().setDayTime(18000);
            return null;
        })).shots(t, 60).at(62, () -> {
            t.view(CameraType.FIRST_PERSON);
            t.pitch = AT_FORGE;
        }).shots(t, 70);
    }

    // ---- The tree

    private Scene buy() {
        return atForge("progress-buy").at(-10, () -> {
            t.knowOnly();
            embers(3);
        }).at(0, () -> {
            click(Ability.DOUBLE_JUMP);
        }).at(5, this::unclick).at(12, () -> t.check("a short click learns nothing", !knows(Ability.DOUBLE_JUMP), ""))
                .at(20, () -> click(Ability.DOUBLE_JUMP)).shots(t, 27)
                .at(34, () -> {
                    t.check("holding it does", knows(Ability.DOUBLE_JUMP) && embersLeft() == 2, embersLeft());
                    unclick();
                }).shots(t, 35).at(60, () -> click(Ability.WALL_JUMP)).shots(t, 66)
                .at(80, () -> {
                    unclick();
                    t.check("not one that needs another first", !knows(Ability.WALL_JUMP), "");
                }).at(82, () -> ask(ForgeRequestPayload.Action.LEARN, Ability.CONVERGENCE.ordinal()))
                .at(86, () -> t.check("the server refuses what it would not sell",
                        !knows(Ability.CONVERGENCE) && embersLeft() == 2, embersLeft()))
                .at(90, () -> t.knowOnly(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.BOLT)).at(94, () -> {
                    t.check("all spent", embersLeft() == 0, embersLeft());
                    click(Ability.REPULSION);
                }).shots(t, 100).at(110, () -> {
                    unclick();
                    t.check("not without embers", !knows(Ability.REPULSION), "");
                    close();
                });
    }

    void ask(ForgeRequestPayload.Action action, int arg) {
        PacketDistributor.sendToServer(new ForgeRequestPayload(action, forge(), arg, Optional.empty()));
    }

    /** The same without a mouse. */
    private Scene keys() {
        return atForge("progress-keys").at(-10, () -> {
            t.knowOnly();
            embers(3);
        }).at(0, () -> stroke(GLFW.GLFW_KEY_RIGHT)).at(4, () -> hold(GLFW.GLFW_KEY_ENTER)).shots(t, 10).at(18, () -> {
            letGo(GLFW.GLFW_KEY_ENTER);
            t.check("arrow and enter learn", knows(Ability.BOLT), "");
        }).at(20, () -> stroke(GLFW.GLFW_KEY_RIGHT)).at(22, () -> stroke(GLFW.GLFW_KEY_UP)).shots(t, 26)
                .at(30, () -> stroke(GLFW.GLFW_KEY_ESCAPE))
                .at(32, () -> t.check("escape closes", t.mc.screen == null, t.mc.screen));
    }

    private Scene melt() {
        return atForge("progress-melt").at(-10, () -> {
            embers(12);
            t.knowOnly(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.BOLT, Ability.FIRM_GUARD, Ability.DEEP_FLASK);
        }).shots(t, 5).at(10, () -> hold(GLFW.GLFW_KEY_R)).shots(t, 24).at(40, () -> {
            letGo(GLFW.GLFW_KEY_R);
            int known = t.server(p -> ProgressAttachments.of(p).state().known().size());
            t.check("everything comes back", known == 0 && embersLeft() == 12, known + " " + embersLeft());
        }).shots(t, 41).at(60, this::close);
    }

    /** The screen at every scale, from the smallest window Minecraft allows to a large one. */
    private Scene sizes() {
        int[][] windows = {{854, 480, 1}, {854, 480, 2}, {640, 480, 2}, {1280, 720, 3}, {1600, 900, 4}, {1600, 900, 1},
                {1600, 900, 2}};
        Scene scene = atForge("progress-sizes").at(-10, () -> {
            embers(12);
            t.knowOnly(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.BOLT, Ability.FIRM_GUARD, Ability.STEADY_PULSE,
                    Ability.ESSENCE_WELL);
        }).at(0, () -> stroke(GLFW.GLFW_KEY_RIGHT));
        for (int i = 0; i < windows.length; i++) {
            int[] w = windows[i];
            scene.at(4 + i * 20, () -> t.mc.getWindow().setWindowed(w[0], w[1])).at(8 + i * 20, () -> {
                t.interfaceScale(w[2]);
                stroke(GLFW.GLFW_KEY_RIGHT);
            }).at(16 + i * 20, () -> {
                var window = t.mc.getWindow();
                int[] last = screen().place(Ability.CONVERGENCE);
                t.check(w[0] + "x" + w[1] + " at " + w[2], window.getGuiScaledWidth() >= 320 && last[0] > 0,
                        window.getScreenWidth() + "x" + window.getScreenHeight() + " " + window.getGuiScaledWidth() + "x"
                                + window.getGuiScaledHeight());
                t.shot(w[0] + "x" + w[1] + "-scale" + w[2]);
            });
        }
        return scene.at(150, () -> {
            t.mc.getWindow().setWindowed(854, 480);
            close();
        }).at(156, () -> { });
    }

    void language(String code) {
        t.mc.getLanguageManager().setSelected(code);
        t.mc.getLanguageManager().onResourceManagerReload(t.mc.getResourceManager());
    }

    /** Spanish words are longer: the smallest window, in Spanish, on every page. */
    private Scene spanish() {
        return atForge("progress-spanish").at(-10, () -> {
            language("es_es");
            embers(4);
            t.knowOnly(Ability.DOUBLE_JUMP, Ability.BOLT);
            t.give(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get()));
            t.give(3, new ItemStack(GearItems.VESPERITE_INGOT.get(), 5));
            change(p -> p.state().grant(Seal.OREN));
            t.server(p -> {
                p.setGameMode(GameType.CREATIVE);
                return null;
            });
        }).at(0, () -> t.mc.getWindow().setWindowed(640, 480)).at(6, () -> point(Ability.WALL_JUMP)).shots(t, 10)
                .at(12, () -> stroke(GLFW.GLFW_KEY_2)).shots(t, 16).at(18, () -> stroke(GLFW.GLFW_KEY_3)).shots(t, 22)
                .at(24, () -> stroke(GLFW.GLFW_KEY_4)).shots(t, 28).at(30, () -> {
                    language("en_us");
                    t.mc.getWindow().setWindowed(854, 480);
                    close();
                }).at(36, () -> { });
    }

    /** With its key, far from any forge: everything to be seen and nothing to be done. */
    private Scene look() {
        return new Scene("progress-look").at(-10, () -> {
            t.knowOnly();
            embers(5);
        }).at(0, () -> t.tap(ProgressKeys.TREE)).at(4, () -> {
            t.check("K opens the tree", t.mc.screen instanceof ForgeScreen s && !s.atForge(), t.mc.screen);
            click(Ability.BOLT);
        }).shots(t, 10).at(20, () -> {
            unclick();
            t.check("nothing is learnt there", !knows(Ability.BOLT), "");
        }).at(21, () -> ask(ForgeRequestPayload.Action.LEARN, Ability.BOLT.ordinal())).at(25, () -> {
            t.check("nor by asking the server", !knows(Ability.BOLT) && embersLeft() == 5, embersLeft());
            stroke(GLFW.GLFW_KEY_K);
        }).at(27, () -> t.check("K closes it", t.mc.screen == null, t.mc.screen));
    }

    private Scene creative() {
        return new Scene("progress-creative").at(-10, () -> t.knowOnly())
                .at(-4, () -> ask(ForgeRequestPayload.Action.LEARN_ALL, 0))
                .at(0, () -> {
                    t.check("not in survival", !knows(Ability.BOLT), "");
                    t.server(p -> p.setGameMode(GameType.CREATIVE));
                    t.tap(ProgressKeys.TREE);
                }).at(4, () -> stroke(GLFW.GLFW_KEY_G)).at(6, () -> hold(GLFW.GLFW_KEY_G)).at(10, () -> {
                    int known = t.server(p -> ProgressAttachments.of(p).state().known().size());
                    t.check("take all gives all of them", known == Ability.values().length, known);
                }).shots(t, 12, 30).at(32, () -> {
                    letGo(GLFW.GLFW_KEY_G);
                    hold(GLFW.GLFW_KEY_X);
                }).at(36, () -> {
                    letGo(GLFW.GLFW_KEY_X);
                    int known = t.server(p -> ProgressAttachments.of(p).state().known().size());
                    t.check("drop all takes them away", known == 0, known);
                }).shots(t, 38).at(40, this::close);
    }

    // ---- The flask

    private Scene drinking(String name) {
        return new Scene(name).at(-10, () -> {
            t.give(0, new ItemStack(ProgressRegistry.EMBER_FLASK.get()));
            change(p -> p.state().fillFlask(3));
            t.server(p -> {
                p.setHealth(6);
                p.getFoodData().setFoodLevel(17); // Or they would also heal by themselves.
                return null;
            });
        });
    }

    private int charges() {
        return t.server(p -> EmberFlaskItem.charges(p));
    }

    private Scene flask() {
        return drinking("progress-flask").at(0, () -> {
            from = t.player().position();
            t.press(t.mc.options.keyUse);
            t.press(t.mc.options.keyUp);
        }).shots(t, 12).at(20, () -> {
            double gone = t.player().position().subtract(from).horizontalDistance();
            t.check("drinking slows them down", t.player().isUsingItem() && gone > 0.2 && gone < 2.2, gone);
            t.check("nothing yet at 20 ticks", t.server(p -> p.getHealth()) == 6, t.server(p -> p.getHealth()));
        }).at(28, () -> {
            t.release(t.mc.options.keyUse);
            t.release(t.mc.options.keyUp);
            t.check("it heals eight", t.server(p -> p.getHealth()) == 14, t.server(p -> p.getHealth()));
            t.check("and spends one", charges() == 2, charges());
            t.check("on the client too", EmberFlaskItem.charges(t.player()) == 2, EmberFlaskItem.charges(t.player()));
        }).shots(t, 29).at(32, () -> t.orbit(150, 5, 3)).at(34, () -> t.press(t.mc.options.keyUse)).shots(t, 46)
                .at(64, () -> {
                    t.release(t.mc.options.keyUse);
                    t.check("up to the top", t.server(p -> p.getHealth()) == 20 && charges() == 1, charges());
                });
    }

    private Scene flaskCut() {
        return drinking("progress-flask-cut").at(-9, () -> enemy = t.spawn(EntityType.HUSK, 3, 0, false))
                .at(0, () -> t.press(t.mc.options.keyUse)).at(12, () -> {
                    before = t.server(p -> {
                        p.hurt(p.damageSources().mobAttack(enemy), 2);
                        return p.getHealth();
                    });
                    t.release(t.mc.options.keyUse);
                }).at(15, () -> t.check("a blow knocks it from the lips", !t.player().isUsingItem()
                        && t.server(p -> !p.isUsingItem()), "")).at(32, () -> {
                            float now = t.server(p -> p.getHealth());
                            t.check("no drink", now <= before, now);
                            t.check("and nothing spent", charges() == 3, charges());
                        }).at(34, () -> t.press(t.mc.options.keyUse)).at(40, () -> t.server(p -> p.hurt(p.damageSources().onFire(), 1)))
                .at(44, () -> t.check("a burn does not cut it", t.server(p -> p.isUsingItem()), ""))
                .at(62, () -> {
                    t.release(t.mc.options.keyUse);
                    t.check("that one is drunk", charges() == 2, charges());
                });
    }

    private Scene flaskEmpty() {
        return drinking("progress-flask-empty").at(-9, () -> change(p -> p.state().fillFlask(0)))
                .at(0, () -> t.press(t.mc.options.keyUse)).at(3, () -> t.check("an empty one is not drunk",
                        !t.player().isUsingItem(), "")).shots(t, 5)
                .at(8, () -> t.release(t.mc.options.keyUse));
    }

    // ---- Tempering

    private Scene temper() {
        return atForge("progress-temper").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.give(5, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
            t.give(9, new ItemStack(GearItems.VESPERITE_INGOT.get(), 4));
        }).at(0, () -> stroke(GLFW.GLFW_KEY_2)).shots(t, 5).at(8, () -> hold(GLFW.GLFW_KEY_ENTER)).shots(t, 18)
                .at(26, () -> {
                    letGo(GLFW.GLFW_KEY_ENTER);
                    int level = t.server(p -> Tempers.level(p.getInventory().getItem(0)));
                    t.check("one level for one ingot", level == 1 && count(GearItems.VESPERITE_INGOT.get()) == 3, level);
                }).shots(t, 27).at(40, () -> hold(GLFW.GLFW_KEY_ENTER)).at(60, () -> {
                    letGo(GLFW.GLFW_KEY_ENTER);
                    int level = t.server(p -> Tempers.level(p.getInventory().getItem(0)));
                    t.check("two more for the second", level == 2 && count(GearItems.VESPERITE_INGOT.get()) == 1, level);
                }).at(64, () -> hold(GLFW.GLFW_KEY_ENTER)).at(84, () -> {
                    letGo(GLFW.GLFW_KEY_ENTER);
                    int level = t.server(p -> Tempers.level(p.getInventory().getItem(0)));
                    t.check("not without three", level == 2 && count(GearItems.VESPERITE_INGOT.get()) == 1, level);
                    ask(ForgeRequestPayload.Action.TEMPER, 0);
                    ask(ForgeRequestPayload.Action.TEMPER, 9);
                }).shots(t, 86).at(92, () -> {
                    int level = t.server(p -> Tempers.level(p.getInventory().getItem(0)));
                    t.check("nor by asking the server", level == 2 && count(GearItems.VESPERITE_INGOT.get()) == 1, level);
                    close();
                    double damage = t.server(p -> p.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    t.check("sixteen per cent more", Math.abs(damage - 6 * 1.16) < 0.001, damage);
                    String name = t.player().getMainHandItem().getHoverName().getString();
                    t.check("its name says so", name.equals("Iron Sword +2"), name);
                }).at(96, () -> t.server(p -> {
                    p.getInventory().setItem(0, Tempers.at(p.getInventory().getItem(0), 5));
                    return null;
                })).at(98, () -> {
                    t.pitch = AT_FORGE;
                    use();
                }).at(102, () -> stroke(GLFW.GLFW_KEY_2)).shots(t, 106).at(108, this::close);
    }

    /** What the smithing table does to a tempered sword: another item with the same components. */
    private Scene temperName() {
        return new Scene("progress-temper-name").at(0, () -> t.server(p -> {
            ItemStack diamond = Tempers.at(new ItemStack(Items.DIAMOND_SWORD), 3);
            p.getInventory().setItem(0, diamond.transmuteCopy(Items.NETHERITE_SWORD, 1));
            return null;
        })).at(6, () -> {
            String name = t.player().getMainHandItem().getHoverName().getString();
            t.check("it takes the name of what it is now", name.equals("Netherite Sword +3"), name);
            double damage = t.server(p -> p.getAttributeValue(Attributes.ATTACK_DAMAGE));
            t.check("and its damage grows from there", Math.abs(damage - 8 * 1.24) < 0.001, damage);
        });
    }

    // ---- Travelling and the way down

    private BlockPos other() {
        return forge().offset(30, 0, 24);
    }

    private void knowOther() {
        put(other(), true);
        t.server(p -> {
            Forges.rest(p, other());
            return ProgressAttachments.of(p).addForge(GlobalPos.of(p.level().dimension(), forge()));
        });
    }

    private void removeOther() {
        t.server(p -> p.serverLevel().removeBlock(other(), false));
    }

    private Scene travel() {
        return new Scene("progress-travel").at(-11, () -> {
            knowOther();
            put(forge(), true);
            t.pitch = AT_FORGE;
        }).at(0, () -> {
            close();
            t.server(p -> {
                p.setHealth(5);
                return null;
            });
        }).at(4, this::use).at(10, () -> {
            t.server(p -> {
                p.setHealth(5);
                return null;
            });
            stroke(GLFW.GLFW_KEY_3);
        }).shots(t, 20).at(22, () -> hold(GLFW.GLFW_KEY_ENTER)).at(42, () -> {
            double left = t.server(p -> p.position().distanceTo(Vec3.atBottomCenterOf(other())));
            t.check("next to the other forge", left < 3, left);
            t.check("and out of its screen", t.mc.screen == null, t.mc.screen);
            t.check("rested", t.server(p -> p.getHealth()) == 20, t.server(p -> p.getHealth()));
            t.check("and this one is the last now", other().equals(t.server(ServerPlayer::getRespawnPosition)), "");
            close();
        }).shots(t, 60).at(62, this::removeOther);
    }

    /** Several forges, one of them in another dimension. */
    private Scene travelTab() {
        return atForge("progress-travel-list").at(-10, () -> t.server(p -> {
            PlayerProgress progress = ProgressAttachments.of(p);
            int[][] places = {{120, 300}, {-420, 90}, {260, -340}, {-90, -610}, {700, 40}, {-200, 480}, {30, 900}};
            for (int[] place : places) {
                progress.addForge(GlobalPos.of(p.level().dimension(), forge().offset(place[0], 0, place[1])));
            }
            progress.addForge(GlobalPos.of(Level.NETHER, new BlockPos(40, 60, 12)));
            ProgressAttachments.sync(p);
            return null;
        })).at(0, () -> stroke(GLFW.GLFW_KEY_3)).at(3, () -> stroke(GLFW.GLFW_KEY_DOWN)).shots(t, 8)
                .at(10, () -> {
                    for (int i = 0; i < 8; i++) {
                        stroke(GLFW.GLFW_KEY_DOWN);
                    }
                }).shots(t, 14).at(16, () -> stroke(GLFW.GLFW_KEY_UP)).at(18, () -> hold(GLFW.GLFW_KEY_ENTER))
                .at(50, () -> {
                    letGo(GLFW.GLFW_KEY_ENTER);
                    double gone = t.server(p -> p.position().distanceTo(new Vec3(t.x, t.y, t.z)));
                    t.check("a forge that is not there takes nobody", gone < 1, gone);
                    int known = t.server(p -> ProgressAttachments.of(p).forges().size());
                    t.check("and is forgotten", known == 8, known);
                }).shots(t, 51).at(54, this::close);
    }

    private Scene chased() {
        return new Scene("progress-travel-chased").at(-11, () -> {
            knowOther();
            put(forge(), true);
            t.pitch = AT_FORGE;
        }).at(0, () -> {
            close();
            enemy = t.spawn(EntityType.HUSK, 12, 0, false);
            t.server(p -> {
                enemy.setTarget(p);
                return null;
            });
        }).at(4, this::use).at(8, () -> stroke(GLFW.GLFW_KEY_3)).at(10, () -> hold(GLFW.GLFW_KEY_ENTER)).at(30, () -> {
            double gone = t.server(p -> p.position().distanceTo(new Vec3(t.x, t.y, t.z)));
            t.check("nobody travels with an enemy after them", gone < 1, gone);
        }).shots(t, 31).at(34, () -> {
            close();
            removeOther();
        });
    }

    private Scene descend() {
        DeepGate[] usual = new DeepGate[1];
        return atForge("progress-descend").at(0, () -> stroke(GLFW.GLFW_KEY_4)).shots(t, 5)
                .at(6, () -> ask(ForgeRequestPayload.Action.DESCEND, 0)).shots(t, 10)
                .at(12, () -> t.server(p -> {
                    Progress.grantSeal(p, Seal.OREN);
                    Progress.grantSeal(p, Seal.YSRA);
                    return null;
                })).shots(t, 30).at(100, () -> {
                    t.server(p -> {
                        Progress.grantSeal(p, Seal.GORM);
                        return null;
                    });
                    t.check("the three are kept", t.server(p -> Progress.hasSeal(p, Seal.OREN)
                            && Progress.hasSeal(p, Seal.YSRA) && Progress.hasSeal(p, Seal.GORM)), "");
                    // The real one would take them down at once: this one refuses, as if something else were missing.
                    usual[0] = Progress.gate();
                    Progress.setGate(new DeepGate() {
                    });
                }).shots(t, 110).at(112, () -> hold(GLFW.GLFW_KEY_ENTER)).at(140, () -> {
                    letGo(GLFW.GLFW_KEY_ENTER);
                    descended = false;
                    Progress.setGate(new DeepGate() {
                        @Override
                        public Optional<Component> refusal(ServerPlayer player) {
                            return Optional.empty();
                        }

                        @Override
                        public void descend(ServerPlayer player) {
                            descended = true;
                        }
                    });
                }).shots(t, 141).at(144, () -> hold(GLFW.GLFW_KEY_ENTER)).at(174, () -> {
                    letGo(GLFW.GLFW_KEY_ENTER);
                    Progress.setGate(usual[0]);
                    t.check("the gate takes them down", descended, "");
                    close();
                });
    }

    // ---- Dying

    private Scene death() {
        return atForge("progress-death").at(-10, () -> {
            embers(7);
            t.knowOnly(Ability.BOLT, Ability.REPULSION);
            t.give(4, new ItemStack(ProgressRegistry.EMBER_FLASK.get()));
            t.give(6, new ItemStack(ProgressRegistry.GUIDE_EMBER.get()));
            t.give(7, new ItemStack(Items.DIRT, 3));
        }).at(0, () -> {
            close();
            change(p -> p.state().fillFlask(1));
            t.server(p -> {
                p.kill();
                return null;
            });
        }).at(10, () -> t.player().respawn()).at(24, () -> {
            t.mc.setScreen(null);
            t.mc.gui.getChat().clearMessages(true);
            double away = t.server(p -> p.position().distanceTo(Vec3.atBottomCenterOf(forge())));
            t.check("back beside the forge", away < 3, away);
            t.check("embers and abilities are kept", knows(Ability.BOLT) && knows(Ability.REPULSION)
                    && !knows(Ability.AEGIS) && embersLeft() == 5, embersLeft());
            t.check("the client knows them too", ProgressAttachments.of(t.player()).state().knows(Ability.BOLT), "");
            t.check("the flask is in its slot, and full", t.server(p -> p.getInventory().getItem(4)
                    .is(ProgressRegistry.EMBER_FLASK.get())) && charges() == 3, charges());
            t.check("so is the guide ember", t.server(p -> p.getInventory().getItem(6)
                    .is(ProgressRegistry.GUIDE_EMBER.get())), "");
            // The forge is right where they fell: the tombstone has already given the rest back.
            t.check("nothing is lost or doubled", count(Items.DIRT) == 3
                    && count(ProgressRegistry.EMBER_FLASK.get()) == 1, count(Items.DIRT));
        }).shots(t, 26);
    }

    /** Nobody is left without a place to come back to. */
    private Scene destroyed() {
        return atForge("progress-forge-gone").at(0, () -> {
            close();
            t.server(p -> {
                p.serverLevel().setBlockAndUpdate(forge(), Blocks.AIR.defaultBlockState());
                p.kill();
                return null;
            });
        }).at(10, () -> t.player().respawn()).at(24, () -> {
            t.mc.setScreen(null);
            t.mc.gui.getChat().clearMessages(true);
            t.check("alive, at the start of the world", t.server(p -> p.isAlive()
                    && p.position().distanceTo(Vec3.atBottomCenterOf(p.serverLevel().getSharedSpawnPos())) < 30),
                    t.server(p -> p.position()));
        });
    }

    // ---- In the world

    private boolean appears(EntityType<Zombie> type, double away, MobSpawnType how) {
        return t.server(p -> {
            ServerLevel level = p.serverLevel();
            Zombie zombie = type.create(level);
            zombie.moveTo(forge().getX() + 0.5 + away, forge().getY(), forge().getZ() + 0.5);
            EventHooks.finalizeMobSpawn(zombie, level, level.getCurrentDifficultyAt(zombie.blockPosition()), how, null);
            return !zombie.isSpawnCancelled();
        });
    }

    private Scene spawns() {
        return new Scene("progress-spawns").at(0, () -> {
            t.check("a cold forge keeps nobody away", appears(EntityType.ZOMBIE, 10, MobSpawnType.NATURAL), "");
            put(forge(), true);
            t.check("a lit one does", !appears(EntityType.ZOMBIE, 10, MobSpawnType.NATURAL)
                    && !appears(EntityType.ZOMBIE, 23, MobSpawnType.PATROL), "");
            t.check("up to 24 blocks", appears(EntityType.ZOMBIE, 26, MobSpawnType.NATURAL), "");
            t.check("what somebody puts there does appear", appears(EntityType.ZOMBIE, 5, MobSpawnType.SPAWN_EGG), "");
            t.check("others can ask", t.server(p -> Forges.protects(p.serverLevel(), t.x, t.y, t.z)), "");
        }).at(2, () -> {
            t.server(p -> p.serverLevel().removeBlock(forge(), false));
            t.check("gone with it", appears(EntityType.ZOMBIE, 10, MobSpawnType.NATURAL), "");
        });
    }

    /** The game died after its fire was saved with the land and before the lists of the world were. */
    private Scene forgotten() {
        return new Scene("progress-forge-forgotten").at(0, () -> {
            put(forge(), true);
            t.server(p -> {
                p.serverLevel().getDataStorage().set("doomforge_lit_forges", null);
                MurkWorld.reset(p.server);
                MurkWorld.force(p.server, new Blotch(t.x, t.z, 80, t.y - 24, t.y + 20));
                return null;
            });
            t.check("it burns and protects nobody", appears(EntityType.ZOMBIE, 10, MobSpawnType.NATURAL), "");
            t.pitch = AT_FORGE;
        }).at(4, this::use).at(10, () -> {
            close();
            t.check("resting at it puts that right", !appears(EntityType.ZOMBIE, 10, MobSpawnType.NATURAL), "");
            t.check("and clears its fog", t.server(p -> Murk.at(p.level(), t.x, t.y + 1.6, t.z)) == 0, "");
            t.server(p -> {
                p.serverLevel().removeBlock(forge(), false);
                MurkWorld.reset(p.server);
                return null;
            });
        });
    }

    private Scene spells() {
        List<KeyMapping> keys = List.of(SorceryKeys.BOLT, SorceryKeys.AEGIS, SorceryKeys.REPULSION,
                SorceryKeys.FARNESS, SorceryKeys.CONVERGENCE);
        Scene scene = new Scene("progress-spells").at(-10, () -> t.knowOnly());
        for (int i = 0; i < keys.size(); i++) {
            KeyMapping key = keys.get(i);
            scene.at(i * 16, () -> t.press(key)).at(i * 16 + 8, () -> t.release(key)).at(i * 16 + 14, () ->
                    t.check(key.getName() + " does nothing before learning it", t.essence() == 100, t.essence()));
        }
        return scene.shots(t, 4).at(82, () -> t.server(p -> {
            for (Spell spell : Spell.values()) {
                ServerSorcery.onRequest(p, new SorceryRequestPayload(SorceryAction.CAST, spell, 0, 0, 0, 1));
            }
            return null;
        })).at(100, () -> {
            t.check("nor does the server when asked", t.essence() == 100, t.essence());
            t.knowOnly(Ability.BOLT);
        }).at(104, () -> t.tap(SorceryKeys.BOLT)).at(108, () -> t.check("once learnt it is cast",
                t.essence() < 100, t.essence()));
    }

    /** Taken away while it is being used. */
    private Scene farnessTaken() {
        return new Scene("progress-farness-taken").at(0, () -> t.press(SorceryKeys.FARNESS)).at(20, () -> {
            before = t.essence();
            t.check("the barrier is up", before < 100, before);
            t.knowOnly();
        }).at(26, () -> before = t.essence()).at(36, () -> {
            t.check("and falls when it is forgotten", t.essence() >= before, before + " " + t.essence());
            t.release(SorceryKeys.FARNESS);
        });
    }

    private Scene maximums() {
        return new Scene("progress-maximums").at(0, () -> t.check("the plain ones", maxima().equals("15.0 100.0 4"), maxima()))
                .at(1, () -> t.knowOnly(Ability.values())).at(4, () -> {
                    t.check("with the three nodes", maxima().equals("20.0 125.0 4"), maxima());
                    String client = Stamina.tuning(t.player()).max() + " " + SorceryStats.tuning(t.player()).maxEssence();
                    t.check("the client agrees", client.equals("20.0 125.0"), client);
                }).at(130, () -> t.check("and they fill up to there", t.stamina() == 20 && t.essence() > 100,
                        t.stamina() + " " + t.essence())).shots(t, 20)
                .at(132, () -> t.knowOnly()).at(140, () -> {
                    t.check("without any", maxima().equals("15.0 100.0 3"), maxima());
                    t.check("nothing stays above", t.stamina() <= 15 && t.essence() <= 100, t.stamina() + " " + t.essence());
                });
    }

    private String maxima() {
        return t.server(p -> Stamina.tuning(p).max() + " " + SorceryStats.tuning(p).maxEssence() + " "
                + EmberFlaskItem.capacity(p));
    }

    private Scene guide() {
        GuideTargets[] usual = new GuideTargets[1];
        BlockPos[] goal = new BlockPos[1];
        return new Scene("progress-guide").at(-10, () -> {
            t.give(0, new ItemStack(ProgressRegistry.GUIDE_EMBER.get()));
            goal[0] = BlockPos.containing(t.x - 300, t.y, t.z + 400);
            t.server(p -> {
                usual[0] = Progress.guide();
                Progress.setGuide(q -> GuideTargets.Answer.to(Component.translatable("guide.doomforge.forge"),
                        GlobalPos.of(q.level().dimension(), goal[0])));
                return null;
            });
            t.pitch = -5;
        }).at(0, this::use).shots(t, 8, 20, 40).at(42, () -> {
            t.check("where it pointed is kept for the map", t.server(p -> ProgressAttachments.of(p).lastSpark()
                    .map(GlobalPos::pos).equals(Optional.of(goal[0]))), "");
            t.server(p -> {
                Progress.setGuide(usual[0]);
                return null;
            });
        });
    }

    private Scene guideNothing() {
        return new Scene("progress-guide-nothing").at(-10, () -> t.give(0, new ItemStack(ProgressRegistry.GUIDE_EMBER.get())))
                .at(0, this::use).shots(t, 5).at(8, () -> t.check("a world without ruins gives no goal",
                        t.server(p -> ProgressAttachments.of(p).lastSpark().isEmpty()), ""));
    }

    // ---- Without a tree

    @SuppressWarnings("unchecked")
    private void enabled(boolean on) {
        try {
            var field = ProgressConfig.class.getDeclaredField("enabled");
            field.setAccessible(true);
            ((ModConfigSpec.ConfigValue<Boolean>) field.get(null)).set(on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Scene off() {
        return new Scene("progress-off").at(-10, () -> t.knowOnly()).at(0, () -> {
            enabled(false);
            t.tap(SorceryKeys.BOLT);
        }).at(4, () -> {
            t.check("everybody has everything", t.essence() < 125 && maxima().equals("20.0 125.0 4"), maxima());
            t.tap(ProgressKeys.TREE);
        }).at(7, () -> point(Ability.AEGIS)).shots(t, 10).at(12, () -> {
            close();
            enabled(true);
        });
    }
}
