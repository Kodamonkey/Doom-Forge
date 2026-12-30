package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Move;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Going up with the new core, and coming down: the lift, the strikes in the air, the slam and the roll out of a fall. */
final class ArenaAirScenes {
    /** The most that a creature may have and still be thrown. */
    private static final float COMMON = 40;
    private static final int AGREE = 2;
    /** Blocks that the falls of these scenes have, and what they hurt by themselves. */
    private static final int FALL = 9;
    private static final float HURTS = 6;

    private final Playtest t;
    private final Options keys;
    private final Diary mine = new Diary();
    private final Diary served = new Diary();
    private final List<Flight> flights = new ArrayList<>();
    private long zero;
    private int tick;
    private Mob foe;
    private float stamina;
    private float health;
    /** With a full belly it comes back at once. */
    private float lowest;
    private boolean pressed;
    /** The tick of the scene in which the player touched the ground again, or -1. */
    private int landedAt;

    /** Where the two of them were after a tick, over the floor of the scene. */
    private record Flight(int tick, double player, double foe, Vec3 at) {}

    ArenaAirScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onServerTick);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(lift(), liftSwing(0), liftSwing(2).tags("red"), liftSwing(5).tags("red"), liftEyes(), liftCritical(), liftTwice(), liftTurning(),
                jumps("nobody", 3, () -> { }),
                jumps("late", 5, () -> foe = husk(2, 0, COMMON)),
                jumps("aside", 2, () -> foe = husk(1.4, 1.6, COMMON)),
                jumps("strong", 2, () -> foe = husk(2, 0, COMMON + 2)),
                jumps("rival", 2, () -> rival(2)),
                jumps("rival-near", 2, () -> {
                    foe = husk(2, 0, COMMON);
                    rival(8);
                }),
                jumps("red", 2, () -> {
                    foe = husk(2, 0, COMMON);
                    red();
                }),
                jumpFirst(), strikes(), strikesAgain().tags("red"), strikesOnGround(), plungeOrStrikes(false), plungeOrStrikes(true), slamByHolding(), slamEyes()));
        for (int before : new int[] {0, 2, 3, 5, 6}) {
            all.add(tumble(before, 0));
        }
        all.add(tumble(1, 3).tags("red"));
        all.add(tumble(4, 3).tags("red"));
        all.addAll(List.of(tumbleHalted().tags("red"), tumbleMashed(), tumbleAway(), tumbleNoFight(), offLift().tags("c0"), offAir().tags("c0"), offTumble().tags("c0")));
        return Scene.tagged("core", "c1", all);
    }

    // What is written down in each tick.

    private void onClientTick(ClientTickEvent.Post event) {
        if (t.player() == null || !ours()) {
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
        lowest = Math.min(lowest, t.player().getHealth());
        flights.add(new Flight((int) (now - zero), t.player().getY() - t.y, foe == null ? 0 : foe.getY() - t.y, t.player().position()));
        if (landedAt < 0 && !flights.isEmpty() && t.player().onGround() && flights.stream().anyMatch(f -> f.player > 0.3)) {
            landedAt = (int) (now - zero);
        }
    }

    private void onServerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && ours()) {
            served.write(player.level().getGameTime(), player, 0, tick >= 0);
        }
    }

    private boolean ours() {
        return t.playing("arena-lift") || t.playing("arena-air") || t.playing("arena-slam") || t.playing("arena-tumble");
    }

    // How the scenes are made.

    private Scene scene(String name, int last) {
        Scene scene = new Scene("arena-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            int id = t.player().getId();
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            mine.clear();
            served.clear();
            flights.clear();
            zero = -1;
            foe = null;
            pressed = false;
            landedAt = -1;
        }).at(0, () -> stamina = t.staminaShown());
        for (int n = -10; n <= last; n++) {
            int now = n;
            scene.at(n, () -> tick = now);
        }
        return scene.at(last, () -> ArenaSettings.newCore(false));
    }

    private Runnable click() {
        return () -> t.tap(keys.keyAttack);
    }

    private Runnable jump() {
        return () -> t.tap(keys.keyJump);
    }

    /** With no mind but with its weight: it stands there, and flies and falls as anybody. */
    private Husk husk(double ahead, double left, float health) {
        return t.server(p -> {
            Husk mob = EntityType.HUSK.create(p.serverLevel());
            mob.goalSelector.removeAllGoals(g -> true);
            mob.targetSelector.removeAllGoals(g -> true);
            place(p, mob, ahead, left, health);
            return mob;
        });
    }

    /** Somebody who fights back, as the client knows them too. */
    private void rival(double ahead) {
        t.server(p -> {
            Mob mob = RivalEntities.RUNE_KNIGHT.get().create(p.serverLevel());
            mob.setNoAi(true);
            place(p, mob, ahead, 0, COMMON);
            return null;
        });
    }

    private void place(ServerPlayer p, Mob mob, double ahead, double left, float health) {
        mob.setPersistenceRequired();
        mob.setSilent(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.setHealth(health);
        mob.moveTo(t.x + left, t.y, t.z + ahead, 180, 0);
        mob.setYHeadRot(180);
        p.serverLevel().addFreshEntity(mob);
    }

    /** A red blow on its way from somebody common and out of sight. */
    private void red() {
        Husk behind = husk(-6, 0, COMMON);
        t.server(p -> Strikes.of(behind).start(Attack.of(Blow.of("red", 40, 2, 5).shape(BlowShape.line(3, 0.9))
                .power(BlowPower.UNSTOPPABLE).damage(1)), p));
    }

    private void hurtNobody() {
        t.server(p -> {
            p.setInvulnerable(true);
            return null;
        });
    }

    private void contacts(String what, String... wanted) {
        t.check(what, mine.contacts.equals(List.of(wanted)), mine.contacts);
        agree();
    }

    private void agree() {
        List<Long> here = List.copyOf(mine.landings);
        List<Long> there = List.copyOf(served.landings);
        boolean same = here.size() == there.size()
                && IntStream.range(0, here.size()).allMatch(i -> Math.abs(here.get(i) - there.get(i)) <= AGREE);
        t.check("and the server agrees", same && kinds(mine).equals(kinds(served)), mine.contacts + " here and " + served.contacts + " there");
    }

    private static List<String> kinds(Diary diary) {
        return List.copyOf(diary.contacts).stream().map(c -> c.split(" ")[0]).toList();
    }

    private double highest() {
        return flights.stream().mapToDouble(Flight::player).max().orElse(-1);
    }

    private double foeHighest() {
        return flights.stream().mapToDouble(Flight::foe).max().orElse(-1);
    }

    /** Whoever a slam reached in tick {@code from} is back on the ground this soon. */
    private void foeIsDown(int from, int within) {
        List<String> path = flights.stream().filter(f -> f.tick >= from - 2 && f.tick <= from + 12).map(f -> String.format(Locale.ROOT, "%.2f", f.foe)).toList();
        t.check("and whoever it reaches too", flight(from + within).foe < 0.1, "from tick " + (from - 2) + " " + path);
    }

    private Flight flight(int at) {
        return flights.stream().filter(f -> f.tick == at).findFirst().orElseThrow();
    }

    // The lift.

    /** The key goes down and up again: only they go up. */
    private Scene lift() {
        return scene("lift", 40).at(-9, () -> t.orbit(100, 6, 6)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, click()).at(2, jump())
                .shots(t, 1, 2, 3, 4, 5, 6, 8, 10, 13, 17, 22, 28).at(2, () -> stamina = t.staminaShown()).at(3, () -> stamina -= t.staminaShown()).at(39, () -> {
                    contacts("the jump key two ticks after a click is a lift", "LAUNCH 4");
                    t.check("they go up two blocks and a half", Math.abs(foeHighest() - 2.5) < 0.35, foeHighest());
                    t.check("and the player stays", highest() < 0.05, highest());
                    t.check("it costs one of stamina", Math.abs(stamina - 1) < 0.25, stamina);
                    t.check("it hurts", t.health(foe) < COMMON, t.health(foe));
                });
    }

    /** The swing of the design, from its lift on: up with them, two strikes in the air and the slam. */
    private Scene liftSwing(int late) {
        float[] left = new float[4];
        return scene("lift-swing" + (late > 0 ? "-late-" + late : ""), 60).at(-3, () -> Lag.set(t, late)).at(60, () -> Lag.set(t, 0)).at(-9, () -> t.orbit(100, 4, 7)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, click())
                .at(2, () -> t.press(keys.keyJump)).at(6, click()).at(12, click()).at(19, () -> t.press(keys.keyAttack))
                .at(20, () -> t.release(keys.keyJump)).at(24, () -> t.release(keys.keyAttack))
                .at(8 + late, () -> left[0] = t.health(foe)).at(14 + late, () -> left[1] = t.health(foe)).at(20 + late, () -> left[2] = t.health(foe))
                .at(30 + late, () -> left[3] = t.health(foe)).shots(t, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 23, 24, 26, 29, 33).at(59, () -> {
                    contacts("lift, two strikes and the slam", "LAUNCH 4", "AIR 10", "AIR 16", "SLAM 24");
                    t.check("each one reaches them", left[0] < COMMON && left[1] < left[0] && left[2] < left[1] && left[3] < left[2],
                            left[0] + " " + left[1] + " " + left[2] + " " + left[3]);
                    t.check("never more than three blocks up", foeHighest() <= 3 && highest() > 1.2, foeHighest() + ", the player " + highest());
                    t.check("and the slam brings the player down", landedAt > 19 && landedAt < 30, landedAt);
                    foeIsDown(24 + late, 5);
                });
    }

    private Scene liftEyes() {
        return scene("lift-eyes", 40).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, click())
                .at(2, () -> t.press(keys.keyJump)).at(6, click()).at(12, click()).at(19, click())
                .at(20, () -> t.release(keys.keyJump)).shots(t, 1, 2, 3, 4, 5, 6, 8, 9, 10, 11, 13, 15, 16, 17, 21, 23, 24, 25, 27);
    }

    /** It takes the place of a critical that has just begun, and what that one cost comes back. */
    private Scene liftCritical() {
        return scene("lift-critical", 40).at(-9, () -> t.orbit(100, 6, 5)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(-3, () -> t.server(p -> {
            Stagger.apply(foe, 60);
            Stagger.open(foe);
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            return null;
        })).at(0, click()).at(2, () -> t.check("a critical had begun", CombatAttachments.data(t.player()).combo.move() == Move.CRITICAL,
                CombatAttachments.data(t.player()).combo.move())).at(2, jump()).shots(t, 1, 2, 3, 4, 6, 9)
                .at(8, () -> stamina -= t.staminaShown()).at(39, () -> {
                    contacts("the lift comes out instead", "LAUNCH 4");
                    t.check("and only the lift is paid", Math.abs(stamina - 1) < 0.25, stamina);
                    t.check("for the server too", Math.abs(t.stamina() - t.staminaShown()) < 0.3, t.stamina() + " and " + t.staminaShown());
                });
    }

    /** Once every sixty ticks: the second time it is a jump. */
    private Scene liftTwice() {
        return scene("lift-twice", 130).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, click()).at(2, jump())
                .at(40, () -> back()).at(44, click()).at(46, jump()).at(90, () -> back()).at(94, click()).at(96, jump()).at(129, () -> {
                    contacts("a lift, a strike with its jump, and a lift", "LAUNCH 4", "CHAIN 47", "LAUNCH 98");
                    t.check("and the key was a jump in between", highest() > 1.1, highest());
                });
    }

    /** The eyes go to somebody else before the blade gets there: whoever it was for goes up. */
    private Scene liftTurning() {
        Husk[] beside = new Husk[1];
        double[] rose = new double[1];
        return scene("lift-turning", 30).at(-9, () -> t.orbit(100, 6, 6)).at(-9, () -> {
            foe = husk(1.9, 0, COMMON);
            beside[0] = husk(1.5, -1.3, COMMON);
            rose[0] = 0;
        }).at(0, click()).at(2, jump()).at(3, () -> t.player().setYRot(40)).shots(t, 2, 3, 4, 5, 7, 9)
                .during(3, 28, () -> rose[0] = Math.max(rose[0], t.server(p -> beside[0].getY() - t.y))).at(29, () -> {
                    contacts("it is a lift", "LAUNCH 4");
                    t.check("whoever it was asked for goes up", foeHighest() > 2, foeHighest());
                    t.check("and not whoever is looked at", rose[0] < 0.6, rose[0]);
                });
    }

    private void back() {
        t.server(p -> {
            foe.moveTo(t.x, t.y, t.z + 1.9, 180, 0);
            foe.setDeltaMovement(Vec3.ZERO);
            p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
            return null;
        });
    }

    /** Whoever only wants to jump, jumps, in the same tick. */
    private Scene jumps(String name, int key, Runnable who) {
        return scene("lift-not-" + name, 30).at(-9, who).at(0, click()).at(key, jump()).at(29, () -> {
            t.check("the key is a jump in its own tick", flight(key).player > 0.3 && highest() > 1.1, flight(key).player + ", then " + highest());
            t.check("and nobody is lifted", foeHighest() < 0.5 && !kinds(mine).contains("LAUNCH") && !kinds(served).contains("LAUNCH"),
                    foeHighest() + " " + mine.contacts);
            agree();
        });
    }

    /** The jump key first and the click after it: a jump and a strike in the air. */
    private Scene jumpFirst() {
        return scene("air-jump-first", 30).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, jump()).at(1, click()).at(29, () -> {
            contacts("jump and click", "AIR 4");
            t.check("it jumps", highest() > 1.1, highest());
        });
    }

    // The strikes in the air.

    /** Two in one jump against somebody on the ground, and the combo of the ground after them. */
    private Scene strikes() {
        return scene("air", 50).at(-9, () -> t.orbit(100, 6, 5)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, jump()).at(3, click())
                .at(9, click()).at(30, click()).shots(t, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15, 17, 20).at(49, () -> {
                    contacts("two strikes in a jump, and the combo of the ground as if new", "AIR 6", "AIR 12", "CHAIN 33");
                    t.check("whoever is on the ground stays there", foeHighest() < 0.45, foeHighest());
                    t.check("and the hits hold the player up", landedAt > 14 && landedAt < 24, landedAt + ", highest " + highest());
                });
    }

    /**
     * Two jumps in a row with their strikes. The connection stops before the ground and all of it reaches the server in one
     * tick, which never sees the player stand.
     */
    private Scene strikesAgain() {
        int[] halt = new int[1];
        return scene("air-again", 70).at(-9, () -> halt[0] = -1).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, jump()).at(3, click())
                .at(9, click()).during(14, 50, () -> {
                    if (halt[0] < 0 && fallsIn() == 3) {
                        halt[0] = tick;
                    }
                    int since = halt[0] < 0 ? -1 : tick - halt[0];
                    if (since >= 0 && since <= 6) {
                        Lag.on(Lag.toServer(t), 6 - since);
                    }
                    if (since == 4) {
                        t.tap(keys.keyJump);
                    } else if (since == 7 || since == 13) {
                        t.tap(keys.keyAttack);
                    }
                }).at(69, () -> {
                    t.check("two strikes in each jump", kinds(mine).equals(List.of("AIR", "AIR", "AIR", "AIR")), mine.contacts);
                    t.check("for the server too", kinds(served).equals(kinds(mine)), served.contacts);
                });
    }

    /** Off the ground by a step, the combo goes on as it was. */
    private Scene strikesOnGround() {
        return scene("air-step", 40).at(-10, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 0))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            p.teleportTo(p.serverLevel(), t.x, t.y + 1, t.z, 0, 0);
            return null;
        })).at(-1, () -> t.press(keys.keyUp)).at(3, click()).at(7, click()).at(12, () -> t.release(keys.keyUp)).at(39, () -> {
            t.check("a step down is no flight", kinds(mine).equals(List.of("CHAIN", "CHAIN")), mine.contacts);
            agree();
        });
    }

    /** From high up, looking down: a plunge if nothing was struck in this flight, and none if something was. */
    private Scene plungeOrStrikes(boolean struck) {
        boolean[] plunged = new boolean[1];
        Scene scene = scene(struck ? "air-no-plunge" : "air-plunge", 50).at(-9, () -> hurtNobody()).at(-1, () -> up(14))
                .at(-1, () -> plunged[0] = false).during(0, 40, () -> plunged[0] |= MobilityAttachments.state(t.player()).plunging());
        if (struck) {
            scene.at(4, () -> t.pitch = 0).at(5, click()).at(7, () -> t.pitch = 80).at(13, click());
        } else {
            scene.at(1, () -> t.pitch = 80).at(8, click());
        }
        return scene.at(49, () -> {
            t.check(struck ? "after a strike in the air there is no plunge" : "looking down it is a plunge", plunged[0] != struck, plunged[0]);
            t.check("the server says so too", kinds(mine).equals(kinds(served)), mine.contacts + " " + served.contacts);
            if (struck) {
                t.check("but another strike", kinds(mine).equals(List.of("AIR", "AIR")), mine.contacts);
            }
        }).at(49, () -> t.server(p -> {
            p.setInvulnerable(false);
            return null;
        }));
    }

    private void up(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, 0);
            return null;
        });
    }

    /** One strike and the button stays down: the slam takes the place of the second. */
    private Scene slamByHolding() {
        double[] fell = new double[1];
        return scene("slam", 45).at(-9, () -> t.orbit(100, 6, 5)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, jump())
                .at(3, () -> t.press(keys.keyAttack)).at(14, () -> t.release(keys.keyAttack)).at(12, () -> fell[0] = flight(10).player - flight(11).player)
                .shots(t, 4, 6, 8, 9, 10, 11, 12, 13, 14, 15, 17, 20, 23).at(44, () -> {
                    contacts("a strike and the button held", "AIR 6", "SLAM 13");
                    t.check("it goes down at 0.6 at least", fell[0] >= 0.55, fell[0]);
                    t.check("and is on the ground at once", landedAt > 9 && landedAt <= 14, landedAt);
                    t.check("a slam takes 1.2", Math.abs(CombatAttachments.data(t.player()).combo.spec().damage() - 1.2F) < 1.0E-4,
                            CombatAttachments.data(t.player()).combo.spec().damage());
                });
    }

    private Scene slamEyes() {
        return scene("slam-eyes", 30).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, jump()).at(3, () -> t.press(keys.keyAttack))
                .at(14, () -> t.release(keys.keyAttack)).shots(t, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 17, 19, 21, 23);
    }

    // The roll out of a fall.

    private Scene falling(String name, int last) {
        return scene(name, last).at(-9, () -> t.orbit(90, 6, 6)).at(-1, () -> up(FALL)).at(-1, () -> health = lowest = t.player().getHealth());
    }

    /** How many more ticks of falling there are after the one that comes now, down to this height. */
    static int fallsIn(Player player, double floor) {
        double y = player.getY() - floor;
        double speed = player.getDeltaMovement().y;
        for (int ticks = 0; ticks < 100; ticks++) {
            y += speed;
            speed = (speed - 0.08) * 0.98;
            if (y <= 0) {
                return ticks;
            }
        }
        return 100;
    }

    private int fallsIn() {
        return fallsIn(t.player(), t.y);
    }

    private void once(int before, Runnable key) {
        if (!pressed && tick > 2 && fallsIn() == before) {
            pressed = true;
            key.run();
        }
    }

    private Scene tumble(int before, int late) {
        String kind = before <= 2 ? "just" : before <= 5 ? "normal" : "nothing";
        float hurts = before <= 2 ? 2 : before <= 5 ? HURTS / 2 : HURTS;
        Scene scene = falling("tumble-" + before + (late > 0 ? "-late-" + late : ""), 50).at(-3, () -> Lag.set(t, late)).at(50, () -> Lag.set(t, 0)).at(-1, () -> t.server(p -> {
            Stamina.spend(p, 5);
            return null;
        })).at(0, () -> t.press(keys.keyUp)).during(3, 40, () -> once(before, () -> {
            stamina = t.staminaShown();
            t.tap(keys.keyShift);
        })).at(24, () -> t.release(keys.keyUp)).during(16, 34, () -> t.shot("t" + tick)).at(49, () -> {
            float lost = health - lowest;
            t.check(before + " ticks before the ground: " + kind, Math.abs(lost - hurts) < 0.01, lost + " of " + HURTS);
            t.check("it came down", landedAt > 0, landedAt);
            double went = flights.getLast().at.z - flight(landedAt).at.z;
            t.check(before <= 5 ? "and rolls on" : "and stays there", before <= 5 ? went > 2 : went < 2, went);
        });
        return scene;
    }

    /** The connection stops right after the press, until some ticks after the ground: the roll that the player saw is one. */
    private Scene tumbleHalted() {
        int[] at = new int[1];
        return falling("tumble-halted", 60).at(-9, () -> at[0] = -1).during(3, 40, () -> {
            once(4, () -> {
                at[0] = tick;
                t.tap(keys.keyShift);
            });
            if (at[0] >= 0 && tick == at[0] + 1) {
                Lag.on(Lag.toServer(t), 7);
            } else if (at[0] >= 0 && tick == at[0] + 8) {
                Lag.on(Lag.toServer(t), 0);
            }
        }).at(59, () -> t.check("half of the fall", health - lowest == HURTS / 2, health - lowest));
    }

    /** Pressing it all the time finds no roll: only the first of twelve ticks counts. */
    private Scene tumbleMashed() {
        return falling("tumble-mashed", 50).during(3, 40, () -> {
            int left = fallsIn();
            if (left == 9 || left == 6 || left == 3 || left == 0) {
                t.tap(keys.keyShift);
            }
        }).at(49, () -> t.check("mashing the key is worth nothing", health - lowest == HURTS, health - lowest));
    }

    /** After a just one: a jump at once, longer, and the dash without its wait. */
    private Scene tumbleAway() {
        return falling("tumble-away", 60).at(0, () -> t.press(keys.keyUp)).at(2, () -> t.tap(keys.keyJump)).at(4, () -> t.tap(MobilityKeys.DASH))
                .during(3, 40, () -> once(1, () -> t.tap(keys.keyShift))).during(10, 58, () -> {
                    if (landedAt > 0 && tick == landedAt + 1) {
                        t.check("it rolls", MobilityAttachments.stance(t.player()) == Stance.ROLL, MobilityAttachments.stance(t.player()));
                    }
                    if (landedAt > 0 && tick == landedAt + 3) {
                        t.tap(keys.keyJump);
                    }
                    if (landedAt > 0 && tick == landedAt + 6) {
                        t.check("the jump comes out of the roll", t.player().getY() - t.y > 0.5, t.player().getY() - t.y);
                    }
                    if (landedAt > 0 && tick == landedAt + 7) {
                        t.tap(keys.keyJump);
                    }
                }).shots(t, 20, 22, 24, 26, 28, 30, 32, 34, 36).at(59, () -> {
                    t.release(keys.keyUp);
                    int off = flights.stream().filter(f -> f.tick > landedAt && f.player > 0).findFirst().orElseThrow().tick;
                    double first = flight(off).at.z - flight(off - 1).at.z;
                    double least = ServerConfig.tuning().dashExitSpeed() * ServerConfig.tuning().moves().dashJumpFactor();
                    t.check("and leaves the ground as fast as one out of a dash", first > least - 0.001, first + " of " + least);
                    double top = flights.stream().filter(f -> f.tick > landedAt).mapToDouble(Flight::player).max().orElse(0);
                    t.check("with its double jump back", top > 1.6, top);
                    t.check("and the server saw it just in time", health - lowest <= 2, health - lowest);
                });
    }

    /** It asks for no fight, and before a short fall it is only Minecraft's key. */
    private Scene tumbleNoFight() {
        return scene("tumble-short", 40).at(-1, () -> up(2)).during(1, 30, () -> once(1, () -> t.press(keys.keyShift))).at(39, () -> {
            t.check("after two blocks the key only crouches", t.player().isCrouching() && t.player().getHealth() == t.player().getMaxHealth(),
                    t.player().getPose());
            t.release(keys.keyShift);
        });
    }

    // Without it, everything is as it was.

    private Scene offLift() {
        return scene("lift-off", 30).at(-9, () -> ArenaSettings.newCore(false)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, click())
                .at(2, jump()).at(29, () -> {
                    t.check("switched off, the key jumps", flight(2).player > 0.3 && highest() > 1.1, highest());
                    t.check("and nobody is lifted", foeHighest() < 0.5, foeHighest());
                });
    }

    private Scene offAir() {
        return scene("air-off", 40).at(-9, () -> ArenaSettings.newCore(false)).at(-9, () -> foe = husk(1.9, 0, COMMON)).at(0, jump())
                .at(3, click()).at(11, click()).at(39, () ->
                        t.check("switched off, the combo goes on in the air", kinds(mine).equals(List.of("CHAIN", "CHAIN")), mine.contacts));
    }

    private Scene offTumble() {
        return falling("tumble-off", 50).at(-9, () -> ArenaSettings.newCore(false)).during(3, 40, () -> once(1, () -> t.tap(keys.keyShift)))
                .at(49, () -> t.check("switched off, the fall hurts as always", health - lowest == HURTS, health - lowest));
    }
}
