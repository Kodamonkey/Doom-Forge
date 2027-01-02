package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.foe.Alertness;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.LedgeMotion;
import dev.doomforge.mobility.core.Parkour;
import dev.doomforge.mobility.core.SmoothZones;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.server.ServerLedge;
import dev.doomforge.path.ClearedPlaces;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RuneKnight;
import dev.doomforge.rival.Ysra;
import dev.doomforge.ruin.RuinPiece;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.Spot;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.client.Options;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Edges and low walls, with the new core and the gift of the loose body: what the hands take, and what they do not. */
final class LedgeScenes {
    private static final int LAG = 3;
    /** The face of the wall is this many blocks ahead of the block where the player starts. */
    private static final int WALL = 2;

    private final Playtest t;
    private final Options keys;
    private final Diary mine = new Diary();
    private final List<Moment> moments = new ArrayList<>();
    private long zero;
    private int tick;
    private Sparring foe;
    private RuneKnight knight;
    private float before;
    private BlockPos middle;
    private int grabs;

    private record Moment(int tick, Vec3 at, Stance stance, String clip, boolean ground) {}

    LedgeScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClientTick);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(height(6, true), height(7, false), height(8, true, Ability.DOUBLE_JUMP),
                height(9, false, Ability.DOUBLE_JUMP), hang(), eyes(), sneaks(), jumpsOff(), dashes(), guards(), strikes(), hurt(), knight(),
                fight(), vault("narrow", 1, true), vault("deep", 3, true), vault("low-roof", 1, false), notLearnt("gift"), notLearnt("place"),
                notLearnt("core").tags("c0"), early(), dies(), comesBack(), broken(0), broken(LAG).tags("red"), delayed().tags("red"), tower()));
        all.add(pair().tags("pair", "red"));
        return Scene.tagged("altura", "c1", all);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        if (t.player() == null || !t.playing("ledge-") && !t.playing("vault-") && !t.playing("pair-ledge")) {
            return;
        }
        long now = AnimClock.ticks();
        if (tick < 0) {
            zero = now + 1;
        }
        mine.write(now, t.player(), zero, tick >= 0);
        moments.add(new Moment(tick < 0 ? tick : (int) (now - zero), t.player().position(), CombatAttachments.data(t.player()).feet.stance(now),
                clip(t.player()), t.player().onGround()));
    }

    private static String clip(AbstractClientPlayer player) {
        return PlayerAnimations.feet(player.getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private List<Integer> when(Predicate<Moment> which) {
        return moments.stream().filter(which).map(Moment::tick).toList();
    }

    private List<Integer> in(Stance stance) {
        return when(m -> m.stance == stance);
    }

    private Stance now() {
        return moments.getLast().stance;
    }

    private Stance served() {
        return t.server(p -> CombatAttachments.data(p).feet.stance(p.level().getGameTime()));
    }

    private double apart() {
        return t.server(p -> p.position()).distanceTo(t.player().position());
    }

    private static void learn(ServerPlayer p) {
        Gifts.lend(p, List.of(Gift.LOOSE_BODY));
    }

    private void change(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private Scene scene(String name, int last) {
        Scene scene = new Scene(name).at(-10, () -> {
            ArenaSettings.newCore(true);
            ArenaSettings.saga(true);
            change(LedgeScenes::learn);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            mine.clear();
            moments.clear();
            foe = null;
            knight = null;
            grabs = 0;
        });
        for (int n = -10; n <= last; n++) {
            int now = n;
            scene.at(n, () -> tick = now);
        }
        return scene.at(last, ArenaSettings::standard);
    }

    /** From this block ahead to that one, five wide, so many half blocks high. */
    private void wall(int from, int to, int halves) {
        fill(from, to, 0, halves / 2 - 1, Blocks.STONE_BRICKS.defaultBlockState());
        if (halves % 2 == 1) {
            fill(from, to, halves / 2, halves / 2, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }
    }

    private void fill(int from, int to, int low, int high, BlockState what) {
        change(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-2, low, from), feet.offset(2, high, to))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, what));
        });
    }

    private void fromTheSide(double high) {
        t.film(new Vec3(t.x - 5.6, t.y + high, t.z + 1.2), new Vec3(t.x, t.y + high - 0.4, t.z + 1.4));
    }

    /** Over the left shoulder, where the hand that holds is. */
    private void fromTheLeft() {
        t.film(new Vec3(t.x + 2.2, t.y + 3.5, t.z - 0.7), new Vec3(t.x, t.y + 2.5, t.z + 1.5));
    }

    private double feet() {
        return t.player().getY() - t.y;
    }

    // How high.

    private Scene height(int halves, boolean reaches, Ability... known) {
        Scene scene = scene("ledge-height-" + halves / 2 + (halves % 2 == 1 ? "-and-half" : ""), 70).at(-9, () -> t.knowOnly(known))
                .at(-9, () -> wall(WALL, WALL + 2, halves)).at(-9, () -> fromTheSide(halves < 8 ? 2.6 : 3.6))
                .at(-2, () -> t.press(keys.keyUp)).at(4, () -> t.press(keys.keyJump));
        if (known.length > 0) { // Up against the wall: the second jump at the top of the first.
            scene.at(8, () -> t.release(keys.keyJump)).at(10, () -> t.press(keys.keyJump));
        }
        return scene.shots(t, 4, 8, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 34).at(26, () -> t.release(keys.keyUp)).at(60, () -> t.release(keys.keyJump))
                .at(69, () -> {
                    double high = moments.stream().filter(Moment::ground).mapToDouble(m -> m.at.y - t.y).max().orElse(0);
                    if (reaches) {
                        t.check("they stand on top of " + halves / 2.0, Math.abs(high - halves / 2.0) < 0.01, high);
                        t.check("by the edge", !in(Stance.LEDGE).isEmpty() && in(Stance.CLIMB_UP).size() == LedgeMotion.CLIMB_TICKS,
                                in(Stance.LEDGE) + " " + in(Stance.CLIMB_UP));
                        t.check("and the server has them there", apart() < 0.1, apart());
                        t.check("and stay there with the key still down", Math.abs(feet() - halves / 2.0) < 0.01, feet());
                        t.check("not hurt", t.player().getHealth() == 20, t.player().getHealth());
                    } else {
                        t.check("half a block more is too much", high < halves / 2.0 - 1 && in(Stance.LEDGE).isEmpty(), high + " " + in(Stance.LEDGE));
                    }
                });
    }

    // Hanging. The wall is three blocks high, and the jump key is only touched.

    private Scene hanging(String name, int last) {
        return scene("ledge-" + name, last).at(-9, () -> t.knowOnly()).at(-9, () -> wall(WALL, WALL + 2, 6)).at(-9, () -> t.orbit(60, 6, 4.2))
                .at(-2, () -> t.press(keys.keyUp)).at(4, () -> t.tap(keys.keyJump)).at(11, () -> t.tap(keys.keyJump)).at(13, () -> t.release(keys.keyUp))
                .at(17, () -> t.check("they hang", now() == Stance.LEDGE && served() == Stance.LEDGE, now() + ", " + served()));
    }

    private Scene hang() {
        double[] x = new double[4];
        return hanging("hang", 150).shots(t, 12, 14, 18, 26, 42, 52, 58, 66, 78, 122, 124, 126, 128, 130, 134)
                .at(54, this::fromTheLeft).at(116, () -> t.orbit(60, 6, 4.2)).at(30, () -> {
                    x[0] = t.player().getX();
                    t.check("with the feet 1.58 under the edge", Math.abs(feet() - (3 - LedgeMotion.HANG_BELOW)) < 0.02, feet());
                    t.check("and the wall before them", Math.abs(t.player().getBoundingBox().maxZ - Math.floor(t.z) - WALL) < 0.05,
                            t.player().getBoundingBox().maxZ - Math.floor(t.z));
                }).at(32, () -> t.press(keys.keyRight)).at(42, () -> t.release(keys.keyRight)).at(46, () -> x[1] = t.player().getX())
                .at(48, () -> t.press(keys.keyLeft)).at(100, () -> x[2] = t.player().getX()).at(110, () -> x[3] = t.player().getX())
                .at(112, () -> t.release(keys.keyLeft)).at(114, () -> {
                    t.check("to the right 0.08 a tick", x[0] - x[1] > 0.6 && x[0] - x[1] < 1, x[0] - x[1]);
                    t.check("to the left until the edge ends, and they stay", x[2] - x[1] > 1.5 && Math.abs(x[3] - x[2]) < 0.01 && now() == Stance.LEDGE,
                            x[2] - x[1] + ", " + (x[3] - x[2]) + " " + now());
                    t.check("the hands show it", when(m -> m.clip.equals(MobilityClips.LEDGE)).size() > 80, clip(t.player()));
                    before = t.staminaShown();
                    t.check("and it tires", before < 14.5F, before);
                }).at(118, () -> t.tap(keys.keyJump)).at(149, () -> {
                    t.check("the key alone goes up", Math.abs(feet() - 3) < 0.01 && t.player().onGround(), feet());
                    t.check("in eight ticks", in(Stance.CLIMB_UP).size() == LedgeMotion.CLIMB_TICKS, in(Stance.CLIMB_UP));
                    t.check("and the server too", apart() < 0.1, apart());
                    t.check("the server let them hang for more than 80 ticks", t.server(p -> p.connection.aboveGroundTickCount) == 0, "");
                });
    }

    private Scene eyes() {
        return hanging("eyes", 70).at(-9, () -> t.view(net.minecraft.client.CameraType.FIRST_PERSON)).at(30, () -> t.tap(keys.keyAttack))
                .at(46, () -> t.tap(keys.keyJump)).shots(t, 6, 10, 12, 14, 18, 24, 31, 33, 35, 48, 50, 52, 54, 58)
                .at(69, () -> t.check("up", Math.abs(feet() - 3) < 0.01, feet()));
    }

    private Scene sneaks() {
        return hanging("sneak", 60).at(24, () -> t.press(keys.keyShift)).at(26, () -> t.release(keys.keyShift)).at(28, () -> t.press(keys.keyJump))
                .at(28, () -> t.press(keys.keyUp)).at(34, () -> t.release(keys.keyJump)).at(34, () -> t.release(keys.keyUp))
                .shots(t, 22, 24, 26, 28, 32).at(59, () -> {
                    t.check("the key to crouch lets go", in(Stance.LEDGE).getLast() <= 25, in(Stance.LEDGE));
                    t.check("and the same edge is not taken again on the way down", t.player().onGround() && feet() < 0.01, feet());
                    t.check("for the server either", served() == Stance.NONE, served());
                });
    }

    private Scene jumpsOff() {
        float[] left = new float[2];
        return hanging("jump", 70).at(-9, () -> fromTheSide(1.8)).at(28, () -> t.press(keys.keyDown)).at(30, () -> left[0] = t.staminaShown())
                .at(30, () -> t.tap(keys.keyJump)).at(31, () -> left[1] = t.staminaShown()).at(44, () -> t.release(keys.keyDown))
                .shots(t, 28, 30, 31, 32, 34, 36, 38, 42).at(69, () -> {
                    double away = t.z - t.player().getZ();
                    t.check("back and jump leave the wall behind", in(Stance.LEDGE).getLast() <= 31 && away > 1, away);
                    t.check("for what a jump off a wall costs", left[0] - left[1] > 0.8 && left[0] - left[1] < 1.4, left[0] + " " + left[1]);
                    t.check("and the server agrees", apart() < 0.1, apart());
                });
    }

    private Scene dashes() {
        return hanging("dash", 60).at(-9, () -> t.knowOnly(Ability.AIR_DASH)).at(-9, () -> fromTheSide(1.8)).at(28, () -> t.press(keys.keyDown))
                .at(30, () -> t.tap(MobilityKeys.DASH)).at(36, () -> t.release(keys.keyDown)).shots(t, 29, 31, 33, 35, 38).at(59, () -> {
                    double away = t.z - t.player().getZ();
                    t.check("a dash leaves the edge", in(Stance.LEDGE).getLast() <= 31 && away > 2, away + " " + in(Stance.LEDGE).getLast());
                    t.check("and the server agrees", apart() < 0.1 && served() == Stance.NONE, apart());
                });
    }

    private Scene guards() {
        boolean[] up = new boolean[1];
        return hanging("guard", 50).at(26, () -> t.press(keys.keyUse)).at(29, () -> up[0] = CombatAttachments.data(t.player()).guard.stance())
                .at(40, () -> t.release(keys.keyUse)).shots(t, 25, 27, 29, 33).at(49, () -> {
                    t.check("the guard lets go of the edge", in(Stance.LEDGE).getLast() <= 28, in(Stance.LEDGE).getLast());
                    t.check("and covers", up[0], "");
                    t.check("on both sides", served() == Stance.NONE, served());
                });
    }

    // In a fight.

    private void foe(double ahead, double high) {
        foe = t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setPersistenceRequired();
            mob.setSilent(true);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            mob.setHealth(1000);
            mob.moveTo(t.x + 0.4, t.y + high, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    private Scene strikes() {
        return hanging("strike", 90).at(-9, () -> foe(2.6, 3)).at(-9, this::fromTheLeft).at(20, () -> t.pitch = -35)
                .at(24, () -> t.tap(keys.keyAttack)).at(40, () -> t.tap(keys.keyAttack)).at(52, () -> t.check("after two strikes they still hang", now() == Stance.LEDGE, now()))
                .at(56, () -> t.tap(keys.keyAttack)).shots(t, 23, 24, 25, 26, 27, 28, 29, 31, 33, 41, 43, 45, 57, 59, 61).at(89, () -> {
                    List<String> two = mine.contacts.stream().filter(c -> c.startsWith("WALL")).toList();
                    t.check("two strikes with one hand", two.size() == 2, mine.contacts);
                    t.check("that whoever stands above feels", foe.asked.size() >= 2, foe.asked);
                    t.check("the third leaves the edge", in(Stance.LEDGE).getLast() <= 58, in(Stance.LEDGE).getLast());
                    t.check("and the server agrees", served() == Stance.NONE && apart() < 0.1, served() + " " + apart());
                });
    }

    private Scene hurt() {
        return hanging("hurt", 60).at(-9, () -> foe(-2, 1.4)).at(28, () -> change(p -> p.hurt(p.damageSources().mobAttack(foe), 2)))
                .shots(t, 27, 29, 31, 34).at(59, () -> {
                    t.check("a blow makes them let go", in(Stance.LEDGE).getLast() <= 31, in(Stance.LEDGE).getLast());
                    t.check("and they come down", t.player().onGround() && feet() < 0.01, feet());
                    t.check("on both sides", served() == Stance.NONE, served());
                });
    }

    /** He waits, they hang where he cannot reach, and it does not send him into hiding. */
    private Scene knight() {
        int[] fought = new int[2];
        return hanging("knight", 170).at(-9, () -> fromTheSide(2)).at(-9, () -> fought[0] = fought[1] = 0).at(19, () -> knight = t.server(p -> {
            RuneKnight one = new RuneKnight(RivalEntities.RUNE_KNIGHT.get(), p.serverLevel());
            one.setPersistenceRequired();
            one.setNoAi(true); // Or his blow would take them off the edge sooner.
            one.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
            one.moveTo(t.x + 1, t.y, t.z - 2, 0, 0);
            p.serverLevel().addFreshEntity(one);
            one.setTarget(p);
            return one;
        })).during(20, 169, () -> {
            if (t.player().getData(MobilityAttachments.FOUGHT) && now() == Stance.LEDGE) {
                fought[0]++;
            }
        }).at(26, () -> t.check("it is a fight", t.server(Alertness::inFight) && t.player().getData(MobilityAttachments.FOUGHT), ""))
                .shots(t, 18, 30, 60, 76, 80, 84, 88, 110, 130, 150).at(94, () -> {
                    t.check("in a fight nobody hangs for more than 60 ticks", Math.abs(fought[0] - 60) <= 2, fought[0] + " of " + in(Stance.LEDGE).size());
                    t.check("on both sides", served() == Stance.NONE, served());
                    change(p -> knight.setNoAi(false));
                }).at(169, () -> t.check("he is still after them", knight.isAlive() && t.server(p -> knight.getTarget() == p) && knight.distanceTo(t.player()) < 6,
                        knight.distanceTo(t.player())));
    }

    /** A minute of everything there is by a wall that could be climbed: the hands never go to it without the key. */
    private Scene fight() {
        int last = 1240;
        Scene scene = scene("ledge-fight", last).at(-9, () -> t.knowOnly(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.WALL_JUMP))
                .at(-9, () -> wall(WALL, WALL + 1, 6)).at(-9, () -> foe(0.9, 0)).at(-9, () -> fromTheSide(2)).at(0, () -> t.press(keys.keyUp));
        for (int n = 0; n < 1200; n += 60) {
            int round = n / 60;
            scene.at(n + 2, () -> t.tap(keys.keyAttack)).at(n + 9, () -> t.tap(keys.keyAttack)).at(n + 16, () -> t.tap(keys.keyAttack))
                    .at(n + 24, () -> t.press(round % 2 == 0 ? keys.keyRight : keys.keyLeft)).at(n + 26, () -> t.tap(MobilityKeys.DASH))
                    .at(n + 34, () -> t.release(round % 2 == 0 ? keys.keyRight : keys.keyLeft)).at(n + 36, () -> t.tap(keys.keyShift))
                    .at(n + 48, () -> t.press(keys.keyUse)).at(n + 56, () -> t.release(keys.keyUse))
                    // Thrown up against the wall, as by a blow: pushing and falling along the edge.
                    .at(n + 57, () -> change(p -> {
                        p.setDeltaMovement(0, 0.6, 0.1);
                        p.hurtMarked = true;
                    }));
            scene.at(n + 40, () -> change(p -> { // The dash and the roll take them to the end of the wall.
                p.teleportTo(p.serverLevel(), t.x, t.y, t.z + 0.3, 0, 10);
                dev.doomforge.stamina.Stamina.restore(p, 15);
            }));
        }
        return scene.shots(t, 4, 28, 62, 64, 66, 68, 70, 72, 604, 670).at(last - 1, () -> {
            double high = moments.stream().mapToDouble(m -> m.at.y - t.y).max().orElse(0);
            t.check("they went by the edge again and again", high > 1.6, high);
            t.check("in a minute not one unwanted grab", in(Stance.LEDGE).isEmpty() && in(Stance.CLIMB_UP).isEmpty() && in(Stance.VAULT).isEmpty(), in(Stance.LEDGE));
            t.check("and there was a fight", mine.contacts.size() >= 20, mine.contacts.size());
        });
    }

    // Low walls.

    private Scene vault(String name, int deep, boolean room) {
        return scene("vault-" + name, 60).at(-9, () -> fill(4, 3 + deep, 0, 0, Blocks.STONE_BRICKS.defaultBlockState()))
                .at(-9, () -> {
                    if (!room) {
                        fill(3, 5, 2, 2, Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }).at(-9, () -> t.film(new Vec3(t.x - 4.6, t.y + 1.5, t.z + 4), new Vec3(t.x, t.y + 0.9, t.z + 4))).at(-6, () -> t.press(keys.keyUp))
                .during(-5, 30, () -> t.player().setSprinting(true)).during(0, 20, () -> {
                    if (t.player().onGround() && in(Stance.VAULT).isEmpty() && t.player().getZ() > Math.floor(t.z) + 3) {
                        t.tap(keys.keyJump);
                    }
                }).at(26, () -> t.release(keys.keyUp)).shots(t, IntStream.range(2, 18).toArray()).at(59, () -> {
                    List<Integer> over = in(Stance.VAULT);
                    if (!room) {
                        t.check("with no room it is a jump like any other", over.isEmpty(), over);
                        return;
                    }
                    t.check("they go over it in eight ticks", over.size() == 8, over);
                    List<Double> steps = new ArrayList<>();
                    for (int i = 1; i < moments.size(); i++) {
                        if (over.contains(moments.get(i).tick)) {
                            steps.add(moments.get(i).at.z - moments.get(i - 1).at.z);
                        }
                    }
                    t.check("without stopping", steps.stream().allMatch(s -> s > 0.25), steps);
                    double top = moments.stream().mapToDouble(m -> m.at.y - t.y).max().orElse(0);
                    t.check("and just as high as they need", top >= 1 && top < 1.2, top);
                    Moment end = moments.stream().filter(m -> m.tick == over.getLast() + 3).findFirst().orElseThrow();
                    t.check(deep == 1 ? "to the other side" : "onto it", deep == 1 ? end.at.z > Math.floor(t.z) + 5 : Math.abs(end.at.y - t.y - 1) < 0.1,
                            end.at.subtract(t.x, t.y, t.z));
                    t.check("the server has them there", apart() < 0.1, apart());
                });
    }

    // Where it must not work.

    private Scene notLearnt(String what) {
        return scene("ledge-without-" + what, 60).at(-9, () -> t.knowOnly()).at(-9, () -> wall(WALL, WALL + 2, 5)).at(-9, () -> fromTheSide(2)).at(-9, () -> {
            switch (what) {
                case "gift" -> change(Gifts::giveBack);
                case "place" -> ArenaSettings.parkour(Parkour.SAGA);
                default -> ArenaSettings.newCore(false);
            }
        }).at(-2, () -> t.press(keys.keyUp)).at(4, () -> t.press(keys.keyJump)).at(50, () -> t.release(keys.keyJump)).at(50, () -> t.release(keys.keyUp))
                .shots(t, 8, 12, 16).at(59, () -> {
                    double high = moments.stream().mapToDouble(m -> m.at.y - t.y).max().orElse(0);
                    t.check("they jump as always", high > 1.2 && high < 1.3 && in(Stance.LEDGE).isEmpty(), high + " " + in(Stance.LEDGE));
                });
    }

    /** Pressed a little before the wall and kept down: the hands take the edge, and that press is no jump off the wall as well. */
    private Scene early() {
        return scene("ledge-early", 60).at(-9, () -> t.knowOnly(Ability.WALL_JUMP)).at(-9, () -> wall(WALL, WALL + 2, 5)).at(-9, () -> fromTheSide(2))
                .at(4, () -> t.tap(keys.keyJump)).at(8, () -> t.press(keys.keyUp)).at(9, () -> t.press(keys.keyJump)).at(40, () -> t.release(keys.keyJump))
                .at(26, () -> t.release(keys.keyUp)).shots(t, 8, 10, 12, 13, 14, 15, 16, 18, 20, 24).at(59, () -> {
                    t.check("the edge is taken", !in(Stance.LEDGE).isEmpty(), in(Stance.LEDGE));
                    t.check("and they end up on top", Math.abs(feet() - 2.5) < 0.01 && t.player().onGround(), feet() + " " + in(Stance.CLIMB_UP));
                    t.check("the server too", apart() < 0.1, apart());
                });
    }

    /** Of something that nobody did to them: the dead hold on to nothing. */
    private Scene dies() {
        return hanging("dies", 50).at(28, () -> change(p -> p.hurt(p.damageSources().fellOutOfWorld(), 1000))).shots(t, 27, 30, 34, 38).at(36, () -> {
            t.check("they are dead", t.player().isDeadOrDying(), t.player().getHealth());
            t.check("and hang no more", now() == Stance.NONE && served() == Stance.NONE, now() + ", " + served());
        });
    }

    /** Whoever left while hanging comes back in the air, and that one fall does not hurt. */
    private Scene comesBack() {
        float[] health = new float[1];
        return scene("ledge-comes-back", 120).at(-9, () -> t.knowOnly()).at(0, () -> change(p -> p.teleportTo(p.serverLevel(), t.x, t.y + 14, t.z, 0, 0))).at(2, () -> change(p -> {
            p.resetFallDistance();
            ServerLedge.onJoin(new PlayerEvent.PlayerLoggedInEvent(p));
        })).at(40, () -> {
            t.check("down, and not hurt", t.player().onGround() && feet() < 0.01 && t.player().getHealth() == 20, feet() + " " + t.player().getHealth());
            change(p -> p.teleportTo(p.serverLevel(), t.x, t.y + 14, t.z, 0, 0));
        }).at(90, () -> health[0] = t.player().getHealth()).at(119, () -> t.check("the next fall hurts like any other", health[0] < 15, health[0]));
    }

    /** The stone goes away under the hands: they fall with nothing pulling them. */
    private Scene broken(int lag) {
        double[] z = new double[1];
        return hanging("broken" + (lag > 0 ? "-late" : ""), 60).at(18, () -> Lag.set(t, lag)).at(26, () -> z[0] = t.player().getZ())
                .at(28, () -> fill(WALL, WALL + 2, 0, 2, Blocks.AIR.defaultBlockState())).shots(t, 27, 30, 33, 37).at(56, () -> Lag.set(t, 0)).at(59, () -> {
                    t.check("without an edge they fall", in(Stance.LEDGE).getLast() <= 30 + 2 * lag && t.player().onGround(), in(Stance.LEDGE).getLast());
                    t.check("straight down", Math.abs(t.player().getZ() - z[0]) < 0.05, t.player().getZ() - z[0]);
                    t.check("not hurt", t.player().getHealth() == 20, t.player().getHealth());
                });
    }

    /** Everything comes late, and nothing is taken back. */
    private Scene delayed() {
        return scene("ledge-late", 90).at(-9, () -> t.knowOnly()).at(-9, () -> wall(WALL, WALL + 2, 6)).at(-9, () -> t.orbit(60, 6, 4.2)).at(-4, () -> Lag.set(t, LAG))
                .at(-2, () -> t.press(keys.keyUp)).at(4, () -> t.press(keys.keyJump)).at(40, () -> t.release(keys.keyJump)).at(22, () -> t.release(keys.keyUp))
                .at(80, () -> Lag.set(t, 0)).shots(t, 10, 14, 18, 22, 26).at(89, () -> {
                    t.check("up in one go", Math.abs(feet() - 3) < 0.01 && in(Stance.CLIMB_UP).size() == LedgeMotion.CLIMB_TICKS, feet() + " " + in(Stance.CLIMB_UP));
                    boolean back = IntStream.range(1, moments.size()).anyMatch(i -> moments.get(i).tick > 6 && moments.get(i).tick < 30
                            && moments.get(i).at.z < moments.get(i - 1).at.z - 0.01);
                    t.check("and nobody pulls them back", !back, moments.stream().map(m -> m.tick + " " + m.at.z).toList());
                    t.check("the server has them there", apart() < 0.1, apart());
                });
    }

    // The tower.

    /** So far from its axis and so high, a floor with a wall of two and a half blocks: one jump and an edge. */
    private void step(int away, int high) {
        change(p -> {
            BlockPos foot = middle.offset(0, high, away);
            for (BlockPos b : BlockPos.betweenClosed(foot.offset(-2, -1, -2), foot.offset(2, 7, 2))) {
                p.serverLevel().setBlockAndUpdate(b, b.getY() < foot.getY() ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            for (BlockPos b : BlockPos.betweenClosed(foot.offset(-2, 0, 1), foot.offset(2, 2, 2))) {
                p.serverLevel().setBlockAndUpdate(b, (b.getY() == foot.getY() + 2 ? Blocks.STONE_BRICK_SLAB : Blocks.STONE_BRICKS).defaultBlockState());
            }
            p.resetFallDistance(); // They may come from a fall.
            p.setHealth(p.getMaxHealth());
            p.teleportTo(p.serverLevel(), foot.getX() + 0.5, foot.getY(), foot.getZ() - 0.5, 0, -10);
        });
    }

    private void tries(Scene scene, int from, int away, int high, String what, boolean holds) {
        scene.at(from, () -> step(away, high)).at(from + 1, () -> t.pitch = -10).at(from + 24, () -> t.press(keys.keyUp)).at(from + 30, () -> t.press(keys.keyJump))
                .at(from + 34, () -> t.release(keys.keyJump)).at(from + 37, () -> t.press(keys.keyJump)).at(from + 60, () -> t.release(keys.keyJump))
                .at(from + 60, () -> t.release(keys.keyUp)).at(from + 64, () -> {
                    boolean held = moments.stream().anyMatch(m -> m.tick > from && m.stance == Stance.LEDGE);
                    t.check(what, held == holds, "smooth here: " + t.server(p -> p.getData(MobilityAttachments.SMOOTH)));
                });
        scene.shots(t, from + 28, from + 36, from + 38, from + 40, from + 44, from + 50);
    }

    /** A real one, as the world made it. */
    private Scene tower() {
        Scene scene = scene("ledge-tower", 420).inTerrain().at(-9, () -> {
            // The third: in the nearest ones other scenes defeat her, and with her fallen the veils are gone.
            RuinPiece piece = t.server(p -> RuinScenes.nearest(p.serverLevel(), RuinKind.VEILED_TOWER, p.serverLevel().getSharedSpawnPos(), 3).getLast());
            middle = piece.at(new Spot(0, 0, 0));
            t.renderDistance(6);
            t.travel(middle.getX() + 0.5, middle.getY() + 60, middle.getZ() + 0.5, GameType.SPECTATOR);
        }).until(-6, "the land is there", 2400, t::loaded).at(0, () -> {
            t.knowOnly();
            t.holdLook = false;
            change(p -> {
                learn(p);
                p.setGameMode(GameType.SURVIVAL);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            });
        });
        tries(scene, 1, 13, 14, "outside, under the veils, the hand slips", false);
        tries(scene, 81, 13, 0, "low down there is no veil", true);
        tries(scene, 161, 3, 14, "inside it holds", true);
        scene.at(238, () -> change(p -> ClearedPlaces.spent(p.serverLevel(), "doomforge:ysra", middle)));
        tries(scene, 241, 13, 14, "once she has fallen it holds outside too", true);
        return scene.at(330, () -> change(p -> {
            p.resetFallDistance();
            p.setHealth(p.getMaxHealth());
            p.teleportTo(p.serverLevel(), middle.getX() + 0.5, middle.getY() + 34, middle.getZ() + 8.5, 180, 0);
        }))
                .shots(t, 400).at(419, () -> {
                    Vec3 top = Vec3.atBottomCenterOf(middle.above(36));
                    t.check("she is there and so are they", t.player().isAlive() && !t.server(p -> p.serverLevel().getEntitiesOfClass(Ysra.class,
                            p.getBoundingBox().inflate(30))).isEmpty(), t.player().getHealth());
                    t.check("while a guardian fights, nothing holds in her arena", t.server(p -> p.getData(MobilityAttachments.SMOOTH).smooth(top.x, top.y, top.z)),
                            t.server(p -> p.getData(MobilityAttachments.SMOOTH)));
                });
    }

    // Two games.

    /** The server tells the first game that the second player is gone, and later that they are there: as for who comes from far. */
    private void tracked(boolean seen) {
        change(first -> {
            try {
                var map = ChunkMap.class.getDeclaredField("entityMap");
                map.setAccessible(true);
                Object entry = ((Map<?, ?>) map.get(first.serverLevel().getChunkSource().chunkMap))
                        .get(first.server.getPlayerList().getPlayerByName(Pair.NAME).getId());
                var turn = entry.getClass().getDeclaredMethod(seen ? "updatePlayer" : "removePlayer", ServerPlayer.class);
                turn.setAccessible(true);
                turn.invoke(entry, first);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** The second one hangs, late, for longer than the server lets anybody float; the first one sees it. */
    private Scene pair() {
        String[] seen = new String[3];
        int[] floated = new int[1];
        double[] place = new double[1];
        return scene("pair-ledge", 200).at(-10, () -> t.other().play(o -> {
            ArenaSettings.newCore(true);
            ArenaSettings.saga(true);
        })).at(-9, () -> t.other().server(p -> {
            learn(p);
            BlockPos feet = BlockPos.containing(t.x + Other.LEFT, t.y, t.z);
            for (BlockPos b : BlockPos.betweenClosed(feet.offset(-1, 0, WALL), feet.offset(1, 2, WALL + 2))) {
                p.serverLevel().setBlockAndUpdate(b, Blocks.STONE_BRICKS.defaultBlockState());
            }
            return null;
        })).at(-9, () -> t.film(new Vec3(t.x + Other.LEFT + 3, t.y + 2.6, t.z - 2.5), new Vec3(t.x + Other.LEFT, t.y + 2, t.z + 1.6))).at(-3, () -> t.delay(LAG))
                .at(0, () -> t.other().play(o -> o.press(o.mc.options.keyUp))).at(8, () -> t.other().play(o -> o.tap(o.mc.options.keyJump)))
                .at(15, () -> t.other().play(o -> o.tap(o.mc.options.keyJump))).at(18, () -> t.other().play(o -> o.release(o.mc.options.keyUp)))
                .during(20, 139, () -> floated[0] = Math.max(floated[0], t.other().server(p -> p.connection.aboveGroundTickCount)))
                .at(40, () -> seen[0] = MobilityAttachments.stance(t.other().seen()) + " " + clip(t.other().seen()) + " " + Math.round(t.other().seen().yBodyRot))
                .during(90, 97, () -> tracked(false)).at(97, () -> t.check("for a moment they are not there", t.other().seen() == null, t.other().seen()))
                .at(98, () -> tracked(true)).at(139, () -> seen[1] = MobilityAttachments.stance(t.other().seen()) + " " + clip(t.other().seen()))
                .at(140, () -> t.other().shot("hanging")).at(141, () -> t.other().play(o -> o.tap(o.mc.options.keyJump)))
                .shots(t, 14, 18, 22, 40, 100, 144, 148, 150, 152, 154, 158, 164).at(180, () -> t.delay(0)).at(198, () -> {
                    place[0] = t.other().server(p -> p.getY()) - t.y;
                    seen[2] = MobilityAttachments.stance(t.other().seen()) + "";
                    t.check("the first one sees them hang, and so does whoever comes late", seen[0].startsWith("LEDGE " + MobilityClips.LEDGE) && seen[1].startsWith("LEDGE " + MobilityClips.LEDGE), Arrays.toString(seen));
                    t.check("facing the wall", Math.abs(Integer.parseInt(seen[0].split(" ")[2])) <= 45, seen[0]);
                    t.check("120 ticks without being taken for a cheat", floated[0] <= 3 && t.other().in(), floated[0]);
                    t.check("and they go up", Math.abs(place[0] - 3) < 0.01, place[0]);
                    t.check("where their own game has them", Math.abs(t.other().ask(o -> o.player().getY()) - t.y - 3) < 0.01, "");
                    t.check("and it is over", seen[2].equals("NONE"), seen[2]);
                }).at(199, () -> t.other().play(o -> ArenaSettings.standard()));
    }
}
