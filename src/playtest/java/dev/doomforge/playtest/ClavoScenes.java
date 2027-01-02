package dev.doomforge.playtest;

import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.path.PathGuide;
import dev.doomforge.place.core.BridgeSite;
import dev.doomforge.place.core.BridgeSite.Piece;
import dev.doomforge.playtest.Reflex.Move;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.BridgeBuilder;
import dev.doomforge.rival.Clavo;
import dev.doomforge.rival.ClavoBridge;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RivalRecord;
import dev.doomforge.rival.core.ClavoBlows;
import dev.doomforge.rival.core.ClavoMind;
import dev.doomforge.rival.core.ClavoRound;
import dev.doomforge.rival.core.ClavoTuning;
import dev.doomforge.rival.core.Mood;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.SagaRecord;
import dev.doomforge.saga.SagaWorld;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.saga.core.Site;
import dev.doomforge.saga.core.Story;
import dev.doomforge.story.Missions;
import dev.doomforge.story.client.StoryLines;
import dev.doomforge.story.core.Mission;
import dev.doomforge.story.net.LinePayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** Clavo and his bridge: the duel done well, badly and by halves, where the bridge may stand, and what is left of it all. */
final class ClavoScenes {
    private static final int HOUSES = 200;
    /** Ticks of the longest duel there is, with every round failed three times. */
    private static final int LONGEST = 2400;
    private static final int LONG = 10;
    private static final int WIDE = 2;

    /** How somebody fights him. */
    private enum Way { WELL, STANDING, STEPPING }

    private final Playtest t;
    private final Options keys;
    private BridgeSite site;
    /** A new blow of his: it is answered once. */
    private boolean answered;
    private final Set<String> said = new LinkedHashSet<>();
    private final Map<Stance, Integer> stances = new EnumMap<>(Stance.class);
    /** Pictures to take, and in how many ticks: a line takes some to be read. */
    private final Map<String, Integer> later = new LinkedHashMap<>();
    private float least;
    private float leastOfHis;
    private boolean died;
    private long began;
    private int waited;

    ClavoScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c1", List.of(looks(), poses(), blows(), duel("clavo-bridge", Way.WELL, "en_us", true), duel("clavo-spanish", Way.WELL, "es_es", true),
                duel("clavo-clumsy", Way.STANDING, "en_us", true), duel("clavo-old-core", Way.STANDING, "en_us", false), noGuard(), leaves(), dies(),
                falls(), far(), noDeck(), relog(), others(), houses().tags("mundo"), homes().tags("mundo"), lanterns().tags("mundo"), off().tags("mundo"), land().tags("mundo"),
                together().tags("pair"), late().tags("pair")));
    }

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    // ---- The bridge and the way to it

    /** The saga on, somebody with a sword, and a bridge asked for from the usual place. */
    private Scene scene(String name) {
        return new Scene(name).at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            begin();
            t.check("there will be a bridge", t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z))), "");
        }).until(-10, "the bridge is built", 600, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(-9, this::found);
    }

    private void begin() {
        t.holdLook = false;
        t.give(0, new ItemStack(Items.IRON_SWORD));
        said.clear();
        stances.clear();
        later.clear();
        answered = false;
        died = false;
        waited = 0;
        least = 100;
        leastOfHis = 1000;
    }

    private void found() {
        site = t.server(p -> ClavoBridge.bridge(p.server)).orElseThrow();
        double far = Math.hypot(site.x() - Math.floor(t.x), site.z() - Math.floor(t.z));
        t.check("between 60 and 240 blocks from the forge", far >= 60 && far <= 240, far);
        t.check("the saga knows where it is", t.server(p -> SagaWorld.site(p.server, Site.BRIDGE)).equals(t.server(p -> ClavoBridge.site(p.server))), site);
    }

    /** Along the bridge from its middle, across it, and over where one stands on it. */
    private Vec3 at(double along, double across, double up) {
        return new Vec3(site.x() + 0.5 + (site.alongX() ? along : across), site.floor() + up, site.z() + 0.5 + (site.alongX() ? across : along));
    }

    private void go(double along) {
        server(p -> {
            Vec3 at = at(along, 0, 0);
            double y = Math.abs(along) > LONG ? p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z)) : at.y;
            p.connection.teleport(at.x, y, at.z, yaw(at, at(0, 0, 0)), 5);
        });
    }

    private static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x)) - 90;
    }

    private void film(double along, double across, double up, double atAlong, double atUp) {
        t.film(at(along, across, up), at(atAlong, 0, atUp));
    }

    /** From the side, wherever the duel has ended. */
    private void aside() {
        Vec3 his = seen().position();
        t.film(his.add(site.alongX() ? 1.5 : 5, 1.6, site.alongX() ? 5 : 1.5), his.add(0, 0.8, 0));
    }

    @Nullable
    private Clavo clavo() {
        return t.server(p -> ClavoBridge.body()).orElse(null);
    }

    @Nullable
    private Clavo seen() {
        Clavo his = clavo();
        return his != null && t.mc.level.getEntity(his.getId()) instanceof Clavo clavo ? clavo : null;
    }

    private ClavoRound round() {
        return t.server(ClavoBridge::roundOf);
    }

    private void tearDown() {
        server(p -> {
            ClavoBridge.reset(p.server);
            clear(p.serverLevel(), site);
        });
        Reflex.to(-1, Move.GUARD, 0);
    }

    /** What the scene has put in the flat world. */
    static void clear(ServerLevel level, BridgeSite site) {
        for (int along = -LONG; along <= LONG; along++) {
            for (int across = -WIDE; across <= WIDE; across++) {
                int x = site.x() + (site.alongX() ? along : across);
                int z = site.z() + (site.alongX() ? across : along);
                for (int y = site.floor() - 6; y < site.floor() + 6; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && !isLand(state)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static boolean isLand(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.BEDROCK) || state.is(Blocks.STONE);
    }

    // ---- Somebody who fights him

    /** One tick of it. */
    private void fight(Way way) {
        Clavo his = seen();
        if (his == null || t.player() == null) {
            return;
        }
        note(his);
        t.player().setYRot(yaw(t.player().position(), his.position()));
        t.player().setXRot(8);
        FoeMove move = FoeMove.of(his);
        boolean strikes = move != null && !move.staggered();
        double apart = t.player().position().distanceTo(his.position());
        // Up to him, but never while a blow of his is on its way.
        boolean walks = !strikes && apart > 3.2 && his.stance() != Stance.SITTING;
        if (walks) {
            KeyDown.hold(t, keys.keyUp);
        } else if (keys.keyUp.isDown() && !(strikes && answered)) {
            t.release(keys.keyUp);
        }
        if (!strikes) {
            answered = false;
        } else if (!answered && way != Way.STANDING) {
            answered = true;
            ClavoRound round = round();
            if (way == Way.STEPPING && round != ClavoRound.UNDER) {
                Reflex.to(his.getId(), Move.DASH, 2);
            } else if (round == ClavoRound.UNDER) {
                Reflex.to(his.getId(), Move.ROLL_UNDER, 2);
            } else {
                Reflex.to(his.getId(), Move.GUARD, 2, 5);
            }
        }
    }

    private void note(Clavo his) {
        if (stances.put(his.stance(), 1) == null) {
            later.put("is-" + his.stance().name().toLowerCase(Locale.ROOT), 6);
        }
        LinePayload line = StoryLines.shown();
        if (line != null && line.words().getContents() instanceof TranslatableContents text && said.add(text.getKey())) {
            later.put("says-" + text.getKey().substring(text.getKey().lastIndexOf('.') + 1), 8);
        }
        later.replaceAll((name, left) -> left - 1);
        later.entrySet().stream().filter(e -> e.getValue() <= 0).findFirst().map(Map.Entry::getKey).ifPresent(name -> {
            later.remove(name);
            t.shot(name);
        });
        least = Math.min(least, t.server(ServerPlayer::getHealth));
        leastOfHis = Math.min(leastOfHis, t.server(p -> his.getHealth()));
        died |= t.server(p -> p.isDeadOrDying());
    }

    private boolean says(int line) {
        return said.contains("saga.doomforge.1.clavo." + line);
    }

    /** Walks onto it from the ground, as anybody would, and stands before him. */
    private boolean arrives() {
        t.player().setYRot(yaw(t.player().position(), at(0, 0, 0)));
        Clavo his = seen();
        if (his != null) {
            note(his);
        }
        double left = t.player().position().distanceTo(at(0, 0, 0));
        if (left > 3.4) {
            KeyDown.hold(t, keys.keyUp);
            return false;
        }
        t.release(keys.keyUp);
        return true;
    }

    private void sat(Way way) {
        Clavo his = clavo();
        t.check("he sits on the ground", his != null && his.stance() == Stance.SITTING, his == null ? "nobody" : his.stance());
        t.check("the duel is written down", round() == ClavoRound.SEATED && t.server(p -> Missions.reached(p, ClavoBridge.MISSION, Mission.DONE)), round());
        t.check("nobody has died", !died && least >= 1, least);
        t.check("and he never had less than " + ClavoMind.HEALTH_LEFT, leastOfHis >= ClavoMind.HEALTH_LEFT, leastOfHis);
        t.check("the first line and the last three are heard", says(1) && says(14) && says(15) && says(16), said);
        long seconds = (t.server(p -> p.level().getGameTime()) - began) / 20;
        t.check("it lasts between 20 and 110 seconds", seconds >= 20 && seconds <= 110, seconds + " s, " + way + ", least health " + least);
    }

    private boolean over() {
        return round() == ClavoRound.SEATED && says(16);
    }

    private Scene duel(String name, Way way, String language, boolean newCore) {
        ProgressScenes screens = new ProgressScenes(t);
        return scene(name).at(-8, () -> {
            ArenaSettings.newCore(newCore);
            screens.language(language);
            t.view(CameraType.THIRD_PERSON_BACK);
            go(-19);
        }).until(-6, "he is there", 200, () -> seen() != null).at(0, () -> t.shot("from-afar"))
                .until(2, "they walk up to him", 300, this::arrives).at(4, () -> began = t.server(p -> p.level().getGameTime()))
                .until(6, "the duel is over", LONGEST, () -> {
                    fight(way);
                    return over();
                }).at(8, () -> {
                    sat(way);
                    if (way == Way.WELL) {
                        t.check("each round is passed by what it asks", says(7) && says(10) && says(13), said);
                        t.check("and nothing that he has to say is lost", says(2) && says(6) && says(9) && says(12), said);
                        t.check("without a miss", !says(20) && !says(21) && !says(22), said);
                    } else {
                        t.check("each round is passed all the same", says(8) && says(11), said);
                        t.check("he has let them get their breath back", says(23), said + " " + least);
                    }
                    t.release(keys.keyUp);
                    aside();
                }).at(12, () -> t.shot("seated")).at(14, () -> {
                    t.view(CameraType.FIRST_PERSON);
                    if (!newCore) {
                        t.player().getInventory().selected = 1; // There the button always raises a sword.
                    }
                }).until(16, "they go up to him", 60, () -> {
                    boolean near = t.player().position().distanceTo(seen().position()) < 1.8;
                    if (!near) {
                        KeyDown.hold(t, keys.keyUp);
                    } else {
                        t.release(keys.keyUp);
                    }
                    waited = 0;
                    return near;
                }).until(18, "he has something to say to whoever clicks", 120, () -> {
                    note(seen());
                    if (waited++ % 20 == 0) {
                        t.tap(keys.keyUse); // The first click passes what he is saying.
                    }
                    return says(30);
                }).at(28, () -> t.shot("clicked")).at(30, () -> {
                    // A few steps away along the bridge, with their back to him.
                    Vec3 his = clavo().position();
                    double along = (site.alongX() ? his.x - site.x() : his.z - site.z()) - 0.5;
                    Vec3 to = at(along > 0 ? along - 5 : along + 5, 0, 0);
                    server(p -> p.connection.teleport(to.x, to.y, to.z, yaw(his, to), 0));
                }).at(70, () -> {
                    t.check("he is still there when they look back", clavo() != null, "");
                    screens.language("en_us");
                    tearDown();
                });
    }

    private Scene noGuard() {
        return scene("clavo-no-guard").at(-8, () -> {
            ArenaSettings.guard(false);
            go(-19);
        }).until(-6, "he is there", 200, () -> seen() != null).until(2, "they walk up to him", 300, this::arrives)
                .at(4, () -> began = t.server(p -> p.level().getGameTime())).until(6, "the duel is over", LONGEST, () -> {
                    fight(Way.STEPPING);
                    return over();
                }).at(8, () -> {
                    sat(Way.STEPPING);
                    t.check("a step at the last moment breaks him", says(13), said);
                    tearDown();
                });
    }

    // ---- How he looks

    private Scene looks() {
        return scene("clavo-looks").at(-8, () -> {
            go(-19);
            server(p -> p.setGameMode(GameType.SPECTATOR));
        }).until(-6, "nobody is there for whoever only looks", 60, () -> ++waited > 40).at(-5, () -> {
            t.check("he does not come out for a spectator", clavo() == null, "");
            server(p -> p.setGameMode(GameType.SURVIVAL));
        }).until(-4, "he is there", 200, () -> seen() != null)
                .at(0, () -> film(-13, 9, 5, 0, 0)).at(4, () -> t.shot("bridge"))
                .at(6, () -> film(-16, 0.5, 0.5, 0, 1)).at(10, () -> t.shot("way-in"))
                .at(12, () -> film(0, 15, 1, 0, -1)).at(16, () -> t.shot("side"))
                .at(18, () -> film(-3.2, 0.6, 1.9, 0, 1.1)).at(22, () -> t.shot("close"))
                .at(24, () -> film(1.5, 3, 1.9, 0, 1.1)).at(28, () -> t.shot("close-left"))
                .at(30, () -> film(3, -1, 2.2, 0, 1.1)).at(34, () -> t.shot("close-behind")).at(36, this::tearDown);
    }

    @SuppressWarnings("unchecked")
    private static void pose(Clavo clavo, Stance stance) {
        try {
            for (String what : List.of("STANCE", "DRAWN")) {
                var field = Rival.class.getDeclaredField(what);
                field.setAccessible(true);
                if (what.equals("DRAWN")) {
                    clavo.getEntityData().set((EntityDataAccessor<Boolean>) field.get(null), true);
                } else {
                    clavo.getEntityData().set((EntityDataAccessor<Byte>) field.get(null), (byte) stance.ordinal());
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** One of him for each way of standing, and beside the others from afar. */
    private Scene poses() {
        List<Clavo> row = new ArrayList<>();
        return new Scene("clavo-poses").at(-12, () -> {
            row.clear();
            for (int i = 0; i < 4; i++) {
                row.add(t.spawn(RivalEntities.CLAVO.get(), 5, 3 - 2 * i, false));
            }
        }).at(0, () -> {
            Stance[] each = {Stance.BOASTING, Stance.BROKEN, Stance.SITTING, Stance.COURTESY};
            for (int i = 0; i < 4; i++) {
                Clavo his = (Clavo) t.mc.level.getEntity(row.get(i).getId());
                t.check("one stands there", his != null, i);
            }
            t.film(new Vec3(t.x, t.y + 1.8, t.z + 1), new Vec3(t.x, t.y + 0.9, t.z + 5));
            server(p -> {
                for (int i = 0; i < 4; i++) {
                    pose(row.get(i), each[i]);
                }
            });
        }).at(24, () -> t.shot("front")).at(26, () -> t.film(new Vec3(t.x + 6, t.y + 2.4, t.z + 1), new Vec3(t.x, t.y + 0.9, t.z + 5)))
                .at(30, () -> t.shot("from-the-side")).at(32, () -> {
                    server(p -> row.forEach(Entity::discard));
                    t.spawn(RivalEntities.CLAVO.get(), 12, 3, false);
                    t.spawn(RivalEntities.RUNE_KNIGHT.get(), 12, 1, false);
                    t.spawn(RivalEntities.OREN.get(), 12, -1, false);
                    t.spawn(RivalEntities.RENEGADE_ARCANIST.get(), 12, -3, false);
                    t.film(new Vec3(t.x, t.y + 1.7, t.z + 1), new Vec3(t.x, t.y + 1, t.z + 12));
                }).at(44, () -> t.shot("beside-the-others")).at(46, () -> { });
    }

    /** One that does only what it is told. */
    private Clavo doll() {
        return t.server(p -> {
            Clavo his = new Clavo(RivalEntities.CLAVO.get(), p.serverLevel()) {
                @Override
                protected void customServerAiStep() {}

                @Override
                protected void registerGoals() {}
            };
            p.serverLevel().addFreshEntity(his);
            return his;
        });
    }

    /** Each of his blows at whoever stands still: as they see it come, and from the side. */
    private Scene blows() {
        ClavoTuning tuning = ClavoTuning.defaults();
        List<Attack> attacks = new ArrayList<>(List.of(ClavoBlows.attack(ClavoRound.UNDER, tuning), ClavoBlows.attack(ClavoRound.ON_TIME, tuning)));
        ClavoBlows.attack(ClavoRound.FINISH, tuning).blows().forEach(blow -> attacks.add(Attack.of(blow)));
        Clavo[] his = new Clavo[1];
        Map<String, Float> took = new LinkedHashMap<>();
        Scene scene = new Scene("clavo-blows").at(-10, () -> {
            ArenaSettings.newCore(true);
            took.clear();
            t.pitch = 0;
            his[0] = doll();
        });
        int at = 0;
        for (Attack attack : attacks) {
            String name = attack.opener().id().replace("clavo_", "");
            int lands = attack.firstImpact();
            for (boolean eyes : new boolean[] {true, false}) {
                scene.at(at, () -> {
                    if (eyes) {
                        t.view(CameraType.FIRST_PERSON);
                    } else {
                        film(new Vec3(-4, 1.5, 1.2), new Vec3(0, 1.1, 1.2));
                    }
                    server(p -> {
                        p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                        p.setHealth(20);
                        p.invulnerableTime = 0;
                        his[0].moveTo(t.x, t.y, t.z + 3, 180, 0);
                        his[0].setYHeadRot(180);
                        pose(his[0], Stance.FREE);
                        Strikes.of(his[0]).start(attack, p);
                    });
                    t.player().setDeltaMovement(0, 0, 0);
                });
                String from = name + (eyes ? "-eyes" : "-side");
                scene.at(at + lands - 10, () -> t.shot(from + "-10")).at(at + lands - 5, () -> t.shot(from + "-5")).at(at + lands - 1, () -> t.shot(from + "-1"))
                        .at(at + lands + 3, () -> t.shot(from + "-after"));
                scene.at(at + lands + 4, () -> took.put(from, 20 - t.server(ServerPlayer::getHealth))); // Before any of it grows back.
                at += attack.opener().length() + 24; // Before he has done with it he does not begin another.
            }
        }
        return scene.at(at, () -> {
            t.check("each takes four from whoever does nothing", took.size() == 2 * attacks.size() && took.values().stream().allMatch(h -> Math.abs(h - 4) < 0.01f), took);
            server(p -> his[0].discard());
        });
    }

    private void film(Vec3 from, Vec3 at) {
        Vec3 here = new Vec3(t.x, t.y, t.z);
        t.film(here.add(from), here.add(at));
    }

    // ---- What happens to a duel that is left

    /** Off the bridge and away in the second round. */
    private Scene leaves() {
        float[] health = new float[1];
        return scene("clavo-leaves").at(-8, () -> go(-19)).until(-6, "he is there", 200, () -> seen() != null)
                .until(2, "they walk up to him", 300, this::arrives).until(4, "the first round is done", 900, () -> {
                    fight(Way.WELL);
                    return round() == ClavoRound.ON_TIME;
                }).until(5, "he has said what comes next", 300, () -> {
                    t.release(keys.keyUp);
                    note(seen());
                    return says(9) && StoryLines.shown() == null;
                }).at(6, () -> {
                    health[0] = t.server(p -> clavo().getHealth());
                    t.player().setYRot(yaw(at(0, 0, 0), at(-10, 0, 0)));
                    t.press(keys.keySprint);
                    t.press(keys.keyUp);
                }).until(8, "he gives them up", 300, () -> {
                    note(seen());
                    if (t.player().position().distanceTo(at(0, 0, 0)) > 40) {
                        t.release(keys.keyUp);
                    }
                    return t.server(p -> clavo().getTarget() == null);
                }).until(10, "he goes back", 300, () -> t.server(p -> clavo().mood() == Mood.IDLE)).at(30, () -> {
                    t.release(keys.keyUp);
                    t.release(keys.keySprint);
                    t.check("they hear what he calls after them", says(25), said);
                    Clavo his = clavo();
                    t.check("he is as he was", t.server(p -> his.getHealth() == his.getMaxHealth()), health[0]);
                    t.check("and where he was", his.position().distanceTo(at(0, 0, 0)) < 1.5, his.position());
                    t.check("the round is still theirs", round() == ClavoRound.ON_TIME, round());
                    t.shot("waits");
                    said.clear();
                    go(-17);
                }).until(32, "he says something else this time", 300, () -> {
                    arrives();
                    return says(5);
                }).until(34, "and goes on with the second round", 600, () -> {
                    fight(Way.STANDING);
                    return says(9);
                }).at(36, () -> {
                    t.check("not with the first", !says(6) && !says(1), said);
                    tearDown();
                });
    }

    /** A death in the middle of it, of each of them. */
    private Scene dies() {
        return scene("clavo-dies").at(-8, () -> go(-19)).until(-6, "he is there", 200, () -> seen() != null)
                .until(2, "they walk up to him", 300, this::arrives).until(4, "the first round is done", 900, () -> {
                    fight(Way.WELL);
                    return round() == ClavoRound.ON_TIME;
                }).at(6, () -> {
                    t.release(keys.keyUp);
                    server(ServerPlayer::kill);
                }).at(40, () -> t.player().respawn()).at(60, () -> {
                    t.check("the round survives a death", round() == ClavoRound.ON_TIME, round());
                    go(-19);
                }).until(62, "he is there again", 300, () -> seen() != null).at(64, () -> {
                    t.check("nobody waits for them for revenge", t.server(p -> ClavoBridge.body()).filter(c -> c.getTarget() == null).isPresent(), "");
                    server(p -> clavo().kill());
                }).at(68, () -> t.shot("killed")).at(90, () -> t.check("a command does kill him", clavo() == null, ""))
                .until(92, "and he comes back", 400, () -> seen() != null).at(94, () -> {
                    t.check("the bridge is where it was", t.server(p -> ClavoBridge.bridge(p.server)).map(BridgeSite::write).equals(Optional.of(site.write())), "");
                }).until(96, "they walk up to him again", 300, this::arrives).until(98, "the duel goes on", 400, () -> {
                    fight(Way.STANDING);
                    return t.server(p -> clavo().getTarget() == p);
                }).at(100, () -> {
                    t.release(keys.keyUp);
                    server(p -> clavo().kill());
                }).until(102, "he is gone", 40, () -> clavo() == null)
                .until(104, "and comes back to the same duel", 250, () -> clavo() != null
                        && t.server(p -> clavo().getTarget() == p && clavo().round() == ClavoRound.ON_TIME)).at(106, () -> {
                    t.check("the round is still theirs", round() == ClavoRound.ON_TIME, round());
                    tearDown();
                });
    }

    /** Up to him, and he after them. */
    private Scene begun(String name) {
        return scene(name).at(-8, () -> go(-19)).until(-6, "he is there", 200, () -> seen() != null)
                .until(2, "they walk up to him", 300, this::arrives).until(4, "the duel begins", 400, () -> t.server(p -> clavo().getTarget() == p));
    }

    /** Off the bridge with next to nothing left: he cannot kill anybody that way either. */
    private Scene falls() {
        return begun("clavo-falls").until(5, "they fight", 200, () -> t.server(p -> Gifts.has(p, Gift.BREAK))).at(6, () -> server(p -> {
            p.setHealth(1.5F);
            Vec3 from = at(0, 4, 3);
            p.connection.teleport(from.x, from.y, from.z, 0, 0);
        })).at(40, () -> t.check("the fall does not kill them", !t.server(ServerPlayer::isDeadOrDying), t.server(ServerPlayer::getHealth)))
                .until(42, "and he gives them back what they need", 100, () -> t.server(ServerPlayer::getHealth) >= 11).at(44, this::tearDown);
    }

    /** Somewhere else in the middle of it, just after he was last looked after, and with him far from where he waits. */
    private Scene far() {
        Clavo[] his = new Clavo[1];
        // Not where the land is always there: whoever leaves it takes it with them.
        double x = t.x + 1000;
        return new Scene("clavo-far").at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            begin();
            server(p -> p.teleportTo(p.serverLevel(), x, t.y, t.z, 0, 0));
        }).until(-11, "the land is there", 2400, t::loaded).at(-10, () -> t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(x, t.y, t.z))))
                .until(-9, "the bridge is built", 1200, () -> {
                    site = t.server(p -> ClavoBridge.bridge(p.server)).orElse(null);
                    return site != null;
                })
                .at(-8, () -> go(-19)).until(-6, "he is there", 200, () -> seen() != null).until(2, "they walk up to him", 300, this::arrives)
                .until(6, "the Break is lent to them", 600, () -> t.server(p -> Gifts.has(p, Gift.BREAK)))
                .until(8, "the worst moment", 20, () -> t.server(p -> {
                    if (p.server.getTickCount() % 10 != 0) {
                        return false;
                    }
                    his[0] = clavo();
                    Vec3 end = at(9, 0, 0);
                    his[0].moveTo(end.x, end.y, end.z);
                    p.teleportTo(p.serverLevel(), t.x - 3000, t.y, t.z, 0, 0);
                    return true;
                })).at(60, () -> {
                    t.check("he has gone", clavo() == null, "");
                    t.check("and what he had lent, with him", !t.server(p -> Gifts.has(p, Gift.BREAK)), his[0].getRemovalReason());
                    t.check("the round is still theirs", round() == ClavoRound.UNDER && t.server(ClavoBridge::owes), round());
                    server(p -> p.teleportTo(p.serverLevel(), x, t.y, t.z, 0, 0));
                }).until(70, "the land is there again", 200, () -> t.server(p -> p.serverLevel().isPositionEntityTicking(new BlockPos(site.x(), site.floor(), site.z()))))
                .at(72, this::tearDown);
    }

    /** Somebody wanted the planks. He fights them wherever he has fallen. */
    private Scene noDeck() {
        return scene("clavo-no-deck").at(-8, () -> {
            go(-19);
            server(p -> {
                for (int along = -7; along <= 7; along++) {
                    for (int across = -WIDE; across <= WIDE; across++) {
                        p.serverLevel().setBlock(BlockPos.containing(at(along, across, -1)), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                Vec3 under = at(-4, 1, -3);
                p.connection.teleport(under.x, under.y, under.z, yaw(under, at(0, 0, 0)), 0);
            });
        }).until(-6, "he is there", 200, () -> seen() != null).until(2, "the duel begins", 600, () -> {
            note(seen());
            return t.server(p -> clavo().getTarget() == p);
        }).at(4, () -> t.shot("under-it")).at(6, this::tearDown);
    }

    private Scene relog() {
        String[] was = new String[1];
        long[] written = new long[1];
        return scene("clavo-relog").at(-11, () -> ArenaSettings.sagaForGood(true)).at(-8, () -> go(-19)).until(-6, "he is there", 200, () -> seen() != null)
                .until(2, "they walk up to him", 300, this::arrives).until(4, "the first round is done", 900, () -> {
                    fight(Way.WELL);
                    return round() == ClavoRound.ON_TIME;
                }).at(6, () -> {
                    t.release(keys.keyUp);
                    was[0] = site.write();
                    waited = 0;
                    t.leaveAndComeBack();
                }).until(8, "the world is there again", 1200, () -> t.mc.level != null && t.mc.player != null && ++waited > 40)
                .until(10, "and he is", 300, () -> seen() != null).at(12, () -> {
                    t.check("the bridge is saved", t.server(p -> ClavoBridge.bridge(p.server)).map(BridgeSite::write).equals(Optional.of(was[0])), was[0]);
                    t.check("and the round", round() == ClavoRound.ON_TIME, round());
                    int alive = t.server(p -> p.serverLevel().getEntitiesOfClass(Clavo.class, p.getBoundingBox().inflate(100)).size());
                    t.check("there is only one of him", alive == 1, alive);
                    tearDown();
                    ArenaSettings.sagaForGood(false);
                    written[0] = System.nanoTime();
                    // By the clock on the wall: the file is read again after half a second of it, however fast this plays.
                }).until(14, "the settings are read", 200, () -> System.nanoTime() - written[0] > 1_000_000_000L).at(16, () -> { });
    }

    // ---- Everybody else

    private Scene others() {
        Zombie[] zombie = new Zombie[1];
        return scene("clavo-others").at(-8, () -> go(-30)).until(-6, "he is there", 200, () -> seen() != null).at(0, () -> {
            List<RivalRecord.Spot> marks = RivalRecord.marks(t.player());
            t.check("the map says where he waits", marks.size() == 1 && marks.getFirst().at().distanceTo(at(0, 0, 0)) < 1, marks);
            server(p -> {
                var first = new PathGuide().next(p);
                var second = new PathGuide().next(p);
                t.check("the ember points at him", first.toString().contains("doomforge.clavo"), first);
                t.check("only once", !second.toString().contains("doomforge.clavo"), second);
                t.check("nothing appears by itself near the bridge", !appears(p, at(8, 6, 0), MobSpawnType.NATURAL), "");
                t.check("it does farther away", appears(p, at(0, 40, 0), MobSpawnType.NATURAL), "");
                t.check("and from a spawner too", appears(p, at(8, 6, 0), MobSpawnType.SPAWNER), "");
            });
        }).at(4, () -> go(-13)).until(5, "he has said who he is", 300, () -> {
            note(seen());
            return says(2) && StoryLines.shown() == null;
        }).at(6, () -> server(p -> {
            // From where he cannot reach them.
            clavo().hurt(p.damageSources().playerAttack(p), 10);
            t.check("before the duel nothing hurts him", clavo().getHealth() == clavo().getMaxHealth(), clavo().getHealth());
        })).until(7, "he has something to say to whoever shoots from there", 60, () -> {
            note(seen());
            return says(24);
        }).until(8, "they walk up to him", 300, this::arrives).until(9, "the duel begins", 400, () -> {
            fight(Way.WELL);
            return t.server(p -> clavo().getTarget() == p);
        }).at(10, () -> server(p -> {
            zombie[0] = EntityType.ZOMBIE.create(p.serverLevel());
            Vec3 at = at(-14, 3, 0);
            zombie[0].moveTo(at.x, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z), at.z);
            zombie[0].setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            p.serverLevel().addFreshEntity(zombie[0]);
            zombie[0].setTarget(p);
        })).during(12, 60, () -> {
            fight(Way.WELL);
            t.check("a zombie lets them be", t.server(p -> zombie[0].getTarget() == null), "");
        }).at(62, () -> {
            server(p -> zombie[0].discard());
            tearDown();
        });
    }

    private static boolean appears(ServerPlayer p, Vec3 at, MobSpawnType how) {
        Zombie zombie = EntityType.ZOMBIE.create(p.serverLevel());
        zombie.moveTo(at.x, at.y, at.z);
        EventHooks.finalizeMobSpawn(zombie, p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(zombie.blockPosition()), how, null);
        return !zombie.isSpawnCancelled();
    }

    /** Two of them: one fights, and both have fought. */
    private Scene together() {
        return new Scene("pair-clavo").at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.other().play(o -> {
                ArenaSettings.saga(true);
                ArenaSettings.newCore(true);
            });
            begin();
            t.check("there will be a bridge", t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z))), "");
        }).until(-10, "the bridge is built", 600, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(-9, this::found).at(-8, () -> {
            t.view(CameraType.THIRD_PERSON_BACK);
            go(-19);
            Vec3 at = at(-13, 4, 0);
            float yaw = yaw(at, at(0, 0, 0));
            t.other().server(p -> {
                p.connection.teleport(at.x, p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z), at.z, yaw, 0);
                return null;
            });
            t.other().play(o -> {
                o.holdLook = false;
                o.player().setYRot(yaw);
            });
        }).until(-6, "he is there", 200, () -> seen() != null).until(2, "they walk up to him", 300, this::arrives)
                .at(4, () -> began = t.server(p -> p.level().getGameTime())).until(6, "the first round is done", 900, () -> {
                    fight(Way.WELL);
                    return round() == ClavoRound.ON_TIME;
                }).at(8, () -> {
                    ClavoRound theirs = t.other().server(ClavoBridge::roundOf);
                    t.check("the round is of both", theirs == ClavoRound.ON_TIME, theirs);
                    t.other().shot("watches");
                }).until(10, "the duel is over", LONGEST, () -> {
                    fight(Way.WELL);
                    return over();
                }).at(12, () -> {
                    sat(Way.WELL);
                    t.check("whoever was there has had it too", t.other().server(p -> !ClavoBridge.owes(p) && Missions.reached(p, ClavoBridge.MISSION, Mission.DONE)), "");
                    t.other().shot("after");
                }).at(16, () -> {
                    // Somebody who has not been there: he gets up for them.
                    t.other().server(p -> {
                        SagaRecord.change(p, saga -> saga.story(story -> Story.NEW));
                        Vec3 on = at(-3, 0, 0);
                        p.connection.teleport(on.x, on.y, on.z, yaw(on, at(0, 0, 0)), 0);
                        return null;
                    });
                }).until(18, "he gets up for whoever has not had it", 400, () -> t.server(p -> clavo().getTarget() != null && clavo().round() == ClavoRound.UNDER))
                .at(24, () -> {
                    t.shot("again");
                    ClavoRound mine = round();
                    t.check("and the first one keeps theirs", mine == ClavoRound.SEATED, mine);
                    tearDown();
                });
    }

    private String theirs() {
        return t.other().ask(o -> StoryLines.shown() != null && StoryLines.shown().words().getContents() instanceof TranslatableContents text
                ? text.getKey() : "");
    }

    private void sends(double along, double across) {
        Vec3 to = at(along, across, 0);
        float yaw = yaw(to, at(0, across, 0));
        t.other().server(p -> {
            double y = Math.abs(along) > LONG ? p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(to.x), (int) Math.floor(to.z)) : to.y;
            p.connection.teleport(to.x, y, to.z, yaw, 0);
            return null;
        });
    }

    private Scene both(String name) {
        return new Scene(name).at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            t.other().play(o -> {
                ArenaSettings.saga(true);
                ArenaSettings.newCore(true);
                o.holdLook = false;
            });
            begin();
            t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z)));
        }).until(-10, "the bridge is built", 600, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(-9, this::found);
    }

    private static void sends(ServerPlayer p, ClavoRound to) {
        SagaRecord.change(p, saga -> saga.story(story -> story.mission("clavo_round", to.ordinal())));
    }

    /** One of them comes when the other has all but finished: the duel waits for them, with all that he says. */
    private Scene late() {
        boolean[] stood = new boolean[1];
        return both("pair-clavo-late").at(-8, () -> {
            server(p -> sends(p, ClavoRound.FINISH));
            sends(-90, 0);
            go(-19);
        }).until(-6, "he is there", 200, () -> seen() != null).until(2, "they walk up to him", 300, this::arrives)
                .until(6, "he is on the ground", LONGEST, () -> {
                    fight(Way.WELL);
                    return clavo().stance() == Stance.SITTING;
                }).at(8, () -> {
                    stood[0] = false;
                    sends(-3, 1);
                }).until(10, "he has finished with the first", 600, () -> {
                    note(seen());
                    stood[0] |= clavo().stance() != Stance.SITTING;
                    return says(16) && StoryLines.shown() == null;
                }).until(12, "the first has had it", 20, () -> t.server(p -> !ClavoBridge.owes(p) && SagaRecord.of(p).story().seen(ClavoBridge.MISSION))).at(13, () -> {
                    t.check("he does not get up while he speaks", !stood[0], "");
                    t.check("the second has not", t.other().server(p -> ClavoBridge.owes(p) && !SagaRecord.of(p).story().seen(ClavoBridge.MISSION)), "");
                }).until(14, "he shouts at the second as at anybody", 100, () -> theirs().endsWith(".clavo.1"))
                .until(16, "and fights them", 600, () -> t.other().server(p -> ClavoBridge.body().orElseThrow().getTarget() == p))
                .at(18, this::tearDown);
    }

    // ---- Where it may stand

    /** A house somewhere in the middle of the land, and the nearest place for a bridge that the land has left. */
    private Scene houses() {
        Random dice = new Random(27);
        int[] built = new int[1];
        int[] touched = new int[1];
        int[] tried = new int[1];
        Scene scene = new Scene("clavo-houses").at(-12, () -> {
            built[0] = 0;
            touched[0] = 0;
            tried[0] = 0;
            t.holdLook = false;
        });
        for (int tick = 0; tick < HOUSES / 10; tick++) {
            scene.at(tick, () -> server(p -> {
                for (int i = 0; i < 10; i++) {
                    tried[0]++;
                    house(p.serverLevel(), dice, built, touched, tried[0] == HOUSES);
                }
            }));
        }
        return scene.at(HOUSES / 10 + 1, () -> {
            t.check("bridges beside a house", built[0] == HOUSES, built[0] + " of " + tried[0]);
            t.check("not one block of anybody has changed", touched[0] == 0, touched[0]);
            t.film(new Vec3(t.x, t.y + 16, t.z + 8), new Vec3(t.x, t.y, t.z + 40));
        }).at(HOUSES / 10 + 8, () -> t.shot("the-last-one")).at(HOUSES / 10 + 10, () -> server(p -> wipe(p.serverLevel())));
    }

    /** From the middle of the land to each side. */
    private static final int LAND = 26;

    private void wipe(ServerLevel level) {
        BlockPos middle = BlockPos.containing(t.x, t.y, t.z + 40);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-LAND, 0, -LAND), middle.offset(LAND, 9, LAND))) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private void house(ServerLevel level, Random dice, int[] built, int[] touched, boolean stays) {
        wipe(level);
        BlockPos middle = BlockPos.containing(t.x, t.y, t.z + 40);
        BlockPos corner = middle.offset(dice.nextInt(7) - 6, 0, dice.nextInt(7) - 6);
        int wide = 4 + dice.nextInt(5);
        int deep = 4 + dice.nextInt(5);
        Block[] walls = {Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.DIRT, Blocks.GLASS, Blocks.OAK_LEAVES, Blocks.BRICKS};
        BlockState wall = walls[dice.nextInt(walls.length)].defaultBlockState();
        int quietly = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = 0; x < wide; x++) {
            for (int z = 0; z < deep; z++) {
                for (int y = 0; y < 5; y++) {
                    if (y == 4 || x == 0 || z == 0 || x == wide - 1 || z == deep - 1) {
                        level.setBlock(corner.offset(x, y, z), wall, quietly);
                    }
                }
            }
        }
        // What is left around a house: a fence, a torch, a carpet of moss, a flower, tall grass.
        Block[] around = {Blocks.OAK_FENCE, Blocks.TORCH, Blocks.MOSS_CARPET, Blocks.POPPY, Blocks.SHORT_GRASS, Blocks.CHEST, Blocks.RAIL};
        for (int i = 0; i < 24; i++) {
            BlockPos at = middle.offset(dice.nextInt(2 * LAND) - LAND, 0, dice.nextInt(2 * LAND) - LAND);
            if (level.getBlockState(at).isAir()) {
                level.setBlock(at, around[dice.nextInt(around.length)].defaultBlockState(), quietly);
            }
        }
        BridgeBuilder land = new BridgeBuilder(level);
        BridgeSite best = null;
        double nearest = 1000;
        for (int x = -LAND + LONG; x <= LAND - LONG; x++) {
            for (int z = -LAND + LONG; z <= LAND - LONG; z++) {
                double far = Math.hypot(x, z);
                for (int way = 0; way < 2 && far < nearest; way++) {
                    Optional<BridgeSite> fits = BridgeSite.fits(land, middle.getX() + x, middle.getZ() + z, way == 0);
                    if (fits.isPresent()) {
                        best = fits.get();
                        nearest = far;
                    }
                }
            }
        }
        if (best == null) {
            return;
        }
        Map<BlockPos, BlockState> before = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-LAND, -3, -LAND), middle.offset(LAND, 9, LAND))) {
            before.put(pos.immutable(), level.getBlockState(pos));
        }
        if (land.build(best)) {
            built[0]++;
        }
        Set<BlockPos> mine = new HashSet<>();
        for (Piece piece : best.pieces()) {
            mine.add(new BlockPos(piece.x(), piece.y(), piece.z()));
        }
        before.forEach((pos, was) -> {
            boolean plant = was.isAir() || was.is(Blocks.SHORT_GRASS);
            if (level.getBlockState(pos) != was && !(plant && mine.contains(pos))) {
                touched[0]++;
            }
        });
    }

    /** A bed where it would go, then also a lit forge where it would go instead, and then the fog over where it would go after that. */
    private Scene homes() {
        List<BlockPos> put = new ArrayList<>();
        Scene scene = new Scene("clavo-homes").at(-12, () -> {
            ArenaSettings.saga(true);
            put.clear();
            t.check("there will be a bridge", t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z))), "");
        });
        for (int i = 0; i < 3; i++) {
            BlockState home = i == 0 ? Blocks.RED_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD)
                    : i == 1 ? ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, true) : null;
            scene.until(10 * i, "the bridge is built", 600, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(10 * i + 1, () -> {
                found();
                tearDown();
                BlockPos at = new BlockPos(site.x(), (int) t.y, site.z());
                put.add(at);
                server(p -> {
                    if (home != null) {
                        p.serverLevel().setBlock(at, home, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    } else {
                        MurkWorld.force(p.server, new Blotch(at.getX(), at.getZ(), 30, at.getY() - 24, at.getY() + 20));
                    }
                });
            }).at(10 * i + 3, () -> t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z))));
        }
        return scene.until(30, "the bridge is built", 600, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(31, () -> {
            found();
            double bed = Math.sqrt(put.get(0).distToCenterSqr(at(0, 0, 0)));
            double forge = Math.sqrt(put.get(1).distToCenterSqr(at(0, 0, 0)));
            t.check("far from the bed", bed >= 48, bed);
            t.check("and from the forge", forge >= 60, forge);
            t.check("and out of the fog", t.server(p -> Murk.at(p.serverLevel(), site.x(), site.floor() + 1, site.z())) == 0
                    && t.server(p -> Murk.at(p.serverLevel(), put.get(2).getX(), t.y + 1, put.get(2).getZ())) > 0, site);
            t.check("each time it went somewhere else", put.get(0).distSqr(put.get(1)) >= 48 * 48 && put.get(1).distSqr(put.get(2)) >= 60 * 60, put);
            tearDown();
            server(p -> {
                MurkWorld.reset(p.server);
                put.forEach(at -> p.serverLevel().setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
            });
        });
    }

    /** Fences everywhere: no bridge fits, and what is left of it says why. */
    private Scene lanterns() {
        List<BlockPos> posts = new ArrayList<>();
        return new Scene("clavo-lanterns").at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            begin();
            posts.clear();
            server(p -> {
                BlockPos from = BlockPos.containing(t.x, t.y, t.z);
                for (int j = -23; j <= 23; j++) {
                    for (int i = -8; i <= 8; i++) {
                        BlockPos at = from.offset(15 * i + 5 * Math.floorMod(j, 3), 0, 5 * j);
                        if (p.serverLevel().getBlockState(at).isAir()) {
                            p.serverLevel().setBlock(at, Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
                            posts.add(at);
                        }
                    }
                }
            });
            t.check("there will be something", t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z))), posts.size());
        }).until(-10, "the lanterns are there", 1500, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(-9, () -> {
            found();
            t.check("only the lanterns", !site.whole(), site);
            t.view(CameraType.THIRD_PERSON_BACK);
            go(-12);
        }).until(-6, "he is there", 200, () -> seen() != null).until(2, "he explains himself", 500, () -> {
            arrives();
            return says(4);
        }).at(4, () -> {
            t.check("with the lines of whoever has no bridge", says(3) && !says(2), said);
            film(-7, 5, 3, 0, 0.6);
        }).at(8, () -> t.shot("no-bridge")).until(10, "and fights all the same", 600, () -> {
            fight(Way.WELL);
            return round() == ClavoRound.ON_TIME;
        }).at(12, () -> {
            server(p -> posts.forEach(at -> p.serverLevel().setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS)));
            tearDown();
        });
    }

    private Scene off() {
        return new Scene("clavo-off").at(-12, () -> {
            begin();
            server(p -> {
                BlockPos here = BlockPos.containing(t.x, t.y, t.z);
                t.check("without the saga there is no bridge", !ClavoBridge.offer(p.serverLevel(), here), "");
                t.check("nobody owes a duel", !ClavoBridge.owes(p), "");
            });
            ArenaSettings.saga(true);
            ArenaSettings.clavo(false);
            t.check("nor with him off", !t.server(p -> ClavoBridge.offer(p.serverLevel(), p.blockPosition())), "");
            ArenaSettings.saga(false);
            ArenaSettings.clavo(true);
        }).at(60, () -> {
            t.check("and none has come", t.server(p -> ClavoBridge.site(p.server)).isEmpty(), "");
            ArenaSettings.saga(true);
            t.server(p -> ClavoBridge.offer(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z)));
        }).until(62, "the bridge is built", 600, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(64, () -> {
            found();
            go(-19);
        }).until(66, "he is there", 200, () -> seen() != null).at(68, () -> ArenaSettings.saga(false)).at(90, () -> {
            t.check("with the saga off again he is gone", clavo() == null, "");
            t.check("the bridge stays, of plain blocks", t.server(p -> p.serverLevel().getBlockState(BlockPos.containing(at(0, 0, -1)))).is(Blocks.SPRUCE_PLANKS), "");
            t.check("and the map forgets him", RivalRecord.marks(t.player()).isEmpty(), RivalRecord.marks(t.player()));
            tearDown();
        });
    }

    /** In a real landscape, from where a new player begins. */
    private Scene land() {
        return new Scene("clavo-land").inTerrain().at(-12, () -> {
            ArenaSettings.saga(true);
            ArenaSettings.newCore(true);
            begin();
            t.renderDistance(12);
        }).until(-11, "the land is there", 2400, t::loaded).at(-10, () -> t.server(p -> ClavoBridge.offer(p.serverLevel(), p.blockPosition())))
                .until(-9, "there is something", 1500, () -> t.server(p -> ClavoBridge.site(p.server)).isPresent()).at(-8, () -> {
                    site = t.server(p -> ClavoBridge.bridge(p.server)).orElseThrow();
                    t.check("where", true, site.write());
                    t.travel(at(-16, 0, 0).x, site.floor() + 6, at(-16, 0, 0).z, GameType.CREATIVE);
                }).until(-6, "the land is there too", 2400, t::loaded).until(-4, "he is there", 300, () -> seen() != null)
                .at(0, () -> film(-15, 11, 7, 0, 0)).at(6, () -> t.shot("bridge")).at(8, () -> film(-17, 1, 1.5, 0, 0.5)).at(14, () -> t.shot("way-in"))
                .at(16, () -> film(0, 17, 4, 0, -1)).at(22, () -> t.shot("side")).at(24, () -> film(0.1, 0, 30, 0, 0)).at(30, () -> t.shot("above"))
                .at(32, () -> server(p -> ClavoBridge.reset(p.server)));
    }

    /** Held without a new click each tick. */
    private static final class KeyDown {
        private KeyDown() {
        }

        static void hold(Playtest t, KeyMapping key) {
            if (!key.isDown()) {
                t.press(key);
            }
        }
    }
}
