package dev.doomforge.playtest;

import dev.doomforge.camp.Camps;
import dev.doomforge.camp.core.CampPlan;
import dev.doomforge.camp.core.Outcome;
import dev.doomforge.camp.core.Own;
import dev.doomforge.camp.core.Post;
import dev.doomforge.camp.core.Round;
import dev.doomforge.camp.core.ShadowRoute;
import dev.doomforge.camp.core.Way;
import dev.doomforge.candle.Candle;
import dev.doomforge.candle.CandleSergeant;
import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.candle.core.Soldier;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.path.ClearedPlaces;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.saga.Gifts;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.EmberTraps;
import dev.doomforge.ruin.Fires;
import dev.doomforge.ruin.RuinPiece;
import dev.doomforge.ruin.RuinRegistry;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.Spot;
import dev.doomforge.ruin.core.TrapClock.Phase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The bastion that the soldiers of the candle hold: how they move in, the three ways to them, and that beaten it stays beaten. */
final class CampScenes {
    private static final int REACH = RuinKind.FALLEN_BASTION.reach();
    private static final int APART = 80;

    private final Playtest t;
    private final Options keys;
    private RuinPiece bastion;
    private CampPlan plan;
    private BlockPos middle;
    private Map<BlockPos, BlockState> before = new HashMap<>();
    /** The way that the player is being led along, and since when. */
    private List<ShadowRoute.Step> route;
    private long since;
    private double most;
    private final Map<Post.Duty, Double> lag = new EnumMap<>(Post.Duty.class);
    /** How many degrees its head has been away from where it has to look, once it has had time to turn. */
    private final Map<Post.Duty, Double> gaze = new EnumMap<>(Post.Duty.class);
    private boolean measures;
    private int scenes;
    /** The places that the keys take the player through, and how many of them are behind. */
    private List<ShadowRoute.Step> steps;
    private int done;
    private double highest;
    private float weakest;
    private final List<Vec3> trail = new ArrayList<>();
    private final List<String> lately = new ArrayList<>();
    private Vec3 was = Vec3.ZERO;
    private int still;
    private int rang;

    CampScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> lead());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> watch());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> walk());
    }

    List<Scene> all() {
        return Scene.tagged("mundo", "c1", List.of(pair().tags("pair"), movesIn(), little(), rounds(), doubts().tags("sombra", "c1"), way(Way.GATE, Stealth.ALL).tags("sombra", "c1"),
                way(Way.WALL, Stealth.ALL).tags("sombra", "c1"), way(Way.BREACH, Stealth.CAMPS).tags("sombra", "c1"), climb(Way.WALL).tags("altura", "c1"), climb(Way.BREACH).tags("altura", "c1"), front(), duel(), mixed(), plain(), back(), built(), home(),
                braziers().tags("sombra", "c1"), away(), off()));
    }

    // Helpers.

    private void change(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    /** On the server: once per tick, where the drawing says that somebody unseen would be by now. */
    private void lead() {
        List<ShadowRoute.Step> way = route;
        if (way == null || t.mc.getSingleplayerServer() == null || t.mc.getSingleplayerServer().getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        ServerPlayer p = t.mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
        int at = (int) (p.level().getGameTime() - since) + way.getFirst().tick();
        ShadowRoute.Step from = way.getFirst();
        ShadowRoute.Step to = from;
        for (ShadowRoute.Step each : way) {
            from = to;
            to = each;
            if (each.tick() >= at) {
                break;
            }
        }
        double share = to.tick() == from.tick() ? 1 : Math.clamp((at - from.tick()) / (double) (to.tick() - from.tick()), 0, 1);
        double up = to.half() > from.half() ? Math.min(1, share * 2) : share < 0.5 ? 0 : share * 2 - 1; // Not through a corner.
        double along = to.half() > from.half() ? Math.max(0, share * 2 - 1) : Math.min(1, share * 2);
        boolean flat = to.half() == from.half();
        Vec3 here = Vec3.atBottomCenterOf(middle).add(from.x() + (to.x() - from.x()) * (flat ? share : along),
                (from.half() + (to.half() - from.half()) * up) / 2, from.z() + (to.z() - from.z()) * (flat ? share : along));
        float yaw = to.x() == from.x() && to.z() == from.z() ? p.getYRot() : (float) Math.toDegrees(Math.atan2(to.z() - from.z(), to.x() - from.x())) - 90;
        p.connection.teleport(here.x, here.y, here.z, yaw, 10);
        p.resetFallDistance();
    }

    /**
     * On the client: the keys that take one to the next place of the way, as somebody careful would press them. Down from anything higher
     * than a step one crouches up to the very edge, and only then lets go.
     */
    private void walk() {
        if (steps == null || t.player() == null) {
            return;
        }
        Vec3 here = t.player().position().subtract(Vec3.atBottomCenterOf(middle));
        for (int i = Math.min(done + 2, steps.size() - 1); i >= done; i--) {
            ShadowRoute.Step at = steps.get(i);
            if (Math.hypot(at.x() - here.x, at.z() - here.z) < 0.4 && Math.abs(at.half() / 2.0 - here.y) < 0.6) {
                done = i + 1;
                break;
            }
        }
        highest = Math.max(highest, here.y);
        weakest = Math.min(weakest, t.player().getHealth());
        if (trail.isEmpty() || trail.getLast().distanceTo(here) > 0.8) {
            trail.add(new Vec3(Math.round(here.x * 10) / 10.0, Math.round(here.y * 10) / 10.0, Math.round(here.z * 10) / 10.0));
        }
        if (done >= steps.size()) {
            stop();
            return;
        }
        ShadowRoute.Step to = steps.get(done);
        double away = Math.hypot(to.x() - here.x, to.z() - here.z);
        double up = to.half() / 2.0 - here.y;
        boolean ground = t.player().onGround();
        if (away > 0.3) { // Nearer than that it is under the feet, or right ahead.
            t.player().setYRot((float) Math.toDegrees(Math.atan2(to.z() - here.z, to.x() - here.x)) - 90);
        }
        still = ground && here.distanceTo(was) < 0.01 ? still + 1 : 0;
        was = here;
        lately.add(String.format("%.2f %.2f %.2f%s still %d yaw %.0f v %.2f %.2f %.2f", here.x, here.y, here.z, ground ? " ground" : "", still, t.player().getYRot(),
                t.player().getDeltaMovement().x, t.player().getDeltaMovement().y, t.player().getDeltaMovement().z));
        if (lately.size() > 12) {
            lately.removeFirst();
        }
        hold(keys.keyShift, ground && up < -0.6 && still < 3);
        // Over a hole as wide as oneself it stops, or the legs step across it.
        hold(keys.keyUp, ground ? up > -0.6 || away > 0.15 : away > 0.3);
        // Up the edge it takes the key down; for the next jump it has to be pressed anew.
        hold(keys.keyJump, up > 0.6 && !(ground && keys.keyJump.isDown()));
    }

    private void hold(KeyMapping key, boolean down) {
        if (down) {
            t.press(key);
        } else {
            t.release(key);
        }
    }

    /** Nothing of the way is left in the keys: a scene that fails may not spoil the next one. */
    private void stop() {
        steps = null;
        for (KeyMapping key : List.of(keys.keyUp, keys.keyJump, keys.keyShift)) {
            t.release(key);
        }
    }

    private boolean arrived() {
        return t.server(p -> p.level().getGameTime() - since) >= route.getLast().tick() - route.getFirst().tick() + 2;
    }

    private boolean walked() { return steps == null; }

    private void watch() {
        if (!t.playing("camp") && !t.playing("pair-camp") || t.mc.getSingleplayerServer() == null) {
            return;
        }
        for (ServerPlayer p : t.mc.getSingleplayerServer().getPlayerList().getPlayers()) {
            for (CandleSoldier one : Camps.bodies()) {
                most = Math.max(most, Alertness.suspicion(one, p));
            }
        }
        if (measures) {
            long now = t.mc.getSingleplayerServer().overworld().getGameTime();
            List<CandleSoldier> all = Camps.bodies();
            for (int i = 0; i < Math.min(all.size(), plan.posts().size()); i++) {
                Round.Pose pose = plan.posts().get(i).round().pose(now);
                Vec3 to = Vec3.atBottomCenterOf(middle).add(pose.x(), pose.y(), pose.z());
                lag.merge(plan.posts().get(i).duty(), all.get(i).position().distanceTo(to), Math::max);
                double looks = yaw(pose);
                if (looks == yaw(plan.posts().get(i).round().pose(now - 20)) && looks == yaw(plan.posts().get(i).round().pose(now + 10))) {
                    gaze.merge(plan.posts().get(i).duty(), (double) Mth.degreesDifferenceAbs(all.get(i).getYHeadRot(), (float) looks), Math::max);
                }
            }
        }
    }

    private static double yaw(Round.Pose pose) { return Math.toDegrees(Math.atan2(pose.lookZ(), pose.lookX())) - 90; }

    /** A bastion of its own, with somebody in the air over its gate. Nobody holds it yet. */
    private Scene scene(String name, long seed, int quarters, Stealth stealth) {
        int which = scenes++;
        return new Scene("camp-" + name).at(-12, () -> {
            begin(seed, quarters, stealth, which);
            stand(plan.way(Way.GATE).from(), 12, GameType.CREATIVE);
        }).until(-8, "the land is there", 600, t::loaded).at(-8, () -> change(p -> {
            p.serverLevel().getEntitiesOfClass(Monster.class, new AABB(middle).inflate(60)).forEach(Monster::discard);
            RuinScenes.put(p.serverLevel(), bastion);
        }));
    }

    private void begin(long seed, int quarters, Stealth stealth, int which) {
        route = null;
        stop();
        measures = false;
        most = 0;
        lag.clear();
        gaze.clear();
        rang = 0;
        ArenaSettings.saga(true);
        ArenaSettings.stealth(stealth);
        t.renderDistance(8);
        middle = BlockPos.containing(t.x - 240, t.y, t.z + APART * which);
        bastion = new RuinPiece(RuinKind.FALLEN_BASTION, seed, quarters, middle);
        plan = CampPlan.of(seed, quarters);
    }

    private void stand(Spot off, double up, GameType as) {
        t.travel(middle.getX() + off.x() + 0.5, middle.getY() + up, middle.getZ() + off.z() + 0.5, as);
    }

    private Scene held(String name, long seed, int quarters, Stealth stealth) {
        return scene(name, seed, quarters, stealth).at(-6, this::hold).until(-1, "they are at their posts", 200, () -> bodies() == 5);
    }

    /** Whoever kept it has fallen, as before anybody can hold it. */
    private void hold() {
        change(p -> EmberTraps.spend(p.serverLevel(), middle));
        t.check("they move in", t.server(p -> Camps.hold(p.serverLevel(), bastion)), middle);
    }

    private List<String> who() {
        return t.server(p -> Camps.bodies().stream().map(b -> b.soldier() + " " + b.blockPosition().subtract(middle).toShortString()).toList());
    }

    private int bodies() { return t.server(p -> Camps.bodies().size()); }

    /** All of them that are in the land, whoever they belong to. */
    private int soldiers() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(CandleSoldier.class, new AABB(middle).inflate(70), Mob::isAlive).size());
    }

    private Optional<Outcome> outcome() { return t.server(p -> Camps.outcome(p.server, middle)); }

    private CandleSoldier body(Soldier who) {
        return t.server(p -> Camps.bodies().stream().filter(b -> b.soldier() == who).findFirst().orElse(null));
    }

    private void remember() {
        before = t.server(p -> cells(p.serverLevel()));
    }

    private Map<BlockPos, BlockState> cells(ServerLevel level) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        BlockPos.betweenClosed(middle.offset(-REACH, -4, -REACH), middle.offset(REACH, 22, REACH)).forEach(b -> all.put(b.immutable(), level.getBlockState(b)));
        return all;
    }

    /** What is not as it was: where, what it was and what it is. Not the grass that Minecraft lets die under a block. */
    private Map<BlockPos, String> changed() {
        return t.server(p -> {
            Map<BlockPos, String> all = new HashMap<>();
            cells(p.serverLevel()).forEach((at, now) -> {
                BlockState was = before.get(at);
                if (!was.equals(now) && !(was.is(Blocks.GRASS_BLOCK) && now.is(Blocks.DIRT))) {
                    all.put(at, (was.isAir() ? "air" : was.toString()) + " -> " + now);
                }
            });
            return all;
        });
    }

    /** Nothing hurts them, and they are seen all the same: whoever is invulnerable is no prey for a mob. */
    private static void steel(ServerPlayer p) { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 4, false, false)); }

    private static void kill(ServerPlayer by, CandleSoldier who) {
        who.invulnerableTime = 0;
        who.hurt(by.damageSources().playerAttack(by), 1000);
    }

    private void look(Scene scene, int at, String name, Vec3 eye, Vec3 to) {
        scene.at(at, () -> {
            Vec3 zero = Vec3.atBottomCenterOf(middle);
            t.watch(zero.add(eye), zero.add(to));
        }).at(at + 12, () -> t.shot(name));
    }

    private Vec3 at(Spot spot) { return new Vec3(spot.x(), spot.y(), spot.z()); }

    // The scenes.

    private Scene movesIn() {
        Scene scene = scene("moves-in", 7919, 1, Stealth.ALL).at(-7, this::remember).at(-6, this::hold)
                .until(0, "they are at their posts", 200, () -> bodies() == 5).at(1, () -> {
                    Map<BlockPos, String> now = changed();
                    Map<BlockPos, String> traps = new HashMap<>(now);
                    traps.values().removeIf(what -> !what.contains("ember_trap"));
                    now.keySet().removeAll(traps.keySet());
                    t.check("they bring what they need, and no more than 14", now.size() >= 10 && now.size() <= CampPlan.BLOCKS, now);
                    t.check("each thing where it was drawn", t.server(p -> plan.own().stream().noneMatch(o -> p.level().getBlockState(bastion.at(o.at())).isAir())), now);
                    t.check("only where there was air", now.values().stream().allMatch(what -> what.startsWith("air -> ")), now);
                    List<Phase> asleep = t.server(p -> bastion.plan().marks(Mark.Kind.TRAP).stream().filter(m -> !m.boss())
                            .map(m -> ((EmberTrapEntity) p.level().getBlockEntity(bastion.at(new Spot(m.x(), m.y(), m.z())))).phase()).toList());
                    t.check("what slept in the gate and the towers is spent", asleep.size() == 3 && asleep.stream().allMatch(Phase.SPENT::equals), asleep);
                    t.check("whoever kept the middle is gone", t.server(p -> ((EmberTrapEntity) p.level().getBlockEntity(middle)).phase()) == Phase.SPENT, "");
                    Map<Soldier, Integer> who = new EnumMap<>(Soldier.class);
                    change(p -> Camps.bodies().forEach(b -> who.merge(b.soldier(), 1, Integer::sum)));
                    t.check("three, an archer and a sergeant", who.equals(Map.of(Soldier.CANDLE, 3, Soldier.ARCHER, 1, Soldier.SERGEANT, 1)), who);
                    double far = t.server(p -> {
                        double worst = 0;
                        for (int i = 0; i < 5; i++) {
                            Round.Pose pose = plan.posts().get(i).round().pose(p.level().getGameTime());
                            worst = Math.max(worst, Camps.bodies().get(i).position().distanceTo(Vec3.atBottomCenterOf(middle).add(pose.x(), pose.y(), pose.z())));
                        }
                        return worst;
                    });
                    t.check("each at its post", far < 3, far);
                    t.check("none of them is saved with the land", t.server(p -> Camps.bodies().stream().noneMatch(CandleSoldier::shouldBeSaved)), "");
                    t.check("another cannot be held meanwhile", !t.server(p -> Camps.hold(p.serverLevel(),
                            new RuinPiece(RuinKind.FALLEN_BASTION, 3, 0, middle.offset(200, 0, 0)))), "");
                });
        look(scene, 4, "above", new Vec3(-34, 26, -28), Vec3.ZERO);
        scene.until(16, "the land is drawn", 600, t::loaded);
        look(scene, 20, "gate", at(plan(7919, 1).way(Way.GATE).from()).scale(1.25).add(0, 2, 0), new Vec3(0, 1, 0));
        for (Way way : List.of(Way.WALL, Way.BREACH)) {
            Vec3 foot = at(plan(7919, 1).way(way).own().getFirst().at());
            look(scene, 36 + 16 * way.ordinal(), way.name().toLowerCase(), foot.scale(1.4).add(3, 4, 3), foot.add(0, 1.5, 0));
        }
        look(scene, 84, "yard", new Vec3(9, 9, 9), new Vec3(0, 0, 0));
        scene.at(98, () -> change(p -> p.serverLevel().setDayTime(18000)));
        look(scene, 130, "night", new Vec3(-34, 26, -28), Vec3.ZERO);
        return scene;
    }

    private static CampPlan plan(long seed, int quarters) { return CampPlan.of(seed, quarters); }

    /** With little of the land in sight they are found one by one, and nobody is given up for standing where it ends. */
    private Scene little() {
        return scene("little-land", 7919, 0, Stealth.ALL).at(-6, () -> {
            hold();
            t.travel(middle.getX() + 600, t.y + 2, middle.getZ(), GameType.CREATIVE);
            t.renderDistance(4);
        }).until(0, "nobody is there any more", 600, () -> bodies() == 0 && t.server(p -> !p.serverLevel().isLoaded(middle)))
                .at(0, () -> stand(new Spot(0, 0, 62), 14, GameType.CREATIVE)).until(4, "the land is there", 1200, t::loaded)
                .until(8, "whoever keeps the gate is there", 200, () -> bodies() > 0).at(28, () -> {
                    List<String> who = who();
                    t.check("and nobody of whom there is no land yet", who.size() < 5 && who.stream().anyMatch(w -> w.startsWith("CANDLE -1, 0, 17")), who);
                    stand(new Spot(0, 0, 20), 14, GameType.CREATIVE);
                }).until(40, "the others too, from nearer", 600, () -> bodies() == 5).at(60, () -> t.check("nobody twice", soldiers() == 5, soldiers()));
    }

    /** They keep step with the clock: otherwise nobody could learn it, and the way of the drawing would not be there. */
    private Scene rounds() {
        return held("rounds", 7919, 0, Stealth.ALL).at(0, () -> stand(new Spot(0, 0, 34), 24, GameType.CREATIVE)).at(80, () -> measures = true)
                .at(80 + Round.PERIOD * 2, () -> {
                    measures = false;
                    inStep();
                    t.check("whoever flies about in creative is nobody's business", most == 0, most);
                });
    }

    private void inStep() {
        t.check("nobody is a step away from where the clock says", lag.size() == 5 && lag.values().stream().allMatch(d -> d < 1), lag);
        t.check("and each looks where it has to", gaze.size() == 5 && gaze.values().stream().allMatch(d -> d < 10), gaze);
    }

    /** Whoever has heard something leaves its round to look, and is in step with the others again afterwards. */
    private Scene doubts() {
        double[] far = new double[1];
        BlockPos[] noise = new BlockPos[1];
        return held("doubts", 7919, 0, Stealth.ALL).at(0, () -> stand(new Spot(0, 0, 44), 0, GameType.SURVIVAL)).at(20, () -> {
            far[0] = 0;
            change(p -> {
                CandleSoldier yard = Camps.bodies().get(2);
                BlockPos at = yard.blockPosition().subtract(middle);
                double away = Math.hypot(at.getX(), at.getZ()); // Six blocks from it, towards the middle.
                noise[0] = middle.offset((int) Math.round(at.getX() * (1 - 6 / away)), 0, (int) Math.round(at.getZ() * (1 - 6 / away)));
                Alertness.suspect(yard, p, 80, Vec3.atBottomCenterOf(noise[0]));
            });
        }).until(24, "it goes to look", 300, () -> t.server(p -> {
            CandleSoldier yard = Camps.bodies().get(2);
            far[0] = Math.max(far[0], late(p, 2));
            return yard.distanceToSqr(Vec3.atBottomCenterOf(noise[0])) < 3 * 3;
        })).at(24, () -> t.check("away from its round", far[0] > 2.5, far[0]))
                .until(30, "and is back in step", 700, () -> t.server(p -> Alertness.calm(Camps.bodies().get(2)) && late(p, 2) < 1.5))
                .at(30, () -> t.check("nobody has fallen for that", bodies() == 5 && outcome().isEmpty(), bodies()));
    }

    /** How far one of them is from where the clock says. */
    private double late(ServerPlayer p, int which) {
        Round.Pose pose = plan.posts().get(which).round().pose(p.level().getGameTime());
        return Camps.bodies().get(which).position().distanceTo(Vec3.atBottomCenterOf(middle).add(pose.x(), pose.y(), pose.z()));
    }

    /** By one of the entrances up to the sergeant, crouching, as the drawing says that it can be done, among those who are really there. */
    private Scene way(Way way, Stealth stealth) {
        Mob[] husk = new Mob[1];
        Scene scene = held("way-" + way.name().toLowerCase(), 7919, way.ordinal(), stealth).at(0, () -> {
            stand(plan.way(way).from(), 0, GameType.SURVIVAL);
            t.press(keys.keyShift);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.holdLook = false;
            husk[0] = null;
        }).until(80, "it is time to go", 300, () -> t.server(p -> {
            if (Math.floorMod(p.level().getGameTime() + 1, Round.PERIOD) != plan.way(way).unseen().getFirst().tick() % Round.PERIOD) {
                return false;
            }
            since = p.level().getGameTime() + 1;
            route = plan.way(way).unseen();
            most = 0;
            return true;
        }));
        for (int i = 1; i <= 6; i++) {
            int part = i;
            scene.until(80 + i * 4, "on the way", 1400, () -> t.server(p -> p.level().getGameTime() - since)
                    >= (route.getLast().tick() - route.getFirst().tick()) * part / 7).at(80 + i * 4, () -> {
                        if (part % 2 == 0) {
                            t.orbit(150, part == 6 ? 25 : 75, 6);
                        } else {
                            t.view(CameraType.FIRST_PERSON);
                        }
                    }).at(80 + i * 4 + 2, () -> t.shot("t" + part));
        }
        return scene.until(110, "they are beside the sergeant", 1400, this::arrived).at(110, () -> {
            CandleSoldier sergeant = body(Soldier.SERGEANT);
            double far = t.server(p -> (double) p.distanceTo(sergeant));
            t.check("within reach of a blade", far < 3, far);
            t.check("nobody ever doubted", most < Awareness.DOUBTS, most);
            t.check("nobody is in a fight", t.server(p -> !Alertness.inFight(p) && Camps.bodies().stream().allMatch(b -> Alertness.obeys(b))), "");
            if (stealth == Stealth.CAMPS) {
                husk[0] = t.server(p -> EntityType.HUSK.create(p.serverLevel()));
                t.check("in the rest of the world they see as in Minecraft", !Alertness.obeys(husk[0]), "");
            }
            t.view(CameraType.FIRST_PERSON);
        }).at(114, () -> t.shot("arrived")).at(116, () -> {
            change(p -> kill(p, body(Soldier.SERGEANT)));
            t.check("the others are still there", outcome().isEmpty() && t.server(p -> Camps.held(p.server)).isPresent(), outcome());
            change(p -> List.copyOf(Camps.bodies()).forEach(b -> kill(p, b)));
            t.check("in the shadow", outcome().equals(Optional.of(Outcome.SHADOW)), outcome());
            t.check("nobody holds it any more", t.server(p -> Camps.held(p.server)).isEmpty(), "");
        }).at(118, () -> route = null);
    }

    /** The same way with the keys and a body that has just learnt to hold on to an edge. Nobody is there: it is the wall that is tried. */
    private Scene climb(Way way) {
        Difficulty[] was = new Difficulty[1];
        return held("climb-" + way.name().toLowerCase(), 7919, way.ordinal(), Stealth.ALL).at(0, () -> {
            ArenaSettings.newCore(true);
            t.knowOnly();
            change(p -> {
                was[0] = p.serverLevel().getDifficulty();
                p.server.setDifficulty(Difficulty.PEACEFUL, true);
                Gifts.lend(p, List.of(Gift.LOOSE_BODY));
            });
            stand(plan.way(way).from(), 0, GameType.SURVIVAL);
        }).until(20, "in peace nobody is there", 60, () -> bodies() == 0).at(20, () -> {
            steps = new ArrayList<>();
            for (ShadowRoute.Step each : plan.way(way).unseen()) {
                ShadowRoute.Step last = steps.isEmpty() ? null : steps.getLast();
                if (last == null || last.x() != each.x() || last.z() != each.z() || last.half() != each.half()) {
                    steps.add(each);
                }
            }
            done = 0;
            highest = 0;
            weakest = t.player().getHealth();
            trail.clear();
            t.holdLook = false;
            t.view(CameraType.THIRD_PERSON_BACK);
        }).at(60, () -> t.shot("t60")).at(80, () -> t.shot("t80")).at(100, () -> t.shot("t100")).at(120, () -> t.shot("t120")).at(140, () -> t.shot("t140"))
                .until(160, "they are inside", 1200, this::walked).at(160, () -> {
                    t.check("by every place of the way", steps == null, steps == null ? trail.size() : "no way to " + steps.get(done) + " after " + trail + ", lately " + lately);
                    stop();
                    t.check("over the wall", way == Way.BREACH ? highest > 0.9 : highest > 2.9, highest);
                    t.check("at the price of half a heart at most: seven blocks onto straw", weakest >= 19, weakest); // In peace it heals at once.
                    t.shot("inside");
                    change(p -> p.server.setDifficulty(was[0], true));
                });
    }

    /** Through the arch with a sword in the hand: all of them come, the bell rings, and three more. */
    private Scene front() {
        return held("front", 15838, 0, Stealth.ALL).at(0, () -> {
            stand(new Spot(0, 0, 6), 0, GameType.SURVIVAL);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            change(CampScenes::steel);
        }).at(12, () -> t.view(CameraType.THIRD_PERSON_BACK)).until(14, "the sergeant finds them out", 400,
                () -> t.server(p -> Alertness.fights(body(Soldier.SERGEANT), p))).at(14, () -> change(p -> {
                    CandleSoldier sergeant = body(Soldier.SERGEANT); // With half its strength gone it calls whoever is left, however close one is.
                    sergeant.hurt(p.damageSources().playerAttack(p), sergeant.getMaxHealth() / 2);
                })).until(20, "the bell is heard", 1200,
                () -> t.server(p -> ((CandleSergeant) body(Soldier.SERGEANT)).hasRung())).at(20, () -> t.shot("bell")).at(21, () -> {
                    rang = bodies();
                    t.check("three more have come", rang == 8, rang);
                    double near = t.server(p -> Camps.bodies().subList(5, 8).stream().mapToDouble(b -> b.distanceToSqr(Vec3.atBottomCenterOf(middle.offset(0, 0, 22)))).max().orElse(99));
                    t.check("through the gate", near < 8 * 8, Math.sqrt(near));
                    t.check("and they know whom to go for", t.server(p -> Camps.bodies().subList(5, 8).stream().allMatch(b -> Alertness.fights(b, p))), "");
                }).at(50, () -> t.shot("eight")).at(52, () -> {
                    change(p -> List.copyOf(Camps.bodies()).forEach(b -> {
                        Alertness.reveal(b, p);
                        if (Camps.bodies().size() > 3) {
                            kill(p, b);
                        }
                    }));
                    t.check("those who came to the bell have to fall too", outcome().isEmpty() && bodies() == 3, bodies());
                    change(p -> List.copyOf(Camps.bodies()).forEach(b -> kill(p, b)));
                    t.check("from the front", outcome().equals(Optional.of(Outcome.FRONT)), outcome());
                });
    }

    /** Whoever stands still before the arch with the guard up has the one of the gate for themselves: with the others awake, nobody else strikes. */
    private Scene duel() {
        Candle[] gate = new Candle[1];
        return held("duel", 7919, 0, Stealth.ALL).at(0, () -> {
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            gate[0] = t.server(p -> (Candle) Camps.bodies().getFirst());
            stand(new Spot(-1, 0, 24), 0, GameType.SURVIVAL);
            t.holdLook = false;
        }).at(4, () -> {
            t.player().setYRot(180);
            t.player().setXRot(0);
            t.press(keys.keyUse);
        }).until(20, "it takes it", 400, () -> t.server(p -> gate[0].faceOff().on())).at(20, () -> {
            t.release(keys.keyUse); // A parry is pressed again.
            Reflex.to(gate[0].getId(), gate[0].faceBlow().id(), Reflex.Move.GUARD, 1);
        }).at(34, () -> t.shot("comes")).until(40, "a parry fells it", 300, () -> t.server(p -> !gate[0].isAlive())).at(40, () -> {
            t.shot("won");
            t.check("nothing has touched them", t.player().getHealth() == t.player().getMaxHealth(), t.player().getHealth());
            t.check("the other four are left", bodies() == 4 && outcome().isEmpty(), who());
            change(p -> List.copyOf(Camps.bodies()).forEach(b -> {
                Alertness.reveal(b, p);
                kill(p, b);
            }));
            t.check("from the front", outcome().equals(Optional.of(Outcome.FRONT)), outcome());
        });
    }

    /** The sergeant first, unseen: no bell. Then the rest, out in the open. */
    private Scene mixed() {
        return held("mixed", 23757, 3, Stealth.ALL).at(0, () -> {
            stand(new Spot(0, 0, 0), 30, GameType.CREATIVE);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(10, () -> change(p -> {
            steel(p);
            p.setGameMode(GameType.SURVIVAL);
            kill(p, body(Soldier.SERGEANT));
        })).at(12, () -> {
            t.check("without a sergeant nobody rings", bodies() == 4, bodies());
            change(p -> List.copyOf(Camps.bodies()).forEach(b -> {
                b.hurt(p.damageSources().playerAttack(p), 1);
            }));
        }).at(24, () -> {
            t.check("whoever is hurt and lives knows by whom", t.server(p -> Camps.bodies().stream().allMatch(b -> Alertness.fights(b, p))), "");
            change(p -> List.copyOf(Camps.bodies()).forEach(b -> kill(p, b)));
            t.check("some of each", outcome().equals(Optional.of(Outcome.MIXED)), outcome());
        });
    }

    /** With the shadow switched off they see as in Minecraft. They walk their rounds and are beaten all the same. */
    private Scene plain() {
        CandleSoldier[] archer = new CandleSoldier[1];
        return held("plain", 7919, 1, Stealth.OFF).at(0, () -> stand(new Spot(0, 0, 34), 24, GameType.CREATIVE)).at(80, () -> measures = true)
                .at(80 + Round.PERIOD, () -> {
                    measures = false;
                    inStep();
                    t.give(0, new ItemStack(Items.IRON_SWORD));
                    change(CampScenes::steel);
                    archer[0] = body(Soldier.ARCHER);
                    stand(underTheTower(archer[0]), 0, GameType.SURVIVAL);
                }).until(324, "an arrow comes from the tower", 300, () -> t.server(p -> archer[0].getY() > middle.getY() + plan.tower().y()
                        && p.level().getEntitiesOfClass(AbstractArrow.class, new AABB(middle).inflate(40), a -> a.getOwner() == archer[0]).size() > 0)).at(324, () -> {
                    Vec3 up = archer[0].position();
                    Vec3 out = new Vec3(up.x - middle.getX() - 0.5, 0, up.z - middle.getZ() - 0.5).normalize();
                    t.film(up.add(out.scale(4)).add(out.z * 3, 4, -out.x * 3), up.add(out.scale(-4)).add(0, -3, 0));
                }).at(330, () -> t.shot("tower")).until(334, "all of them go for whoever stands in the yard", 600,
                        () -> t.server(p -> Camps.bodies().stream().allMatch(b -> Alertness.fights(b, p)))).at(334, () -> {
                    change(p -> List.copyOf(Camps.bodies()).forEach(b -> kill(p, b)));
                    t.check("from the front", outcome().equals(Optional.of(Outcome.FRONT)), outcome());
                });
    }

    /** Somewhere in the yard that it has before its eyes, and within bowshot. */
    private Spot underTheTower(CandleSoldier archer) {
        return t.server(p -> BlockPos.betweenClosedStream(middle.offset(-12, 0, -12), middle.offset(12, 0, 12)).map(BlockPos::immutable).filter(at -> {
            Vec3 feet = Vec3.atBottomCenterOf(at);
            return Math.hypot(feet.x - archer.getX(), feet.z - archer.getZ()) < 12 && p.level().noCollision(p.getType().getSpawnAABB(feet.x, feet.y, feet.z))
                    && p.level().clip(new ClipContext(archer.getEyePosition(), feet.add(0, 1.62, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, archer)).getType() == HitResult.Type.MISS;
        }).min(Comparator.comparingDouble(at -> at.distSqr(middle))).map(at -> at.subtract(middle)).map(at -> new Spot(at.getX(), 0, at.getZ())).orElseThrow());
    }

    /** Whoever came down goes up again as far as its feet get, which is to the last steps of its tower. Not to the foot of it, right under its post. */
    private Scene back() {
        return held("back", 7919, 0, Stealth.ALL).at(0, () -> {
            stand(new Spot(0, 0, 34), 24, GameType.CREATIVE);
            change(p -> body(Soldier.ARCHER).teleportTo(middle.getX() + 8.5, middle.getY(), middle.getZ() - 3.5));
        }).at(10, () -> t.check("it is down in the yard", up() < 2, who())).until(20, "it is up in its tower again", 1200, () -> up() > plan.tower().y() - 5)
                .at(140, () -> {
                    t.check("and stays there", up() > plan.tower().y() - 5, who());
                    Vec3 tower = at(plan.tower());
                    t.check("inside of it", t.server(p -> body(Soldier.ARCHER).position().subtract(Vec3.atBottomCenterOf(middle)).subtract(tower).horizontalDistance()) < 4, who());
                });
    }

    /** Blocks that the archer is over the yard. */
    private double up() { return t.server(p -> body(Soldier.ARCHER).getY() - middle.getY()); }

    /** They choose it, but somebody makes it their home before they get there. */
    private Scene home() {
        return scene("home", 7919, 0, Stealth.ALL).at(-7, () -> {
            change(p -> {
                generated(p.serverLevel());
                EmberTraps.spend(p.serverLevel(), middle);
            });
            stand(new Spot(0, 0, 0), 14, GameType.CREATIVE);
        }).at(220, this::dawn).until(222, "they have chosen it", 460, this::chosen).at(222, () -> {
            change(p -> bed(p.serverLevel(), true));
            stand(new Spot(62, 0, 0), 14, GameType.CREATIVE);
        }).until(224, "the land is there", 1200, t::loaded).at(344, () -> {
            t.check("nobody moves in where somebody sleeps", soldiers() == 0 && !t.server(p -> p.level().getBlockState(middle.east())).is(Blocks.BELL), who());
            t.check("they look for another", !chosen(), t.server(p -> Camps.held(p.server)));
            change(p -> {
                bed(p.serverLevel(), false);
                Camps.reset(p.server);
            });
        }).at(564, this::dawn).until(566, "without the bed they choose it again", 460, this::chosen)
                .until(570, "and move in", 300, () -> bodies() > 0).at(570, () -> t.check("with their bell",
                        t.server(p -> p.level().getBlockState(middle.east())).is(Blocks.BELL), who()));
    }

    private boolean chosen() { return t.server(p -> Camps.held(p.server)).filter(middle::equals).isPresent(); }

    private void dawn() { change(p -> p.serverLevel().setDayTime(p.serverLevel().getDayTime() + 24000)); }

    private void bed(ServerLevel level, boolean there) {
        BlockState foot = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(middle.offset(4, 0, 3), there ? foot : Blocks.AIR.defaultBlockState(), 18);
        level.setBlock(middle.offset(5, 0, 3), there ? foot.setValue(BedBlock.PART, BedPart.HEAD) : Blocks.AIR.defaultBlockState(), 18);
    }

    /** As the world writes it down when it makes one: it is how they find the drawing of a bastion. */
    private void generated(ServerLevel level) {
        Structure ruin = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.fromNamespaceAndPath("doomforge", "fallen_bastion"));
        ChunkPos at = new ChunkPos(middle);
        level.getChunk(at.x, at.z).setStartForStructure(ruin, new StructureStart(ruin, at, 0, new PiecesContainer(List.of(bastion))));
        level.getChunk(at.x, at.z).addReferenceForStructure(ruin, at.toLong());
    }

    /** Somebody has made this their home: walls, a chest and a floor of planks where three of them would stand. */
    private Scene built() {
        Scene scene = scene("built", 7919, 2, Stealth.ALL).at(-7, () -> {
            change(p -> {
                ServerLevel level = p.serverLevel();
                // Full to the top of the wall: around the middle, where the one of the yard walks and at the gate.
                BlockPos.betweenClosed(middle.offset(-14, 0, -14), middle.offset(14, 8, 14)).forEach(b -> {
                    if (Math.hypot(b.getX() - middle.getX(), b.getZ() - middle.getZ()) < 14.5 && level.getBlockState(b).isAir()) {
                        level.setBlockAndUpdate(b, Blocks.OAK_PLANKS.defaultBlockState());
                    }
                });
                level.setBlockAndUpdate(middle.offset(3, 0, 0), Blocks.CHEST.defaultBlockState());
                ((ChestBlockEntity) level.getBlockEntity(middle.offset(3, 0, 0))).setItem(0, new ItemStack(Items.DIAMOND, 5));
                for (Own own : plan.own()) { // And something of theirs wherever the others would put their own.
                    BlockPos at = middle.offset(own.at().x(), own.at().y(), own.at().z());
                    if (level.getBlockState(at).isAir()) {
                        level.setBlockAndUpdate(at, Blocks.GLASS.defaultBlockState());
                    }
                }
            });
            remember();
        }).at(-6, this::hold).at(10, () -> {
            Map<BlockPos, String> now = changed();
            now.values().removeIf(what -> what.contains("ember_trap"));
            t.check("not one block of theirs is broken or replaced", now.values().stream().allMatch(what -> what.startsWith("air -> ")), now);
            t.check("their things are there", t.server(p -> ((ChestBlockEntity) p.level().getBlockEntity(middle.offset(3, 0, 0))).getItem(0).getCount()) == 5, "");
            List<String> who = who();
            t.check("those who have no room are not there", who.size() < 5 && who.stream().noneMatch(w -> w.startsWith("SERGEANT")), who);
            t.check("nobody is inside a block", t.server(p -> Camps.bodies().stream().allMatch(b -> p.level().noCollision(b))), who);
        });
        look(scene, 12, "above", new Vec3(-30, 26, -30), Vec3.ZERO);
        return scene.at(26, () -> {
            change(p -> List.copyOf(Camps.bodies()).forEach(b -> kill(p, b)));
            t.check("whoever is there is enough", outcome().isPresent() && t.server(p -> Camps.held(p.server)).isEmpty(), outcome());
        });
    }

    /** By night it is their light that gives one away, and it can be blown out. */
    private Scene braziers() {
        BlockPos[] fire = new BlockPos[1];
        int[] light = new int[2];
        return held("braziers", 7919, 0, Stealth.ALL).at(0, () -> {
            change(p -> {
                p.serverLevel().setDayTime(18000);
                fire[0] = BlockPos.betweenClosedStream(middle.offset(-16, 0, -16), middle.offset(16, 0, 16)).map(BlockPos::immutable)
                        .filter(b -> p.level().getBlockState(b).is(RuinRegistry.BRAZIER.get())).min(Comparator.comparingInt(BlockPos::getZ)).orElseThrow();
            });
            BlockPos off = fire[0].subtract(middle);
            Vec3 in = new Vec3(off.getX(), 0, off.getZ()).normalize().scale(-2);
            t.travel(fire[0].getX() + 0.5 + in.x, middle.getY(), fire[0].getZ() + 0.5 + in.z, GameType.CREATIVE);
            Vec3 zero = Vec3.atBottomCenterOf(fire[0]);
            t.film(zero.add(in.scale(1.5)).add(new Vec3(-in.z, 0, in.x).scale(1.5)).add(0, 2.5, 0), zero.add(in.scale(0.5)).add(0, 0.7, 0));
        }).at(20, () -> {
            light[0] = t.server(p -> p.level().getMaxLocalRawBrightness(p.blockPosition()));
            t.shot("lit");
            change(p -> {
                Vec3 mouth = p.getEyePosition();
                Fires.blown(p, mouth, Vec3.atCenterOf(fire[0]).subtract(mouth).normalize());
            });
        }).at(40, () -> {
            light[1] = t.server(p -> p.level().getMaxLocalRawBrightness(p.blockPosition()));
            t.check("it goes out", !t.server(p -> p.level().getBlockState(fire[0])).getValue(Fires.LIT), t.server(p -> p.level().getBlockState(fire[0])));
            t.check("and whoever stands there is harder to see", light[0] >= 10 && light[1] < light[0], light[0] + " -> " + light[1]);
            t.shot("out");
        });
    }

    /** The land goes and comes back, the world is closed and opened, and at last it is beaten for good. */
    private Scene away() {
        float[] left = new float[1];
        double[] cost = new double[1];
        BlockPos[] box = new BlockPos[1];
        return held("away", 7919, 3, Stealth.ALL).at(0, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            change(p -> {
                steel(p);
                kill(p, Camps.bodies().get(0));
                kill(p, Camps.bodies().get(0));
                CandleSoldier sergeant = body(Soldier.SERGEANT);
                sergeant.setHealth(33);
            });
            t.check("two have fallen", bodies() == 3, bodies());
        }).at(24, () -> t.travel(middle.getX() + 600, t.y + 2, middle.getZ(), GameType.CREATIVE)).until(50, "nobody is there any more", 600,
                () -> bodies() == 0 && t.server(p -> !p.serverLevel().isLoaded(middle))).at(50, () -> {
                    cost[0] = t.server(p -> {
                        ServerTickEvent.Post tick = new ServerTickEvent.Post(() -> true, p.server);
                        long from = System.nanoTime();
                        for (int i = 0; i < 2000; i++) {
                            idle(tick);
                        }
                        return (System.nanoTime() - from) / 2000 / 1000.0;
                    });
                    t.check("with nobody near it costs next to nothing", cost[0] < 20, cost[0] + " us each time, once in ten ticks");
                    stand(new Spot(0, 0, 30), 14, GameType.CREATIVE);
                }).until(52, "the land is there", 1200, t::loaded).until(54, "they are back", 400, () -> bodies() == 3).at(66, () -> {
                    t.check("the fallen are not, and nobody is there twice", soldiers() == 3, soldiers());
                    left[0] = body(Soldier.SERGEANT).getHealth();
                    t.check("the hurt are as they were", left[0] == 33, left[0]);
                }).at(67, () -> ArenaSettings.sagaForGood(true)).at(70, t::leaveAndComeBack).until(72, "inside again", 1200, () -> t.mc.level != null && t.player() != null)
                .until(76, "the land is there", 1200, t::loaded).at(76, () -> {
                    ArenaSettings.saga(true);
                    ArenaSettings.stealth(Stealth.ALL);
                }).until(78, "they are back", 400, () -> bodies() == 3).at(90, () -> {
                    t.check("the same after closing the world", soldiers() == 3 && body(Soldier.SERGEANT).getHealth() == 33, soldiers());
                    int own = t.server(p -> count(p.serverLevel(), Blocks.BARREL.defaultBlockState()) + count(p.serverLevel(), Blocks.HAY_BLOCK.defaultBlockState()));
                    t.check("what they brought is there", own >= 5, own);
                    box[0] = bastion.at(plan.way(Way.WALL).own().getFirst().at());
                    t.check("one of their boxes is broken and another put in its place", t.server(p -> {
                        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BARREL)); // In creative a sword breaks nothing.
                        p.gameMode.destroyBlock(box[0]);
                        return p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                                new BlockHitResult(Vec3.atBottomCenterOf(box[0]), Direction.UP, box[0].below(), false))).consumesAction()
                                && p.level().getBlockState(box[0]).is(Blocks.BARREL);
                    }), box[0]);
                    t.give(0, new ItemStack(Items.IRON_SWORD));
                    change(p -> List.copyOf(Camps.bodies()).forEach(b -> kill(p, b)));
                    t.check("beaten", outcome().equals(Optional.of(Outcome.SHADOW)), outcome());
                    stand(new Spot(60, 0, 0), 10, GameType.CREATIVE);
                }).until(100, "they carry their things away once nobody is near", 400, () -> t.server(p -> count(p.serverLevel(), Blocks.BARREL.defaultBlockState())
                        + count(p.serverLevel(), Blocks.HAY_BLOCK.defaultBlockState()) + count(p.serverLevel(), Blocks.BELL.defaultBlockState())) == 1)
                .at(100, () -> t.check("but not that one, which is somebody's", t.server(p -> p.level().getBlockState(box[0])).is(Blocks.BARREL), box[0]))
                .at(104, t::leaveAndComeBack).until(106, "inside again", 1200, () -> t.mc.level != null && t.player() != null)
                .until(110, "the land is there", 1200, t::loaded).at(110, () -> {
                    ArenaSettings.saga(true);
                    stand(new Spot(0, 0, 30), 14, GameType.CREATIVE);
                }).at(150, () -> {
                    t.check("beaten it stays beaten", outcome().equals(Optional.of(Outcome.SHADOW)) && soldiers() == 0, outcome() + " " + soldiers());
                    t.check("and is never held again", t.server(p -> {
                        ClearedPlaces.spent(p.serverLevel(), "doomforge:oren", middle);
                        return Camps.held(p.server);
                    }).isEmpty(), "");
                    ArenaSettings.sagaForGood(false);
                }).at(190, () -> t.check("still nobody", soldiers() == 0, soldiers()));
    }

    /** Two of them: one is found out and the other is not, either of them keeps the camp awake, and both have beaten it. */
    private Scene pair() {
        return new Scene("pair-camp").at(-12, () -> {
            begin(7919, 0, Stealth.ALL, 40);
            stand(new Spot(0, 0, 30), 12, GameType.CREATIVE);
            t.other().play(o -> o.renderDistance(8));
            other(0, 12, -30, GameType.CREATIVE);
        }).until(-8, "the land is there", 600, t::loaded).at(-8, () -> change(p -> RuinScenes.put(p.serverLevel(), bastion))).at(-6, this::hold)
                .until(0, "they are at their posts", 200, () -> bodies() == 5).at(20, () -> {
                    int seen = t.other().ask(o -> o.mc.level.getEntitiesOfClass(CandleSoldier.class, o.player().getBoundingBox().inflate(90)).size());
                    t.check("the other sees the same five", seen == 5 && soldiers() == 5, seen + " of " + soldiers());
                    other(3, 0, 3, GameType.SURVIVAL);
                    t.other().server(p -> {
                        steel(p);
                        return null;
                    });
                }).until(24, "the sergeant finds the other out", 400, () -> t.other().server(p -> Alertness.fights(body(Soldier.SERGEANT), p))).at(24, () -> {
                    boolean mine = t.server(p -> Camps.bodies().stream().anyMatch(b -> Alertness.fights(b, p)));
                    t.check("nobody has found this one out", !mine, mine);
                    t.check("one is in a fight and the other is not", t.other().server(Alertness::inFight) && !t.server(Alertness::inFight), "");
                    t.shot("t24");
                    t.other().shot("t24");
                    stand(new Spot(0, 0, 300), 12, GameType.CREATIVE);
                }).at(60, () -> {
                    int left = bodies();
                    t.check("with one of them gone they stay", left >= 5, left);
                    t.other().server(p -> {
                        List.copyOf(Camps.bodies()).forEach(b -> {
                            Alertness.reveal(b, p);
                            kill(p, b);
                        });
                        p.removeAllEffects();
                        return null;
                    });
                    Optional<Outcome> theirs = t.other().server(p -> Camps.outcome(p.server, middle));
                    t.check("whoever did it, it is beaten for both", outcome().equals(Optional.of(Outcome.FRONT)) && theirs.equals(outcome()), outcome() + " " + theirs);
                });
    }

    private void other(double x, double up, double z, GameType as) {
        double tx = middle.getX() + x + 0.5;
        double ty = middle.getY() + up;
        double tz = middle.getZ() + z + 0.5;
        t.other().server(p -> {
            p.setGameMode(as);
            p.teleportTo(p.serverLevel(), tx, ty, tz, 0, 0);
            return null;
        });
    }

    // The samples.

    /**
     * A bastion whose guardian fell in the first version is held at the next dawn, and nothing of theirs is lost by it. Plays after
     * the others of its sample.
     */
    Scene sample(SampleWorld sample) {
        CompoundTag[] had = new CompoundTag[1];
        boolean none = sample.name().equals("no-guardians");
        Scene scene = new Scene("sample-camp-" + sample.name()).tags("mundo", "c1").asLoaded().until(0, "the land is there", 2400, t::loaded).at(0, () -> {
            route = null;
            measures = false;
            had[0] = t.server(WorldRecord::take);
            ArenaSettings.saga(true);
            ArenaSettings.stealth(Stealth.ALL);
            Set<Long> fallen = t.server(p -> ClearedPlaces.fallen(p.serverLevel(), PlaceKind.BASTION));
            t.check(none ? "Oren is alive" : "Oren has fallen", fallen.size() == (none ? 0 : 1), fallen);
            t.check("nobody holds it before its day", t.server(p -> Camps.held(p.server)).isEmpty(), "");
            if (!none) {
                middle = BlockPos.of(fallen.iterator().next());
                t.check("the map shows it as cleared", cleared(), middle);
                stand(new Spot(0, 0, 30), 20, GameType.CREATIVE);
            }
        }).until(20, "the bastion is there", 2400, t::loaded);
        if (none) {
            return scene.at(20, () -> change(p -> p.serverLevel().setDayTime(p.serverLevel().getDayTime() + 96000))).at(460, () -> {
                t.check("with Oren alive nobody moves in", t.server(p -> Camps.held(p.server)).isEmpty(), "");
                t.check("the sample is as it was", sample.untouched(), sample.folder());
            });
        }
        return scene.at(20, this::remember).at(440, () -> {
            t.check("not before the dawn", t.server(p -> Camps.held(p.server)).isEmpty(), "");
            change(p -> p.serverLevel().setDayTime(p.serverLevel().getDayTime() + 24000));
        }).until(442, "a day later they hold it", 460, () -> t.server(p -> Camps.held(p.server)).filter(middle::equals).isPresent()).at(470, () -> {
            t.check("nobody moves in before the eyes of a player", soldiers() == 0, soldiers());
            stand(new Spot(0, 0, 62), 20, GameType.CREATIVE);
        }).until(480, "they have brought their things", 600, () -> t.server(p -> p.level().getBlockState(middle.east()).is(Blocks.BELL)))
                .until(484, "whoever is nearest is there, with little land in sight", 200, () -> bodies() > 0).at(484, () -> {
            stand(new Spot(0, 0, 20), 14, GameType.CREATIVE);
        }).until(490, "the land is there", 1200, t::loaded).until(500, "they are at their posts", 300, () -> bodies() == 5)
                .until(502, "the map shows that there is somebody again", 200, () -> !cleared()).at(502, () -> {
            t.check("all five of them", bodies() == 5, who());
            Map<BlockPos, String> now = changed();
            now.values().removeIf(what -> what.contains("ember_trap"));
            t.check("only air has changed", now.size() <= CampPlan.BLOCKS && now.values().stream().allMatch(what -> what.startsWith("air -> ")), now);
            Vec3 zero = Vec3.atBottomCenterOf(middle);
            t.watch(zero.add(-34, 26, -28), zero);
        }).until(514, "the land is there", 1200, t::loaded).at(514, () -> t.shot("held")).at(516, () -> {
            change(p -> {
                p.setGameMode(GameType.CREATIVE);
                List.copyOf(Camps.bodies()).forEach(b -> kill(p, b));
            });
            t.check("it can be beaten", outcome().equals(Optional.of(Outcome.SHADOW)), outcome());
            stand(new Spot(0, 0, 20), 14, GameType.CREATIVE);
        }).until(520, "and that it is over again", 200, this::cleared).at(520, () -> {
            CompoundTag now = t.server(WorldRecord::take);
            for (String part : List.of("tree", "seals", "forges", "map", "graves", "rivals", "deep_forge", "saga")) {
                List<String> lost = part.equals("saga") ? List.of() : WorldRecord.lost(had[0].getCompound(part), now.getCompound(part));
                t.check("nothing is lost of: " + part, lost.isEmpty(), lost);
            }
            t.check("the sample is as it was", sample.untouched(), sample.folder());
        });
    }

    /** On the map of the player. */
    private boolean cleared() {
        return t.server(p -> PlayerPath.of(p).places().all().stream().anyMatch(known -> known.kind() == PlaceKind.BASTION && known.cleared()
                && Math.hypot(known.x() - middle.getX(), known.z() - middle.getZ()) < REACH));
    }

    private static void idle(ServerTickEvent.Post tick) {
        try {
            var on = Camps.class.getDeclaredMethod("onServerTick", ServerTickEvent.Post.class);
            on.setAccessible(true);
            on.invoke(null, tick);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private int count(ServerLevel level, BlockState what) {
        return (int) BlockPos.betweenClosedStream(middle.offset(-REACH, -4, -REACH), middle.offset(REACH, 12, REACH))
                .filter(b -> level.getBlockState(b).is(what.getBlock())).count();
    }

    private Scene off() {
        return scene("off", 7919, 0, Stealth.ALL).at(-7, () -> {
            ArenaSettings.saga(false);
            remember();
        }).at(-6, () -> {
            t.check("without the saga nobody moves in", !t.server(p -> Camps.hold(p.serverLevel(), bastion)), "");
            t.check("and nothing changes", changed().isEmpty(), changed());
            ArenaSettings.saga(true);
            hold();
        }).until(-1, "with it they do", 200, () -> bodies() == 5).at(0, () -> ArenaSettings.camps(false))
                .until(4, "with their own switch off they go", 60, () -> bodies() == 0 && soldiers() == 0).at(4, () -> {
                    t.check("nobody is said to hold it", t.server(p -> Camps.held(p.server)).isEmpty(), "");
                    ArenaSettings.camps(true);
                }).until(20, "and come back with it", 60, () -> bodies() == 5).at(20, () -> ArenaSettings.saga(false))
                .until(22, "without the saga too", 60, () -> soldiers() == 0);
    }

}
