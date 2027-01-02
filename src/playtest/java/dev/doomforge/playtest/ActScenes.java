package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.DelayMeter;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.client.ClientBreath;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.saga.Acts;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Act;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.SorceryState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Each thing that a player does is told once by {@link Acts}, however many it reaches and however late it is heard of. */
final class ActScenes {
    private static final float WHOLE = 500;
    private static final int WINDUP = 20;
    /** Ticks for the measure of the delay to be that of this connection. */
    private static final int MEASURED = 190;
    private static final Blow CUT = Blow.of("zombie_swing", WINDUP, 12, 3.4).advance(0);

    private final Playtest t;
    private final Options keys;
    private final TwinBladesScenes forms;
    private final List<Told> told = Collections.synchronizedList(new ArrayList<>());
    private final List<Mob> foes = new ArrayList<>();
    private boolean pressed;

    /** @param at the tick in which it was told */
    private record Told(String who, Act act, long at) {
        /** "CHAIN+ 5": it has served, against five. */
        @Override
        public String toString() {
            return act.kind() + (act.useful() ? "+ " : "- ") + act.whom().size();
        }
    }

    ActScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        forms = new TwinBladesScenes(t);
        Acts.listen((player, act) -> told.add(new Told(player.getGameProfile().getName(), act, player.level().getGameTime())));
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(chain(false).tags("c0"), chain(true), sweep(false).tags("c0"), sweep(true), beat(), swing(0),
                swing(5).tags("red"), feet(), critical(), guards(), answer(), steps(), under(), breath(), falls(), plunge(), spells(), shields(), edge(),
                twinForms(false).tags("c0"), twinForms(true), wind(), off(), death()));
        all.add(far(4).tags("pair", "red"));
        all.add(far(8).tags("pair", "red"));
        return Scene.tagged("poder", "c1", all);
    }

    // How the scenes are made.

    private Scene scene(String name, boolean core, Item weapon) {
        return new Scene("act-" + name).at(-10, () -> {
            ArenaSettings.newCore(core);
            ArenaSettings.saga(true);
            t.give(0, new ItemStack(weapon));
            on(ActScenes::forget);
            foes.clear();
            told.clear();
            pressed = false;
        });
    }

    private static void forget(ServerPlayer player) {
        player.removeData(Acts.LOG);
        player.removeData(Doing.DATA);
    }

    private void on(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    private <T extends Mob> T put(T mob, double ahead, double left) {
        on(p -> {
            mob.setPersistenceRequired();
            mob.setSilent(true);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(WHOLE);
            mob.setHealth(WHOLE);
            mob.moveTo(t.x + left, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
        });
        foes.add(mob);
        return mob;
    }

    private Level level() {
        return t.server(ServerPlayer::serverLevel);
    }

    /** It does not move from there. */
    private Sparring post(double ahead, double left) {
        Sparring post = new Sparring(level());
        post.setNoAi(true);
        return put(post, ahead, left);
    }

    private void five(double left) {
        for (int i = -2; i <= 2; i++) {
            post(2 - Math.abs(i) * 0.2, left + i * 0.7);
        }
    }

    /** With its weight, and as anybody: it can be thrown. */
    private void common(double ahead) {
        Husk husk = new Husk(EntityType.HUSK, level());
        husk.goalSelector.removeAllGoals(g -> true);
        husk.targetSelector.removeAllGoals(g -> true);
        put(husk, ahead, 0);
        on(p -> {
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
            husk.setHealth(40);
        });
    }

    /** One that strikes when it is told, in its own tick as any other. */
    private static final class Duellist extends Sparring implements MakesBlows {
        private volatile Runnable order;
        /** It shrugs a parry off. */
        boolean stubborn;

        Duellist(Level level) {
            super(level);
        }

        @Override
        protected void registerGoals() {
        }

        @Override
        public int onStagger(int ticks) {
            return stubborn ? 0 : ticks;
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide && order != null) {
                order.run();
                order = null;
            }
        }

        void strike(ServerPlayer at) {
            order = () -> Strikes.of(this).start(Attack.of(CUT), at);
        }
    }

    private void clear() {
        on(p -> foes.forEach(Mob::discard));
        foes.clear();
    }

    private Runnable click() {
        return () -> t.tap(keys.keyAttack);
    }

    private Scene ends(Scene scene, int last) {
        return scene.at(last, () -> {
            ArenaSettings.saga(false);
            ArenaSettings.newCore(false);
        });
    }

    private List<Told> of(String who) {
        return List.copyOf(told).stream().filter(one -> one.who.equals(who)).toList();
    }

    /** These and no more, whatever their order: what takes longer is told later. */
    private void tellsOf(String who, String what, String... wanted) {
        List<String> got = of(who).stream().map(Told::toString).toList();
        t.check(what, got.stream().sorted().toList().equals(List.of(wanted).stream().sorted().toList()), got + ", wanted " + List.of(wanted));
        long latest = of(who).stream().mapToLong(one -> one.at - one.act.tick()).max().orElse(0);
        boolean before = of(who).stream().allMatch(one -> one.act.tick() <= one.at);
        t.check(what + ": never told before it is done", before, "at most " + latest + " ticks later");
    }

    private void tells(String what, String... wanted) {
        tellsOf("Dev", what, wanted);
    }

    // The sword.

    /** Three on one, one that is turned away, one on a cow and one on the air. */
    private Scene chain(boolean core) {
        long[] from = new long[1];
        return ends(scene("chain" + (core ? "" : "-old"), core, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(100, 8, 5);
            t.pitch = 12; // Another than before, or the server never hears of it, and a cow has to be aimed at.
            post(2, 0);
        }).at(0, () -> from[0] = t.server(p -> p.level().getGameTime())).at(0, click()).at(14, click()).at(28, click())
                .at(50, () -> ((Sparring) foes.getFirst()).answer = BlowResult.BLOCKED).at(52, click()).at(90, () -> {
                    clear();
                    put(EntityType.COW.create(level()), 2, 0).setNoAi(true);
                }).at(94, click()).at(120, this::clear).at(124, click()).shots(t, 3, 5, 17, 31, 55, 97, 127).at(149, () -> {
                    tells("three that hurt, one blocked, one on a cow and one on the air", "CHAIN+ 1", "CHAIN+ 1", "CHAIN+ 1", "CHAIN- 0", "CHAIN- 1", "CHAIN- 0");
                    long first = told.isEmpty() ? -1 : told.getFirst().act.tick() - from[0];
                    t.check("in the tick of its contact", first >= 1 && first <= 6, first);
                    boolean whom = !told.isEmpty() && told.getFirst().act.whom().size() == 1;
                    t.check("and whoever it was", whom, whom);
                    Optional<Act.Kind> best = t.server(Acts::favourite);
                    t.check("the chain is what serves them best", best.equals(Optional.of(Act.Kind.CHAIN)), best);
                }), 150);
    }

    private Scene sweep(boolean core) {
        return ends(scene("sweep" + (core ? "" : "-old"), core, GearItems.VESPERITE_GREATSWORD.get()).at(-9, () -> {
            t.orbit(40, 30, 7); // From behind: in front of them the five would cover the blade.
            five(0);
        }).at(0, click()).shots(t, 2, 4, 6, 8, 12).at(29, () -> {
            float least = foes.stream().map(one -> WHOLE - t.health(one)).min(Float::compare).orElse(0F);
            t.check("the five are hurt", least > 0, least);
            tells("and it is one", "CHAIN+ 5");
        }), 30);
    }

    private Scene beat() {
        return ends(scene("beat", true, Items.IRON_SWORD).at(-9, () -> post(2, 0)).at(0, click()).at(5, click()).at(12, click()).shots(t, 3, 10, 18)
                .at(39, () -> {
                    List<Boolean> beats = of("Dev").stream().map(one -> one.act.onBeat()).toList();
                    t.check("the second and the third are on the beat", beats.equals(List.of(false, true, true)), beats);
                }), 40);
    }

    /** With a slow connection the lift is known once its strike has landed as another. */
    private Scene swing(int late) {
        Scene scene = scene("swing" + (late > 0 ? "-late-" + late : ""), true, Items.IRON_SWORD).at(-3, () -> Lag.set(t, late))
                .at(-9, () -> t.orbit(100, 4, 7)).at(-9, () -> common(5.6)).at(-8, () -> t.press(keys.keyUp))
                .during(-7, 0, () -> t.player().setSprinting(true)).at(0, () -> t.tap(keys.keyShift)).at(2, () -> t.release(keys.keyUp)).at(2, click())
                .at(10, click()).at(12, () -> t.press(keys.keyJump)).at(17, click()).at(18, () -> t.release(keys.keyJump)).at(23, click())
                .at(30, () -> t.press(keys.keyAttack)).at(42, () -> t.release(keys.keyAttack)).shots(t, 5, 8, 13, 15, 18, 21, 24, 27, 33, 36, 42);
        return ends(scene.at(70, () -> Lag.set(t, 0)).at(79, () -> tells("a slide, a lift, two in the air and a slam",
                "SLIDE+ 1", "LIFT+ 1", "AIR+ 1", "AIR+ 1", "SLAM+ 1")), 80);
    }

    /** A dash that ends in a strike, and a roll that does. */
    private Scene feet() {
        return ends(scene("feet", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(100, 8, 6);
            post(5, 0);
        }).at(-1, () -> t.press(keys.keyUp)).at(0, () -> t.tap(MobilityKeys.DASH)).at(2, click()).at(8, () -> t.release(keys.keyUp)).at(40, () -> {
            clear();
            post(t.player().getZ() - t.z + 5, 0);
        }).at(43, click()).at(48, () -> t.press(keys.keyUp)).at(49, () -> t.tap(keys.keyShift)).at(50, () -> t.release(keys.keyUp)).at(50, click())
                .shots(t, 2, 5, 7, 9, 46, 50, 52, 55, 58).at(79, () -> tells("a dash, its strike, one on the air, a roll and its strike",
                        "STEP- 0", "DASH+ 1", "CHAIN- 0", "TUMBLE- 0", "ROLL+ 1")), 80);
    }

    private Scene critical() {
        return ends(scene("critical", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(100, 8, 5);
            post(1.8, 0);
        }).at(-3, () -> on(p -> {
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            p.setData(CombatAttachments.STREAK, CombatAttachments.data(p).streak.hits());
        })).at(0, () -> t.press(keys.keyAttack)).at(12, () -> t.release(keys.keyAttack)).shots(t, 3, 6, 8, 10, 14)
                .at(39, () -> tells("the strike of the click, and the critical of holding it", "CHAIN+ 1", "CRITICAL+ 1")), 40);
    }

    // Defences.

    /** So many ticks after the server has the guard up, a blow. Negative for none. */
    private void guard(Scene scene, int at, int after) {
        guard(scene, at, after, 21);
    }

    /** @param down ticks that the button stays down */
    private void guard(Scene scene, int at, int after, int down) {
        int[] held = {-1};
        scene.at(at, () -> {
            held[0] = -1;
            t.press(keys.keyUse);
        }).during(at + 1, at + 20, () -> on(p -> {
            if (after < 0 || held[0] < 0 && !CombatAttachments.data(p).guard.held()) {
                return;
            }
            if (++held[0] == after) {
                p.invulnerableTime = 0;
                foes.getFirst().doHurtTarget(p);
            }
        })).at(at + down, () -> t.release(keys.keyUse));
    }

    /** Parried at once, parried, held on the guard twice in one press, and pressed for nothing. */
    private Scene guards() {
        Scene scene = scene("guards", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(120, 8, 4.6);
            post(2, 0);
        });
        guard(scene, 0, 0);
        guard(scene, 50, 3);
        guard(scene, 100, 8);
        scene.at(118, () -> on(p -> {
            p.invulnerableTime = 0;
            foes.getFirst().doHurtTarget(p);
        }));
        guard(scene, 150, -1);
        guard(scene, 190, 4, 1);
        guard(scene, 240, -1, 1);
        return ends(scene.shots(t, 3, 6, 54, 58, 110, 119, 155, 194, 197).at(289, () -> {
            tells("each blow once, also with a tap of the button, and each press that stopped nothing", "JUST_PARRY+ 1", "PARRY+ 1", "GUARD+ 1",
                    "GUARD+ 1", "GUARD- 0", "PARRY+ 1", "GUARD- 0");
            float health = t.server(ServerPlayer::getHealth);
            t.check("nothing has hurt", health == 20, health);
        }), 290);
    }

    private Scene answer() {
        return ends(scene("answer", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(120, 8, 4.6);
            put(new Duellist(level()), 2.2, 0).stubborn = true;
        }).at(0, () -> {
            Reflex.to(foes.getFirst().getId(), Reflex.Move.GUARD, 1, 1);
            on(((Duellist) foes.getFirst())::strike);
        }).shots(t, 18, 20, 21, 22, 24, 27, 31).at(59, () -> tells("a parry and its answer", "JUST_PARRY+ 1", "ANSWER+ 1")), 60);
    }

    /** With the keys: a dash for nothing, one that protects, a perfect one and one into a red blow. */
    private Scene steps() {
        Scene scene = scene("steps", true, Items.IRON_SWORD).at(-9, () -> fromTheRight(4.6, -0.8)).at(0, () -> dash(keys.keyDown))
                .at(3, () -> t.release(keys.keyDown)).shots(t, 2, 5, 8);
        int[] since = new int[1];
        int at = 40;
        // What protects lasts for eight ticks, and it is perfect in the first three. The key takes up to two to get there.
        for (int early : new int[] {6, 2, -3}) {
            boolean red = early < 0;
            KeyMapping way = red ? keys.keyUp : keys.keyDown;
            String picture = red ? "red" : early > 3 ? "early" : "perfect";
            scene.at(at, () -> {
                clear();
                since[0] = 0;
                fromTheRight(4.6, red ? 1.8 : -0.8);
                on(p -> {
                    // So early a dash would be out of reach by then, and protect from nothing: a wall behind them stops it.
                    BlockPos wall = BlockPos.containing(t.x, t.y, t.z - 2);
                    List.of(wall, wall.above()).forEach(b -> p.serverLevel().setBlockAndUpdate(b,
                            (early > 3 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState()));
                    p.setHealth(20);
                    p.invulnerableTime = 0;
                    p.removeData(CombatAttachments.DATA);
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                });
                put(new ArenaDefenceScenes.Doll(level()), 2, 0);
            }).at(at + 8, () -> on(p -> {
                Attack attack = red ? KnightBlows.thrust(RivalConfig.knight()) : KnightBlows.jab(RivalConfig.knight());
                Strikes.of(foes.getFirst()).start(attack, p);
            })).during(at + 9, at + 50, () -> {
                if (since[0] == 0) {
                    if (t.server(p -> Strikes.of(foes.getFirst()).busy()
                            && Strikes.of(foes.getFirst()).blow().windup() - Strikes.of(foes.getFirst()).elapsed() <= Math.abs(early))) {
                        since[0] = 1;
                        dash(way);
                        t.shot(picture + "-0");
                    }
                    return;
                }
                if (since[0] == 3) {
                    t.release(way);
                }
                if (List.of(2, 4, 6, 9).contains(since[0])) {
                    t.shot(picture + "-" + since[0]);
                }
                since[0]++;
            });
            at += 55;
        }
        return ends(scene.at(at, () -> {
            tells("each dash once, by what came of it", "STEP- 0", "STEP+ 1", "JUST_STEP+ 1", "JUST_STEP+ 1");
            float health = t.server(ServerPlayer::getHealth);
            t.check("nothing has hurt", health == 20, health);
        }), at + 1);
    }

    private void dash(KeyMapping way) {
        t.press(way);
        t.tap(MobilityKeys.DASH);
    }

    /** From the player's right, a camera that stays: whoever dashes or rolls does not take it away from the others. */
    private void fromTheRight(double far, double ahead) {
        t.film(new Vec3(t.x - far, t.y + 1.7, t.z + ahead), new Vec3(t.x, t.y + 1, t.z + ahead));
    }

    private void up(double height) {
        on(p -> p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, t.pitch));
    }

    /** Forward. */
    private void roll() {
        t.press(keys.keyUp);
        t.tap(keys.keyShift);
    }

    /** One roll with nothing over it, and one under the high sweep of a knight. */
    private Scene under() {
        int[] since = new int[1];
        Scene scene = scene("under", true, Items.IRON_SWORD).at(-9, () -> fromTheRight(4.2, 1.2))
                .at(-1, () -> CombatAttachments.data(t.player()).feet.fought(AnimClock.ticks())) // Out of a fight the key only crouches.
                .at(0, this::roll).at(2, () -> t.release(keys.keyUp)).shots(t, 1, 3, 5, 7);
        int at = 40;
        scene.at(at, () -> {
            clear();
            since[0] = 0;
            on(p -> p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0));
            put(new ArenaDefenceScenes.Doll(level()), 2, 0);
        }).at(at + 8, () -> on(p -> Strikes.of(foes.getFirst()).start(Attack.of(KnightBlows.chain(RivalConfig.knight(), 3).blows().get(1)), p)))
                .during(at + 9, at + 50, () -> {
                    if (since[0] == 0) {
                        LivingEntity by = (LivingEntity) t.mc.level.getEntity(foes.getFirst().getId());
                        FoeMove move = FoeMove.of(by);
                        // Low from the tick after it is asked for, and for four.
                        if (move != null && move.windup() - move.elapsed(by, 0) - 1 <= 2) {
                            since[0] = 1;
                            roll();
                            t.shot("sweep-0");
                        }
                        return;
                    }
                    if (since[0] == 2) {
                        t.release(keys.keyUp);
                    }
                    if (since[0] <= 8) {
                        t.shot("sweep-" + since[0]);
                    }
                    since[0]++;
                });
        return ends(scene.at(100, () -> tells("only the roll that a blow went over has served", "TUMBLE- 0", "TUMBLE+ 1")), 101);
    }

    /** One breath in the face of two who fight, one in that of a cow and one on the air. */
    private Scene breath() {
        return ends(scene("breath", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(100, 8, 5);
            on(p -> {
                Gifts.lend(p, List.of(Gift.BREATH));
                MurkWorld.reset(p.server);
                MurkAttachments.breath(p).set(6000);
                p.syncData(MurkAttachments.BREATH);
            });
            common(2);
            common(2.6);
        }).at(0, () -> t.tap(ClientBreath.KEY)).at(30, this::clear).at(34, () -> t.tap(ClientBreath.KEY)).shots(t, 2, 6, 36)
                .at(69, () -> tells("each breath once", "BLOW+ 2", "BLOW- 0")), 70);
    }

    /** A fall that ends in a roll, and one with the wings open. */
    private Scene falls() {
        return ends(scene("falls", true, Items.IRON_SWORD).at(-9, () -> t.orbit(90, 6, 6)).at(-1, () -> up(9)).at(0, () -> t.press(keys.keyUp))
                .during(3, 40, () -> {
                    if (!pressed && !t.player().onGround() && ArenaAirScenes.fallsIn(t.player(), t.y) == 2) {
                        pressed = true;
                        t.tap(keys.keyShift);
                    }
                }).at(24, () -> t.release(keys.keyUp)).at(58, () -> up(9)).at(64, () -> t.press(keys.keyJump)).at(110, () -> t.release(keys.keyJump))
                .shots(t, 14, 17, 19, 21, 24, 74, 80, 90).at(149, () -> tells("a roll out of a fall and a glide", "LAND+ 0", "GLIDE- 0")), 150);
    }

    private Scene plunge() {
        return ends(scene("plunge", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(90, 12, 6);
            t.pitch = 80;
            five(0);
        }).at(-2, () -> up(9)).at(4, click()).shots(t, 6, 8, 10, 11, 12, 13, 14, 18).at(39, () -> tells("a plunge over five", "PLUNGE+ 5")), 40);
    }

    // Spells.

    private void fresh() {
        on(p -> {
            p.setData(SorceryAttachments.STATE, SorceryState.full(ServerConfig.sorcery()));
            p.syncData(SorceryAttachments.STATE);
        });
    }

    /** A bolt that hits, one that does not, a repulsion among five and a sphere through three. */
    private Scene spells() {
        return ends(scene("spells", true, Items.IRON_SWORD).at(-9, () -> {
            t.film(new Vec3(t.x - 5, t.y + 2, t.z + 2.5), new Vec3(t.x, t.y + 1, t.z + 2.5));
            t.pitch = 2;
            post(5, 0);
        }).at(0, () -> t.press(SorceryKeys.BOLT)).at(16, () -> t.release(SorceryKeys.BOLT)).at(40, this::clear).at(41, this::fresh)
                .at(44, () -> t.pitch = 60).at(45, () -> t.press(SorceryKeys.BOLT)).at(61, () -> t.release(SorceryKeys.BOLT))
                .at(90, () -> t.pitch = 2).at(90, () -> t.orbit(50, 25, 7)).at(90, () -> five(0)).at(91, this::fresh).at(95, () -> t.tap(SorceryKeys.REPULSION)).at(120, this::clear).at(121, () -> {
                    t.film(new Vec3(t.x - 6.4, t.y + 2.4, t.z + 5), new Vec3(t.x, t.y + 1, t.z + 5));
                    post(4, 0);
                    post(7, 0.3);
                    post(10, -0.3);
                }).at(122, this::fresh).at(125, () -> t.press(SorceryKeys.CONVERGENCE)).at(170, () -> t.release(SorceryKeys.CONVERGENCE))
                .shots(t, 14, 18, 22, 63, 66, 96, 98, 102, 165, 172, 176, 180).at(249, () -> tells("four spells",
                        "BOLT+ 1", "BOLT- 0", "REPULSION+ 5", "CONVERGENCE+ 3")), 250);
    }

    private Arrow shoot() {
        return t.server(p -> {
            Arrow arrow = new Arrow(EntityType.ARROW, p.serverLevel());
            arrow.setOwner(foes.getFirst());
            arrow.setPos(t.x, t.y + 1.3, t.z + 7);
            arrow.setDeltaMovement(0, 0, -1.6);
            p.serverLevel().addFreshEntity(arrow);
            return arrow;
        });
    }

    /** Each with two things to stop: it is the same shield. And one that stops nothing. */
    private Scene shields() {
        return ends(scene("shields", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(70, 12, 5);
            post(9, 0);
        }).at(0, () -> t.tap(SorceryKeys.AEGIS)).at(3, this::shoot).at(6, this::shoot).at(60, this::fresh).at(63, () -> t.tap(SorceryKeys.AEGIS))
                .at(150, this::fresh).at(153, () -> t.press(SorceryKeys.FARNESS)).at(158, this::shoot).at(162, this::shoot).at(190, () -> t.release(SorceryKeys.FARNESS))
                .shots(t, 5, 7, 9, 12, 66, 160, 166, 180, 194).at(219, () -> {
                    tells("two that stopped something and one that did not", "AEGIS+ 1", "AEGIS- 0", "FARNESS+ 1");
                    float health = t.server(ServerPlayer::getHealth);
                    t.check("nothing has hurt", health == 20, health);
                }), 220);
    }

    private Scene edge() {
        return ends(scene("edge", true, Items.IRON_SWORD).at(-9, () -> {
            t.orbit(100, 8, 5);
            five(0);
        }).at(0, () -> t.tap(SorceryKeys.ARCANE_EDGE)).at(20, click()).at(34, click()).shots(t, 4, 10, 23, 25, 37).at(59, () -> {
            List<String> kinds = of("Dev").stream().map(one -> one.act.kind() + (one.act.useful() ? "+" : "-")).sorted().toList();
            t.check("the light once and each strike once", kinds.equals(List.of("CHAIN+", "CHAIN+", "EDGE+")), kinds);
        }), 60);
    }

    // The twin blades.

    private Scene twinForms(boolean core) {
        Scene scene = scene("forms" + (core ? "" : "-old"), core, GearItems.VESPERITE_DAGGERS.get()).at(-9, () -> {
            t.knowOnly(TwinBladesScenes.ALL);
            t.orbit(130, 12, 5);
            post(2.2, 0);
        }).at(0, () -> t.press(keys.keyUse)).at(4, click()).at(20, () -> t.release(keys.keyUse)).at(40, () -> on(p -> {
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            p.setData(CombatAttachments.STREAK, CombatAttachments.data(p).streak.hits());
        })).at(42, () -> t.press(keys.keyUse)).at(46, click()).at(84, () -> t.release(keys.keyUse)).at(110, () -> t.press(keys.keyUse)).at(112, () -> on(p -> {
            p.invulnerableTime = 0;
            foes.getFirst().doHurtTarget(p);
        })).at(117, () -> {
            t.holdLook = false; // The counter turns to the enemy by itself.
            t.tap(keys.keyAttack);
        }).at(136, () -> t.release(keys.keyUse)).shots(t, 7, 10, 14, 50, 56, 64, 74, 113, 119, 122, 126);
        return ends(scene.at(169, () -> {
            // The presses of the guard were for them, and are not told.
            tells("each form once, with all its cuts", "STEEL_CROSS+ 1", "EDGE_STORM+ 1", core ? "JUST_PARRY+ 1" : "PARRY+ 1", "COUNTER_EDGE+ 1");
        }), 170);
    }

    private Scene wind() {
        return ends(scene("wind", true, GearItems.VESPERITE_DAGGERS.get()).at(-9, () -> {
            t.knowOnly(Ability.DOUBLE_EDGE, Ability.WIND_BLADE);
            t.pitch = 0;
            t.film(new Vec3(t.x - 5.4, t.y + 2, t.z + 4), new Vec3(t.x, t.y + 1, t.z + 4));
            post(6, 0);
            post(8, 0.3);
        }).at(0, () -> t.press(keys.keyUse)).at(4, click()).at(30, () -> t.release(keys.keyUse)).shots(t, 6, 9, 11, 13, 15, 20).at(49, () -> tells("one that flies through two", "WIND_BLADE+ 2")), 50);
    }

    // Around them.

    private Scene off() {
        return scene("off", true, Items.IRON_SWORD).at(-9, () -> ArenaSettings.saga(false)).at(-9, () -> five(0)).at(0, click())
                .at(20, () -> t.press(SorceryKeys.BOLT)).at(36, () -> t.release(SorceryKeys.BOLT)).at(50, () -> t.press(keys.keyUp))
                .at(51, () -> t.tap(MobilityKeys.DASH)).at(54, () -> t.release(keys.keyUp)).shots(t, 4, 38).at(79, () -> {
                    t.check("without the saga nothing is told", told.isEmpty(), told);
                    boolean kept = t.server(p -> p.hasData(Acts.LOG));
                    t.check("nor kept", !kept && t.server(Acts::favourite).isEmpty(), kept);
                }).at(80, () -> ArenaSettings.newCore(false));
    }

    private Scene death() {
        return ends(scene("death", true, Items.IRON_SWORD).at(-9, () -> post(2, 0)).at(0, click()).at(20, () -> on(p -> {
            p.serverLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, p.server);
            p.kill();
        })).at(30, () -> t.player().respawn()).at(45, () -> {
            t.mc.setScreen(null);
            Optional<Act.Kind> best = t.server(Acts::favourite);
            t.check("what served them best is still so after a death", best.equals(Optional.of(Act.Kind.CHAIN)), best);
            on(p -> p.serverLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, p.server));
        }), 46);
    }

    // From far away.

    /** @param trip ticks there and back */
    private Scene far(int trip) {
        int before = 1 + Math.max(0, trip - DelayMeter.AT_MOST);
        Scene scene = new Scene("pair-act-" + trip).at(-10, () -> {
            ArenaSettings.newCore(true);
            ArenaSettings.saga(true);
            t.other().play(o -> {
                ArenaSettings.newCore(true);
                ArenaSettings.saga(true);
            });
            t.other().server(p -> {
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            foes.clear();
            t.delay(trip / 2, trip - trip / 2);
            // A dash back ends five blocks behind and one ahead, five in front.
            t.film(new Vec3(t.x + Other.LEFT + 6.5, t.y + 2.4, t.z - 0.5), new Vec3(t.x + Other.LEFT, t.y + 0.9, t.z + 0.3));
        });
        int at = MEASURED;
        part(scene, at, trip, "a sweep of five", () -> five(Other.LEFT), () -> t.other().play(o -> o.tap(o.mc.options.keyAttack)), "CHAIN+ 5");
        at += 70;
        part(scene, at, trip, "a perfect parry and the critical after it", () -> put(new Duellist(level()), 2.2, Other.LEFT),
                () -> reflex(Reflex.Move.GUARD, before, 1), "JUST_PARRY+ 1", "CRITICAL+ 1");
        at += 70;
        part(scene, at, trip, "a perfect step", () -> put(new Duellist(level()), 2.2, Other.LEFT),
                () -> reflex(Reflex.Move.DASH, before + 1, -1), "JUST_STEP+ 1");
        at += 70;
        part(scene, at, trip, "a dash and its strike", () -> post(5, Other.LEFT), () -> t.other().play(o -> {
            o.press(o.mc.options.keyUp);
            o.tap(MobilityKeys.DASH);
        }), "STEP- 0", "DASH+ 1");
        scene.at(at + 10, () -> t.other().play(o -> o.tap(o.mc.options.keyAttack))).at(at + 14, () -> t.other().play(o -> o.release(o.mc.options.keyUp)));
        at += 70;
        part(scene, at, trip, "a bolt", () -> {
            t.other().server(p -> {
                Playtest.teachUsual(p);
                return null;
            });
            post(5, Other.LEFT);
        }, () -> t.other().play(o -> o.press(SorceryKeys.BOLT)), "BOLT+ 1");
        scene.at(at + 26, () -> t.other().play(o -> o.release(SorceryKeys.BOLT)));
        at += 70;
        return scene.at(at, () -> {
            t.other().play(o -> ArenaSettings.standard());
            ArenaSettings.saga(false);
            ArenaSettings.newCore(false);
        });
    }

    private void reflex(Reflex.Move move, int early, int click) {
        int id = foes.getFirst().getId();
        t.other().play(o -> Reflex.to(id, move, early, click));
        t.other().server(p -> {
            ((Duellist) foes.getFirst()).strike(p);
            return null;
        });
    }

    private void part(Scene scene, int at, int trip, String name, Runnable who, Runnable does, String... wanted) {
        scene.at(at, () -> {
            clear();
            t.other().server(p -> {
                forget(p);
                ProgressAttachments.of(p).state().setKnown(List.of()); // A steady pulse makes the parry longer.
                p.setHealth(20);
                p.invulnerableTime = 0;
                CombatAttachments.data(p).streak.lose();
                p.teleportTo(p.serverLevel(), t.x + Other.LEFT, t.y, t.z, 0, 0);
                return null;
            });
            told.clear();
            who.run();
        }).at(at + 8, does).at(at + 69, () -> {
            tellsOf("Second", name, wanted);
            t.check(name + ": nothing of whoever only watches", of("Dev").isEmpty(), of("Dev"));
        });
        scene.shots(t, at + 14, at + 18, at + 30, at + 34, at + 40, at + 44, at + 44 + trip / 2);
    }
}
