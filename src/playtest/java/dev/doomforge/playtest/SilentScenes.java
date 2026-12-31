package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.bestiary.BestiaryEntities;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.client.ClientSilence;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.net.ComboCorrectedPayload;
import dev.doomforge.combat.server.ServerSilence;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Awareness.State;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.murk.HeldBreath;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.client.ClientBreath;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.saga.Acts;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The strike on whoever has not found the player out, and its trail. Husks: they do not burn by day. */
final class SilentScenes {
    private static final int WALL = 2;

    private final Playtest t;
    private final Options keys;
    private final Diary mine = new Diary();
    /** Told by the server: the number of each silent death, and each act. */
    private final List<Integer> deaths = Collections.synchronizedList(new ArrayList<>());
    private final List<String> acts = Collections.synchronizedList(new ArrayList<>());
    private final List<Mob> foes = Collections.synchronizedList(new ArrayList<>());
    /** When each of them was first startled, shouted and died, in ticks of the server; -1 if it did not. */
    private final List<long[]> times = Collections.synchronizedList(new ArrayList<>());
    private final List<int[]> platforms = new ArrayList<>();
    private long zero;
    private int tick;
    private boolean pressed;
    private float before;

    SilentScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        ServerSilence.listen((player, victim, death) -> deaths.add(death));
        Acts.listen((player, act) -> acts.add(act.kind() + (act.useful() ? "+" : "-")));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ClientTickEvent.Post e) -> onClientTick());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> watch());
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(behind(), above(), ledge(), wallTwice(), wall("heavy"), wall("light"), shout(13), shout(15), trail(), tooLate(), heights(3), heights(-7),
                hard(), found(), guardian(), breath(), cut(), plunge(), loud(), without("gift"), without("shadow"), without("core").tags("c0"),
                delayed().tags("red")));
        all.add(pair().tags("pair", "red"));
        return Scene.tagged("sombra", "c1", all);
    }

    // ---- What the scenes share

    private void onClientTick() {
        if (t.player() == null || !t.playing("silent-")) {
            return;
        }
        long now = AnimClock.ticks();
        if (tick < 0) {
            zero = now + 1;
        }
        mine.write(now, t.player(), zero, tick >= 0);
    }

    private void watch() {
        synchronized (foes) {
            for (int i = 0; i < foes.size(); i++) {
                Mob foe = foes.get(i);
                if (!(foe.level() instanceof ServerLevel level) || level.players().isEmpty()) {
                    continue;
                }
                long now = level.getGameTime();
                State state = Alertness.state(foe, level.players().getFirst());
                note(times.get(i), 0, state == State.STARTLED, now);
                note(times.get(i), 1, state == State.FIGHT, now);
                note(times.get(i), 2, !foe.isAlive(), now);
            }
        }
    }

    private static void note(long[] of, int which, boolean happens, long now) {
        if (happens && of[which] < 0) {
            of[which] = now;
        }
    }

    private Scene scene(String name, int last) {
        Scene scene = new Scene("silent-" + name).at(-11, () -> {
            ArenaSettings.newCore(true);
            ArenaSettings.saga(true);
            ArenaSettings.stealth(Stealth.ALL);
            change(p -> Gifts.lend(p, List.of(Gift.SILENT_STRIKE, Gift.LOOSE_BODY, Gift.BREATH)));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            foes.clear();
            times.clear();
            deaths.clear();
            acts.clear();
            mine.clear();
            pressed = false;
        });
        for (int n = -11; n <= last; n++) {
            int now = n;
            scene.at(n, () -> tick = now);
        }
        return scene.at(last, () -> {
            platforms.forEach(at -> fill(at[0], at[1], at[2], Blocks.AIR));
            platforms.clear();
            ArenaSettings.standard();
        });
    }

    private void change(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    /** It neither walks nor turns, with its back to the player or looking at them. */
    private Mob put(EntityType<? extends Mob> type, double ahead, double left, double up, boolean faces) {
        return t.server(p -> {
            Mob mob = type.create(p.serverLevel());
            float yaw = faces ? 180 : 0;
            mob.setPersistenceRequired();
            mob.moveTo(t.x + left, t.y + up, t.z + ahead, yaw, 0);
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            mob.goalSelector.removeAllGoals(goal -> true);
            p.serverLevel().addFreshEntity(mob);
            times.add(new long[] {-1, -1, -1});
            foes.add(mob);
            return mob;
        });
    }

    private Mob husk(double ahead, double left) {
        return put(EntityType.HUSK, ahead, left, 0, false);
    }

    /** A platform. It goes with the scene: what puts the world in order does not get so far. */
    private void floor(int ahead, int left, int up) {
        platforms.add(new int[] {ahead, left, up});
        fill(ahead, left, up, Blocks.STONE_BRICKS);
    }

    private void fill(int ahead, int left, int up, Block what) {
        change(p -> BlockPos.betweenClosed(BlockPos.containing(t.x + left - 1, t.y + up - 1, t.z + ahead - 1),
                BlockPos.containing(t.x + left + 1, t.y + up - 1, t.z + ahead + 1))
                .forEach(b -> p.serverLevel().setBlockAndUpdate(b, what.defaultBlockState())));
    }

    private void up(double high) {
        change(p -> p.teleportTo(p.serverLevel(), t.x, t.y + high, t.z, 0, 0));
    }

    private boolean dead(int which) {
        return t.server(p -> !foes.get(which).isAlive());
    }

    private State state(int which) {
        return t.server(p -> Alertness.state(foes.get(which), p));
    }

    private int streak() {
        return t.server(p -> CombatAttachments.data(p).streak.hits());
    }

    private double apart() {
        return t.server(p -> p.position()).distanceTo(t.player().position());
    }

    private void fromTheSide(double high, double ahead) {
        t.film(new Vec3(t.x - 5.5, t.y + high + 1, t.z + ahead - 1.5), new Vec3(t.x, t.y + high, t.z + ahead));
    }

    private void strike() {
        t.tap(keys.keyAttack);
    }

    /** One press, the first time this is so. */
    private void strikeOnce(boolean now) {
        if (now && !pressed) {
            pressed = true;
            strike();
        }
    }

    // ---- From where

    private Scene behind() {
        return scene("behind", 40).at(-10, () -> {
            husk(3.2, 0);
            husk(11, 1);
            t.view(CameraType.FIRST_PERSON);
        }).at(-2, () -> t.shot("eyelid")).at(-1, () -> {
            t.check("its eyelid is white: a click kills it", ClientSilence.marks((LivingEntity) t.mc.level.getEntity(foes.get(0).getId())), "");
            t.check("not that of the one further away", !ClientSilence.marks((LivingEntity) t.mc.level.getEntity(foes.get(1).getId())), "");
            fromTheSide(1, 1.5);
        }).at(0, this::strike).shots(t, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 14).at(25, () -> {
            t.check("a single strike, with the contact on the fourth tick", mine.contacts.equals(List.of("SILENT 4")), mine.contacts);
            t.check("it dies of it", dead(0), "");
            t.check("and it is the first of a trail", deaths.equals(List.of(1)), deaths);
            t.check("the one ahead has heard nothing", state(1) == State.CALM && t.server(p -> Alertness.suspicion(foes.get(1), p)) == 0, state(1));
            t.check("no voice of it", !t.heard(SoundEvents.HUSK_DEATH) && !t.heard(SoundEvents.HUSK_HURT), "");
            t.check("only its soul leaves", t.heard(SoundEvents.SOUL_ESCAPE.value()), "");
            t.check("it is told as a silent strike, once", acts.equals(List.of("SILENT+")), acts);
            t.check("the server has them in the same place", apart() < 0.1, apart());
            t.check("beside where it stood", t.player().getZ() - t.z > 1.2, t.player().getZ() - t.z);
        });
    }

    private Scene above() {
        return scene("above", 60).at(-10, () -> {
            floor(0, 0, 6);
            up(6);
            husk(2.2, 0);
            t.pitch = 50;
            fromTheSide(3, 1);
        }).at(-2, () -> t.press(keys.keyUp)).during(-1, 40, () -> {
            if (!t.player().onGround()) {
                t.release(keys.keyUp);
            }
            strikeOnce(t.player().fallDistance >= 2);
        }).shots(t, 6, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 20, 22, 24).at(59, () -> {
            t.check("whoever is under a fall dies in silence", dead(0) && deaths.equals(List.of(1)), deaths + " " + mine.contacts);
            t.check("and the fall does not hurt", t.health(t.player()) == 20, t.health(t.player()));
            t.check("on the ground, on both sides", t.player().onGround() && apart() < 0.1, apart());
        });
    }

    private Scene hanging(String name, int last) {
        return scene(name, last).at(-10, () -> t.knowOnly()).at(-10, () -> change(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-2, 0, WALL), feet.offset(2, 2, WALL + 3))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE_BRICKS.defaultBlockState()));
        })).at(-9, () -> t.film(new Vec3(t.x + 2.6, t.y + 4.2, t.z - 1.4), new Vec3(t.x, t.y + 2.8, t.z + 1.8)))
                .at(-2, () -> t.press(keys.keyUp)).at(4, () -> t.tap(keys.keyJump)).at(11, () -> t.tap(keys.keyJump)).at(13, () -> t.release(keys.keyUp));
    }

    private Stance stance() {
        return CombatAttachments.data(t.player()).feet.stance(AnimClock.ticks());
    }

    private Stance served() {
        return t.server(p -> CombatAttachments.data(p).feet.stance(p.level().getGameTime()));
    }

    private Scene ledge() {
        return hanging("ledge", 60).at(-8, () -> put(EntityType.HUSK, 3, 0.2, 3, false)).at(20, () -> t.pitch = -35)
                .at(26, () -> t.check("they hang", stance() == Stance.LEDGE && served() == Stance.LEDGE, stance() + " " + served())).at(28, this::strike)
                .shots(t, 27, 29, 30, 31, 32, 33, 34, 35, 36, 38, 42).at(59, () -> {
                    t.check("whoever stands by the edge is torn off it", dead(0) && deaths.equals(List.of(1)), deaths + " " + mine.contacts);
                    t.check("and they go on hanging", stance() == Stance.LEDGE && served() == Stance.LEDGE, stance() + " " + served());
                });
    }

    /** The server says that the first was one of the chain. It was still one strike. */
    private Scene wallTwice() {
        return hanging("wall", 90).at(20, () -> t.pitch = -35).at(24, this::strike).at(26, () -> {
            var combo = CombatAttachments.data(t.player()).combo;
            t.check("a strike of the wall", combo.move() == Move.WALL, combo.move());
            ClientCombat.onCorrected(new ComboCorrectedPayload(combo.activeSeq(), 13, Move.CHAIN, 0, AnimClock.ticks()));
            t.check("the server makes it one of the chain", combo.move() == Move.CHAIN, combo.move());
        }).at(42, this::strike).at(56, () -> t.check("both given, they still hang", stance() == Stance.LEDGE && served() == Stance.LEDGE, stance() + " " + served()))
                .at(58, this::strike).at(70, () -> {
                    t.check("and the third leaves it", stance() != Stance.LEDGE && served() != Stance.LEDGE, stance() + " " + served());
                    t.check("strikes of the wall are told as such", acts.subList(0, 2).equals(List.of("WALL-", "WALL-")), acts);
                });
    }

    /** Those that are not swords have theirs too. */
    private Scene wall(String kind) {
        return hanging("wall-" + kind, 60).at(-9, () -> t.give(0, new ItemStack(kind.equals("heavy") ? GearItems.VESPERITE_GREATSWORD.get() : GearItems.VESPERITE_DAGGERS.get())))
                .at(-8, () -> put(EntityType.HUSK, 2.8, 0.2, 3, true)).at(-7, () -> change(p -> {
                    foes.get(0).getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                    foes.get(0).setHealth(100);
                    Alertness.reveal(foes.get(0), p);
                    foes.get(0).setNoAi(true);
                })).at(20, () -> t.pitch = -35).at(28, this::strike).shots(t, 27, 29, 30, 31, 32, 33, 34, 35, 36, 38, 40, 42).at(50, () -> {
                    t.check("one strike of the wall", mine.contacts.equals(List.of("WALL " + (28 + (kind.equals("heavy") ? 5 : 2)))), mine.contacts);
                    t.check("that whoever stands above feels", t.health(foes.get(0)) < 100, t.health(foes.get(0)));
                    t.check("and they still hang", stance() == Stance.LEDGE && served() == Stance.LEDGE, stance() + " " + served());
                });
    }

    // ---- The shout

    private Scene shout(int contact) {
        boolean early = contact < Awareness.BREATH;
        return scene("shout-" + contact, 70).at(-10, () -> {
            put(EntityType.HUSK, 2.6, 0, 0, false);
            husk(13, 1);
            fromTheSide(1, 1.5);
        }).at(0, () -> change(p -> Alertness.suspect(foes.get(0), p, Awareness.FULL))).during(1, 40, () -> {
            long startled = times.get(0)[0];
            strikeOnce(startled >= 0 && t.server(p -> p.level().getGameTime()) - startled >= contact - 4);
        }).shots(t, 6, 8, 10, 12, 14, 16, 18).at(60, () -> {
            long[] his = times.get(0);
            t.check("it dies in tick " + contact + " of its breath", his[2] - his[0] == contact && deaths.equals(List.of(1)),
                    his[2] - his[0] + " " + deaths);
            double heard = t.server(p -> Alertness.suspicion(foes.get(1), p));
            if (early) {
                t.check("with no time to shout", his[1] < 0 && heard == 0 && state(1) == State.CALM, his[1] + " " + heard);
            } else {
                t.check("the shout was out, and the other is warned", his[1] - his[0] == Awareness.BREATH && heard > 0, his[1] - his[0] + " " + heard);
            }
        });
    }

    // ---- The trail

    private Scene trail() {
        int[] calm = new int[1];
        return scene("trail", 110).at(-10, () -> {
            husk(3, 0);
            husk(9, 0.5);
            husk(15, 0);
            put(EntityType.HUSK, 21, 0.5, 0, true);
            t.film(new Vec3(t.x - 9, t.y + 6, t.z + 8), new Vec3(t.x, t.y + 0.5, t.z + 9));
            calm[0] = -1;
        }).at(0, this::strike).at(14, this::strike).at(30, this::strike).at(29, () -> calm[0] = streak())
                .shots(t, 2, 4, 6, 14, 16, 18, 20, 22, 30, 32, 34, 36, 38, 44).at(50, this::strike).at(56, () -> {
                    t.check("three die, one after another", dead(0) && dead(1) && dead(2) && deaths.equals(List.of(1, 2, 3)), deaths + " " + mine.contacts);
                    t.check("the fourth does not", !dead(3), "");
                    t.check("a click on it from there is one of the chain", mine.contacts.getLast().startsWith("CHAIN"), mine.contacts);
                    t.check("no streak while nobody sees them", calm[0] == 0, calm[0]);
                }).until(60, "the fourth finds them out", 200, () -> state(3) == State.FIGHT).at(62, () -> {
                    t.check("and the streak is full", streak() >= CriticalTuning.defaults().streakHits(), streak());
                    t.check("on their own screen too", CombatAttachments.streak(t.player()) == streak(), CombatAttachments.streak(t.player()));
                    t.shot("heat");
                });
    }

    private Scene tooLate() {
        return scene("trail-late", 90).at(-10, () -> {
            husk(3, 0);
            husk(8.5, 0);
            fromTheSide(1, 4);
        }).at(0, this::strike).at(50, this::strike).at(70, () -> {
            t.check("after forty ticks nobody flies", !dead(1) && deaths.equals(List.of(1)), deaths);
            t.check("it is one of the chain", mine.contacts.size() == 2 && mine.contacts.getLast().startsWith("CHAIN"), mine.contacts);
        });
    }

    /** The second stands that much higher or lower. */
    private Scene heights(int high) {
        int from = Math.max(0, -high);
        return scene(high > 0 ? "trail-up" : "trail-down", 70).at(-10, () -> {
            if (from > 0) {
                floor(1, 0, from);
                up(from);
            } else {
                floor(7, 0, high);
            }
            put(EntityType.HUSK, 2.4, 0, from, false);
            put(EntityType.HUSK, high > 0 ? 7 : 7.5, 0, from + high, false);
            t.film(new Vec3(t.x - 9, t.y + 4, t.z + 3), new Vec3(t.x, t.y + 2.5, t.z + 4));
        }).at(0, this::strike).at(12, () -> t.pitch = high > 0 ? -25 : 46).at(16, this::strike).shots(t, 4, 8, 16, 17, 18, 19, 20, 21, 22, 23, 24, 26, 30)
                .at(60, () -> {
                    t.check("it reaches them", dead(1) && deaths.equals(List.of(1, 2)), deaths + " " + mine.contacts);
                    t.check("the way does not hurt", t.health(t.player()) == 20, t.health(t.player()));
                    t.check("and leaves them there, on both sides", Math.abs(t.player().getY() - t.y - from - high) < 0.1 && apart() < 0.1,
                            t.player().getY() - t.y + " " + apart());
                });
    }

    // ---- Whom it does not kill

    private Scene hard() {
        return scene("hard", 90).at(-10, () -> {
            Mob mob = husk(3, 0);
            change(p -> {
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                mob.setHealth(100);
            });
            fromTheSide(1, 1.5);
        }).at(-1, () -> t.check("its eyelid is not white", !ClientSilence.marks((LivingEntity) t.mc.level.getEntity(foes.get(0).getId())), ""))
                .at(0, this::strike).shots(t, 3, 4, 5, 6, 8, 12).at(8, () -> {
                    t.check("a hard one loses thirty five of a hundred", Math.abs(t.health(foes.get(0)) - 65) < 0.01, t.health(foes.get(0)));
                    t.check("and fights from now on", state(0) == State.FIGHT && deaths.isEmpty(), state(0) + " " + deaths);
                    t.check("it is open", t.server(p -> Stagger.active(foes.get(0))), "");
                }).at(50, this::strike).at(70, () -> {
                    t.check("the next is a strike like any other", !mine.contacts.getLast().startsWith("SILENT"), mine.contacts);
                    t.check("and it lives", !dead(0) && t.health(foes.get(0)) > 40, t.health(foes.get(0)));
                });
    }

    private Scene found() {
        return scene("found", 40).at(-10, () -> {
            Mob mob = husk(2.6, 0);
            change(p -> Alertness.reveal(mob, p));
        }).at(0, this::strike).at(30, () -> {
            t.check("whoever has seen them is not killed so", !mine.contacts.isEmpty() && mine.contacts.getFirst().startsWith("CHAIN") && deaths.isEmpty(),
                    mine.contacts + " " + deaths);
            t.check("it goes on fighting", !dead(0) && state(0) == State.FIGHT, state(0));
        });
    }

    private Scene guardian() {
        return scene("guardian", 30).at(-10, () -> {
            Mob oren = put(RivalEntities.OREN.get(), 3, 0, 0, false);
            change(p -> oren.setNoAi(true));
        }).at(0, this::strike).at(20, () -> t.check("nobody kills a guardian in silence", !dead(0) && deaths.isEmpty()
                && mine.contacts.stream().noneMatch(c -> c.startsWith("SILENT")), mine.contacts));
    }

    // ---- What comes with it

    private Scene breath() {
        float[] left = new float[2];
        return scene("breath", 60).at(-10, () -> {
            husk(3, 0);
            change(p -> {
                MurkAttachments.breath(p).letGo();
                MurkAttachments.breath(p).set(6000);
                p.syncData(MurkAttachments.BREATH);
            });
        }).at(-9, () -> t.press(ClientBreath.KEY)).at(6, () -> {
            t.check("they hold their breath", t.server(HeldBreath::holds), "");
            left[0] = t.server(p -> MurkAttachments.breath(p).left());
        }).at(7, this::strike).at(22, () -> {
            left[1] = t.server(p -> MurkAttachments.breath(p).left());
            t.check("it dies", dead(0), deaths);
            t.check("and they still hold it", t.server(HeldBreath::holds), "");
            float ticks = (left[0] - left[1]) / t.server(p -> Murk.breath(p.level()).heldCost());
            t.check("for a second more of it than the sixteen ticks since", Math.abs(ticks - 36) <= 2, ticks);
        }).at(30, this::strike).at(40, () -> t.check("any other strike lets it go", !t.server(HeldBreath::holds), mine.contacts))
                .at(41, () -> t.release(ClientBreath.KEY));
    }

    private Scene cut() {
        return scene("cut", 40).at(-10, () -> husk(3.2, 0)).at(0, this::strike)
                .at(1, () -> t.check("it had begun", CombatAttachments.data(t.player()).combo.move() == Move.SILENT, CombatAttachments.data(t.player()).combo.move()))
                .at(2, () -> t.press(keys.keyDown)).at(2, () -> t.tap(MobilityKeys.DASH))
                .at(6, () -> t.release(keys.keyDown)).at(30, () -> {
                    t.check("a dash before the contact cuts it", mine.contacts.isEmpty() && !dead(0) && deaths.isEmpty(), mine.contacts + " " + deaths);
                    t.check("and whoever it was for is startled", times.get(0)[0] >= 0, times.get(0)[0]);
                });
    }

    private Scene plunge() {
        double[] heard = new double[1];
        return scene("plunge", 60).at(-10, () -> {
            up(14);
            t.pitch = 80;
            husk(0.6, 0);
            husk(10, 0);
            heard[0] = 0;
            fromTheSide(1, 0.5);
        }).during(-9, 40, () -> {
            strikeOnce(t.player().fallDistance > 7);
            heard[0] = Math.max(heard[0], t.server(p -> Alertness.suspicion(foes.get(1), p)));
        }).shots(t, 4, 6, 8, 10, 12, 14, 16).at(59, () -> {
            t.check("whoever is under a plunge dies in silence", dead(0) && deaths.equals(List.of(1)), deaths + " " + acts);
            t.check("but the landing is heard", heard[0] >= 20, heard[0]);
        });
    }

    /** Those that make a noise when they die. */
    private Scene loud() {
        return scene("loud", 80).at(-10, () -> {
            put(BestiaryEntities.CINDERLING.get(), 2.6, 0, 0, false);
            put(EntityType.CREEPER, 6.6, 0, 0, false);
            fromTheSide(1, 2.5);
            before = t.health(t.player());
        }).at(0, this::strike).shots(t, 3, 5, 8, 12, 16, 18, 20, 24).at(12, this::strike).at(70, () -> {
            t.check("both die", dead(0) && dead(1) && deaths.equals(List.of(1, 2)), deaths);
            t.check("neither bursts", t.health(t.player()) == before && !t.heard(SoundEvents.GENERIC_EXPLODE.value()), t.health(t.player()));
            t.check("nor says that it will", !t.heard(SoundEvents.CREEPER_PRIMED), "");
            t.check("and both are gone", t.server(p -> foes.stream().allMatch(Entity::isRemoved)), "");
        });
    }

    private Scene without(String what) {
        return scene("without-" + what, 40).at(-10, () -> {
            switch (what) {
                case "gift" -> change(p -> Gifts.lend(p, List.of()));
                case "shadow" -> ArenaSettings.stealth(Stealth.OFF);
                default -> ArenaSettings.newCore(false);
            }
            husk(2.4, 0);
        }).at(0, this::strike).at(30, () -> t.check("without it, a strike like any other", mine.contacts.size() == 1
                && mine.contacts.getFirst().startsWith("CHAIN") && deaths.isEmpty() && !dead(0), mine.contacts + " " + deaths));
    }

    // ---- With delay

    private Scene delayed() {
        return scene("late", 90).at(-10, () -> {
            husk(3, 0);
            husk(9, 0);
        }).at(-3, () -> Lag.set(t, 3)).at(0, this::strike).at(20, this::strike).at(70, () -> {
            t.check("both die with three ticks of delay each way", dead(0) && dead(1) && deaths.equals(List.of(1, 2)), deaths + " " + mine.contacts);
            t.check("with silent strikes alone", mine.contacts.size() == 2 && mine.contacts.stream().allMatch(c -> c.startsWith("SILENT")), mine.contacts);
            t.check("and both sides agree", apart() < 0.1, apart());
        }).at(71, () -> Lag.set(t, 0));
    }

    /** The other kills whoever fights this one: it had not seen them. */
    private Scene pair() {
        return new Scene("pair-silent").at(-11, () -> {
            ArenaSettings.newCore(true);
            ArenaSettings.saga(true);
            ArenaSettings.stealth(Stealth.ALL);
            t.other().play(o -> {
                ArenaSettings.newCore(true);
                ArenaSettings.saga(true);
                ArenaSettings.stealth(Stealth.ALL);
            });
            foes.clear();
            times.clear();
            deaths.clear();
            acts.clear();
            t.other().server(p -> {
                Gifts.lend(p, List.of(Gift.SILENT_STRIKE));
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            Mob mob = husk(3, Other.LEFT);
            change(p -> Alertness.reveal(mob, p));
            t.film(new Vec3(t.x - 2, t.y + 2.5, t.z), new Vec3(t.x + Other.LEFT, t.y + 1, t.z + 2));
        }).at(-3, () -> t.delay(3)).at(-1, () -> t.check("it fights the first one", state(0) == State.FIGHT, state(0)))
                .at(0, () -> t.other().play(o -> o.tap(o.mc.options.keyAttack))).shots(t, 2, 4, 6, 8, 10, 12, 14, 18).at(40, () -> {
                    t.check("and dies in silence by the second, whom it had not seen", dead(0) && deaths.equals(List.of(1)), deaths + " " + acts);
                    t.delay(0);
                }).at(42, () -> {
                    t.other().play(o -> ArenaSettings.standard());
                    ArenaSettings.standard();
                });
    }
}
