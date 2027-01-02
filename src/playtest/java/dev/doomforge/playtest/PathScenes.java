package dev.doomforge.playtest;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.deep.DeepHall;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.Vhal;
import dev.doomforge.grave.client.MapKeys;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.path.ClearedPlaces;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.Hints;
import dev.doomforge.path.PathGuide;
import dev.doomforge.path.PathModule;
import dev.doomforge.path.PlaceSearch;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.Deed;
import dev.doomforge.path.core.Hint;
import dev.doomforge.path.core.KnownPlaces;
import dev.doomforge.path.core.KnownPlaces.Known;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.path.core.Road;
import dev.doomforge.progress.EmberFlaskItem;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.GuideTargets;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.client.ClientProgress;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.ForgeRequestPayload;
import dev.doomforge.progress.net.ForgeRequestPayload.Action;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.EmberTraps;
import dev.doomforge.ruin.foundry.FoundryPiece;
import dev.doomforge.ruin.foundry.core.RoomKind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The road: the guide ember, the marks on the map, the advancements, the first minutes, and all of it from end to end. */
final class PathScenes {
    private final Playtest t;
    /** Ticks of the game that {@link #hold} has counted. Some screens stop the server, and the clock of the scene with it. */
    private int held;

    PathScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("historia", "c0", List.of(earned(), past(), tab(), marks(), hints(), queue(), answers(), keys(), experimental(), road(), everything(), again(), standing(), leave()));
    }

    // ---- What the scenes share

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private void progress(Consumer<PlayerProgress> change) {
        server(p -> {
            change.accept(ProgressAttachments.of(p));
            ProgressAttachments.sync(p);
        });
    }

    /** True once this has been asked in so many ticks in a row. */
    private BooleanSupplier hold(int ticks) {
        return () -> {
            if (++held < ticks) {
                return false;
            }
            held = 0;
            return true;
        };
    }

    private static AdvancementHolder advancement(ServerPlayer p, String name) {
        return p.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "path/" + name));
    }

    private static boolean has(ServerPlayer p, Deed deed) {
        AdvancementHolder advancement = advancement(p, deed.id());
        return advancement != null && p.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private Set<Deed> done() {
        return t.server(p -> {
            Set<Deed> done = EnumSet.noneOf(Deed.class);
            Arrays.stream(Deed.values()).filter(d -> has(p, d)).forEach(done::add);
            return done;
        });
    }

    private void forgetDeeds() {
        server(p -> {
            for (Deed deed : Deed.values()) {
                AdvancementHolder advancement = Objects.requireNonNull(advancement(p, deed.id()), deed.id());
                for (String criterion : List.copyOf((Collection<String>) p.getAdvancements().getOrStartProgress(advancement).getCompletedCriteria())) {
                    p.getAdvancements().revoke(advancement, criterion);
                }
            }
        });
    }

    /** The key of a sentence, which does not depend on the language. */
    private static String words(Component text) {
        return text.getContents() instanceof TranslatableContents words ? words.getKey() : text.getString();
    }

    // ---- Advancements

    /** What the scenes before this one have earned by playing. To be read: it depends on which were played. */
    private Scene earned() {
        return new Scene("path-earned").at(0, () -> {
            t.check("all of them are in the game", t.server(p -> advancement(p, "root") != null
                    && Arrays.stream(Deed.values()).allMatch(d -> advancement(p, d.id()) != null)), "");
            t.check("the tab is there from the start", t.server(p -> p.getAdvancements()
                    .getOrStartProgress(advancement(p, "root")).isDone()), "");
            t.check("earned so far", true, done());
        });
    }

    /** Somebody who did it all before there were advancements, and joins now. */
    private Scene past() {
        return new Scene("path-past").at(0, () -> {
            forgetDeeds();
            t.check("nothing yet", done().isEmpty(), done());
            server(p -> {
                // The rivals of other scenes, which are deeds as well.
                p.removeData(NeoForgeRegistries.ATTACHMENT_TYPES.get(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "rival_record")));
                PlayerProgress progress = new PlayerProgress();
                progress.addForge(GlobalPos.of(Level.OVERWORLD, p.blockPosition()));
                progress.state().award(EmberSource.FORGE);
                progress.state().award(EmberSource.HEART);
                progress.state().award(EmberSource.KNIGHT);
                progress.state().learn(Ability.values()[0]);
                progress.state().setKnown(List.of(Ability.BOLT));
                progress.state().grant(Seal.OREN);
                p.setData(ProgressAttachments.PROGRESS, progress);
                p.removeData(PlayerPath.DATA);
                p.getInventory().setItem(3, dev.doomforge.progress.Tempers.at(new ItemStack(Items.IRON_SWORD), 5));
                PathModule.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
            });
            Set<Deed> expected = EnumSet.of(Deed.FORGE, Deed.HEART, Deed.RUNE_KNIGHT, Deed.ABILITY, Deed.OREN, Deed.FULL_TEMPER);
            t.check("joining gives them what they had done", done().equals(expected), done());
            t.check("and no advice for beginners, only that there is a guide, and how the forms come out once they learn one",
                    t.server(p -> PlayerPath.of(p).told().equals(EnumSet.complementOf(EnumSet.of(Hint.GUIDE, Hint.FORMS)))), "");
        }).at(4, () -> {
            forgetDeeds();
            server(p -> {
                p.setData(ProgressAttachments.PROGRESS, new PlayerProgress());
                p.removeData(PlayerPath.DATA);
                p.getInventory().clearContent();
                PathModule.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
            });
            t.check("somebody new gets nothing for free", done().isEmpty(), done());
            t.check("but all the advice", t.server(p -> PlayerPath.of(p).told().isEmpty()), "");
        });
    }

    private void openTab() {
        AdvancementHolder root = t.server(p -> advancement(p, "root"));
        t.player().connection.getAdvancements().setSelectedTab(t.player().connection.getAdvancements().get(root.id()), true);
        t.mc.setScreen(new AdvancementsScreen(t.player().connection.getAdvancements()));
    }

    /** The first drag only takes hold of the page. */
    private void drag(int down) {
        double x = t.mc.screen.width / 2.0;
        double y = t.mc.screen.height / 2.0;
        t.mc.screen.mouseDragged(x, y, 0, 0, 0);
        t.mc.screen.mouseDragged(x, y, 0, 0, down);
    }

    private Scene tab() {
        return new Scene("path-tab").at(-10, () -> {
            forgetDeeds();
            server(p -> Deeds.done(p, Deed.FORGE));
        }).at(0, () -> {
            t.check("one at a time", done().equals(EnumSet.of(Deed.FORGE)), done());
            openTab();
        }).until(1, "the tab is open", 20, hold(4)).at(1, () -> t.shot("start")).until(2, "seen", 20, hold(3)).at(2, () -> {
            t.mc.setScreen(null);
            server(p -> Arrays.stream(Deed.values()).forEach(d -> Deeds.done(p, d)));
        }).at(12, this::openTab).until(13, "the tab is open again", 20, hold(4)).at(13, () -> drag(300))
                .until(14, "dragged", 20, hold(3)).at(14, () -> {
                    t.shot("top");
                }).until(15, "seen", 20, hold(3)).at(15, () -> drag(-300)).until(16, "dragged", 20, hold(3)).at(16, () -> {
                    t.shot("bottom");
                }).until(17, "seen", 20, hold(3))
                .at(17, () -> {
                    t.mc.setScreen(null);
                    t.check("all can be earned", done().size() == Deed.values().length, done());
                    forgetDeeds();
                });
    }

    // ---- The map

    private Scene marks() {
        return new Scene("path-marks").at(-10, () -> {
            BlockPos at = BlockPos.containing(t.x, t.y, t.z);
            progress(p -> {
                p.addForge(GlobalPos.of(Level.OVERWORLD, at.offset(-22, 0, 18)));
                p.setLastSpark(GlobalPos.of(Level.OVERWORLD, at.offset(900, 0, -500)));
            });
            server(p -> {
                // Their guardians have fallen: otherwise the next look around says that they have not.
                ClearedPlaces.spent(p.serverLevel(), "doomforge:gorm", at.offset(-10, 0, -30));
                ClearedPlaces.spent(p.serverLevel(), "doomforge:oren", at.offset(-600, 0, -30));
            });
            server(p -> p.setData(PlayerPath.DATA, PlayerPath.veteran().with(Hint.GUIDE).with(Hint.FORMS).with(new KnownPlaces(List.of(
                    new Known(PlaceKind.TOWER, at.getX() + 30, at.getY(), at.getZ() + 20, false),
                    new Known(PlaceKind.FOUNDRY, at.getX() - 10, at.getY(), at.getZ() - 30, true),
                    new Known(PlaceKind.BASTION, at.getX() - 600, at.getY(), at.getZ() - 30, true),
                    new Known(PlaceKind.BASTION, at.getX() - 600, at.getY(), at.getZ() + 40, false))))));
        }).shots(t, 0).at(4, () -> t.tap(MapKeys.MAP)).shots(t, 8).at(10, () -> t.tap(MapKeys.MAP)).at(12, () -> t.tap(MapKeys.MAP))
                .at(60, () -> progress(p -> p.setLastSpark(GlobalPos.of(Level.OVERWORLD, BlockPos.containing(t.x + 20, t.y, t.z)))))
                .until(61, "once reached, the spark goes away", 60, () -> t.server(p -> ProgressAttachments.of(p).lastSpark().isEmpty()))
                .at(62, () -> {
                    BlockPos trap = BlockPos.containing(t.x + 700, t.y, t.z);
                    server(p -> {
                        ClearedPlaces.spent(p.serverLevel(), "doomforge:ysra", trap);
                        p.setData(PlayerPath.DATA, PlayerPath.veteran().with(Hint.GUIDE).with(Hint.FORMS).with(new KnownPlaces(List.of(
                                new Known(PlaceKind.TOWER, trap.getX() + 30, trap.getY(), trap.getZ() - 40, false),
                                new Known(PlaceKind.BASTION, trap.getX() + 30, trap.getY(), trap.getZ() - 40, false)))));
                    });
                }).at(110, () -> {
                    List<Known> places = t.server(p -> PlayerPath.of(p).places().all());
                    t.check("the tower whose guardian fell is cleared", places.getFirst().cleared(), places);
                    t.check("the bastion next to it is not", !places.getLast().cleared(), places);
                    t.check("the client knows", PlayerPath.of(t.player()).places().all().equals(places), "");
                });
    }

    // ---- The first minutes

    /** Each piece of advice comes by itself with what it is about, once. */
    private Scene hints() {
        Husk[] husk = new Husk[1];
        return new Scene("path-hints").at(-10, () -> {
            t.pitch = 0;
            server(p -> {
                p.setData(PlayerPath.DATA, new PlayerPath(KnownPlaces.NONE, Set.of()));
                p.setData(ProgressAttachments.PROGRESS, new PlayerProgress());
                ProgressAttachments.of(p).state().fillFlask(3);
                ProgressAttachments.sync(p);
            });
        }).at(12, () -> {
            t.check("only the guide is told without a reason", told().equals(Set.of(Hint.GUIDE)), told());
            t.shot("guide");
        })
                .at(13, () -> {
                    ClientProgress.clear();
                    t.give(0, new ItemStack(Items.IRON_SWORD));
                }).at(28, () -> expect(Hint.SWORD)).at(40, () -> t.shot("sword"))
                .at(42, () -> {
                    ClientProgress.clear();
                    husk[0] = t.spawn(EntityType.HUSK, 3, 1, false);
                    server(p -> p.hurt(p.damageSources().mobAttack(husk[0]), 2));
                }).at(56, () -> {
                    expect(Hint.DASH);
                    t.shot("dash");
                }).at(58, () -> {
                    ClientProgress.clear();
                    server(p -> CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults()));
                }).at(82, () -> {
                    expect(Hint.CRITICAL);
                    t.shot("critical");
                }).at(84, () -> {
                    ClientProgress.clear();
                    server(p -> {
                        p.setHealth(6);
                        p.getInventory().setItem(3, new ItemStack(ProgressRegistry.EMBER_FLASK.get()));
                        t.check("the flask holds something", EmberFlaskItem.charges(p) > 0, EmberFlaskItem.charges(p));
                    });
                }).at(108, () -> {
                    expect(Hint.FLASK);
                    t.shot("flask");
                }).at(110, () -> {
                    ClientProgress.clear();
                    progress(p -> p.addForge(GlobalPos.of(Level.OVERWORLD, BlockPos.containing(t.x + 30, t.y, t.z))));
                }).at(134, () -> {
                    expect(Hint.ROAD);
                    t.shot("road");
                }).at(136, () -> {
                    ClientProgress.clear();
                    server(p -> Hints.give(p, Hint.MURK));
                }).at(150, () -> t.shot("murk")).at(152, () -> {
                    ClientProgress.clear();
                    // As the Guide Ember does when its spark has gone: it leaves the mark that this is about.
                    progress(p -> p.setLastSpark(GlobalPos.of(Level.OVERWORLD, BlockPos.containing(t.x - 25, t.y, t.z + 20))));
                    server(p -> Hints.give(p, Hint.MAP));
                }).at(166, () -> t.shot("map")).at(168, () -> {
                    ClientProgress.clear();
                    server(p -> Hints.give(p, Hint.FORMS));
                    Set<Hint> before = told();
                    server(p -> Hints.give(p, Hint.MAP));
                    t.check("each of them once", before.equals(told()) && before.size() == Hint.values().length, before);
                });
    }

    private Set<Hint> told() {
        return t.server(p -> PlayerPath.of(p).told());
    }

    private void expect(Hint hint) {
        t.check("told about " + hint.id(), told().contains(hint), told());
    }

    /** The longest one, as it reads in Spanish, on a larger interface and behind a piece of news. */
    private Scene queue() {
        return new Scene("path-queue").at(0, () -> {
            t.interfaceScale(3);
            server(p -> {
                NoticePayload.send(p, NoticePayload.Kind.HINT, Component.literal("El camino"), Component.literal("Vuelve a usar el Ascua "
                        + "gu\u00eda: sabe lo que sigue. Con K ves tu \u00e1rbol donde sea; las ascuas se gastan en una fragua encendida."));
                NoticePayload.send(p, NoticePayload.Kind.EMBER, Component.literal("+1 ascua"), Component.literal("G\u00e1stala en el \u00e1rbol de cualquier fragua"));
            });
        }).shots(t, 30, 110);
    }

    // ---- What the ember says without a landscape to look at

    private Scene answers() {
        return new Scene("path-answers").at(0, () -> {
            BlockPos fire = BlockPos.containing(t.x + 60, t.y, t.z);
            ask("no forge and no ruins in this world", new PlayerProgress(), "guide.doomforge.no_structures", null);
            server(p -> p.serverLevel().setBlockAndUpdate(fire, ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, true)));
            PlayerProgress all = new PlayerProgress();
            all.addForge(GlobalPos.of(Level.OVERWORLD, fire));
            for (Seal seal : Seal.values()) {
                all.state().grant(seal);
            }
            ask("with the three seals, down", all, "guide.doomforge.door", fire);
            server(p -> {
                var won = new net.minecraft.nbt.CompoundTag();
                won.putInt("victories", 1);
                p.setData(DeepAttachments.DEEDS, DeepAttachments.read(won));
            });
            ask("after the ending and without hearts, the echo", all, "guide.doomforge.echo", fire);
            server(p -> p.serverLevel().removeBlock(fire, false));
            ask("a forge that is gone does not count", all, "guide.doomforge.no_structures", null);
        });
    }

    private void ask(String what, PlayerProgress progress, String words, BlockPos target) {
        GuideTargets.Answer answer = t.server(p -> {
            p.setData(ProgressAttachments.PROGRESS, progress);
            return Progress.guide().next(p);
        });
        BlockPos at = answer.target() == null ? null : answer.target().pos();
        t.check(what, words(answer.text()).equals(words) && Objects.equals(at, target), words(answer.text()) + " " + at);
    }

    // ---- What somebody new finds in the menus

    private Scene keys() {
        return new Scene("path-keys").at(0, () -> {
            List<KeyMapping> ours = Arrays.stream(t.mc.options.keyMappings).filter(k -> k.getCategory().contains("doomforge")).toList();
            t.check("all our keys are in the controls", ours.size() == 12, ours.size());
            for (KeyMapping key : ours) {
                t.check("it has a name", I18n.exists(key.getName()) && I18n.exists(key.getCategory()), I18n.get(key.getName()));
                List<String> same = new ArrayList<>();
                for (KeyMapping other : t.mc.options.keyMappings) {
                    if (other != key && other.getDefaultKey().equals(key.getDefaultKey())) {
                        same.add(other.getName());
                    }
                }
                // The owner chose left Ctrl for the dash and gave sprinting to a double tap (D-032). The two quick
                // spells share theirs with the toolbars that creative mode saves: the design of the core accepts it.
                List<String> chosen = switch (key.getName()) {
                    case "key.doomforge.dash" -> List.of("key.sprint");
                    case "key.doomforge.quick_1" -> List.of("key.loadToolbarActivator");
                    case "key.doomforge.quick_2" -> List.of("key.saveToolbarActivator");
                    default -> List.of();
                };
                t.check(key.getName() + " clashes with nothing it should not", same.equals(chosen), same);
            }
            KeyBindsScreen screen = new KeyBindsScreen(null, t.mc.options);
            t.mc.setScreen(screen);
            for (GuiEventListener child : screen.children()) {
                if (child instanceof KeyBindsList list) {
                    scroll(list);
                }
            }
        }).until(1, "the controls are open", 20, hold(4)).at(1, () -> t.shot("controls")).until(2, "seen", 20, hold(3))
                .at(2, () -> t.mc.setScreen(null));
    }

    /** To the first of our keys. */
    private static void scroll(KeyBindsList list) {
        int row = 0;
        String last = "";
        KeyMapping[] sorted = net.minecraft.client.Minecraft.getInstance().options.keyMappings.clone();
        Arrays.sort(sorted);
        for (KeyMapping key : sorted) {
            if (!key.getCategory().equals(last)) {
                last = key.getCategory();
                row++;
            }
            if (key.getCategory().contains("doomforge")) {
                break;
            }
            row++;
        }
        list.setScrollAmount((row - 1) * 20);
    }

    /**
     * What Minecraft asks anybody who makes a world with a dimension of a mod. It is its own question and there is no
     * clean way for a mod to answer it: here it is only looked at, and answered with "no".
     */
    private Scene experimental() {
        return new Scene("path-experimental").at(0, () -> CreateWorldScreen.openFresh(t.mc, null))
                .until(1, "the screen of a new world", 400, () -> t.mc.screen instanceof CreateWorldScreen).at(1, () -> press("selectWorld.create"))
                .until(2, "it asks before making it", 200, () -> t.mc.screen instanceof ConfirmScreen).until(3, "seen", 20, hold(3))
                .at(3, () -> {
                    t.check("the question of the experimental settings", t.mc.screen != null
                            && words(t.mc.screen.getTitle()).equals("selectWorld.warning.experimental.title"), t.mc.screen == null ? "no screen" : t.mc.screen.getTitle().getString());
                    t.shot("asks");
                }).until(4, "its picture", 200, () -> t.takenAt("asks") >= 0).at(4, () -> t.mc.setScreen(null)); // Many ticks may go by without a frame.
    }

    private void press(String words) {
        Screen screen = t.mc.screen;
        for (GuiEventListener child : List.copyOf(screen.children())) {
            if (child instanceof Button button && words(button.getMessage()).equals(words)) {
                button.onPress();
                return;
            }
        }
        t.check("there is a button " + words, false, screen.getTitle().getString());
    }

    // ---- The whole road, in a landscape

    private BlockPos spark;
    private String goal;
    private PlaceKind place;
    private BlockPos forge;
    private BlockPos trap;
    private long asked;
    private int askedAt;
    private double worstTick;
    private final TickCost cost = new TickCost();
    private int settled;
    private boolean thrown;

    /** The ember as a player uses it. How long it takes and what it costs the server is measured on the way. */
    private void throwEmber() {
        server(p -> {
            p.getInventory().selected = 0;
            p.getCooldowns().removeCooldown(ProgressRegistry.GUIDE_EMBER.get());
            ProgressAttachments.of(p).setLastSpark(null);
            ProgressAttachments.sync(p);
            askedAt = p.server.getTickCount();
        });
        t.player().getCooldowns().removeCooldown(ProgressRegistry.GUIDE_EMBER.get());
        t.player().getInventory().selected = 0;
        t.mc.setScreen(null);
        worstTick = 0;
        settled = 0;
        thrown = false;
        asked = System.nanoTime();
        t.tap(t.mc.options.keyUse);
    }

    private boolean answered() {
        return t.server(p -> {
            long[] times = p.server.getTickTimesNanos();
            for (int tick = Math.max(askedAt, p.server.getTickCount() - 5); tick < p.server.getTickCount(); tick++) {
                worstTick = Math.max(worstTick, times[Math.floorMod(tick, times.length)] / 1.0E6);
            }
            thrown |= p.getCooldowns().isOnCooldown(ProgressRegistry.GUIDE_EMBER.get());
            Optional<GlobalPos> last = ProgressAttachments.of(p).lastSpark();
            settled = last.isPresent() ? settled + 1 : 0;
            spark = last.map(GlobalPos::pos).orElse(null);
            return settled > 4; // The tick that answers has to be over to be measured.
        });
    }

    /** From tick {@code from} to {@code from + 4}: uses the ember and learns where it points. */
    private Scene ask(Scene scene, int from, Set<String> expected) {
        return scene.at(from - 3, () -> {
            // Away from whatever it is in front of: a forge would take the click.
            t.holdLook = false;
            t.player().setYRot(t.player().getYRot() + 180);
            t.player().setXRot(-35);
            server(p -> p.getInventory().setItem(0, new ItemStack(ProgressRegistry.GUIDE_EMBER.get()))); // It takes a tick to arrive.
        }).until(from - 1, "the ember is in the hand", 100, () -> t.player().getMainHandItem().is(ProgressRegistry.GUIDE_EMBER.get()))
                .at(from, this::throwEmber).until(from + 2, "the ember answers", 1200, this::answered).at(from + 2, () -> {
            double took = (System.nanoTime() - asked) / 1.0E6;
            GuideTargets.Answer again = t.server(p -> Progress.guide().next(p));
            goal = words(again.text()).replace("guide.doomforge.", "");
            place = PlaceKind.byId(goal).orElse(null);
            if (spark == null) {
                t.check("the ember was thrown", thrown, t.mc.screen + ", looking at " + t.mc.hitResult.getType());
                spark = t.server(p -> p.blockPosition());
            }
            t.check("it points to what comes next", expected.contains(goal), goal + " at " + spark.toShortString() + ", "
                    + Math.round(Math.hypot(spark.getX() - t.player().getX(), spark.getZ() - t.player().getZ())) + " blocks");
            t.check("without the game stopping", worstTick < 150, String.format(Locale.ROOT, "%.0f ms until the answer, the longest tick %.0f ms", took, worstTick));
        });
    }

    private void goTo(BlockPos at) {
        t.view(net.minecraft.client.CameraType.FIRST_PERSON);
        t.travel(at.getX() + 0.5, at.getY() + 4, at.getZ() + 0.5, GameType.CREATIVE);
    }

    private <T extends BlockEntity> List<T> around(ServerPlayer p, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (int i = -9; i <= 9; i++) {
            for (int j = -9; j <= 9; j++) {
                LevelChunk chunk = p.serverLevel().getChunkSource().getChunkNow(p.chunkPosition().x + i, p.chunkPosition().z + j);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(type::isInstance).map(type::cast).forEach(found::add);
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(e -> e.getBlockPos().distSqr(p.blockPosition())));
        return found;
    }

    private Scene road() {
        Scene scene = new Scene("path-road").inTerrain().at(-10, () -> {
            forgetDeeds();
            server(p -> {
                p.setData(ProgressAttachments.PROGRESS, new PlayerProgress());
                p.setData(PlayerPath.DATA, new PlayerPath(KnownPlaces.NONE, Set.of()));
                ProgressAttachments.sync(p);
            });
            t.travel(t.x + 600, 140, t.z, GameType.CREATIVE);
        }).until(-9, "the land is there", 2400, t::loaded);
        ask(scene, 2, Set.of("forge")).at(10, () -> t.shot("spark")).at(30, () -> t.shot("map-hint"));
        scene.at(32, () -> goTo(spark)).until(34, "the land is there", 2400, t::loaded).until(36, "the forge is on the map", 100, this::noticed)
                .at(37, this::toTheForge).at(46, () -> t.shot("cold-forge")).at(48, () -> t.tap(t.mc.options.keyUse))
                .at(52, () -> {
                    t.check("lit by hand", t.server(p -> ForgeBlock.isLit(p.serverLevel().getBlockState(forge))), forge);
                    t.check("the first advancement", done().contains(Deed.FORGE), done());
                    PacketDistributor.sendToServer(new ForgeRequestPayload(Action.LEARN, forge, Ability.DOUBLE_JUMP.ordinal(), Optional.empty()));
                }).at(58, () -> {
                    t.check("an ability bought", t.server(p -> ProgressAttachments.of(p).state().knows(Ability.DOUBLE_JUMP)), "");
                    t.check("and its advancement", done().contains(Deed.ABILITY), done());
                }).at(100, () -> t.mc.setScreen(null)).at(150, () -> t.shot("after"));
        int from = 200;
        for (int i = 0; i < Seal.values().length; i++) {
            guardian(scene, from, i + 1);
            from += 200;
        }
        return ending(scene, from);
    }

    /** The place is known now, and as one that still has something to do. */
    private boolean noticed() {
        return t.server(p -> PlayerPath.of(p).places().all().stream().anyMatch(k -> k.kind() == place && !k.cleared()
                && k.x() == spark.getX() && k.z() == spark.getZ()));
    }

    private void toTheForge() {
        forge = t.server(p -> BlockPos.withinManhattanStream(spark, 30, 12, 30)
                .filter(b -> p.serverLevel().getBlockState(b).getBlock() instanceof ForgeBlock).map(BlockPos::immutable).findFirst().orElse(null));
        t.check("there is a forge there", forge != null, forge);
        if (forge == null) {
            return;
        }
        Direction to = Direction.from2DDataValue(t.server(p -> RuinScenes.stand(p.serverLevel(), forge)));
        BlockPos from = forge.relative(to, 2);
        t.holdLook = false;
        server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(p.serverLevel(), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, to.getOpposite().toYRot(), 30);
        });
    }

    private static ResourceLocation idOf(PlaceKind place) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, place.seal().orElseThrow().name().toLowerCase(Locale.ROOT));
    }

    private boolean registered() {
        return BuiltInRegistries.ENTITY_TYPE.containsKey(idOf(place));
    }

    /** To the place of the next one and its seal. The fight is not played: it is left with one health and struck. */
    private void guardian(Scene scene, int from, int number) {
        ask(scene, from, Set.of("bastion", "tower", "foundry"));
        scene.at(from + 6, () -> goTo(spark)).until(from + 8, "the land is there", 2400, t::loaded)
                .until(from + 10, "the place is on the map", 100, this::noticed).at(from + 11, () -> {
                    Vec3 at = Vec3.atCenterOf(spark).add(0, 8, 0);
                    t.watch(at.add(38, 26, 38), at);
                }).until(from + 12, "it is drawn", 2400, t::loaded).at(from + 14, () -> t.shot(place.id())).at(from + 21, () -> {
                    t.view(net.minecraft.client.CameraType.FIRST_PERSON);
                    if (place == PlaceKind.FOUNDRY) {
                        goTo(hall());
                    }
                }).until(from + 22, "the land is there", 2400, t::loaded).at(from + 24, () -> {
                    trap = t.server(p -> around(p, EmberTrapEntity.class).stream().filter(e -> e.arena().isPresent())
                            .map(BlockEntity::getBlockPos).findFirst().orElse(null));
                    t.check("its guardian has a place", trap != null, trap);
                    if (trap == null) {
                        return;
                    }
                    server(p -> {
                        BlockPos in = entity(p).arena().orElseThrow().centre();
                        p.setGameMode(registered() ? GameType.SURVIVAL : GameType.CREATIVE);
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 4, false, false));
                        p.teleportTo(p.serverLevel(), in.getX() + 0.5, in.getY() + 0.1, in.getZ() + 5.5, 180, 0);
                    });
                }).until(from + 30, "it comes out", 1200, () -> !registered() || trap == null
                        || t.server(p -> entity(p) != null && entity(p).guardian().isPresent()))
                .at(from + 50, () -> t.shot(number + "-arena")).until(from + 52, "it falls", 1200, this::struckDown)
                .at(from + 54, () -> {
                    Seal seal = place.seal().orElseThrow();
                    t.check("the seal", t.server(p -> Progress.hasSeal(p, seal)), registered() ? seal + ", from the guardian left with one health"
                            : seal + ", by hand: " + idOf(place) + " is not in the game");
                    t.check("its advancement", done().contains(Deed.valueOf(seal.name())), done());
                }).at(from + 90, () -> goTo(spark)).until(from + 92, "the land is there", 2400, t::loaded)
                .until(from + 94, "the place is cleared", 200, () -> t.server(p -> PlayerPath.of(p).places().all().stream()
                        .anyMatch(k -> k.kind() == place && k.cleared())));
    }

    /** The last room of the foundry, which is far below and far from its mouth. */
    private BlockPos hall() {
        return t.server(p -> p.serverLevel().structureManager().startsForStructure(new ChunkPos(spark),
                s -> BuiltInRegistries.STRUCTURE_TYPE.getKey(s.type()).getPath().contains("foundry")).stream()
                .flatMap(start -> start.getPieces().stream()).filter(piece -> piece instanceof FoundryPiece room && room.room().kind() == RoomKind.HALL)
                .map(piece -> piece.getBoundingBox().getCenter()).findFirst().orElse(spark));
    }

    private EmberTrapEntity entity(ServerPlayer p) {
        return p.serverLevel().getBlockEntity(trap) instanceof EmberTrapEntity e ? e : null;
    }

    private boolean struckDown() {
        Seal seal = place.seal().orElseThrow();
        return t.server(p -> {
            if (!registered() || trap == null) {
                Progress.award(p, EmberSource.valueOf(seal.name()));
                Progress.grantSeal(p, seal);
                if (trap != null) {
                    EmberTraps.spend(p.serverLevel(), trap);
                }
                return true;
            }
            EmberTrapEntity here = entity(p);
            if (here != null && here.guardian().map(p.serverLevel()::getEntity).orElse(null) instanceof LivingEntity boss && boss.isAlive()) {
                boss.setHealth(1);
                boss.invulnerableTime = 0;
                boss.hurt(boss.damageSources().playerAttack(p), 100);
            }
            return Progress.hasSeal(p, seal);
        });
    }

    private Scene ending(Scene scene, int from) {
        ask(scene, from, Set.of("door")).at(from + 6, () -> t.check("the forge of the beginning", spark.equals(forge), spark))
                .at(from + 7, () -> goTo(forge)).until(from + 9, "the land is there", 2400, t::loaded).at(from + 10, this::toTheForge)
                .at(from + 20, () -> PacketDistributor.sendToServer(new ForgeRequestPayload(Action.DESCEND, forge, 0, Optional.empty())))
                .until(from + 22, "the way down", 400, () -> Hall.is(t.mc.level) && t.server(p -> Hall.is(p.level()) && DeepHall.smith() != null))
                .at(from + 60, () -> {
                    t.check("the way down has its advancement", done().contains(Deed.DEEP_FORGE), done());
                    t.shot("deep");
                    GuideTargets.Answer answer = t.server(p -> Progress.guide().next(p));
                    t.check("down there the ember has nothing to say", words(answer.text()).equals("guide.doomforge.other_dimension"), words(answer.text()));
                    server(p -> {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 4, false, false));
                        p.connection.teleport(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z + 9, 180, 5);
                        Vhal vhal = DeepHall.smith();
                        vhal.obey(true);
                        vhal.hurt(vhal.damageSources().playerAttack(p), 1);
                    });
                }).at(from + 115, () -> share(0.6F)).at(from + 185, () -> share(0.3F)).at(from + 268, () -> server(p -> {
                    // The fight is not played: from form to form, and with one health at the end of his last blow.
                    Vhal vhal = DeepHall.smith();
                    vhal.moveTo(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z + 3, 0, 0);
                    vhal.setHealth(vhal.getMaxHealth() * 0.1F);
                    vhal.perform(vhal.blows().judgement(), p);
                })).at(from + 282, () -> server(p -> {
                    Vhal vhal = DeepHall.smith();
                    vhal.endJudgement();
                    vhal.setHealth(1);
                    vhal.invulnerableTime = 0;
                    vhal.hurt(vhal.damageSources().playerAttack(p), 60);
                })).until(from + 300, "the ending", 800, () -> t.server(p -> DeepHall.open()))
                .at(from + 302, () -> {
                    Set<Deed> done = done();
                    t.check("Vhal has fallen, and without a drink", done.contains(Deed.VHAL) && done.contains(Deed.VHAL_DRY), done);
                    server(p -> p.connection.teleport(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z + 23.6, 180, 0));
                }).until(from + 304, "back in the world", 400, () -> t.mc.level.dimension() == Level.OVERWORLD
                        && t.server(p -> p.level().dimension() == Level.OVERWORLD))
                .until(from + 306, "the land is there", 2400, t::loaded).at(from + 310, () ->
                        t.check("the Murk is golden", t.server(p -> Murk.golden(p.level())), ""));
        return ask(scene, from + 350, Set.of("heart", "echo")).at(from + 356, () -> t.shot("what-is-left"))
                .at(from + 370, () -> goTo(spark)).until(from + 372, "the land is there", 2400, t::loaded).at(from + 410, () -> {
                    t.shot("heart");
                    server(p -> MurkWorld.reset(p.server));
                    saved();
                });
    }

    private void share(float health) {
        server(p -> DeepHall.smith().setHealth(DeepHall.smith().getMaxHealth() * health));
    }

    /** The forge of the beginning is far behind by now: what is saved of it says what is there and what is not. */
    private void saved() {
        server(p -> {
            PlaceSearch.Found found = new PlaceSearch(p.serverLevel(), forge, 200, List.of(new Road.Leg(PlaceKind.FORGE, 1)),
                    (k, at) -> false, List.of()).next().orElseThrow();
            boolean loaded = p.serverLevel().getChunkSource().getChunkNow(found.chunk().x, found.chunk().z) != null;
            PlaceSearch search = new PlaceSearch(p.serverLevel(), forge, 200, List.of(), (k, at) -> false, List.of());
            t.check("a place that was left behind is still there", search.isThere(found).join(), "loaded: " + loaded);
            Structure other = p.server.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .get(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, PlaceKind.TOWER.structure()));
            t.check("and land that was made without one does not get it", other != null && !search.isThere(
                    new PlaceSearch.Found(PlaceKind.TOWER, found.at(), found.chunk(), other)).join(), other);
        });
    }

    /** Whoever keeps using the ember while it looks still gets their answer. */
    private Scene again() {
        int[] first = new int[1];
        return new Scene("path-again").inTerrain().at(0, () -> {
            first[0] = 0;
            server(p -> new PathGuide().ask(p, answer -> first[0]++));
        }).during(1, 100, () -> server(p -> {
            if (first[0] == 0) {
                new PathGuide().ask(p, answer -> { });
            }
        })).at(101, () -> t.check("the first question is answered", first[0] == 1, first[0]));
    }

    /** With no more ruins in new land, those that stand are still there. */
    private Scene standing() {
        BlockPos[] told = new BlockPos[1];
        return new Scene("path-standing").inTerrain().at(0, () -> {
            told[0] = t.server(p -> new PathGuide().next(p).target()).pos();
            t.travel(told[0].getX(), 140, told[0].getZ(), GameType.CREATIVE);
        }).until(4, "the land is there", 2400, t::loaded).at(30, () -> {
            build(false);
            try {
                GlobalPos now = t.server(p -> new PathGuide().next(p).target());
                t.check("the ember still knows of it", now != null && now.pos().equals(told[0]), told[0] + " " + now);
                boolean more = t.server(p -> {
                    PlaceSearch far = new PlaceSearch(p.serverLevel(), told[0].offset(5000, 0, 5000), 3000,
                            List.of(new Road.Leg(PlaceKind.TOWER, 1)), (k, at) -> false, List.of());
                    return far.isThere(far.next().orElseThrow()).join();
                });
                t.check("and of none where nobody has been", !more, more);
            } finally {
                build(true);
            }
        });
    }

    private static void build(boolean ruins) {
        try {
            var field = dev.doomforge.config.RuinConfig.class.getDeclaredField("structures");
            field.setAccessible(true);
            ((net.neoforged.neoforge.common.ModConfigSpec.BooleanValue) field.get(null)).set(ruins);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The longest of the searches of the ember, the one that goes through everything within reach. The game must not notice. */
    private Scene everything() {
        CompletableFuture<String> told = new CompletableFuture<>();
        return new Scene("path-all").inTerrain().at(0, () -> {
            t.server(p -> {
                cost.clear();
                return null;
            });
            t.server(p -> {
                List<PlaceSearch> searches = Stream.of(PlaceKind.HEART, PlaceKind.FOUNDRY).map(kind -> new PlaceSearch(p.serverLevel(), BlockPos.ZERO,
                        GuideTargets.RANGE, List.of(new Road.Leg(kind, 1)), (k, at) -> false, List.of())).toList();
                return CompletableFuture.supplyAsync(() -> {
                    StringBuilder all = new StringBuilder();
                    for (int i = 0; i < searches.size(); i++) {
                        long start = System.nanoTime();
                        int count = 0;
                        while (searches.get(i).next().isPresent()) {
                            count++;
                        }
                        all.append(String.format(Locale.ROOT, "%d are all of %s, in %.0f ms; ", count, i == 0 ? "the hearts" : "the foundries", (System.nanoTime() - start) / 1.0E6));
                    }
                    return all.toString();
                }, Util.backgroundExecutor()).thenAccept(told::complete);
            });
        }).until(1, "all of them are known", 2400, told::isDone).at(2, () -> t.check("without the game stopping", cost.counted() > 100 && cost.worst() < 100, told.getNow("too long; ") + cost));
    }

    /** Out of the world a moment after reaching land that is still being made. */
    private Scene leave() {
        double[] took = new double[1];
        return new Scene("path-leave").inTerrain().at(0, () -> t.travel(t.x + 5000, 140, t.z + 5000, GameType.CREATIVE)).at(8, () -> {
            long start = System.nanoTime();
            t.leaveAndComeBack();
            took[0] = (System.nanoTime() - start) / 1.0E9;
        }).until(9, "back inside", 1200, () -> t.mc.player != null && t.mc.level != null).at(20, () ->
                t.check("it closes and opens again soon", took[0] < 30, String.format(Locale.ROOT, "%.1f s", took[0])));
    }
}
