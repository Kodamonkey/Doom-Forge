package dev.doomforge.playtest;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.minecraft.client.Options;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/** The strikes and the movements of the new core, played with the keys: when each one comes out and what it cuts. */
final class ArenaMoveScenes {
    private static final float FULL = 1000;
    /** The two sides may disagree by this many ticks. */
    private static final int AGREE = 2;
    private static final float FLOOR = 24;

    private final Playtest t;
    private final Options keys;
    /** What each side did, by its own clock. The server writes its own from its thread. */
    private final Diary mine = new Diary();
    private final Diary served = new Diary();
    private final List<Body> bodies = new ArrayList<>();
    private final List<Float> servedHeights = Collections.synchronizedList(new ArrayList<>());
    /** The clock when the tick 0 of the scene was over. */
    private long zero;
    private int tick;
    private Sparring foe;
    private float lowest;
    private String lowestPart;
    private Vector3f planted;
    private float slid;
    /** From and to which moment of its clip the right foot has to stand still; none if equal. */
    private float standsFrom;
    private float standsTo;
    private float clipAge;
    private int guardedAt;
    /** The essence before a bolt, and with it still in the hand. */
    private float before;
    private float held;
    private boolean jumped;
    private double highest;

    private record Body(int tick, Vec3 at, float height, float eyes) {}

    /** The strikes of one side: "DASH 7" is one that makes contact in tick 7 since its first movement or strike. */
    private static final class Diary {
        final List<String> contacts = Collections.synchronizedList(new ArrayList<>());
        final List<Long> landings = Collections.synchronizedList(new ArrayList<>());
        final List<Long> starts = Collections.synchronizedList(new ArrayList<>());
        volatile long first;
        private long lastStart;
        private long lastLanding;
        private long lastDash;

        void clear() {
            contacts.clear();
            landings.clear();
            starts.clear();
            first = -1;
            lastStart = lastLanding = Long.MIN_VALUE;
        }

        void write(long now, Player player, long zero, boolean counts) {
            CombatData data = CombatAttachments.data(player);
            ComboState combo = data.combo;
            long dash = MobilityAttachments.state(player).lastDashStart();
            boolean dashed = counts && dash != lastDash;
            lastDash = dash;
            if (!counts) {
                return;
            }
            if (first < 0 && (combo.active() || dashed || data.feet.low(now))) {
                first = now;
            }
            if (combo.active() && combo.hitStart() != lastStart) {
                lastStart = combo.hitStart();
                starts.add(combo.hitStart() - zero);
            }
            if (combo.landed() && combo.hitStart() != lastLanding) {
                lastLanding = combo.hitStart();
                long at = combo.hitStart() + combo.hit().impactTick();
                landings.add(at - first);
                contacts.add(combo.move() + " " + (at - zero));
            }
        }
    }

    ArenaMoveScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onServerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDrawn);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(pose(), beat(true), beat(false), beatSeen(),
                dashHit(2, "DASH 7"), dashHit(9, "DASH 12"), dashHit(11, "CHAIN 14"), dashStays(), dashThird(),
                roll(0), roll(90), rollLow(), rollEyes(), rollEdge(), rollHit(), rollOutOfFight()));
        for (int pause : new int[] {0, 1, 2}) {
            all.add(pause(pause));
        }
        int push = ServerConfig.tuning().dashTicks();
        all.add(feet("roll", () -> { }, MobilityClips.ROLL_FORWARD, 10, 0, 0));
        all.add(feet("dash-hit", () -> PlayerAnimations.play(t.player().getId(), MobilityClips.DASH_FORWARD, push, MobilityClips.dashDuration(push)),
                CombatClips.DASH_HIT, 11, 3, 6));
        all.add(feet("roll-hit", () -> PlayerAnimations.play(t.player().getId(), MobilityClips.ROLL_FORWARD, false), CombatClips.ROLL_HIT, 10, 3, 6));
        all.addAll(cuts());
        all.addAll(List.of(edgeJump(), earlyJump(), heavyWaits(), off().tags("c0"), offDash().tags("c0"), offParry().tags("c0"),
                offShift().tags("c0")));
        return Scene.tagged("core", "c1", all);
    }

    // What is written down in each tick.

    private void onClientTick(ClientTickEvent.Post event) {
        if (t.player() == null || !t.playing("arena-")) {
            return;
        }
        long now = AnimClock.ticks();
        if (tick < 0) {
            mine.write(now, t.player(), now, false);
            return;
        }
        if (tick == 0 && zero < 0) {
            zero = now;
        }
        mine.write(now, t.player(), zero, true);
        bodies.add(new Body((int) (now - zero), t.player().position(), t.player().getBbHeight(), t.player().getEyeHeight()));
    }

    private void onServerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && t.playing("arena-")) {
            served.write(player.level().getGameTime(), player, 0, tick >= 0);
            if (tick >= 0) {
                servedHeights.add(player.getBbHeight());
            }
        }
    }

    // How the scenes are made.

    private Scene scene(String name, int last) {
        Scene scene = new Scene("arena-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            int id = t.player().getId(); // A guard from the scene before goes on for ever.
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            mine.clear();
            served.clear();
            bodies.clear();
            servedHeights.clear();
            zero = -1;
            foe = null;
        });
        for (int n = -10; n <= last; n++) {
            int now = n;
            scene.at(n, () -> tick = now);
        }
        return scene.at(last, () -> ArenaSettings.newCore(false));
    }

    private Runnable click() {
        return () -> t.tap(keys.keyAttack);
    }

    private Runnable dash() {
        return () -> t.tap(MobilityKeys.DASH);
    }

    private Runnable shift() {
        return () -> t.tap(keys.keyShift);
    }

    private Runnable guard() {
        return () -> t.press(keys.keyUse);
    }

    private Runnable foe(double ahead) {
        return () -> foe = t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(FULL);
            mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
            mob.setHealth(FULL);
            mob.moveTo(t.x, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    private void contacts(String what, String... wanted) {
        t.check(what, mine.contacts.equals(List.of(wanted)), mine.contacts);
        agree();
    }

    /** The server made the same contacts, give or take the ticks it is allowed. */
    private void agree() {
        List<Long> here = List.copyOf(mine.landings);
        List<Long> there = List.copyOf(served.landings);
        boolean same = here.size() == there.size()
                && IntStream.range(0, here.size()).allMatch(i -> Math.abs(here.get(i) - there.get(i)) <= AGREE);
        t.check("and the server agrees", same, here + " here and " + there + " there");
    }

    private Body body(int at) {
        return bodies.stream().filter(b -> b.tick == at).findFirst().orElseThrow();
    }

    private double went(int from, int to) {
        return body(to).at.subtract(body(from).at).horizontalDistance();
    }

    // The scenes.

    /**
     * One frame after the click the body is already doing something else. When a frame takes longer than a tick there is
     * no such frame to look at, and it is tried again.
     */
    private Scene pose() {
        int tries = 5;
        int each = 30;
        boolean[] seen = new boolean[1];
        long[] clicked = new long[1];
        Scene scene = scene("pose", tries * each).at(-9, () -> {
            seen[0] = false;
            t.orbit(130, 8, 3.4);
        });
        for (int i = 0; i < tries; i++) {
            int from = i * each;
            String of = i == 0 ? "" : "-again" + i;
            String[] shots = {"before2" + of, "before" + of, "t00" + of, "t01" + of, "t02" + of, "t03" + of};
            int[] when = {-3, -1, 0, 1, 2, 3};
            for (int s = 0; s < shots.length; s++) {
                String shot = shots[s];
                scene.at(from + when[s], () -> {
                    if (!seen[0]) {
                        t.shot(shot);
                    }
                });
            }
            scene.at(from, () -> {
                if (!seen[0]) {
                    clicked[0] = AnimClock.ticks();
                    click().run();
                }
            }).at(from + 8, () -> {
                if (seen[0] || t.takenAt(shots[0]) < 0 || t.takenAt(shots[1]) < 0 || t.takenAt(shots[3]) != clicked[0] + 1) {
                    return;
                }
                seen[0] = true;
                t.develop();
                int still = changed(shots[0], shots[1]);
                int moved = changed(shots[1], shots[3]);
                t.check("67 ms after the click the pose is another", moved > 1000 && moved > 4 * still, moved + " points, " + still + " standing");
                t.endScene();
            });
        }
        return scene.at(tries * each, () -> t.check("there was a frame to look at", false, "none in " + tries + " tries"));
    }

    /** How many points of the middle of two pictures of this scene are different. */
    private int changed(String one, String other) {
        try {
            BufferedImage a = ImageIO.read(t.picture(one).toFile());
            BufferedImage b = ImageIO.read(t.picture(other).toFile());
            int count = 0;
            for (int x = a.getWidth() / 4; x < a.getWidth() * 3 / 4; x++) {
                for (int y = a.getHeight() / 4; y < a.getHeight() * 3 / 4; y++) {
                    int p = a.getRGB(x, y);
                    int q = b.getRGB(x, y);
                    int far = Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255))
                            + Math.abs((p & 255) - (q & 255));
                    if (far > 60) {
                        count++;
                    }
                }
            }
            return count;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Scene beat(boolean onIt) {
        Scene scene = scene(onIt ? "beat" : "beat-mashed", 34);
        if (onIt) {
            scene.at(0, click()).at(5, click()).at(12, click()).at(22, click());
        } else {
            scene.during(0, 31, click());
        }
        return scene.at(33, () -> {
            long round = mine.starts.size() < 4 ? -1 : mine.starts.get(3) - mine.starts.get(0);
            long there = served.starts.size() < 4 ? -1 : served.starts.get(3) - served.starts.get(0);
            t.check(onIt ? "three hits on the beat last 24 ticks" : "and pressing all the time, 28", round == (onIt ? 24 : 28), mine.starts);
            t.check("for the server too", Math.abs(there - round) <= AGREE, there);
        });
    }

    /** The edge shines when the beat opens: ticks 4 to 7 of the first hit. */
    private Scene beatSeen() {
        return scene("beat-seen", 14).at(0, click()).shots(t, 2, 3, 4, 5, 6, 7, 8, 9);
    }

    private Scene dashHit(int click, String wanted) {
        return scene("dash-hit-" + click, 26).at(-9, () -> t.orbit(100, 10, 5)).at(-9, foe(5)).at(-1, () -> t.press(keys.keyUp))
                .at(0, dash()).at(click, click()).shots(t, 0, 2, 4, 5, 6, 7, 8, 10).at(18, () -> t.release(keys.keyUp)).at(25, () -> {
                    contacts("a click in tick " + click + " of a dash", wanted);
                    if (click == 2) {
                        double left = foe.getBoundingBox().minZ - body(7).at.z;
                        t.check("it stops before whoever it goes for", left > 0.85 && left < 1.2, left);
                        t.check("who is told what hit it", foe.asked.equals(List.of("DASH_HIT NORMAL 0")), foe.asked);
                    }
                });
    }

    /** Without the forward key the dash ends its way, and the strike does not move it. */
    private Scene dashStays() {
        return scene("dash-hit-side", 16).at(-9, () -> t.orbit(100, 10, 5)).at(-1, () -> t.press(keys.keyRight))
                .at(0, dash()).at(1, () -> t.release(keys.keyRight)).at(2, click()).shots(t, 2, 4, 6, 8).at(15, () -> {
                    contacts("the strike of a dash to the side", "DASH 7");
                    double far = went(0, 5) + 0.8;
                    t.check("whose six pushes are all there", Math.abs(far - 4.8) < 0.5, far);
                    t.check("and nothing more", went(7, 12) < 0.6, went(7, 12));
                });
    }

    private Scene dashThird() {
        float[] health = new float[2];
        return scene("dash-third", 34).at(-9, foe(3.1)).at(-9, () -> t.orbit(100, 10, 5)).at(0, click()).at(5, click())
                .at(11, dash()).at(13, click()).at(9, () -> health[0] = t.health(foe)).at(14, () -> health[1] = t.health(foe))
                .shots(t, 3, 10, 12, 15, 18).at(33, () -> {
                    ComboState combo = CombatAttachments.data(t.player()).combo;
                    contacts("hit, hit, dash and click", "CHAIN 3", "CHAIN 10", "DASH 18");
                    t.check("the strike of the dash is the third", combo.hitIndex() == 2 && combo.move() == Move.DASH, combo.hitIndex());
                    t.check("and does 1.25", Math.abs(combo.spec().damage() - 1.25F) < 1.0E-4, combo.spec().damage());
                    float ratio = (health[1] - t.health(foe)) / (FULL - health[0]);
                    t.check("against the 0.75 of the first", Math.abs(ratio - 1.25F / 0.75F) < 0.02, ratio);
                });
    }

    /** A click, and a roll once it has landed. */
    private Scene rolling(String name, int last, Runnable key) {
        return scene(name, last).at(-3, () -> t.press(keys.keyUp)).at(-2, () -> t.release(keys.keyUp)).at(0, click())
                .at(5, key).at(6, shift()).at(7, () -> t.release(keys.keyUp)).at(7, () -> t.release(keys.keyRight));
    }

    private Scene roll(int turn) {
        Runnable key = () -> t.press(turn == 0 ? keys.keyUp : keys.keyRight);
        float[] left = new float[2];
        return rolling(turn == 0 ? "roll" : "roll-right", 24, key).at(6, () -> left[0] = t.staminaShown())
                .at(7, () -> left[1] = t.staminaShown()).at(-9, () -> t.orbit(turn == 0 ? 90 : 180, 6, 4.5))
                .shots(t, 5, 6, 7, 8, 9, 10, 11, 12, 14, 16).at(23, () -> {
                    double far = went(5, 11);
                    t.check("a roll goes 2.7 blocks", Math.abs(far - 2.7) <= 0.15, far);
                    List<Float> heights = bodies.stream().filter(b -> b.tick >= 5 && b.tick <= 11).map(Body::height).toList();
                    t.check("with a low box for four ticks", heights.equals(List.of(1.8F, 0.6F, 0.6F, 0.6F, 0.6F, 1.8F, 1.8F)), heights);
                    t.check("and the eyes at 1.27", body(7).eyes == 1.27F && body(12).eyes == 1.62F, body(7).eyes);
                    long low = servedHeights.stream().filter(h -> h == 0.6F).count();
                    t.check("for the server too", Math.abs(low - 4) <= AGREE && low > 0, low);
                    t.check("the key does not make it crouch", !t.player().isCrouching(), t.player().getPose());
                    float took = left[0] - left[1];
                    t.check("it costs 2.5", Math.abs(took - 2.5F) < 0.2F, left[0] + " to " + left[1]);
                    t.check("and the recovery waits, as after a dash", t.staminaShown() == left[1], t.staminaShown());
                });
    }

    /** A gap one block high, right ahead. */
    private Scene rollLow() {
        return rolling("roll-gap", 24, () -> t.press(keys.keyUp)).at(-9, () -> t.orbit(90, 6, 4.5)).at(-9, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 1, 2), feet.offset(1, 2, 4))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            return null;
        })).shots(t, 6, 8, 9, 10, 12, 14).at(23, () -> {
            double left = Math.floor(t.z) + 2 - t.player().getBoundingBox().maxZ;
            t.check("it rolled", bodies.stream().anyMatch(b -> b.height == 0.6F), bodies.size());
            t.check("up to the gap and no further", left > -0.01 && left < 0.2, left);
            t.check("and stands", !t.player().isVisuallySwimming() && t.player().getBbHeight() == 1.8F, t.player().getBbHeight());
        });
    }

    private Scene rollEyes() {
        return rolling("roll-eyes", 20, () -> t.press(keys.keyUp)).at(-9, foe(6)).shots(t, 5, 6, 7, 8, 9, 10, 12, 14);
    }

    /** Off a ledge: the key that rolls does not hold it at the border. */
    private Scene rollEdge() {
        return rolling("roll-ledge", 26, () -> t.press(keys.keyUp)).at(-10, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 1, 1))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            p.teleportTo(p.serverLevel(), t.x, t.y + 2, t.z, 0, 0);
            return null;
        })).at(-9, () -> t.orbit(90, 6, 6)).shots(t, 6, 8, 10, 12, 14).at(25, () -> t.check("it rolls off a ledge",
                t.player().getY() < t.y + 0.1 && t.player().getZ() > t.z + 2, t.player().position().subtract(t.x, t.y, t.z)));
    }

    private Scene rollHit() {
        return rolling("roll-hit", 28, () -> t.press(keys.keyUp)).at(-9, foe(5)).at(-9, () -> t.orbit(100, 8, 4.5)).at(7, click())
                .shots(t, 6, 7, 8, 9, 10, 11, 12, 13, 15, 17).at(27, () -> {
                    contacts("a click in tick 1 of a roll lands in 6", "CHAIN 3", "ROLL 12");
                    t.check("and it is that strike for who gets it", foe.asked.equals(List.of("ROLL_HIT NORMAL 0")), foe.asked);
                });
    }

    /** Far from any fight the key is only Minecraft's. */
    private Scene rollOutOfFight() {
        return scene("roll-peace", 14).at(-2, () -> t.press(keys.keyUp)).at(0, () -> t.press(keys.keyShift)).at(6, () -> {
            t.check("without a fight it crouches", t.player().isCrouching(), t.player().getPose());
            t.check("and does not roll", bodies.stream().noneMatch(b -> b.height == 0.6F), went(0, 5));
        }).at(7, () -> t.release(keys.keyShift)).at(7, () -> t.release(keys.keyUp));
    }

    private Scene pause(int times) {
        return scene("pause-" + times, 34).at(-9, foe(1.8)).at(-9, () -> {
            t.orbit(110, 8, 4.2);
            ArenaSettings.impactPause(times);
        }).at(0, click()).at(5, click()).at(12, click()).shots(t, 3, 4, 5, 10, 11, 19, 20, 21).at(33, () -> {
            contacts("with a pause of " + times + " the contacts are the same", "CHAIN 3", "CHAIN 10", "CHAIN 19");
            ArenaSettings.impactPause(1);
        });
    }

    // The feet, as they are really drawn.

    /** @param before the gesture it always comes out of, a few ticks earlier */
    private Scene feet(String name, Runnable before, String clip, int length, float from, float to) {
        return scene("feet-" + name, length + 6).tags("cuerpo").at(-9, () -> t.orbit(90, 3, 3.4)).at(-3, before).at(0, () -> {
            lowest = 0;
            slid = 0;
            planted = null;
            standsFrom = from;
            standsTo = to;
            clipAge = AnimClock.ticks();
            PlayerAnimations.play(t.player().getId(), clip, false);
        }).shots(t, IntStream.rangeClosed(0, length).toArray()).at(length + 4, () -> {
            t.check("nothing is more than a pixel under the floor", lowest > 20 && lowest <= FLOOR + 1, lowest - FLOOR + " of " + lowestPart);
            if (to > from) {
                t.check("and the foot it stands on does not slide", planted != null && slid <= 0.6F, slid);
            }
        });
    }

    private void onDrawn(RenderLivingEvent.Post<?, ?> event) {
        if (event.getEntity() != t.player() || !t.playing("arena-feet") || tick < 1
                || !(event.getRenderer().getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        for (ModelPart part : List.of(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg)) {
            part.visit(new PoseStack(), (pose, path, index, cube) -> {
                if (path.endsWith("joint")) {
                    return;
                }
                for (int corner = 0; corner < 8; corner++) {
                    Vector3f at = pose.pose().transformPosition(new Vector3f(((corner & 1) == 0 ? cube.minX : cube.maxX) / 16,
                            ((corner & 2) == 0 ? cube.minY : cube.maxY) / 16, ((corner & 4) == 0 ? cube.minZ : cube.maxZ) / 16));
                    if (at.y * 16 > lowest) {
                        lowest = at.y * 16;
                        lowestPart = name(model, part) + path + " at " + (AnimClock.ticks() + event.getPartialTick() - clipAge);
                    }
                }
            });
        }
        float age = AnimClock.ticks() + event.getPartialTick() - clipAge;
        if (age >= standsFrom && age <= standsTo) {
            PoseStack poses = new PoseStack();
            model.rightLeg.translateAndRotate(poses);
            model.rightLeg.getChild("lower").translateAndRotate(poses);
            Vector3f sole = poses.last().pose().transformPosition(new Vector3f(0, 6 / 16F, 0)).mul(16);
            if (planted == null) {
                planted = sole;
            }
            slid = Math.max(slid, (float) Math.hypot(sole.x - planted.x, sole.z - planted.z));
        }
    }

    private static String name(PlayerModel<?> model, ModelPart part) {
        return part == model.head ? "head" : part == model.body ? "body" : part == model.rightArm ? "right arm"
                : part == model.leftArm ? "left arm" : part == model.rightLeg ? "right leg" : "left leg";
    }

    // What cuts what.

    private List<Scene> cuts() {
        return List.of(
                cut("hit-guard-before", 12, s -> s.at(0, click()).at(2, guard()), () -> {
                    t.check("the guard cuts a hit before it lands", mine.contacts.isEmpty() && t.health(foe) == FULL, mine.contacts);
                    guardIsUp();
                }),
                cut("hit-guard-after", 12, s -> s.at(0, click()).at(4, guard()), () -> {
                    contacts("and after it", "CHAIN 3");
                    t.check("which has hurt", t.health(foe) < FULL, t.health(foe));
                    guardIsUp();
                }),
                cut("critical-guard", 14, s -> s.at(-6, this::charge).at(0, () -> t.press(keys.keyAttack)).at(11, guard())
                        .at(11, () -> t.release(keys.keyAttack)), () -> {
                    contacts("the guard cuts a critical", "CHAIN 3");
                    guardIsUp();
                }),
                cut("hit-dash-before", 24, s -> s.at(0, click()).at(1, dash()).at(3, click()), () ->
                        contacts("a dash cuts a hit, and its strike waits for the link", "DASH 10")),
                cut("hit-dash-after", 24, s -> s.at(0, click()).at(4, dash()).at(5, click()), () ->
                        contacts("a dash after the contact", "CHAIN 3", "DASH 11")),
                cut("hit-roll-before", 24, s -> s.at(-1, () -> t.press(keys.keyUp)).at(0, click()).at(1, shift())
                        .at(4, () -> t.release(keys.keyUp)), () -> {
                    t.check("a roll waits for the contact", rolledAt() == 3, rolledAt());
                    t.check("which hurts", t.health(foe) < FULL, t.health(foe));
                }),
                cut("hit-roll-after", 24, s -> s.at(-1, () -> t.press(keys.keyUp)).at(0, click()).at(5, shift())
                        .at(6, () -> t.release(keys.keyUp)), () -> t.check("and after it comes at once", rolledAt() == 5, rolledAt())),
                cut("dash-hit", 20, s -> s.at(0, dash()).at(1, click()), () ->
                        t.check("a strike comes out in tick 4 of a dash", mine.starts.equals(List.of(4L)), mine.starts)),
                cut("roll-guard", 20, s -> s.at(-1, () -> t.press(keys.keyUp)).at(0, click()).at(5, shift())
                        .at(6, guard()).at(6, () -> t.release(keys.keyUp)).during(6, 10, () -> {
                            if (guardedAt < 0 && CombatAttachments.data(t.player()).guard.stance()) {
                                guardedAt = tick - 1; // This runs before the tick: it was already so in the last one.
                            }
                        }), () -> {
                    t.check("the guard comes out in tick 2 of a roll", guardedAt == 7, guardedAt);
                    guardIsUp();
                }),
                cut("parry-hit", 20, s -> s.at(0, click()).at(4, guard()).at(6, () -> t.server(p -> {
                    p.hurt(p.damageSources().mobAttack(foe), 4);
                    return null;
                })).at(9, () -> t.release(keys.keyUse)).at(9, click()), () -> {
                    t.check("it was parried", foe.parried == 1, foe.parried);
                    t.check("after a parry the next strike comes at once", mine.starts.equals(List.of(0L, 9L)), mine.starts);
                    t.check("and is a critical, for the parry has opened them",
                            CombatAttachments.data(t.player()).combo.move() == Move.CRITICAL, CombatAttachments.data(t.player()).combo.move());
                }),
                cut("bolt-hit", 40, s -> s.at(-8, () -> t.press(SorceryKeys.BOLT)).at(12, click())
                        .at(14, () -> t.release(SorceryKeys.BOLT)).at(12, () -> before = t.essence()).at(14, () -> held = t.essence()), () -> {
                    contacts("a strike with a bolt in the hand", "CHAIN 15");
                    t.check("which is still there", held >= before, held + " from " + before);
                    t.check("and leaves with the edge", t.essence() < before, t.essence());
                    t.check("without cutting it", mine.starts.equals(List.of(12L)), mine.starts);
                }),
                cut("bolt-kept", 40, s -> s.at(-8, () -> t.press(SorceryKeys.BOLT)).at(2, click()).at(14, () -> t.shot("after"))
                        .at(20, () -> before = t.essence()).at(20, () -> t.release(SorceryKeys.BOLT)), () -> {
                    contacts("a strike in the middle of a charge", "CHAIN 5");
                    t.check("that goes on and is shot later", t.essence() < before, t.essence() + " from " + before);
                }),
                cut("deflected-dash", 24, s -> s.at(-8, () -> foe.answer = BlowResult.PARRIED).at(0, click()).at(7, dash()), () -> {
                    t.check("a dash comes out of a hit that was parried", went(6, 12) > 3.5, went(6, 12));
                    t.check("which hurt nobody", t.health(foe) == FULL, t.health(foe));
                }));
    }

    private Scene cut(String name, int last, Consumer<Scene> play, Runnable judge) {
        Scene scene = scene("cuts-" + name, last + 2).at(-9, foe(1.7)).at(-9, () -> {
            t.orbit(110, 8, 4.2);
            guardedAt = -1;
        });
        play.accept(scene);
        return scene.shots(t, IntStream.iterate(1, n -> n < Math.min(last, 24), n -> n + 2).toArray()).at(last + 1, judge);
    }

    private void charge() {
        t.server(p -> {
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            return null;
        });
    }

    private void guardIsUp() {
        t.check("and it goes up on both sides", CombatAttachments.data(t.player()).guard.stance()
                && t.server(p -> CombatAttachments.data(p).guard.stance()), CombatAttachments.data(t.player()).guard.stance());
    }

    private int rolledAt() {
        return bodies.stream().filter(b -> b.height == 0.6F).mapToInt(Body::tick).findFirst().orElse(-1);
    }

    // What is forgiven.

    /** Two ticks after walking off an edge the key is still a jump, and keeps the double one. */
    private Scene edgeJump() {
        return scene("jump-edge", 40).at(-10, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(0, 0, 0), feet.offset(0, 2, 0))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            p.teleportTo(p.serverLevel(), t.x, t.y + 3, t.z, 0, 0);
            return null;
        })).at(-9, () -> t.orbit(90, 6, 6)).at(0, () -> t.press(keys.keyUp)).during(1, 30, () -> {
            if (!jumped && MobilityAttachments.state(t.player()).airTicks() == 2) {
                jumped = true;
                t.tap(keys.keyJump);
            }
            highest = Math.max(highest, t.player().getY() - t.y);
        }).at(-1, () -> {
            jumped = false;
            highest = 0;
        }).at(39, () -> {
            t.release(keys.keyUp);
            t.check("a jump just off the edge", jumped && highest > 3.9 && highest < 4.3, highest);
            t.check("does not spend stamina", t.staminaShown() == ServerConfig.stamina().max(), t.staminaShown());
        });
    }

    /** Two ticks before the ground, it waits for it. */
    private Scene earlyJump() {
        return scene("jump-early", 40).at(-9, () -> t.orbit(90, 6, 6)).at(-1, () -> {
            jumped = false;
            highest = 0;
        }).at(0, () -> t.tap(keys.keyJump)).during(3, 36, () -> {
            double fall = t.player().getDeltaMovement().y;
            if (!jumped && fall < 0 && !t.player().onGround() && t.player().getY() - t.y < -fall * 1.5) {
                jumped = true;
                t.tap(keys.keyJump);
            } else if (jumped) {
                highest = Math.max(highest, t.player().getY() - t.y);
            }
        }).at(39, () -> {
            t.check("a jump pressed just before the ground comes on landing", jumped && highest > 1.1, highest);
            t.check("and is no double one", t.staminaShown() == ServerConfig.stamina().max(), t.staminaShown());
        });
    }

    /** The other weapons keep their times. */
    private Scene heavyWaits() {
        return scene("heavy", 60).at(-9, () -> t.give(0, new ItemStack(GearItems.VESPERITE_GREATSWORD.get())))
                .during(0, 40, click()).at(59, () -> {
                    var tuning = ServerConfig.combat(WeaponKind.HEAVY);
                    long first = mine.starts.size() < 2 ? -1 : mine.starts.get(1) - mine.starts.get(0);
                    t.check("a greatsword keeps its pace", first == tuning.hit(0).durationTicks(), mine.starts);
                });
    }

    // Without it, everything is as it was. The numbers were measured on the code from before all this.

    private Scene off() {
        return scene("off", 34).at(-9, () -> ArenaSettings.newCore(false)).at(0, click()).at(5, click()).at(12, click()).at(22, click())
                .at(33, () -> t.check("switched off, the same presses take 28 ticks",
                        mine.starts.size() >= 4 && mine.starts.get(3) - mine.starts.get(0) == 28, mine.starts));
    }

    private Scene offDash() {
        return scene("off-dash", 20).at(-9, () -> ArenaSettings.newCore(false)).at(-1, () -> t.press(keys.keyUp)).at(0, dash())
                .at(2, click()).at(8, () -> t.release(keys.keyUp)).at(19, () -> contacts("the hit after a dash lands in 8", "CHAIN 8"));
    }

    private Scene offParry() {
        return scene("off-parry", 14).at(-9, () -> ArenaSettings.newCore(false)).at(-9, foe(1.7)).at(0, guard())
                .at(3, () -> t.server(p -> p.hurt(p.damageSources().mobAttack(foe), 4)))
                .at(10, () -> {
                    t.check("the parry is there", foe.parried == 1, foe.parried);
                    t.release(keys.keyUse);
                });
    }

    private Scene offShift() {
        return scene("off-shift", 16).at(-9, () -> ArenaSettings.newCore(false)).at(-1, () -> t.press(keys.keyUp)).at(0, click())
                .at(5, () -> t.press(keys.keyShift)).at(12, () -> {
                    t.check("and the key crouches in the middle of a fight", t.player().isCrouching()
                            && bodies.stream().noneMatch(b -> b.height == 0.6F), t.player().getPose());
                    t.release(keys.keyShift);
                    t.release(keys.keyUp);
                });
    }
}
