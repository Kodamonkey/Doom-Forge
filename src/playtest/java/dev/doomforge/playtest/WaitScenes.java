package dev.doomforge.playtest;

import dev.doomforge.bestiary.BestiaryEntities;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.DelayMeter;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.combat.server.ServerDelay;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.playtest.Reflex.Move;
import dev.doomforge.progress.ProgressAttachments;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Enemies' blows and a slow connection: they wait for what the second player did when they saw them land. The second
 * player answers in their own game, by what they see there ({@link Reflex}).
 */
final class WaitScenes {
    private static final int WINDUP = 20;
    private static final int APART = 50;
    /** Ticks for the last eight answers to be of this connection, and for the wait to have followed them. */
    private static final int MEASURED = 190;
    private static final double AHEAD = 2.2;
    private static final Blow CUT = Blow.of("zombie_swing", WINDUP, 12, 3.4).advance(0);

    private final Playtest t;
    private Striker foe;

    WaitScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        List<Scene> scenes = List.of(defends(-1), defends(0), defends(1), defends(2), defends(4), defends(5), beyond(), forTheOther(), string(),
                nothing(), reach(), theRealOnes(), off().tags("c0"));
        scenes.forEach(s -> s.tags("pair"));
        return Scene.tagged("red", "c1", scenes);
    }

    /** It stands still, strikes when it is told and remembers what came of it. */
    private static final class Striker extends Sparring {
        /** When each blow hurt, in ticks since it began. */
        final List<String> hits = new ArrayList<>();
        String parry = "";
        long began;
        /** What it does so many ticks after its first blow begins. */
        final Map<Integer, Runnable> later = new HashMap<>();
        private Runnable next;
        private ServerPlayer at;
        /** The tick, since it began, in which the server heard of the guard or the dash; -1 for never. */
        int heard;
        /** Ticks that its blow waited for whoever it was meant for. */
        int waited;

        Striker(Level level) {
            super(level);
        }

        @Override
        protected void registerGoals() {
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            boolean hurt = super.doHurtTarget(target);
            hits.add(target.getName().getString() + (hurt ? " hurt " : " safe ") + (level().getGameTime() - began));
            return hurt;
        }

        @Override
        public void onParried(ServerPlayer by) {
            super.onParried(by);
            parry = CombatAttachments.data(by).guard.lastParry().name().toLowerCase();
        }

        /** In its own tick, as any other: what begins between two of them is seen a tick too soon. */
        void strike(Attack attack, ServerPlayer at) {
            hits.clear();
            later.clear();
            parry = "";
            heard = -1;
            this.at = at;
            next = () -> {
                began = level().getGameTime();
                Strikes.of(this).start(attack, at);
            };
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) {
                return;
            }
            if (next != null) {
                next.run();
                next = null;
            } else {
                if (at != null && level().getGameTime() - began == WINDUP) {
                    waited = ServerDelay.ticks(at);
                }
                long dashed = at == null ? 0 : MobilityAttachments.state(at).lastDashStart();
                if (heard < 0 && dashed >= began) {
                    heard = (int) (dashed - began);
                } else if (heard < 0 && at != null && CombatAttachments.data(at).guard.held()) {
                    heard = (int) (level().getGameTime() - began) - 1; // Between that tick and this one.
                }
                later.getOrDefault((int) (level().getGameTime() - began), () -> { }).run();
            }
        }
    }

    // Helpers.

    /** @param trip ticks there and back */
    private Scene scene(String name, int trip) {
        return new Scene("pair-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            t.other().play(o -> ArenaSettings.newCore(true));
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.other().server(p -> {
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            t.delay(trip / 2, trip - trip / 2);
            // From the side, with the second player and whoever strikes them in the middle.
            t.film(new Vec3(t.x + Other.LEFT + 5, t.y + 1.8, t.z + 1), new Vec3(t.x + Other.LEFT, t.y + 0.9, t.z + 1));
        });
    }

    private Striker striker(double left, double ahead) {
        return t.server(p -> {
            Striker mob = new Striker(p.serverLevel());
            mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            mob.setHealth(200);
            mob.moveTo(t.x + left, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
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

    private int waits() {
        return t.other().server(ServerDelay::ticks);
    }

    private int trip() {
        return t.other().server(ServerDelay::trip);
    }

    /** What the blow has come to for one of the two, on the server. */
    private String cameTo(ServerPlayer p) {
        String how = p.getHealth() < 20 ? "hurt" : "unhurt";
        return !foe.parry.isEmpty() ? how + ", " + foe.parry
                : CombatAttachments.data(p).streak.hits() > 0 ? how + ", stepped" : how; // Nothing else has raised it.
    }

    // Measure 13 of the core: the same as with nobody far away.

    /** @param trip ticks there and back; -1 for the first player, who is where the server is */
    private Scene defends(int trip) {
        boolean first = trip < 0;
        Map<String, String> got = new TreeMap<>();
        Map<String, String> wanted = new TreeMap<>();
        Scene scene = scene("defends-" + (first ? "here" : trip), Math.max(0, trip));
        double x = first ? 0 : Other.LEFT;
        // A dash back ends five blocks behind.
        scene.at(-9, () -> t.film(new Vec3(t.x + x + (first ? -6 : 6), t.y + 1.8, t.z - 0.5), new Vec3(t.x + x, t.y + 0.9, t.z - 0.5)));
        int at = first ? 0 : MEASURED;
        List<Try> tries = List.of(new Try(Move.GUARD, 0, false), new Try(Move.GUARD, 1, false), new Try(Move.GUARD, 2, false),
                new Try(Move.GUARD, 4, false), new Try(Move.GUARD, 5, false), new Try(Move.GUARD, -1, false),
                new Try(Move.DASH, 2, false), new Try(Move.DASH, 3, false), new Try(Move.ROLL, 1, true), new Try(Move.ROLL, 1, false));
        for (Try one : tries) {
            answers(scene, at, first, one, got, wanted);
            at += APART;
        }
        return scene.at(at, () -> {
            if (!first) {
                t.check("the blows have waited for them", waits() == Math.min(trip() , DelayMeter.AT_MOST), waits() + ", measured " + trip());
            }
            wanted.forEach((what, how) -> t.check(what, how.equals(got.get(what)), got.get(what) + " (wanted " + how + ")"));
        }).at(at + 1, () -> { });
    }

    private record Try(Move move, int early, boolean high) {
        String picture() {
            return (high ? "high-" : "") + move.name().toLowerCase() + early;
        }

        /** @param late ticks that the server heard of it later than it should */
        String wanted(int late) {
            int before = early - late;
            return switch (move) {
                case GUARD -> before < 0 ? "hurt" : before <= 1 ? "unhurt, perfect" : before <= 4 ? "unhurt, normal" : "unhurt";
                case DASH -> before < 0 ? "hurt" : before <= 2 ? "unhurt, stepped" : "unhurt";
                case ROLL, ROLL_UNDER -> high ? "unhurt" : "hurt";
            };
        }

        @Override
        public String toString() {
            return (high ? "under a high one, " : "") + move.name().toLowerCase() + ", " + early + " before";
        }
    }

    private void answers(Scene scene, int at, boolean first, Try one, Map<String, String> got, Map<String, String> wanted) {
        double left = first ? 0 : Other.LEFT;
        scene.at(at, () -> {
            fresh();
            foe = striker(left, AHEAD);
        }).at(at + 8, () -> {
            int id = foe.getId();
            Move move = one.move();
            int early = one.early();
            if (first) {
                Reflex.to(id, move, early);
            } else {
                t.other().play(o -> Reflex.to(id, move, early));
            }
            Attack attack = Attack.of(one.high() ? CUT.shape(CUT.shape().above(1.2)) : CUT);
            t.server(p -> {
                foe.strike(attack, first ? p : second(p));
                return null;
            });
        }).at(at + 8 + WINDUP + 2, () -> t.shot(one.picture() + "a"))
                .at(at + 8 + WINDUP + 5, () -> t.shot(one.picture() + "b")).at(at + 42, () -> {
                    got.put(one.toString(), first ? t.server(this::cameTo) : t.other().server(this::cameTo));
                    // The two halves of the first player's game do not beat together: what they see and press may take a
                    // tick there too. For the second that is measured with the rest of the delay.
                    int late = one.move() == Move.ROLL ? 0
                            : one.early() + 1 - (WINDUP + t.server(p -> foe.waited - foe.heard));
                    // What their connection takes beyond the four ticks that a blow waits is theirs to answer for.
                    int beyond = first ? 0 : Math.max(0, trip() - DelayMeter.AT_MOST);
                    t.check(one + ": heard when it should, give or take a tick", late >= (first ? 0 : -1) && late <= 1 + beyond,
                            late + ", " + beyond + " beyond the wait");
                    // The second's presses say when they were made, so a late one counts for then, unless all is over.
                    wanted.put(one.toString(), one.wanted(first || late > one.early() ? late : Math.clamp(late, 0, beyond)));
                });
    }

    // What is around it.

    private static ServerPlayer second(ServerPlayer p) {
        return p.server.getPlayerList().getPlayerByName(Pair.NAME);
    }

    /** Both as new, and somebody to strike them. */
    private Runnable places(double left, double ahead) {
        return () -> {
            fresh();
            foe = striker(left, ahead);
        };
    }

    private Runnable strikes(Attack attack, boolean first) {
        return () -> t.server(p -> {
            foe.strike(attack, first ? p : second(p));
            return null;
        });
    }

    private Runnable reflex(Move move, int early) {
        return () -> {
            int id = foe.getId();
            t.other().play(o -> Reflex.to(id, move, early));
        };
    }

    private String both() {
        return t.server(p -> "first " + cameTo(p) + "; second " + cameTo(second(p)));
    }

    private List<String> hits() {
        return t.server(p -> List.copyOf(foe.hits));
    }

    private static String hurt(String who, int tick) {
        return who + " hurt " + tick;
    }

    /** Eight ticks there and back: they are waited for four and not one more, and have to answer earlier for the rest. */
    private Scene beyond() {
        int from = MEASURED;
        return scene("wait-beyond", 8).at(from, places(Other.LEFT, AHEAD)).at(from + 8, reflex(Move.GUARD, 1)).at(from + 8, strikes(Attack.of(CUT), false))
                .at(from + 42, () -> {
                    t.check("four ticks at most", waits() == DelayMeter.AT_MOST && trip() >= 8, waits() + ", measured " + trip());
                    t.check("as late as that", hits().equals(List.of(hurt("Second", WINDUP + 4))), hits());
                }).at(from + 50, places(Other.LEFT, AHEAD)).at(from + 58, reflex(Move.GUARD, 5)).at(from + 58, strikes(Attack.of(CUT), false))
                .shots(t, from + 58 + WINDUP + 5, from + 58 + WINDUP + 8).at(from + 92, () -> {
                    String how = t.other().server(this::cameTo);
                    t.check("whoever is further answers earlier", how.equals("unhurt, perfect"), how);
                }).at(from + 93, () -> { });
    }

    /** A sweep that reaches both. It is one blow: it comes to something once, for both in the same tick. */
    private Scene forTheOther() {
        Attack sweep = Attack.of(CUT.shape(BlowShape.around(3.4)).sweeps());
        Scene scene = scene("wait-for-the-other", 4).at(-9, () -> t.film(new Vec3(t.x + 1.5, t.y + 3.2, t.z - 4.5), new Vec3(t.x + 1.5, t.y + 0.9, t.z + 1)));
        String[] name = {"the second parries for both", "the first parries for both, though it waits", "nobody parries", "the first presses once they have seen it"};
        String[] want = {"first unhurt, perfect; second unhurt, perfect", "first unhurt, perfect; second unhurt, perfect", "first hurt; second hurt", "first hurt; second hurt"};
        for (int i = 0; i < name.length; i++) {
            int me = i;
            int at = MEASURED + i * APART;
            scene.at(at, places(1.5, 1.5)).at(at + 8, () -> {
                int id = foe.getId();
                if (me == 0) {
                    reflex(Move.GUARD, 1).run();
                } else if (me != 2) {
                    Reflex.to(id, Move.GUARD, me == 1 ? 1 : -2);
                }
                strikes(sweep, false).run();
            }).shots(t, at + 8 + WINDUP + 1, at + 8 + WINDUP + 5, at + 8 + WINDUP + 7).at(at + 42, () -> {
                t.check(name[me], both().equals(want[me]), both());
                if (me > 1) {
                    List<String> sorted = hits().stream().sorted().toList();
                    t.check("both in the same tick", sorted.equals(List.of(hurt("Dev", WINDUP + waits()), hurt("Second", WINDUP + waits()))), sorted);
                }
            });
        }
        return scene.at(MEASURED + 4 * APART, () -> { });
    }

    /** Three in a row, each warned while the one before may still be waiting. */
    private Scene string() {
        Blow quick = Blow.of("zombie_swing", 12, 0, 3.4).advance(0);
        Attack three = Attack.of(quick, quick, Blow.of("zombie_swing", 12, 14, 3.4).advance(0));
        int from = MEASURED;
        return scene("wait-string", 4).at(from, places(Other.LEFT, AHEAD)).at(from, () -> hold(1)).at(from + 8, strikes(three, false))
                .shots(t, from + 20, from + 25, from + 32, from + 37, from + 44, from + 49).at(from + 60, () -> {
                    int late = waits();
                    t.check("each hurts once, and as late", hits().equals(List.of(hurt("Second", 12 + late), hurt("Second", 24 + late),
                            hurt("Second", 36 + late))), hits() + ", waiting " + late);
                }).at(from + 70, places(Other.LEFT, AHEAD)).at(from + 78, reflex(Move.GUARD, 1)).at(from + 78, strikes(three, false)).at(from + 130, () -> {
                    String how = t.other().server(this::cameTo);
                    t.check("a parry of the first cuts the others", how.equals("unhurt, perfect") && hits().size() == 1, how + " " + hits());
                    hold(0);
                }).at(from + 131, () -> { });
    }

    /** Nothing pushes them away. */
    private void hold(double share) {
        t.other().server(p -> {
            p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(share);
            return null;
        });
    }

    /** When it comes to nothing, and when it does not wait. */
    private Scene nothing() {
        Scene scene = scene("wait-nothing", 4);
        int at = MEASURED;
        whileItWaits(scene, at, "whoever dies meanwhile hurts nobody", () -> foe.kill(), List.of());
        whileItWaits(scene, at + APART, "nor whoever is staggered", () -> Stagger.apply(foe, 20), List.of());
        whileItWaits(scene, at + 2 * APART, "whoever is only wounded does", () -> foe.hurt(foe.damageSources().generic(), 1),
                List.of(hurt("Second", WINDUP + 4)));
        boolean[] now = new boolean[1];
        scene.at(at + 3 * APART, places(Other.LEFT, AHEAD)).at(at + 3 * APART + 8, () -> now[0] = t.other().server(p -> Strikes.harm(foe, CUT, p) && p.getHealth() < 20))
                .at(at + 3 * APART + 10, () -> t.check("a wave or a shot never waits", now[0], ""));
        for (int i = 0; i < 2; i++) {
            boolean near = i == 0;
            int then = at + (4 + i) * APART;
            // Far from the first one, it only looks on.
            scene.at(then, places(0, AHEAD)).at(then, () -> t.other().server(p -> {
                p.teleportTo(p.serverLevel(), t.x + (near ? 3 : 9), t.y, t.z, 0, 0);
                return null;
            })).at(then + 8, strikes(Attack.of(CUT), true)).at(then + 42, () -> t.check(near ? "whoever is beside the target may still help"
                    : "nobody waits for whoever is far from the fight", hits().equals(List.of(hurt("Dev", WINDUP + (near ? waits() : 0)))), hits()));
        }
        return scene.at(at + 6 * APART, () -> { });
    }

    private void whileItWaits(Scene scene, int at, String what, Runnable job, List<String> wanted) {
        scene.at(at, places(Other.LEFT, AHEAD)).at(at + 8, () -> t.server(p -> {
            foe.strike(Attack.of(CUT), second(p));
            foe.later.put(WINDUP + 2, job);
            return null;
        })).shots(t, at + 8 + WINDUP + 4).at(at + 42, () -> t.check(what, hits().equals(wanted), hits()));
    }

    /** Their own strikes reach a little further, for they see where the others were. */
    private Scene reach() {
        double[] far = new double[2];
        Villager[] beside = new Villager[1];
        int from = MEASURED;
        return scene("wait-reach", 4).at(from, places(1.5, 3)).at(from + 5, () -> {
            far[0] = t.server(this::reaches);
            far[1] = t.other().server(this::reaches);
            double more = far[1] - far[0];
            t.check("0.15 blocks for each tick", Math.abs(more - 0.15 * waits()) < 0.03, more + ", waiting " + waits());
        }).at(from + 10, () -> aside(0, far[0] + 0.3)).at(from + 16, () -> t.tap(t.mc.options.keyAttack)).at(from + 34, () -> {
            List<String> asked = t.server(p -> List.copyOf(foe.asked));
            t.check("whoever is here does not reach it", asked.isEmpty(), asked);
        }).at(from + 36, () -> aside(Other.LEFT, far[0] + 0.3)).at(from + 42, () -> t.other().play(o -> o.tap(o.mc.options.keyAttack)))
                .shots(t, from + 46, from + 50).at(from + 62, () -> {
                    List<String> asked = t.server(p -> List.copyOf(foe.asked));
                    t.check("whoever is far away does", asked.size() == 1 && asked.getFirst().startsWith("COMBO"), asked);
                }).at(from + 64, () -> {
                    aside(Other.LEFT, far[0] - 0.8);
                    beside[0] = t.spawn(EntityType.VILLAGER, far[0] + 0.3, Other.LEFT, false);
                }).at(from + 70, () -> t.other().play(o -> o.tap(o.mc.options.keyAttack))).shots(t, from + 74, from + 78).at(from + 90, () -> {
                    List<String> asked = t.server(p -> List.copyOf(foe.asked));
                    float health = t.server(p -> beside[0].getHealth());
                    t.check("whoever stands behind the one they strike, and is no enemy, is not struck", asked.size() == 1
                            && health == beside[0].getMaxHealth(), asked + ", the villager has " + health);
                }).at(from + 91, () -> { });
    }

    /** Those of the game, which come and strike by themselves: whoever is far away turns them back all the same. */
    private Scene theRealOnes() {
        List<Supplier<? extends EntityType<? extends Mob>>> kinds = List.of(() -> EntityType.ZOMBIE, () -> EntityType.VINDICATOR,
                BestiaryEntities.SLAG_SENTINEL);
        Mob[] real = new Mob[1];
        Scene scene = scene("wait-real", 4).at(-8, () -> t.server(p -> {
            p.serverLevel().setDayTime(18000); // The zombie would burn.
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 300, 0, false, false));
            return null;
        }));
        for (int i = 0; i < kinds.size(); i++) {
            Supplier<? extends EntityType<? extends Mob>> kind = kinds.get(i);
            int at = MEASURED + 40 * i;
            scene.at(at, () -> {
                fresh();
                real[0] = t.spawn(kind.get(), 7, Other.LEFT, true);
                t.server(p -> {
                    p.teleportTo(p.serverLevel(), t.x - 12, t.y, t.z, 0, 0); // It has to go for the other.
                    real[0].setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                    real[0].setTarget(second(p));
                    return null;
                });
                int id = real[0].getId();
                t.other().play(o -> Reflex.to(id, Move.GUARD, 1));
            }).until(at + 2, "number " + i + " is turned back", 240, () -> t.server(p -> Stagger.active(real[0]))).at(at + 2, () -> t.shot("real-" + kinds.indexOf(kind)))
                    .at(at + 12, () -> {
                        String how = t.other().server(p -> p.getHealth() + ", " + CombatAttachments.data(p).guard.lastParry());
                        t.check(real[0].getType().toShortString() + ": a perfect parry, and it takes nothing", how.equals("20.0, PERFECT"), how);
                        t.server(p -> {
                            real[0].discard();
                            return null;
                        });
                    });
        }
        return scene.at(MEASURED + 40 * kinds.size(), () -> { });
    }

    private void aside(double left, double ahead) {
        t.server(p -> {
            foe.asked.clear();
            foe.setPos(t.x + left, t.y, t.z + ahead);
            return null;
        });
    }

    /** How far away the first slash of this player still reaches somebody, from centre to centre. */
    private double reaches(ServerPlayer p) {
        MoveSpec slash = CombatWeapons.moves(p).spec(dev.doomforge.combat.core.Move.CHAIN, 0);
        double last = 0;
        for (double ahead = 2; ahead < 6; ahead += 0.01) {
            foe.setPos(p.getX(), p.getY(), p.getZ() + ahead);
            if (StrikeTargets.reached(p, slash, 0, CombatWeapons.tuning(p), e -> true).contains(foe)) {
                last = ahead;
            }
        }
        return last;
    }

    /** Without the new core it lands when it lands, whoever is far away. */
    private Scene off() {
        return scene("wait-off", 4).at(MEASURED, () -> {
            t.check("measured", waits() == 4, waits());
            ArenaSettings.newCore(false);
            t.other().play(o -> ArenaSettings.newCore(false));
        }).at(MEASURED + 4, places(Other.LEFT, AHEAD)).at(MEASURED + 12, strikes(Attack.of(CUT), false)).at(MEASURED + 46, () ->
                t.check("nothing waits", hits().equals(List.of(hurt("Second", WINDUP))) && waits() == 0, hits() + ", waiting " + waits()))
                .at(MEASURED + 47, () -> { });
    }
}
