package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.DelayMeter;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.Open;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.client.ProgressKeys;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.QuickChoice;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryFacts;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.lwjgl.glfw.GLFW;

/**
 * The rules of the sword with the new core: the sequences of the design, the answer after a parry, the low cut of each
 * weapon, the step of the chain, what Convergence does to whoever is open, and the spells of the two quick keys.
 */
final class SwordScenes {
    /** Ticks that the two sides of a strike, or the design and the game, may be apart. */
    private static final int AGREE = 2;
    private static final int WINDUP = 20;
    private static final int APART = 50;
    /** Ticks for the measure of the delay to be that of this connection. */
    private static final int MEASURED = 190;
    private static final double AHEAD = 2.2;
    private static final float HEALTH = 500;
    private static final Blow CUT = Blow.of("zombie_swing", WINDUP, 12, 3.4).advance(0);

    private final Playtest t;
    private final Options keys;
    private final ProgressScenes forge;
    private final Diary mine = new Diary();
    private final Diary served = new Diary();
    private final List<Double> ways = new ArrayList<>();
    private long zero;
    private int tick;
    /** The last tick with a strike in progress, since the first key. */
    private long over;
    private Mob foe;
    private Vec3 from;
    private ArenaDefenceScenes.Doll knight;

    SwordScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        this.forge = new ProgressScenes(t);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClientTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onServerTick);
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(streakIn(), swing(), thunder(), answer(Who.WARDEN), answer(Who.HUSK), answer(Who.STUBBORN),
                answerPlain(), lowCut("heavy", GearItems.VESPERITE_GREATSWORD), lowCut("light", GearItems.VESPERITE_DAGGERS),
                step(), stepNever(), edge(), whiteBreak().tags("enemigos"), bareKnight().tags("enemigos"),
                quick().tags("poder"), quickSpanish().tags("poder"), quickOff().tags("poder")));
        all.add(answersFar(4).tags("pair", "red"));
        all.add(answersFar(8).tags("pair", "red"));
        all.add(answersThen().tags("pair", "red"));
        return Scene.tagged("core", "c1", all);
    }

    // What is written down in each tick.

    private boolean ours() {
        return t.playing("sword-");
    }

    private void onClientTick(ClientTickEvent.Post event) {
        if (t.player() == null || !ours()) {
            return;
        }
        long now = AnimClock.ticks();
        if (tick < 0) {
            zero = now + 1;
            mine.write(now, t.player(), now, false);
            return;
        }
        mine.write(now, t.player(), zero, true);
        ways.add(t.player().getZ());
        if (CombatAttachments.data(t.player()).combo.active()) {
            over = now - zero + 1;
        }
    }

    private void onServerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && ours()) {
            served.write(player.level().getGameTime(), player, 0, tick >= 0);
        }
    }

    // How the scenes are made.

    private Scene scene(String name, int last) {
        Scene scene = new Scene("sword-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            mine.clear();
            served.clear();
            ways.clear();
            over = -1;
            foe = null;
            knight = null;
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

    /** The button stays down for so long after its click. */
    private void holds(Scene scene, int at) {
        scene.at(at, () -> t.press(keys.keyAttack)).at(at + 12, () -> t.release(keys.keyAttack));
    }

    private void ahead(Mob mob, double left, double ahead, float health) {
        t.server(p -> {
            mob.setPersistenceRequired();
            mob.setSilent(true);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
            mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
            mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3);
            mob.setHealth(health);
            mob.moveTo(t.x + left, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return null;
        });
        foe = mob;
    }

    /** It does not move from there. */
    private Sparring post(double ahead) {
        Sparring post = new Sparring(level());
        post.setNoAi(true);
        ahead(post, 0, ahead, 1000);
        return post;
    }

    /** With no mind but with its weight, and as little health as whoever can be thrown. */
    private Husk common(double ahead) {
        Husk husk = new Husk(EntityType.HUSK, level());
        husk.goalSelector.removeAllGoals(g -> true);
        husk.targetSelector.removeAllGoals(g -> true);
        ahead(husk, 0, ahead, 40);
        return husk;
    }

    private Level level() {
        return t.server(ServerPlayer::serverLevel);
    }

    /** Each contact in the tick that the design says, give or take one, and as many in the server. */
    private void contacts(int total, String... wanted) {
        List<String> got = List.copyOf(mine.contacts);
        boolean same = got.size() == wanted.length;
        for (int i = 0; same && i < wanted.length; i++) {
            String[] one = got.get(i).split(" ");
            String[] other = wanted[i].split(" ");
            same = one[0].equals(other[0]) && Math.abs(Integer.parseInt(one[1]) - Integer.parseInt(other[1])) <= 1;
        }
        t.check("each strike of the sequence in its tick, give or take one", same, got + ", wanted " + List.of(wanted));
        t.check("and it is over in " + total, Math.abs(over - total) <= 1, over);
        List<Long> here = List.copyOf(mine.landings);
        List<Long> there = List.copyOf(served.landings);
        boolean agree = here.size() == there.size();
        for (int i = 0; agree && i < here.size(); i++) {
            agree = Math.abs(here.get(i) - there.get(i)) <= AGREE;
        }
        t.check("the server agrees", agree, here + " here and " + there + " there");
    }

    /** From the middle of the player, as the rules count it. */
    private double gap() {
        return foe.getBoundingBox().minZ - t.player().getZ();
    }

    // The sequences of the design, with its ticks.

    /** The first: in with a dash, up to the critical with the streak just full. */
    private Scene streakIn() {
        Scene scene = scene("streak-in", 60).at(-9, () -> t.orbit(100, 8, 5.5)).at(-9, () -> post(5)).at(-1, () -> t.press(keys.keyUp))
                .at(0, () -> t.tap(MobilityKeys.DASH)).at(2, click()).at(8, () -> t.release(keys.keyUp)).at(12, click()).at(19, click());
        holds(scene, 27);
        return scene.shots(t, 0, 3, 5, 7, 9, 13, 16, 18, 22, 25, 28, 32, 36, 40).at(59, () -> {
            contacts(46, "DASH 7", "CHAIN 16", "CHAIN 25", "CRITICAL 36");
            List<String> asked = t.server(p -> List.copyOf(((Sparring) foe).asked));
            t.check("and all of them reach", asked.size() == 4, asked);
        });
    }

    /** The second: a slide, the lift, two strikes in the air and the slam. */
    private Scene swing() {
        double[] far = new double[1];
        Scene scene = scene("swing", 60).at(-9, () -> t.orbit(100, 4, 7)).at(-9, () -> common(5.6)).at(-8, () -> t.press(keys.keyUp))
                .during(-7, 0, () -> t.player().setSprinting(true)).at(0, () -> t.tap(keys.keyShift)).at(2, () -> t.release(keys.keyUp)).at(2, click())
                .at(10, click()).at(12, () -> t.press(keys.keyJump)).at(17, click()).at(18, () -> t.release(keys.keyJump)).at(23, click())
                .during(1, 40, () -> far[0] = Math.max(far[0], foe.position().subtract(t.player().position()).horizontalDistance()));
        holds(scene, 30);
        return scene.shots(t, 1, 3, 5, 8, 11, 13, 15, 18, 21, 24, 27, 30, 33, 35, 38, 42).at(59, () -> {
            contacts(43, "SLIDE 5", "LAUNCH 15", "AIR 21", "AIR 27", "SLAM 35");
            t.check("whoever it is never gets further than 3 blocks", far[0] <= 3, far[0]);
            t.check("and the five have hurt", 40 - foe.getHealth() > 20 || foe.isDeadOrDying(), foe.getHealth());
        });
    }

    /** The fifth: a bolt that leaves with the edge of the strike of a dash. */
    private Scene thunder() {
        return scene("thunder", 60).at(-9, () -> t.orbit(100, 8, 5.5)).at(-9, () -> post(5)).at(0, () -> t.press(SorceryKeys.QUICK_1))
                .at(16, () -> t.press(keys.keyUp)).at(17, () -> t.tap(MobilityKeys.DASH)).at(20, click()).at(22, () -> t.release(SorceryKeys.QUICK_1))
                .at(25, () -> t.release(keys.keyUp)).at(28, click()).at(36, click())
                .shots(t, 8, 16, 18, 20, 22, 23, 24, 25, 26, 28, 31, 33, 37, 42).at(59, () -> {
                    contacts(49, "DASH 24", "CHAIN 33", "CHAIN 42");
                    Sparring post = (Sparring) foe;
                    List<String> asked = t.server(p -> List.copyOf(post.asked));
                    List<Long> when = t.server(p -> List.copyOf(post.when));
                    int bolt = first(asked, "BOLT");
                    int edge = first(asked, "DASH_HIT");
                    t.check("the bolt and the edge in one contact", bolt >= 0 && edge >= 0 && Math.abs(when.get(bolt) - when.get(edge)) <= 1,
                            asked + " " + when);
                });
    }

    private static int first(List<String> asked, String what) {
        for (int i = 0; i < asked.size(); i++) {
            if (asked.get(i).contains(what)) {
                return i;
            }
        }
        return -1;
    }

    // The answer.

    /** Whoever strikes the player: with nothing that staggers it, as anybody, and one that shrugs a parry off. */
    private enum Who {
        WARDEN, HUSK, STUBBORN;

        Mob of(Level level) {
            return switch (this) {
                case WARDEN -> new Giant(level);
                case HUSK -> new Duellist(level, false);
                case STUBBORN -> new Duellist(level, true);
            };
        }

        String seen() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** In its own tick, as any other. */
    private static final List<Runnable> ORDERS = Collections.synchronizedList(new ArrayList<>());

    private static void obey(LivingEntity who) {
        if (!who.level().isClientSide) {
            List<Runnable> orders = List.copyOf(ORDERS);
            ORDERS.clear();
            orders.forEach(Runnable::run);
        }
    }

    /** Nothing staggers one of these: their tag says so. */
    private static final class Giant extends Warden {
        Giant(Level level) {
            super(EntityType.WARDEN, level);
        }

        @Override
        protected void customServerAiStep() {
        }

        @Override
        public void tick() {
            super.tick();
            obey(this);
        }
    }

    private static final class Duellist extends Sparring implements MakesBlows {
        private final boolean stubborn;

        Duellist(Level level, boolean stubborn) {
            super(level);
            this.stubborn = stubborn;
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
            obey(this);
        }
    }

    private void strikes(ServerPlayer at) {
        ORDERS.add(() -> Strikes.of(foe).start(Attack.of(CUT), at));
    }

    /** The button, its blow on the guard and a click right behind. */
    private Scene answer(Who who) {
        Scene scene = scene("answer-" + who.seen(), 70).at(-9, () -> {
            if (who == Who.WARDEN) { // It is big, and leans over the player.
                t.orbit(90, 8, 7);
            } else {
                t.orbit(120, 8, 4.6);
            }
            ahead(who.of(level()), 0, AHEAD, HEALTH);
        }).at(0, () -> {
            Strokes.here();
            Reflex.to(foe.getId(), Reflex.Move.GUARD, 1, 1);
            t.server(p -> {
                Strokes.there(p);
                strikes(p);
                return null;
            });
        });
        boolean[] seen = new boolean[1];
        int[] shot = new int[1];
        return scene.during(18, 34, () -> {
            seen[0] |= CombatAttachments.data(t.player()).guard.stance();
            if (shot[0]++ % 2 == 0) {
                t.shot("t" + tick);
            }
        }).at(69, () -> {
            String here = Strokes.ofHere();
            String there = t.server(Strokes::ofThere);
            String wanted = who == Who.HUSK ? "CRITICAL, CRITICAL lands in 6" : "ANSWER, ANSWER lands in 2";
            t.check("the guard was up", seen[0] && t.server(ServerPlayer::getHealth) == 20, t.server(ServerPlayer::getHealth));
            t.check(who == Who.HUSK ? "whoever it opens takes a critical" : "whoever it does not open takes the answer", here.endsWith(wanted), here);
            t.check("the same in the server, and only that", there.equals(wanted), there);
            t.check("and it hurts", foe.getHealth() < HEALTH, HEALTH - foe.getHealth());
            t.check("one parry gives one of them", here.split("ANSWER,").length <= 2, here);
        });
    }

    /** With a blow that nobody warns of, the server has to tell; and 12 ticks later there is no answer any more. */
    private Scene answerPlain() {
        List<String> got = new ArrayList<>();
        Scene scene = scene("answer-plain", 130).at(-9, () -> {
            t.orbit(120, 8, 4.6);
            ahead(Who.WARDEN.of(level()), 0, AHEAD, HEALTH);
        });
        int[] waits = {5, 11, 16};
        for (int i = 0; i < waits.length; i++) {
            int at = i * 42;
            scene.at(at, () -> t.press(keys.keyUse)).at(at + 1, () -> {
                Strokes.here();
                t.server(p -> {
                    p.invulnerableTime = 0;
                    return foe.doHurtTarget(p);
                });
            }).at(at + 4, () -> t.release(keys.keyUse)).at(at + 1 + waits[i], click()).at(at + 40, () -> got.add(Strokes.ofHere()));
        }
        return scene.at(129, () -> {
            t.check("five ticks later, the answer", got.get(0).startsWith("ANSWER"), got);
            t.check("and eleven", got.get(1).startsWith("ANSWER"), got);
            t.check("but not sixteen", got.get(2).startsWith("CHAIN"), got);
        });
    }

    /** The same from far away: the click goes out before anybody has said that there was a parry. */
    private Scene answersFar(int trip) {
        int[] clicks = {0, 1, 4, 9};
        int early = 1 + Math.max(0, trip - DelayMeter.AT_MOST); // Nobody waits for longer than that: they have to answer earlier.
        Scene scene = new Scene("pair-answer-" + trip).at(-10, () -> {
            ArenaSettings.newCore(true);
            t.other().play(o -> ArenaSettings.newCore(true));
            t.other().server(p -> {
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            t.delay(trip / 2, trip - trip / 2);
            t.film(new Vec3(t.x + Other.LEFT + 5, t.y + 1.8, t.z + 1), new Vec3(t.x + Other.LEFT, t.y + 0.9, t.z + 1));
        });
        int at = MEASURED;
        for (Who who : Who.values()) {
            for (int click : clicks) {
                String name = who.seen() + ", a click " + click + " ticks after it";
                int begins = at;
                scene.at(at, () -> {
                    fresh();
                    ahead(who.of(level()), Other.LEFT, AHEAD, HEALTH);
                }).at(at + 8, () -> {
                    int id = foe.getId();
                    t.other().play(o -> {
                        Strokes.here();
                        Reflex.to(id, Reflex.Move.GUARD, early, click);
                    });
                    t.other().server(p -> {
                        Strokes.there(p);
                        strikes(p);
                        return null;
                    });
                });
                if (click == 1) {
                    // Whatever they do is seen here a whole trip after the blow landed.
                    scene.shots(t, begins + 8 + WINDUP + 2, begins + 8 + WINDUP + 6, begins + 8 + WINDUP + 10, begins + 8 + WINDUP + trip + 9);
                    scene.at(begins + 8 + WINDUP + 3, () -> t.other().shot(who.seen() + "a")).at(begins + 8 + WINDUP + 6, () -> t.other().shot(who.seen() + "b"))
                            .at(begins + 8 + WINDUP + 9, () -> t.other().shot(who.seen() + "c"))
                            .at(begins + 8 + WINDUP + 13, () -> t.other().shot(who.seen() + "d"));
                }
                scene.at(at + APART + 2 * trip - 1, () -> {
                    String here = t.other().ask(o -> Strokes.ofHere());
                    String there = t.other().server(Strokes::ofThere);
                    String wanted = who == Who.HUSK ? "CRITICAL" : "ANSWER";
                    // The server says no a whole trip later: from afar the critical has been seen to land by then.
                    boolean tooLate = trip > 6 && click < trip;
                    t.check(name + ": what they see", who == Who.STUBBORN ? here.contains(tooLate ? "CRITICAL lands" : "ANSWER lands")
                            && !here.contains(tooLate ? "ANSWER" : "CRITICAL lands")
                            : here.startsWith(wanted + ", " + wanted + " lands") && here.split(",").length == 2, here);
                    t.check(name + ": what the server does", there.startsWith(wanted + ", " + wanted + " lands") && there.split(",").length == 2, there);
                    float took = HEALTH - foe.getHealth();
                    t.check(name + ": hurt once", took > 0, took);
                    float health = t.other().server(ServerPlayer::getHealth);
                    t.check(name + ": and unhurt", health == 20, health);
                    double stamina = t.other().ask(o -> (double) o.staminaShown());
                    double paid = t.other().server(p -> (double) Stamina.state(p).amount());
                    t.check(name + ": both agree on the stamina left", Math.abs(stamina - paid) < 1, stamina + " and " + paid);
                });
                at += APART + 2 * trip;
            }
        }
        return scene.at(at, () -> ArenaSettings.newCore(false));
    }

    /**
     * @param first the first player does it, whose blow waits only because the second one, next to them, is far away
     * @param again they have parried this one before and let what it gave go
     * @param next  what they do right after the click, or null
     */
    private record Then(boolean first, Who who, boolean again, Reflex.Move next, int after) {
        @Override
        public String toString() {
            return (first ? "the first, " : "the second, ") + who.seen() + (again ? ", another parry of the same one"
                    : ", " + (next == Reflex.Move.DASH ? "a dash " : "the guard ") + after + " after the click");
        }
    }

    /** The click is there before the blow is over in the server: it waits, and what they do next does not. */
    private Scene answersThen() {
        List<Then> cases = List.of(new Then(true, Who.WARDEN, false, Reflex.Move.DASH, 1), new Then(true, Who.WARDEN, false, Reflex.Move.GUARD, 1),
                new Then(true, Who.WARDEN, false, Reflex.Move.DASH, 3), new Then(true, Who.HUSK, false, Reflex.Move.DASH, 2),
                new Then(true, Who.WARDEN, true, null, 0), new Then(true, Who.HUSK, true, null, 0),
                new Then(false, Who.WARDEN, true, null, 0), new Then(false, Who.HUSK, true, null, 0));
        Scene scene = new Scene("pair-answer-then").at(-10, () -> {
            ArenaSettings.newCore(true);
            t.other().play(o -> ArenaSettings.newCore(true));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.other().server(p -> {
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            t.delay(2, 2);
            t.film(new Vec3(t.x - 6, t.y + 2.2, t.z - 0.5), new Vec3(t.x + 1, t.y + 0.9, t.z - 0.5)); // A dash back ends five blocks behind.
        });
        int at = MEASURED;
        for (Then one : cases) {
            int begins = one.again() ? at + 65 : at;
            int lands = begins + 8 + WINDUP;
            int[] guarded = new int[1];
            int[] safe = new int[1];
            scene.at(at, () -> {
                fresh();
                ahead(one.who().of(level()), one.first() ? 0 : Other.LEFT, AHEAD, HEALTH);
            });
            if (one.again()) {
                scene.at(at + 8, () -> parries(one, false));
            }
            scene.at(begins + 8, () -> {
                guarded[0] = 0;
                safe[0] = 0;
                parries(one, true);
            }).during(lands + 3, lands + 14, () -> t.server(p -> {
                ServerPlayer who = one.first() ? p : p.server.getPlayerList().getPlayerByName(Pair.NAME);
                guarded[0] += CombatAttachments.data(who).guard.stance() ? 1 : 0;
                safe[0] += MobilityAttachments.state(who).invulnerableAt(p.level().getGameTime()) ? 1 : 0;
                return null;
            })).shots(t, lands + 1, lands + 3, lands + 6, lands + 9).at(begins + APART + 8, () -> {
                String there = one.first() ? t.server(Strokes::ofThere) : t.other().server(Strokes::ofThere);
                String here = one.first() ? Strokes.ofHere() : t.other().ask(o -> Strokes.ofHere());
                float took = HEALTH - foe.getHealth();
                float health = one.first() ? t.server(ServerPlayer::getHealth) : t.other().server(ServerPlayer::getHealth);
                String wanted = one.who() == Who.HUSK ? "CRITICAL" : "ANSWER";
                boolean landed = one.next() == null || one.after() > 2 && one.who() == Who.WARDEN;
                t.check(one + ": unhurt", health == 20, health);
                t.check(one + (landed ? ": it hurts" : ": it was cut before its contact"), took > 0 == landed, took + ", " + there);
                if (one.next() == null) {
                    t.check(one + ": and gives what it should", there.startsWith(wanted + ", " + wanted + " lands") && here.startsWith(wanted + ", " + wanted + " lands"),
                            here + "; there " + there);
                } else if (one.next() == Reflex.Move.DASH) {
                    t.check(one + ": the dash protects as always", safe[0] >= 6 - one.after() + 1, safe[0] + " ticks, " + there);
                } else {
                    t.check(one + ": the guard stays up", guarded[0] >= 7, guarded[0] + " ticks, " + there);
                }
                double stamina = one.first() ? (double) t.staminaShown() : t.other().ask(o -> (double) o.staminaShown());
                double paid = one.first() ? t.server(p -> (double) Stamina.state(p).amount())
                        : t.other().server(p -> (double) Stamina.state(p).amount());
                t.check(one + ": both agree on the stamina left", Math.abs(stamina - paid) < 1, stamina + " and " + paid);
            });
            at = begins + APART + 10;
        }
        return scene.at(at, () -> ArenaSettings.newCore(false));
    }

    private void parries(Then one, boolean clicks) {
        int id = foe.getId();
        int click = clicks ? 0 : -1;
        Reflex.Move next = clicks ? one.next() : null;
        int after = one.after();
        if (one.first()) {
            Strokes.here();
            Reflex.to(id, Reflex.Move.GUARD, 1, click);
            Reflex.then(next, after);
            t.server(p -> {
                Strokes.there(p);
                strikes(p);
                return null;
            });
            return;
        }
        t.other().play(o -> {
            Strokes.here();
            Reflex.to(id, Reflex.Move.GUARD, 1, click);
            Reflex.then(next, after);
        });
        t.other().server(p -> {
            Strokes.there(p);
            strikes(p);
            return null;
        });
    }

    private void fresh() {
        if (foe != null) {
            t.server(p -> {
                foe.discard();
                return null;
            });
        }
        t.server(p -> fresh(p, 0));
        t.other().server(p -> fresh(p, Other.LEFT));
    }

    private Void fresh(ServerPlayer p, double left) {
        ProgressAttachments.of(p).state().setKnown(List.of()); // A steady pulse makes the parry longer.
        p.setHealth(20);
        p.invulnerableTime = 0;
        CombatAttachments.data(p).streak.lose();
        p.teleportTo(p.serverLevel(), t.x + left, t.y, t.z, 0, 0);
        return null;
    }

    // The low cut.

    /** The heavy one sweeps in 4 and knocks down; the light one cuts twice and leaves its foe slow. */
    private Scene lowCut(String name, Supplier<? extends Item> weapon) {
        boolean light = name.equals("light");
        int[] held = new int[2];
        double[] high = new double[1];
        float[] health = new float[60];
        return scene("low-" + name, 60).at(-9, () -> {
            t.give(0, new ItemStack(weapon.get()));
            t.orbit(100, 6, 5);
            common(5.4);
        }).at(-8, () -> t.press(keys.keyUp)).during(-7, 0, () -> t.player().setSprinting(true)).at(0, () -> t.tap(keys.keyShift))
                .at(2, () -> t.release(keys.keyUp)).at(3, click()).during(0, 58, () -> {
                    health[tick] = foe.getHealth();
                    held[0] += Stagger.active(foe) ? 1 : 0;
                    high[0] = Math.max(high[0], foe.getY() - t.y);
                    held[1] += foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) ? 1 : 0;
                }).shots(t, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 17).at(59, () -> {
                    int lands = light ? 5 : 7;
                    t.check("a click in tick 3 of a slide lands in " + lands, mine.contacts.equals(List.of("SLIDE " + lands)), mine.contacts);
                    List<Float> hurts = new ArrayList<>();
                    for (int i = 1; i < 59; i++) {
                        if (health[i] < health[i - 1]) {
                            hurts.add(health[i - 1] - health[i]);
                        }
                    }
                    t.check(light ? "two cuts" : "one cut", hurts.size() == (light ? 2 : 1), hurts);
                    if (light) {
                        t.check("the same each, and slow for two seconds", Math.abs(hurts.get(0) - hurts.get(1)) < 0.1 && Math.abs(held[1] - 40) <= 2, held[1]);
                        t.check("but on their feet", held[0] == 0, held[0]);
                    } else {
                        t.check("and on the floor for one", Math.abs(held[0] - 20) <= 2, held[0]);
                        t.check("not thrown into the air", high[0] < 1.2, high[0]);
                    }
                });
    }

    // The step of the chain.

    /** Walking towards somebody out of reach by little: each strike carries the player there, and stops before them. */
    private Scene step() {
        double[] alone = new double[1];
        double[] nearest = {9};
        return scene("step", 150).at(-9, () -> t.orbit(90, 6, 6)).at(0, () -> from = t.player().position()).at(0, () -> t.press(keys.keyUp)).at(4, click())
                .at(10, () -> t.release(keys.keyUp)).at(24, () -> {
                    alone[0] = ways.get(9) - ways.get(3);
                    t.server(p -> {
                        p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                        return null;
                    });
                    post(4.6);
                }).at(40, () -> {
                    nearest[0] = 9;
                    t.press(keys.keyUp);
                }).at(44, click()).at(51, () -> t.release(keys.keyUp))
                .shots(t, 43, 45, 47, 49, 52).at(80, () -> {
                    t.server(p -> {
                        foe.discard();
                        p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                        return null;
                    });
                    post(2.3);
                }).at(90, () -> t.press(keys.keyUp)).at(90, click()).at(93, () -> t.release(keys.keyUp)).during(90, 110, () -> nearest[0] = Math.min(nearest[0], gap()))
                .shots(t, 91, 93, 96).at(149, () -> {
                    double stepped = ways.get(49) - ways.get(43) - alone[0];
                    t.check("the first strike adds half a block to walking", stepped > 0.3 && stepped < 0.65, stepped + ", walking " + alone[0]);
                    double near = ways.get(100) - ways.get(89);
                    t.check("somebody almost in the face is not walked into", nearest[0] > 0.85 && near > 0.9, nearest[0] + " left, having gone " + near);
                    t.check("and they are reached", t.server(p -> ((Sparring) foe).asked.size()) == 1, mine.contacts);
                });
    }

    /** Not for whoever stands still, nor for whoever runs. */
    private Scene stepNever() {
        double[] run = new double[2];
        return scene("step-never", 110).at(-9, () -> post(3.2)).at(0, click()).at(7, click()).at(20, () -> {
            double moved = Math.abs(t.player().getZ() - t.z);
            t.check("without the key the feet stay", moved < 0.05, moved);
            t.server(p -> {
                foe.discard();
                p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                return null;
            });
        }).at(30, () -> t.press(keys.keyUp)).during(30, 44, () -> t.player().setSprinting(true)).at(40, () -> t.release(keys.keyUp)).at(39, () -> run[0] = t.player().getZ() - t.z)
                .at(60, () -> {
                    t.server(p -> {
                        p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                        return null;
                    });
                    post(5.4);
                }).at(70, () -> t.press(keys.keyUp)).during(70, 79, () -> t.player().setSprinting(true)).at(75, click()).at(79, () -> run[1] = t.player().getZ() - t.z)
                .at(80, () -> t.release(keys.keyUp)).at(109, () -> t.check("whoever runs goes no further than running", run[1] <= run[0] + 0.05, run[0] + " and " + run[1]));
    }

    /** A critical on somebody across a drop stays on this side. */
    private Scene edge() {
        return scene("edge", 50).at(-10, () -> t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 5, 1)).forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
            p.teleportTo(p.serverLevel(), t.x, t.y + 6, t.z, 0, 0);
            return null;
        })).at(-6, () -> {
            t.orbit(90, 8, 7);
            Sparring there = new Sparring(level());
            there.setNoAi(true);
            ahead(there, 0, 4.2, 200);
            t.server(p -> {
                there.setPos(t.x, t.y + 6, t.z + 4.2);
                return null;
            });
        }).at(0, () -> t.server(p -> {
            Open.set(foe, 60, false);
            return null;
        })).at(3, click()).shots(t, 2, 4, 6, 8, 10, 13, 16, 20).at(49, () -> {
            t.check("a critical", mine.contacts.toString().contains("CRITICAL"), mine.contacts);
            t.check("stays up there", t.player().getY() > t.y + 5.9, t.player().getY() - t.y);
        });
    }

    // Convergence.

    private void knight(double ahead) {
        t.server(p -> {
            knight = new ArenaDefenceScenes.Doll(p.serverLevel());
            return null;
        });
        ahead(knight, 0, ahead, 400);
    }

    private float posture() {
        return t.server(p -> ArenaDefenceScenes.postureOf(knight));
    }

    /** The sixth sequence without its end: a parry, and Convergence takes what is left of the posture. */
    private Scene whiteBreak() {
        double[] at = new double[2];
        float[] left = new float[2];
        return scene("white-break", 60).at(-9, () -> {
            t.knowOnly(Ability.values());
            t.orbit(110, 8, 5);
            knight(2.2);
        }).at(0, () -> t.press(keys.keyUse)).at(1, () -> t.server(p -> {
            p.invulnerableTime = 0;
            return knight.doHurtTarget(p);
        })).at(2, () -> {
            t.release(keys.keyUse);
            t.press(SorceryKeys.CONVERGENCE);
        }).at(5, () -> {
            left[0] = posture();
            at[0] = knight.getZ();
        }).at(22, () -> t.release(SorceryKeys.CONVERGENCE)).shots(t, 2, 10, 20, 22, 23, 24, 25, 27, 30, 36).at(40, () -> {
            left[1] = posture();
            at[1] = knight.getZ();
        }).at(59, () -> {
            t.check("a perfect parry leaves 58", Math.abs(left[0] - 58) < 1, left[0]);
            t.check("and Convergence takes them", left[1] < 1 || left[1] > 95, left[1]);
            t.check("it is broken, and as near as it was", t.server(p -> knight.hurtAt > 0) && Math.abs(at[1] - at[0]) < 0.3, at[1] - at[0]);
        });
    }

    /** Uncovered but on its feet: it wears as much, and it is pushed as always. */
    private Scene bareKnight() {
        float[] left = new float[2];
        double[] at = new double[2];
        return scene("bare-knight", 60).at(-9, () -> {
            t.knowOnly(Ability.values());
            t.film(new Vec3(t.x - 4.6, t.y + 1.7, t.z + 2), new Vec3(t.x, t.y + 1, t.z + 2)); // Both, and where it is pushed to.
            knight(3);
        }).at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(5, () -> {
            left[0] = posture();
            at[0] = knight.getZ();
        }).at(20, () -> t.release(SorceryKeys.CONVERGENCE)).shots(t, 10, 20, 22, 24, 27, 30).at(34, () -> {
            left[1] = posture();
            at[1] = knight.getZ();
        }).at(59, () -> {
            t.check("65 of posture", Math.abs(left[0] - left[1] - 65) < 1, left[0] + " to " + left[1]);
            t.check("and it is pushed", at[1] - at[0] > 0.3, at[1] - at[0]);
        });
    }

    // The two quick keys.

    private Scene choosing(String name) {
        return forge.atForge("sword-" + name).at(-11, () -> {
            ArenaSettings.newCore(true);
            ArenaSettings.saga(true);
            t.knowOnly(Ability.BOLT, Ability.REPULSION, SorceryFacts.ability(Spell.AEGIS));
        });
    }

    private String chosen() {
        String here = QuickChoice.of(t.player()).toString();
        String there = t.server(p -> QuickChoice.of(p).toString());
        return here.equals(there) ? here : here + " here and " + there + " there";
    }

    private Scene quick() {
        Ability aegis = SorceryFacts.ability(Spell.AEGIS);
        return choosing("quick").at(0, () -> {
            t.check("at first, the bolt and Repulsion", QuickChoice.of(t.player()).first() == Spell.BOLT
                    && QuickChoice.of(t.player()).second() == Spell.REPULSION, chosen());
            forge.click(Ability.FARNESS);
        }).at(2, forge::unclick).at(4, () -> forge.stroke(GLFW.GLFW_KEY_X)).at(8, () -> {
            t.check("one that they do not know goes on no key", QuickChoice.of(t.player()).first() == Spell.BOLT, chosen());
            forge.click(aegis);
        }).at(10, forge::unclick).shots(t, 14).at(16, () -> forge.stroke(GLFW.GLFW_KEY_C)).at(22, () -> {
            t.check("a press puts it there", QuickChoice.of(t.player()).second() == Spell.AEGIS
                    && t.server(p -> QuickChoice.of(p).second()) == Spell.AEGIS, chosen());
        }).shots(t, 24).at(26, () -> forge.stroke(GLFW.GLFW_KEY_X)).at(32, () -> {
            t.check("on the other key, the two change places", QuickChoice.of(t.player()).first() == Spell.AEGIS
                    && QuickChoice.of(t.player()).second() == Spell.BOLT, chosen());
        }).shots(t, 34).at(36, forge::close).at(44, () -> t.tap(SorceryKeys.QUICK_1)).at(48, () -> {
            t.check("and X raises the aegis", t.server(p -> SorceryAttachments.state(p).cooldown(Spell.AEGIS)) > 0, "");
            t.press(SorceryKeys.QUICK_2);
        }).shots(t, 49).at(54, () -> {
            t.check("while C charges the bolt", t.server(p -> SorceryAttachments.charge(p).spell()) == Spell.BOLT, "");
            t.release(SorceryKeys.QUICK_2);
        }).at(70, () -> t.tap(ProgressKeys.TREE)).at(74, () -> {
            forge.click(Ability.REPULSION);
            forge.unclick();
        }).at(76, () -> forge.stroke(GLFW.GLFW_KEY_X)).shots(t, 80).at(84, () -> {
            t.check("far from a forge nothing changes", QuickChoice.of(t.player()).first() == Spell.AEGIS, chosen());
            forge.close();
            ArenaSettings.saga(false);
            ArenaSettings.newCore(false);
        });
    }

    /** The longest words in the smallest window. */
    private Scene quickSpanish() {
        return choosing("quick-spanish").at(-10, () -> forge.language("es_es")).at(0, () -> t.mc.getWindow().setWindowed(640, 480)).at(6, () -> {
            forge.click(Ability.BOLT);
            forge.unclick();
        }).shots(t, 12).at(14, () -> {
            forge.click(SorceryFacts.ability(Spell.AEGIS));
            forge.unclick();
        }).shots(t, 20).at(22, () -> {
            forge.language("en_us");
            t.mc.getWindow().setWindowed(854, 480);
            forge.close();
            ArenaSettings.saga(false);
            ArenaSettings.newCore(false);
        }).at(28, () -> { });
    }

    /** Without the saga there is no choice, and the tree is the one of always. */
    private Scene quickOff() {
        return choosing("quick-off").at(-10, () -> ArenaSettings.saga(false)).at(0, () -> {
            forge.click(SorceryFacts.ability(Spell.AEGIS));
            forge.unclick();
        }).at(2, () -> forge.stroke(GLFW.GLFW_KEY_C)).shots(t, 6).at(10, () -> {
            t.check("the bolt and Repulsion", QuickChoice.of(t.player()).first() == Spell.BOLT && QuickChoice.of(t.player()).second() == Spell.REPULSION, chosen());
            forge.close();
            ArenaSettings.newCore(false);
        });
    }
}
