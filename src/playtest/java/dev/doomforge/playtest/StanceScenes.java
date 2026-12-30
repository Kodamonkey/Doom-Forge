package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.client.Options;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The stances of the feet with the new core: the slide, and the plunge with what cuts it, in the fall and on the ground.
 * The roll is in {@link ArenaMoveScenes} and {@link ArenaAirScenes}.
 */
final class StanceScenes {
    private static final int AGREE = 2;
    /** Low ticks of a slide, and its whole length. */
    private static final int LOW = 13;
    private static final int SLIDE = 14;
    private static final double FAR = 4.42;
    private static final int LAG = 3;

    private final Playtest t;
    private final Options keys;
    private final Diary mine = new Diary();
    private final Diary served = new Diary();
    private final List<Moment> moments = new ArrayList<>();
    private final List<Stance> servedStances = Collections.synchronizedList(new ArrayList<>());
    private final List<Float> servedHeights = Collections.synchronizedList(new ArrayList<>());
    private long zero;
    private int tick;
    private Sparring foe;
    /** Somebody with no answer to a blow, who can be knocked down. */
    private Husk common;
    private float before;
    /** The tick in which the player came down, or -1. */
    private int landedAt;
    private long servedLanded;
    /** Whoever was hit could not move on the server in this many ticks. */
    private volatile int held;
    private boolean pressed;
    private boolean dived;

    private record Moment(int tick, Vec3 at, float height, float eyes, Stance stance, String clip, boolean guard, boolean plunging,
            boolean crouching) {}

    StanceScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onServerTick);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(slide(), slideFront(), slideEyes(), gap(0), gap(LAG).tags("red"), longGap(),
                strike(), strikeEyes(), swing(), slideGuard(), slideDash(), slideJump(), slideRoll(), slideOffLedge(), slideAgain(),
                refused().tags("red"), refusedInGap().tags("red"), unseenHit().tags("red"), offSlide().tags("c0"),
                landing("guard", "", 0), landing("strike", "", 0), landing("dash", "", 0), landing("late", "", 0),
                landing("guard", "-late", LAG).tags("red"), landing("strike", "-late", LAG).tags("red"),
                plungeDash(), plungeKept(), plungeCritical(), plungeSwitched()));
        for (boolean newCore : new boolean[] {false, true}) {
            all.add(measure(newCore, true).tags(newCore ? "c1" : "c0"));
            all.add(measure(newCore, false).tags(newCore ? "c1" : "c0"));
        }
        List<Scene> pair = List.of(late(Stance.SLIDE), late(Stance.ROLL), late(Stance.PLUNGE), seen());
        pair.forEach(s -> s.tags("pair", "red"));
        all.addAll(pair);
        return Scene.tagged("core", "c1", all);
    }

    // What is written down in each tick.

    private boolean ours() {
        return t.playing("stance-") || t.playing("measure-plunge") || t.playing("pair-stance");
    }

    private void onClientTick(ClientTickEvent.Post event) {
        if (t.player() == null || !ours()) {
            return;
        }
        long now = AnimClock.ticks();
        if (tick < 0) {
            zero = now + 1;
            mine.write(now, t.player(), now, false);
        } else {
            mine.write(now, t.player(), zero, true);
        }
        CombatData data = CombatAttachments.data(t.player());
        MobilityState state = MobilityAttachments.state(t.player());
        moments.add(new Moment(tick < 0 ? tick : (int) (now - zero), t.player().position(), t.player().getBbHeight(), t.player().getEyeHeight(),
                data.feet.stance(now), clip(t.player()), data.guard.stance(), state.plunging(), t.player().isCrouching()));
        if (landedAt < 0 && tick > 0 && t.player().onGround() && moments.stream().anyMatch(m -> m.at.y - t.y > 0.3)) {
            landedAt = (int) (now - zero);
        }
    }

    private void onServerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ours() || player.getGameProfile().getName().equals("Second")) {
            return;
        }
        long now = player.level().getGameTime();
        served.write(now, player, 0, tick >= 0);
        servedStances.add(CombatAttachments.data(player).feet.stance(now));
        servedHeights.add(player.getBbHeight());
        if (common != null && Stagger.active(common)) {
            held++;
        }
    }

    private static String clip(AbstractClientPlayer player) {
        return PlayerAnimations.feet(player.getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private Moment moment(int at) {
        return moments.stream().filter(m -> m.tick == at).findFirst().orElseThrow();
    }

    private List<Integer> when(Predicate<Moment> which) {
        return moments.stream().filter(which).map(Moment::tick).toList();
    }

    private double went(int from, int to) {
        return moment(to).at.subtract(moment(from).at).horizontalDistance();
    }

    // How the scenes are made.

    private Scene scene(String name, int last) {
        Scene scene = new Scene(name).at(-10, () -> {
            ArenaSettings.newCore(true);
            int id = t.player().getId();
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            mine.clear();
            served.clear();
            moments.clear();
            servedStances.clear();
            servedHeights.clear();
            foe = null;
            common = null;
            landedAt = -1;
            held = 0;
            pressed = false;
            dived = false;
        });
        for (int n = -10; n <= last; n++) {
            int now = n;
            scene.at(n, () -> tick = now);
        }
        return scene.at(last, () -> ArenaSettings.newCore(false));
    }

    /** Running since a while, and the key in tick 0. The keys stay down until tick {@code until}. */
    private Scene sliding(String name, int last, int until) {
        return scene("stance-slide" + name, last).at(-8, () -> t.press(keys.keyUp)).during(-7, 0, this::run)
                .at(0, () -> before = t.staminaShown()).at(0, () -> t.tap(keys.keyShift)).at(until, this::letGo);
    }

    /** The key to run is the one of the dash. */
    private void run() {
        t.player().setSprinting(true);
    }

    private void letGo() {
        t.release(keys.keyUp);
    }

    /** The stone would be in the way of a camera that follows. */
    private void fromTheSide() {
        t.film(new Vec3(t.x - 3.4, t.y + 0.7, t.z + 4.8), new Vec3(t.x, t.y + 0.6, t.z + 4.8));
    }

    private Runnable click() {
        return () -> t.tap(keys.keyAttack);
    }

    private Runnable foe(double ahead, float health) {
        return () -> foe = t.server(p -> place(p, new Sparring(p.serverLevel()), ahead, health));
    }

    private Runnable common(double ahead) {
        return () -> common = t.server(p -> place(p, new Husk(EntityType.HUSK, p.serverLevel()), ahead, 40));
    }

    private <T extends Mob> T place(ServerPlayer p, T mob, double ahead, float health) {
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.setSilent(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.setHealth(health);
        mob.moveTo(t.x, t.y, t.z + ahead, 180, 0);
        mob.setYHeadRot(180);
        p.serverLevel().addFreshEntity(mob);
        return mob;
    }

    /** Stone from one block over the floor on, from this block ahead to that one. */
    private Runnable roof(int from, int to) {
        return () -> stone(from, to, Blocks.STONE);
    }

    /** What is left of it would be in the way of the next scenes, which only clear the ground around them. */
    private Runnable noRoof(int from, int to) {
        return () -> stone(from, to, Blocks.AIR);
    }

    private void stone(int from, int to, Block what) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 1, from), feet.offset(1, 2, to))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, what.defaultBlockState()));
            return null;
        });
    }

    private void up(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, t.pitch); // Or the server goes on with the old one.
            return null;
        });
    }

    private void contacts(String what, String... wanted) {
        t.check(what, mine.contacts.equals(List.of(wanted)), mine.contacts);
        List<Long> here = List.copyOf(mine.landings);
        List<Long> there = List.copyOf(served.landings);
        t.check("and the server agrees", here.size() == there.size()
                && IntStream.range(0, here.size()).allMatch(i -> Math.abs(here.get(i) - there.get(i)) <= AGREE), here + " here and " + there + " there");
    }

    private void standsAgain() {
        t.check("and it stands", t.player().getBbHeight() == 1.8F && !t.player().isVisuallySwimming() && !t.player().isCrouching(),
                t.player().getBbHeight() + " " + t.player().getPose());
        t.check("for the server too", t.server(p -> p.getBbHeight()) == 1.8F, t.server(p -> p.getBbHeight()));
    }

    // The slide.

    private Scene slide() {
        float[] left = new float[2];
        return sliding("", 34, 2).at(-9, () -> t.orbit(90, 4, 4.5)).at(-9, () -> t.server(p -> {
            Stamina.spend(p, 5);
            return null;
        })).at(1, () -> left[0] = t.staminaShown()).at(16, () -> left[1] = t.staminaShown())
                .shots(t, -1, 0, 1, 2, 3, 4, 5, 6, 8, 10, 12, 13, 14, 15, 16, 18).at(33, () -> {
                    double far = went(-1, SLIDE - 1);
                    t.check("a slide goes 4.4 blocks", Math.abs(far - FAR) <= 0.15, far);
                    t.check("with a low box for 13 ticks", when(m -> m.tick >= 0 && m.height == 0.6F).equals(IntStream.range(0, LOW).boxed().toList()),
                            when(m -> m.height == 0.6F));
                    t.check("and the eyes at 1.27", moment(6).eyes == 1.27F && moment(16).eyes == 1.62F, moment(6).eyes);
                    long low = servedHeights.stream().filter(h -> h == 0.6F).count();
                    t.check("low for the server too", Math.abs(low - LOW) <= AGREE, low);
                    t.check("the key does not make it crouch", when(Moment::crouching).isEmpty(), when(Moment::crouching));
                    float took = before - left[0];
                    t.check("it costs 1.5", Math.abs(took - 1.5F) < 0.35F, before + " to " + left[0]);
                    t.check("and the recovery does not wait for it", left[1] > left[0] + 0.1F, left[0] + " to " + left[1]);
                    t.check("the feet show it", when(m -> m.clip.equals(MobilityClips.SLIDE)).size() >= LOW, when(m -> m.clip.equals(MobilityClips.SLIDE)));
                    standsAgain();
                });
    }

    private Scene slideFront() {
        return sliding("-front", 26, 2).at(-9, () -> t.orbit(150, 8, 4)).shots(t, 1, 3, 5, 7, 9, 11, 13, 15);
    }

    private Scene slideEyes() {
        return sliding("-eyes", 26, 2).shots(t, -1, 0, 1, 2, 3, 5, 8, 11, 13, 14, 15, 17);
    }

    /** One block high and two long, where a dash and a roll stop. */
    private Scene gap(int lag) {
        return sliding("-gap" + (lag > 0 ? "-late" : ""), 40, 18).at(-9, this::fromTheSide).at(-9, roof(4, 5))
                .at(-3, () -> Lag.set(t, lag)).at(40, () -> Lag.set(t, 0)).shots(t, 0, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16).at(39, () -> {
                    double past = t.player().getBoundingBox().minZ - (Math.floor(t.z) + 6);
                    t.check("it comes out at the other side of a gap one block high", past >= 0, past);
                    t.check("without going back once", IntStream.range(1, 30).allMatch(n -> moment(n).at.z >= moment(n - 1).at.z - 1.0E-6),
                            moments.stream().map(m -> m.at.z).toList());
                    t.check("lying down where there is no room", when(m -> m.clip.equals(MobilityClips.SLIDE_LOW)).size() >= 2,
                            moments.stream().map(m -> m.tick + " " + m.clip).toList());
                    double apart = t.server(p -> p.position()).distanceTo(t.player().position());
                    t.check("and the server has it there", apart < 0.1, apart);
                    standsAgain();
                });
    }

    /** It ends inside: Minecraft's own crawl takes over, and whoever goes on comes out. */
    private Scene longGap() {
        return sliding("-gap-long", 110, 90).at(-9, this::fromTheSide).at(-9, roof(4, 9)).at(110, noRoof(4, 9))
                .shots(t, 4, 6, 8, 10, 12, 13, 14, 15, 16, 18, 22, 30).at(20, () -> {
                    t.check("the slide ends inside", t.player().getZ() > t.z + 4 && t.player().getZ() < t.z + 9, t.player().getZ() - t.z);
                    t.check("and crawls on", t.player().isVisuallyCrawling() && t.player().getBbHeight() == 0.6F, t.player().getPose());
                    t.check("never higher than the gap", when(m -> m.height > 0.6F && m.at.z > Math.floor(t.z) + 3.8 && m.at.z < Math.floor(t.z) + 10.2).isEmpty(),
                            when(m -> m.height > 0.6F));
                    t.check("nor hurt in the ceiling", t.player().getHealth() == 20, t.player().getHealth());
                }).at(109, () -> {
                    t.check("and comes out", t.player().getZ() > t.z + 10, t.player().getZ() - t.z);
                    standsAgain();
                });
    }

    /** A click in the middle: it stops at arm's length and knocks whoever it is down. */
    private Scene strike() {
        return sliding("-hit", 60, 2).at(-9, common(5.6)).at(-9, () -> t.orbit(100, 6, 5)).at(3, click())
                .shots(t, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15).at(59, () -> {
                    contacts("a click in tick 3 of a slide lands two later", "SLIDE 5");
                    double left = common.getBoundingBox().minZ - moment(5).at.z;
                    t.check("it stops at 0.9 of whoever it goes for", left > 0.8 && left < 1.4, left);
                    t.check("hitting ends the slide", when(m -> m.tick > 6 && m.stance == Stance.SLIDE).isEmpty(), when(m -> m.stance == Stance.SLIDE));
                    t.check("and leaves somebody common on the floor for 20 ticks", Math.abs(held - 20) <= 1, held);
                    t.check("hurt", t.health(common) < 40, t.health(common));
                });
    }

    private Scene strikeEyes() {
        return sliding("-hit-eyes", 26, 2).at(-9, foe(5.6, 40)).at(3, click()).shots(t, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11, 13, 15);
    }

    /** The swing of the design, on the ground: slide, its strike, and on with the combo. */
    private Scene swing() {
        return sliding("-swing", 50, 2).at(-9, foe(5.6, 200)).at(-9, () -> t.orbit(100, 6, 5)).at(3, click()).at(11, click()).at(18, click())
                .shots(t, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21, 23, 25).at(49, () -> {
                    t.check("its strike and the next ones", mine.contacts.size() == 3 && mine.contacts.getFirst().equals("SLIDE 5"), mine.contacts);
                    t.check("every one reaches", foe.asked.size() == 3, foe.asked);
                });
    }

    private Scene slideGuard() {
        return sliding("-guard", 30, 1).at(0, () -> t.press(keys.keyUse)).shots(t, 1, 2, 3, 5).at(-9, () -> t.orbit(100, 6, 5)).at(29, () -> {
            List<Integer> up = when(Moment::guard);
            t.check("the guard comes out in tick 2 of a slide", !up.isEmpty() && up.getFirst() == 2, up);
            t.check("which goes on under it", when(m -> m.stance == Stance.SLIDE && m.guard).size() > 5, when(m -> m.stance == Stance.SLIDE));
            t.check("on the server too", t.server(p -> CombatAttachments.data(p).guard.stance()), "guard");
        });
    }

    private Scene slideDash() {
        return sliding("-dash", 30, 12).at(-9, () -> t.orbit(100, 6, 5)).at(4, () -> t.tap(MobilityKeys.DASH)).shots(t, 3, 4, 5, 6, 8, 10).at(29, () -> {
            t.check("a dash cuts it at once", when(m -> m.stance == Stance.SLIDE).getLast() == 3, when(m -> m.stance == Stance.SLIDE));
            t.check("and goes its whole way", went(3, 9) > 4.2, went(3, 9));
            standsAgain();
        });
    }

    private Scene slideJump() {
        double[] top = new double[1];
        return sliding("-jump", 40, 30).at(-9, () -> t.orbit(100, 6, 6)).at(1, () -> t.press(keys.keyJump)).at(5, () -> t.release(keys.keyJump))
                .shots(t, 1, 2, 3, 4, 5, 7, 9, 12).at(39, () -> {
                    top[0] = moments.stream().mapToDouble(m -> m.at.y - t.y).max().orElse(0);
                    int off = when(m -> m.tick > 0 && m.at.y - t.y > 0.3).getFirst();
                    t.check("a jump kept from tick 1 comes out in 3", off == 3, off);
                    t.check("as high as any", Math.abs(top[0] - 1.25) < 0.1, top[0]);
                    t.check("and keeps the speed of the slide", went(3, 7) > 1.1, went(3, 7));
                    t.check("the slide is over", when(m -> m.tick >= 3 && m.stance == Stance.SLIDE).isEmpty(), when(m -> m.stance == Stance.SLIDE));
                });
    }

    /** The key again in the middle is lost: neither a roll later nor a crouch. */
    private Scene slideRoll() {
        return sliding("-twice", 34, 26).at(6, () -> t.tap(keys.keyShift)).at(33, () -> {
            t.check("one slide", when(m -> m.stance == Stance.SLIDE).equals(IntStream.range(0, SLIDE).boxed().toList()), when(m -> m.stance == Stance.SLIDE));
            t.check("and nothing else of that key", when(m -> m.stance == Stance.ROLL || m.crouching).isEmpty(), when(m -> m.crouching));
        });
    }

    private Scene slideOffLedge() {
        return sliding("-ledge", 40, 2).at(-10, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 2, 3))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            p.teleportTo(p.serverLevel(), t.x, t.y + 3, t.z, 0, 0);
            return null;
        })).at(-9, () -> t.orbit(90, 6, 6)).shots(t, 1, 3, 5, 7, 9, 11, 13, 15).at(39, () -> {
            int air = when(m -> m.tick >= 0 && m.at.y - t.y < 2.99).getFirst();
            int over = when(m -> m.stance == Stance.SLIDE).getLast();
            t.check("off a ledge it ends in the air", over < SLIDE - 1 && over - air <= 3, "in the air at " + air + ", slid until " + over);
            t.check("down on the floor", t.player().getY() < t.y + 0.1, t.player().getY() - t.y);
        });
    }

    /** Ten ticks from the start of one to the next: the second key, right after the slide, gives another. */
    private Scene slideAgain() {
        return sliding("-again", 44, 40).at(SLIDE + 2, () -> t.tap(keys.keyShift)).at(43, () -> {
            int second = when(m -> m.tick > SLIDE && m.stance == Stance.SLIDE).stream().findFirst().orElse(-1);
            t.check("still running it slides again", second == SLIDE + 2, second);
        });
    }

    /** The server knows of no stamina for it. What arrives late is only the no: nobody puts the player anywhere. */
    private Scene refused() {
        return sliding("-refused", 40, 26).at(-9, () -> t.orbit(90, 4, 5)).at(-3, () -> Lag.set(t, 2)).at(40, () -> Lag.set(t, 0)).at(0, this::exhaust)
                .shots(t, 0, 2, 4, 5, 6, 8, 10).at(39, () -> {
                    List<Integer> slid = when(m -> m.stance == Stance.SLIDE);
                    t.check("the player drops it when the no comes", !slid.isEmpty() && slid.getLast() < 9, slid);
                    t.check("the server never slid", !servedStances.contains(Stance.SLIDE), servedStances.contains(Stance.SLIDE));
                    t.check("and moves nobody", IntStream.range(1, 24).allMatch(n -> moment(n).at.z >= moment(n - 1).at.z), "went " + went(0, 24));
                    t.check("who runs on", went(12, 22) > 1.8, went(12, 22));
                    standsAgain();
                });
    }

    private void exhaust() {
        t.server(p -> {
            Stamina.state(p).drain(Stamina.tuning(p));
            return null;
        });
    }

    /** In a gap already: it stays there, crawling. */
    private Scene refusedInGap() {
        return sliding("-refused-gap", 60, 50).at(-9, this::fromTheSide).at(-9, roof(5, 9)).at(60, noRoof(5, 9)).at(-3, () -> Lag.set(t, 3)).at(60, () -> Lag.set(t, 0))
                .at(0, this::exhaust).shots(t, 0, 2, 4, 6, 7, 8, 9, 10, 12, 16).at(59, () -> {
                    t.check("dropped", when(m -> m.stance == Stance.SLIDE).getLast() < 11, when(m -> m.stance == Stance.SLIDE));
                    double back = IntStream.range(1, 50).mapToDouble(n -> moment(n - 1).at.z - moment(n).at.z).max().orElse(0);
                    t.check("and never pulled back", back < 0.05, back);
                    t.check("nor hurt", t.player().getHealth() == 20, t.player().getHealth());
                });
    }

    /** On the server the blade reached somebody that the player did not see it reach, so there the slide is over sooner. */
    private Scene unseenHit() {
        return sliding("-hit-unseen", 60, 40).at(-9, this::fromTheSide).at(-9, roof(6, 7)).at(60, noRoof(6, 7)).at(2, () -> t.server(p -> {
            CombatAttachments.data(p).feet.hit();
            return null;
        })).shots(t, 2, 4, 6, 8, 10, 12, 14).at(59, () -> {
            long low = servedStances.stream().filter(s -> s == Stance.SLIDE).count();
            t.check("the server ended it", low < 5, low);
            double back = IntStream.range(1, 50).mapToDouble(n -> moment(n - 1).at.z - moment(n).at.z).max().orElse(0);
            t.check("and never pulled the player back", back < 0.05, back);
            t.check("who comes out at the other side", t.player().getZ() > Math.floor(t.z) + 8, t.player().getZ() - t.z);
            standsAgain();
        });
    }

    private Scene offSlide() {
        return sliding("-off", 30, 12).at(-9, () -> ArenaSettings.newCore(false)).at(0, () -> t.press(keys.keyShift)).at(10, () -> t.release(keys.keyShift))
                .at(29, () -> {
                    t.check("switched off, the key crouches", !when(Moment::crouching).isEmpty(), when(Moment::crouching));
                    t.check("and nobody slides", when(m -> m.height == 0.6F || m.clip.startsWith("doomforge:slide")).isEmpty(), when(m -> m.height == 0.6F));
                });
    }

    // The plunge.

    private Scene plunging(String name, double height, int last) {
        return scene(name, last).at(-9, () -> t.orbit(100, 6, 5)).at(-9, () -> t.pitch = 80).at(-1, () -> up(height)).during(3, 12, this::plunge);
    }

    /** As soon as it falls: with a slow connection it is some ticks later. */
    private void plunge() {
        if (!dived && t.player().getDeltaMovement().y < -0.4) {
            dived = true;
            t.tap(keys.keyAttack);
        }
    }

    private void onLanding(int after, Runnable key) {
        if (!pressed && landedAt >= 0 && tick == landedAt + 1 + after) {
            pressed = true;
            key.run();
        }
    }

    private int guardedAfter() {
        return when(m -> m.tick >= landedAt && m.guard).stream().findFirst().map(n -> n - landedAt).orElse(-1);
    }

    private long struckAfter() {
        return mine.starts.stream().filter(n -> n >= landedAt).findFirst().map(n -> n - landedAt).orElse(-1L);
    }

    /** What is pressed as the ground comes, and the tick in which it is there. */
    private Scene landing(String what, String suffix, int lag) {
        Scene scene = plunging("stance-plunge-" + what + suffix, 8, 60).at(-9, foe(1.8, 1000)).at(-5, () -> Lag.set(t, lag)).at(60, () -> Lag.set(t, 0));
        scene.during(4, 50, () -> onLanding(what.equals("late") ? 6 : 0, () -> {
            switch (what) {
                case "guard" -> t.press(keys.keyUse);
                case "dash" -> {
                    t.press(keys.keyRight);
                    t.tap(MobilityKeys.DASH);
                }
                default -> t.tap(keys.keyAttack);
            }
        })).shots(t, IntStream.range(8, 26).toArray());
        return scene.at(59, () -> {
            t.check("it plunged and came down", landedAt > 3 && foe.asked.getFirst().startsWith("PLUNGE"), landedAt + " " + foe.asked);
            List<Integer> dashed = when(m -> m.tick > landedAt && Math.abs(m.at.x - t.x) > 0.5);
            switch (what) {
                case "guard" -> {
                    t.check("the guard is up 3 ticks after the ground", guardedAfter() == 3, guardedAfter());
                    t.check("on the server too", t.server(p -> CombatAttachments.data(p).guard.stance()), "guard");
                }
                case "dash" -> t.check("a dash comes out in 3", !dashed.isEmpty() && dashed.getFirst() - landedAt <= 4 && dashed.getFirst() - landedAt >= 3,
                        dashed.isEmpty() ? "never" : dashed.getFirst() - landedAt);
                default -> {
                    int wanted = what.equals("late") ? 8 : 5;
                    t.check("a strike comes out in " + wanted, struckAfter() == wanted, struckAfter());
                    t.check("and lands", foe.asked.size() == 2, foe.asked);
                    t.check("once for the server", served.contacts.size() == mine.contacts.size(), mine.contacts + " " + served.contacts);
                }
            }
        });
    }

    private Scene plungeDash() {
        return plunging("stance-plunge-air-dash", 24, 60).at(9, () -> t.press(keys.keyUp)).at(10, () -> t.tap(MobilityKeys.DASH))
                .at(16, () -> t.release(keys.keyUp)).shots(t, 5, 7, 9, 10, 11, 12, 13, 14, 16).at(-9, () -> t.server(p -> {
                    p.setInvulnerable(true);
                    return null;
                })).at(59, () -> {
                    List<Integer> fell = when(Moment::plunging);
                    t.check("an air dash cuts a plunge at once", !fell.isEmpty() && fell.getLast() == 9, fell);
                    t.check("and carries the player away", went(9, 15) > 3.5, went(9, 15));
                    t.check("on the server too", servedStances.contains(Stance.PLUNGE) && !servedStances.contains(Stance.PLUNGE_LANDING),
                            servedStances.stream().distinct().toList());
                    t.server(p -> {
                        p.setInvulnerable(false);
                        return null;
                    });
                });
    }

    /** Pressed on the way down, a tick before the ground: what is kept lasts 6. */
    private Scene plungeKept() {
        return plunging("stance-plunge-kept", 8, 60).at(-9, foe(1.8, 1000)).during(4, 40, () -> {
            if (!pressed && t.player().getY() - t.y < 3.2) {
                pressed = true;
                t.tap(keys.keyAttack);
            }
        }).at(59, () -> {
            t.check("a click kept from the fall comes out in 5", struckAfter() == 5, struckAfter());
            t.check("only one", mine.starts.size() == 1 && foe.asked.size() == 2, mine.starts + " " + foe.asked);
        });
    }

    /** Somebody common is still open: the strike after a plunge is a critical. */
    private Scene plungeCritical() {
        return plunging("stance-plunge-critical", 8, 60).at(-9, common(1.8)).during(4, 50, () -> onLanding(0, click()))
                .shots(t, IntStream.range(8, 28).toArray()).at(59, () -> {
                    int landed = landedAt;
                    t.check("the critical lands 11 ticks after the ground", mine.contacts.equals(List.of("CRITICAL " + (landed + 11))),
                            mine.contacts + ", down in " + landed);
                    t.check("for the server too", served.contacts.size() == 1 && served.contacts.getFirst().startsWith("CRITICAL"), served.contacts);
                });
    }

    /** Somebody turns the new core off while the player falls, and on again later: the hands are not left waiting for the ground. */
    private Scene plungeSwitched() {
        boolean[] fell = new boolean[1];
        return plunging("stance-plunge-switched", 14, 90).at(-9, () -> fell[0] = false).at(-9, foe(1.8, 1000)).during(6, 60, () -> {
            if (!fell[0] && t.server(p -> MobilityAttachments.state(p).plunging())) {
                fell[0] = true;
                ArenaSettings.newCore(false);
            }
        }).at(60, () -> ArenaSettings.newCore(true)).at(64, click()).at(89, () -> {
            t.check("it came down in a plunge with the core off", fell[0] && landedAt > 3 && landedAt < 60, landedAt);
            t.check("and the next click is a strike", mine.contacts.equals(List.of("CHAIN 67")), mine.contacts);
        });
    }

    /** Measure 5: from the ground to a guard and to the contact of a strike, with somebody who presses all the time. */
    private Scene measure(boolean newCore, boolean guard) {
        Scene scene = plunging("measure-plunge-" + (guard ? "guard" : "strike") + (newCore ? "-new" : ""), 8, 60).at(-9, foe(1.8, 1000))
                .at(-9, () -> ArenaSettings.newCore(newCore));
        if (guard) {
            scene.during(4, 50, () -> onLanding(0, () -> t.press(keys.keyUse)));
        } else {
            scene.during(4, 40, () -> {
                if (landedAt >= 0) {
                    t.tap(keys.keyAttack);
                }
            });
        }
        return scene.at(59, () -> {
            long took = guard ? guardedAfter() : Long.parseLong(mine.contacts.isEmpty() ? "-1" : mine.contacts.getFirst().split(" ")[1]) - landedAt;
            int wanted = guard ? newCore ? 3 : 12 : newCore ? 8 : 15;
            t.check("from the ground to " + (guard ? "the guard" : "the contact of a strike") + ": " + wanted, took == wanted, took);
        });
    }

    // Two games.

    /** The server tells their game that the first player is not there, and later that they are: as for who comes from far. */
    private void tracked(boolean seen) {
        t.other().server(p -> {
            try {
                var map = ChunkMap.class.getDeclaredField("entityMap");
                map.setAccessible(true);
                ServerPlayer first = t.server(own -> own);
                Object entry = ((Map<?, ?>) map.get(p.serverLevel().getChunkSource().chunkMap)).get(first.getId());
                var turn = entry.getClass().getDeclaredMethod(seen ? "updatePlayer" : "removePlayer", ServerPlayer.class);
                turn.setAccessible(true);
                turn.invoke(entry, p);
                return null;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** What the second game knows of the first player: "SLIDE doomforge:slide 0.6". */
    private static String told(Playtest o) {
        for (AbstractClientPlayer p : o.mc.level.players()) {
            if (p != o.mc.player) {
                return MobilityAttachments.stance(p) + " " + clip(p) + " " + p.getBbHeight();
            }
        }
        return "nobody";
    }

    private Scene pairScene(String name, int last) {
        return scene("pair-stance-" + name, last).at(-10, () -> t.other().play(o -> ArenaSettings.newCore(true)))
                .at(last, () -> t.other().play(o -> ArenaSettings.standard()));
    }

    private void lookAtUs() {
        t.other().server(p -> {
            p.teleportTo(p.serverLevel(), t.x + 4, t.y, t.z + 3, 90, 5);
            return null;
        });
        t.other().play(o -> {
            o.holdLook = false;
            o.player().setYRot(90);
            o.player().setXRot(5);
        });
    }

    private Scene late(Stance stance) {
        boolean plunge = stance == Stance.PLUNGE;
        String name = stance.name().toLowerCase(java.util.Locale.ROOT);
        int comes = plunge ? 10 : stance == Stance.ROLL ? 1 : 3;
        String clip = switch (stance) {
            case SLIDE -> MobilityClips.SLIDE;
            case ROLL -> MobilityClips.ROLL_FORWARD;
            default -> CombatClips.PLUNGE;
        };
        String[] seen = new String[3];
        Scene scene = pairScene("late-" + name, 60).at(-9, this::lookAtUs).during(-6, comes - 1, () -> tracked(false)).at(-2, () -> { // Again and again: the server tells of whoever walks on.
            String nobody = t.other().ask(StanceScenes::told);
            t.check("they do not know of us", nobody.equals("nobody"), nobody);
        });
        if (plunge) {
            scene.at(-8, () -> t.other().play(o -> { // Up to where they fall from.
                o.player().setYRot(127);
                o.player().setXRot(-78);
            })).at(-9, () -> t.pitch = 80).at(-1, () -> up(50)).during(3, 12, this::plunge);
        } else {
            scene.at(-8, () -> t.press(keys.keyUp)).at(2, this::letGo).at(0, () -> t.tap(keys.keyShift));
            if (stance == Stance.SLIDE) {
                scene.during(-7, 0, this::run);
            } else {
                scene.at(-3, click());
            }
        }
        int[] asks = plunge ? new int[] {comes + 5, comes + 8, 57} : stance == Stance.ROLL ? new int[] {comes + 3, comes + 4, 40} : new int[] {comes + 4, comes + 6, 40};
        scene.at(comes, () -> tracked(true));
        for (int i = 0; i < asks.length; i++) {
            int which = i;
            scene.at(asks[i], () -> seen[which] = t.other().ask(StanceScenes::told)).at(asks[i], () -> t.other().shot("t" + asks[which]));
        }
        return scene.at(59, () -> {
            t.check("whoever comes late sees the " + name, seen[0].startsWith(stance + " " + clip) || seen[1].startsWith(stance + " " + clip), Arrays.toString(seen));
            if (stance == Stance.SLIDE) {
                t.check("and the low body", seen[0].endsWith("0.6"), seen[0]);
            }
            t.check("and nothing once it is over", seen[2].startsWith("NONE") && !seen[2].contains(clip), seen[2]);
        });
    }

    /** All of a slide and its strike, for somebody who was there. */
    private Scene seen() {
        List<String> told = new ArrayList<>();
        Scene scene = pairScene("seen", 50).at(-10, told::clear).at(-9, this::lookAtUs).at(-8, () -> t.press(keys.keyUp)).during(-7, 0, this::run)
                .at(0, () -> t.tap(keys.keyShift)).at(2, this::letGo);
        for (int n : new int[] {2, 5, 8, 11, 16, 20}) {
            scene.at(n, () -> told.add(t.other().ask(StanceScenes::told))).at(n, () -> t.other().shot("t" + n));
        }
        return scene.at(49, () -> {
            t.check("they see the slide, low", told.stream().filter(s -> s.equals("SLIDE " + MobilityClips.SLIDE + " 0.6")).count() >= 3, told);
            t.check("and its end", told.getLast().startsWith("NONE") && told.getLast().endsWith("1.8"), told.getLast());
        });
    }
}
