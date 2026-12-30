package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.rival.RuneKnight;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.lwjgl.glfw.GLFW;

/** The arena that {@code runArena} opens for a person, played here by the robot, with its panel and its stations. */
final class ArenaRoomScenes {
    private static final String PREFIX = "arena-room";
    /** Far enough from where the other scenes play for them never to see it. */
    private static final int FAR = 320;
    private static final int LOADS_WITHIN = 600;
    /** From the wall of the panel to whoever uses it. */
    private static final double AT_THE_PANEL = ArenaRoom.PANEL + 2.2;

    private final Playtest t;
    private final ArenaFall fall = new ArenaFall();
    private final List<Mob> before = new ArrayList<>();
    /** What the master began: the blow, its warning and when. */
    private final List<String> lesson = new ArrayList<>();
    private final List<Integer> rests = new ArrayList<>();
    private final List<String> readings = new ArrayList<>();
    private volatile ArenaGame game;
    private Blow last;
    /** Server time of the last tick the master was busy: the robot's own ticks can fall behind it. */
    private long busyAt;
    private int fellAt;
    /** The land goes away under the zombies as soon as the player is back. */
    private volatile boolean landGoes;
    private BlockPos under;

    ArenaRoomScenes(Playtest t) {
        this.t = t;
        NeoForge.EVENT_BUS.addListener(this::onRespawn);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (game != null && t.playing(PREFIX)) {
                game.tick(e.getServer().getPlayerList().getPlayers().getFirst());
            }
        });
    }

    private void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (landGoes) {
            landGoes = false;
            under = game.foes().stream().min(Comparator.comparingDouble(event.getEntity()::distanceToSqr)).orElseThrow().blockPosition();
            landUnderTheZombies(Visibility.HIDDEN);
        }
    }

    List<Scene> all() {
        return Scene.tagged("core", "c1", List.of(panel(), levers(), post(), postNow(), master(), platform(), falls(false), falls(true)));
    }

    // Helpers.

    /** The room is there from tick 0 on, with the player in it. */
    private Scene scene(String name) {
        return new Scene(name).at(-11, () -> {
            t.holdLook = false;
            t.travel(t.x + FAR, t.y, t.z, GameType.SURVIVAL);
        }).until(-6, "the land for the room is there", LOADS_WITHIN, t::loaded).at(-6, () -> t.server(p -> {
            rule(GameRules.RULE_KEEPINVENTORY, true);
            game = new ArenaGame(p.serverLevel(), p.blockPosition());
            return null;
        }));
    }

    private void leave() {
        game = null;
        ArenaSettings.standard();
        t.server(p -> {
            rule(GameRules.RULE_KEEPINVENTORY, false);
            return null;
        });
    }

    private void rule(GameRules.Key<GameRules.BooleanValue> rule, boolean on) {
        t.mc.getSingleplayerServer().getGameRules().getRule(rule).set(on, t.mc.getSingleplayerServer());
    }

    private void stand(double x, double z, float yaw, float pitch) {
        t.server(p -> {
            Vec3 at = game.room.place(x, 0, z);
            p.teleportTo(p.serverLevel(), at.x, at.y, at.z, yaw, pitch);
            return null;
        });
    }

    /** Goes up to a button or a lever of the panel, looks at it and presses it as a person would. */
    private void use(Scene scene, int tick, int x) {
        scene.at(tick, () -> stand(x + 0.5, AT_THE_PANEL, 180, 3)).at(tick + 5, () -> t.tap(t.mc.options.keyUse));
    }

    private void begin(ArenaStation station) {
        t.server(p -> {
            game.begin(station);
            return null;
        });
    }

    /** What is written over the hotbar. */
    private String overlay() {
        try {
            var field = Gui.class.getDeclaredField("overlayMessageString");
            field.setAccessible(true);
            return field.get(t.mc.gui) instanceof Component text ? text.getString() : "";
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Mob> mobsInside() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(Mob.class, game.room.inside().inflate(2)));
    }

    private boolean atStart() {
        return t.server(p -> p.position().distanceTo(game.room.place(0, 0, -6)) < 0.1);
    }

    // Scenes.

    /** The room as it is built, and its buttons one after another. */
    private Scene panel() {
        Scene scene = scene(PREFIX).at(4, () -> {
            t.check("24 by 24 blocks between walls of five, without a roof", t.server(p -> built(p.serverLevel())), "");
            t.check("the player begins in their place", atStart(), t.player().position());
            t.check("armed", t.server(p -> p.getMainHandItem().is(GearItems.VESPERITE_SWORD.get())
                    && p.getArmorValue() == 15 && p.getInventory().getItem(8).is(Items.WRITTEN_BOOK)), "");
            t.shot("start");
        }).at(6, () -> stand(-1.5, -4.5, 180, 0)).at(12, () -> t.shot("panel"));
        int tick = 14;
        // With zombies after the player the sword wants the key too, and the panel still listens.
        for (ArenaStation station : ArenaStation.values()) {
            scene.at(tick, () -> {
                before.clear();
                before.addAll(mobsInside());
                t.server(p -> {
                    p.setHealth(5);
                    Stamina.spend(p, 6);
                    CombatAttachments.data(p).streak.charge(p.level().getGameTime(), GuardConfig.critical(WeaponKind.NORMAL));
                    return null;
                });
            });
            use(scene, tick + 1, station.button);
            String name = station.name().toLowerCase(Locale.ROOT);
            scene.at(tick + 11, () -> {
                List<Mob> now = mobsInside();
                t.check(name + ": its button brings it", game.station() == station, game.station());
                t.check(name + ": only its own are there", now.size() == game.foes().size() && now.containsAll(game.foes())
                        && now.stream().noneMatch(before::contains), now);
                t.check(name + ": the right ones", right(station), game.foes());
                t.check(name + ": back in place", atStart(), t.player().position());
                t.check(name + ": whole again", t.server(p -> p.getHealth() == p.getMaxHealth()) && t.stamina() == Stamina.tuning(t.player()).max()
                        && t.server(CombatAttachments::streak) == 0, t.server(p -> p.getHealth()) + " " + t.stamina());
            }).at(tick + 14, () -> t.shot(name));
            tick += 40;
        }
        return scene.at(tick, () -> begin(ArenaStation.EMPTY)).at(tick + 2, () -> t.player().getInventory().selected = 8)
                .at(tick + 5, () -> t.tap(t.mc.options.keyUse)).at(tick + 9, () -> {
                    t.check("the book opens", t.mc.screen instanceof BookViewScreen, t.mc.screen);
                    t.shot("book");
                }).at(tick + 11, () -> t.mc.screen.keyPressed(GLFW.GLFW_KEY_PAGE_DOWN, 0, 0))
                .at(tick + 13, () -> t.shot("questions")).at(tick + 15, () -> t.mc.setScreen(null)).at(tick + 16, this::leave);
    }

    private boolean built(ServerLevel level) {
        ArenaRoom room = game.room;
        return level.getBlockState(room.block(-12, -1, -12)).is(Blocks.SMOOTH_QUARTZ)
                && level.getBlockState(room.block(11, -1, 11)).is(Blocks.SMOOTH_STONE)
                && level.getBlockState(room.block(-13, 4, 0)).is(Blocks.STONE_BRICKS)
                && level.getBlockState(room.block(12, 4, 0)).is(Blocks.STONE_BRICKS)
                && level.getBlockState(room.block(0, 4, 12)).is(Blocks.STONE_BRICKS)
                && level.getBlockState(room.block(0, 4, -13)).is(Blocks.STONE_BRICKS)
                && level.getBlockState(room.block(8, 3, -3)).is(Blocks.SMOOTH_QUARTZ) && level.getBlockState(room.block(8, 4, -3)).isAir()
                && level.getBlockState(room.block(11, 3, -4)).is(Blocks.STONE_BRICK_STAIRS)
                && level.getBlockState(room.block(-13, 5, 0)).isAir() && level.canSeeSky(room.block(0, 0, 0));
    }

    private boolean right(ArenaStation station) {
        List<Mob> foes = game.foes();
        return switch (station) {
            case EMPTY -> foes.isEmpty();
            case POST -> foes.size() == 1 && foes.getFirst() instanceof ArenaPost;
            case MASTER -> foes.size() == 1 && foes.getFirst() instanceof MasterKnight;
            case ZOMBIES, AIR -> foes.size() == 3 && foes.stream().allMatch(m -> m.getType() == EntityType.ZOMBIE);
            case KNIGHT -> foes.size() == 1 && foes.getFirst().getClass() == RuneKnight.class;
        };
    }

    private Scene levers() {
        Scene scene = scene(PREFIX + "-levers").at(2, () -> {
            t.check("it opens with the new combat", ServerConfig.newCore() && ClientConfig.impactPause() == 1,
                    ServerConfig.newCore() + " " + ClientConfig.impactPause());
            begin(ArenaStation.POST);
        });
        use(scene, 4, ArenaRoom.NOW_LEVER);
        scene.at(15, () -> {
            t.check("up: before", !ServerConfig.newCore(), overlay());
            t.check("and the station begins again", atStart() && game.station() == ArenaStation.POST, t.player().position());
            t.shot("before");
        });
        use(scene, 18, ArenaRoom.NOW_LEVER);
        scene.at(29, () -> t.check("down: now", ServerConfig.newCore(), overlay()));
        pause(scene, 32, 0, 0);
        pause(scene, 44, 0, 1);
        pause(scene, 56, 1, 2);
        return scene.at(68, () -> t.shot("double")).at(70, this::leave).at(71, () -> t.check("nothing stays changed",
                !ServerConfig.newCore() && ClientConfig.impactPause() == 1, ""));
    }

    private void pause(Scene scene, int tick, int lever, int expected) {
        use(scene, tick, ArenaRoom.PAUSE_LEVERS.get(lever));
        scene.at(tick + 10, () -> t.check("the pause is now " + expected, ClientConfig.impactPause() == expected, overlay()));
    }

    /** Mashing the button against the post with today's combat: what it reads, and that it neither moves nor falls. */
    private Scene post() {
        Scene scene = scene(PREFIX + "-post").at(-2, () -> begin(ArenaStation.POST));
        use(scene, 0, ArenaRoom.NOW_LEVER);
        return scene.at(12, readings::clear).at(13, () -> stand(0, 2, 0, 0)).during(20, 70, () -> {
            t.tap(t.mc.options.keyAttack);
            String now = overlay();
            if (now.contains("postura") && (readings.isEmpty() || !readings.getLast().equals(now))) {
                readings.add(now);
            }
        }).at(43, () -> t.shot("reading")).at(44, () -> t.orbit(120, 14, 4.5)).at(47, () -> t.shot("side")).at(80, () -> {
            Mob post = game.foes().getFirst();
            // The client asks for the critical when the third hit ends. If it gets there late, another hit has begun.
            t.check("it reads ticks and posture", readings.size() >= 4 && readings.subList(0, 3).equals(
                    List.of("primer golpe · postura 8", "8 ticks · postura 8", "10 ticks · postura 12"))
                    && readings.stream().skip(3).limit(2).anyMatch(r -> r.matches("1[1-4] ticks · postura 60")), readings);
            t.check("it has not moved", post.position().distanceTo(game.room.place(0, 0, 4)) < 0.01, post.position());
            t.check("nor lost health", t.health(post) == post.getMaxHealth(), t.health(post));
        }).at(82, this::leave);
    }

    /** With the new combat: three presses on the beat and the strike of a dash. */
    private Scene postNow() {
        return scene(PREFIX + "-post-now").at(-2, () -> begin(ArenaStation.POST)).at(4, () -> {
            readings.clear();
            t.mc.gui.setOverlayMessage(Component.empty(), false); // What the scene before left there.
        }).at(5, () -> stand(0, 2, 0, 0)).at(40, () -> stand(0, -1, 0, 0))
                .at(8, () -> t.orbit(120, 14, 4.5)).at(12, () -> t.tap(t.mc.options.keyAttack)).at(17, () -> t.tap(t.mc.options.keyAttack))
                .at(24, () -> t.tap(t.mc.options.keyAttack)).at(48, () -> t.press(t.mc.options.keyUp)).at(49, () -> t.tap(MobilityKeys.DASH))
                .at(51, () -> t.tap(t.mc.options.keyAttack)).at(56, () -> t.release(t.mc.options.keyUp)).during(13, 64, () -> {
                    String now = overlay();
                    if (now.contains("postura") && (readings.isEmpty() || !readings.getLast().equals(now))) {
                        readings.add(now);
                    }
                }).shots(t, 14, 23, 33, 59).at(66, () -> t.check("it says what is on the beat, and what each strike takes",
                        readings.size() == 4 && readings.subList(0, 3).equals(List.of("primer golpe · postura 8",
                                "7 ticks · A COMPÁS · postura 12", "9 ticks · A COMPÁS · postura 18"))
                                && readings.get(3).matches("2\\d ticks · postura 12"), readings)).at(68, this::leave);
    }

    /** One lesson and the beginning of the next, seen from whoever takes it and never answers. */
    private Scene master() {
        return scene(PREFIX + "-master").at(0, () -> {
            lesson.clear();
            rests.clear();
            last = null;
            busyAt = 0;
            begin(ArenaStation.MASTER);
        }).at(2, () -> stand(0, 0, 0, 0)).during(3, 420, this::watchLesson).at(150, () -> t.film(game.room.place(7, 3, -6), game.room.place(0, 1, 1)))
                .shots(t, 20, 60, 100, 160, 220).at(421, () -> {
                    List<String> expected = List.of(KnightBlows.STRONG + " 16", KnightBlows.SLASH_2 + " 12 high",
                            KnightBlows.THRUST + " 20", KnightBlows.SLASH_1 + " 11", KnightBlows.SLASH_2 + " 10 high",
                            KnightBlows.SLASH_3 + " 10", KnightBlows.STRONG + " 16");
                    t.check("always the same lesson", lesson.size() >= expected.size()
                            && lesson.subList(0, expected.size()).equals(expected), lesson);
                    t.check("with a rest of thirty ticks", rests.size() >= 4 && rests.stream().allMatch(r -> r >= 30 && r <= 40), rests);
                }).at(422, () -> t.server(p -> {
                    MasterKnight master = (MasterKnight) game.foes().getFirst();
                    master.setHealth(40);
                    for (int i = 0; i < 3; i++) {
                        master.onParried(p);
                    }
                    return null;
                })).at(426, () -> {
                    MasterKnight master = (MasterKnight) game.foes().getFirst();
                    t.check("three parries break it, and it is whole again", t.server(p -> master.stance() == Stance.BROKEN
                            && master.getHealth() == master.getMaxHealth()), master.stance() + " " + t.health(master));
                    t.shot("broken");
                }).at(428, this::leave);
    }

    /** Up its stairs on foot, off its edge and a roll at the bottom. */
    private Scene platform() {
        boolean[] rolled = new boolean[1];
        return scene(PREFIX + "-platform").at(0, () -> {
            rolled[0] = false;
            begin(ArenaStation.AIR);
        }).at(2, () -> stand(10, -9, 0, 0)).at(3, () -> t.film(game.room.place(0, 5, -10), game.room.place(9, 2, -2)))
                .at(5, () -> t.server(p -> {
                    p.setInvulnerable(true); // Not of the zombies, this time.
                    game.foes().forEach(foe -> foe.setNoAi(true));
                    return null;
                })).at(6, () -> t.press(t.mc.options.keyUp)).at(24, () -> t.shot("stairs")).at(50, () -> {
                    t.release(t.mc.options.keyUp);
                    double up = t.player().getY() - game.room.place(0, 0, 0).y;
                    t.check("the stairs go up to it", up == ArenaRoom.PLATFORM_HEIGHT, up);
                    t.shot("up");
                }).at(52, () -> t.server(p -> {
                    Vec3 at = game.room.place(9.5, ArenaRoom.PLATFORM_HEIGHT, 0);
                    p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 90, 0);
                    p.setInvulnerable(false);
                    return null;
                })).at(54, () -> t.press(t.mc.options.keyUp)).during(55, 90, () -> {
                    if (!rolled[0] && t.player().getDeltaMovement().y < -0.2
                            && ArenaAirScenes.fallsIn(t.player(), game.room.place(0, 0, 0).y) == 1) {
                        rolled[0] = true;
                        t.tap(t.mc.options.keyShift);
                        t.shot("falling");
                    } else if (rolled[0] && t.player().getBbHeight() < 1) {
                        t.shot("rolling");
                    }
                }).at(91, () -> {
                    t.release(t.mc.options.keyUp);
                    // Four blocks hurt by one, and a fifth of that is still one.
                    t.check("and whoever falls from it can roll", rolled[0] && MobilityAttachments.state(t.player()).lastMove() == MobilityMove.ROLL,
                            MobilityAttachments.state(t.player()).lastMove());
                    t.shot("after");
                }).at(93, this::leave);
    }

    private void watchLesson() {
        t.server(p -> {
            p.setHealth(p.getMaxHealth());
            MasterKnight master = (MasterKnight) game.foes().getFirst();
            Strikes strikes = Strikes.of(master);
            Blow now = strikes.blow();
            if (now == null) {
                if (master.onBlow(p, BlowKind.COMBO, WeaponKind.NORMAL, 0) != BlowResult.LANDS) {
                    lesson.add("covers");
                }
            } else if (now != last) {
                if (last == null && !lesson.isEmpty()) {
                    rests.add((int) (p.level().getGameTime() - busyAt));
                }
                lesson.add(now.id() + " " + now.windup() + (now.shape().from() > 0 ? " high" : ""));
            }
            if (now != null) {
                busyAt = p.level().getGameTime();
            }
            last = now;
            return null;
        });
    }

    /** The part of the land with the zombie nearest to the player: Minecraft lets go of it, or takes it back. */
    private void landUnderTheZombies(Visibility seen) {
        t.server(p -> {
            try {
                var field = ServerLevel.class.getDeclaredField("entityManager");
                field.setAccessible(true);
                ((PersistentEntitySectionManager<?>) field.get(p.serverLevel())).updateChunkStatus(new ChunkPos(under), seen);
                return null;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /**
     * Falling: twenty ticks down, up again without a key, and the station from the beginning.
     *
     * @param late whoever comes back to life takes a moment to hold the land around them, and Minecraft may put a part of
     *             it away meanwhile, with its zombies: they come back from the disk once the new ones are there
     */
    private Scene falls(boolean late) {
        Scene scene = scene(PREFIX + "-falls" + (late ? "-late" : ""));
        if (late) {
            scene.at(59, () -> landGoes = true).at(86, () -> landUnderTheZombies(Visibility.TICKING));
        }
        return scene.at(0, () -> {
            fellAt = 0;
            begin(ArenaStation.ZOMBIES);
        }).at(60, () -> {
            t.check("zombies do not burn at noon", t.server(p -> game.foes().stream().noneMatch(Entity::isOnFire)), "");
            before.clear();
            before.addAll(game.foes());
            t.shot("zombies");
            t.server(p -> p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE));
        }).during(61, 110, () -> {
            fall.tick(t.player());
            fellAt += t.player().isDeadOrDying() ? 1 : 0;
        }).at(70, () -> {
            t.check("the player has fallen", t.player().isDeadOrDying(), t.player().getHealth());
            t.shot("down");
        }).at(100, () -> {
            t.check("up again by themselves", !t.player().isDeadOrDying() && fellAt >= ArenaFall.DOWN_TICKS
                    && fellAt <= ArenaFall.DOWN_TICKS + 5 && t.mc.screen == null, fellAt + " ticks");
            t.check("with other zombies", game.station() == ArenaStation.ZOMBIES && mobsInside().size() == 3
                    && mobsInside().stream().noneMatch(before::contains), mobsInside());
            t.check("and armed", t.server(p -> p.getMainHandItem().is(GearItems.VESPERITE_SWORD.get())), "");
            t.shot("again");
        }).at(112, () -> t.server(p -> {
            game.foes().forEach(Entity::kill);
            return null;
        })).at(115, () -> {
            t.check("it says when they are beaten", overlay().equals(ArenaTexts.beaten().getString()), overlay());
            t.shot("beaten");
        }).at(116, () -> stand(0, 14, 0, 0)).at(120, () -> t.check("over the wall there is a way back", atStart(), t.player().position()))
                .at(122, this::leave);
    }
}
