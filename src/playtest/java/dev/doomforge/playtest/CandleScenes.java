package dev.doomforge.playtest;

import dev.doomforge.candle.Candle;
import dev.doomforge.candle.CandleArcher;
import dev.doomforge.candle.CandleEntities;
import dev.doomforge.candle.CandleSergeant;
import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.candle.CandleStub;
import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.candle.core.SergeantMind;
import dev.doomforge.candle.core.Soldier;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.playtest.Reflex.Move;
import dev.doomforge.progress.ProgressRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The three soldiers of the candle: how each blow hurts and is answered, and what they do by themselves. */
final class CandleScenes {
    private static final int APART = 66;
    private static final double AWAY = 2;
    private static final double CLOSE = 1.3;
    private static final int PILLAR = 3;
    /** Rounding, and arrows that fly a little slower or faster. */
    private static final float ABOUT = 0.6f;

    /** {@code ROLL}: under the high one. {@code BOTH}: that, and then a jump over the low one. */
    private enum Answer { STAND, GUARD, DASH, CROUCH, ROLL, HOP, BOTH }

    private record Try(String name, Supplier<? extends EntityType<? extends CandleSoldier>> who, Attack attack, Answer answer, float wanted) {}

    /** What somebody has begun to do, and when. */
    private record Made(int by, long at, String blow) {}

    private final Playtest t;
    private final Options keys;
    private final List<Made> made = new ArrayList<>();
    private final Map<Integer, Integer> last = new HashMap<>();
    private final List<Float> hits = new ArrayList<>();
    private final Map<String, Float> took = new TreeMap<>();
    private CandleSoldier foe;
    private CandleSoldier other;
    private float hurt;
    private boolean hopped;
    private double[] was = new double[2];
    private Vec3 stays;

    CandleScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (t.playing("foe-candle") && e.getEntity() instanceof ServerPlayer p) {
                hurt += e.getNewDamage();
                hits.add(e.getNewDamage());
                p.setHealth(p.getMaxHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (t.playing("foe-candle")) {
                watch(foe);
                watch(other);
            }
        });
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c1", List.of(row(), blows("candle", List.of(
                        new Try("slashes", CandleEntities.CANDLE, CandleBlows.SLASHES, Answer.STAND, 12),
                        new Try("slashes", CandleEntities.CANDLE, CandleBlows.SLASHES, Answer.GUARD, 0),
                        new Try("slashes", CandleEntities.CANDLE, CandleBlows.SLASHES, Answer.DASH, 0),
                        new Try("slashes", CandleEntities.CANDLE, CandleBlows.SLASHES, Answer.CROUCH, 12), // Only whoever lies lower than that.
                        new Try("slashes", CandleEntities.CANDLE, CandleBlows.SLASHES, Answer.ROLL, 6),
                        new Try("elbow", CandleEntities.CANDLE, elbow(), Answer.STAND, 3),
                        new Try("elbow", CandleEntities.CANDLE, elbow(), Answer.GUARD, 0),
                        new Try("elbow", CandleEntities.CANDLE, elbow(), Answer.DASH, 0))),
                blows("archer", List.of(
                        new Try("knife", CandleEntities.ARCHER, CandleBlows.KNIFE, Answer.STAND, 4),
                        new Try("knife", CandleEntities.ARCHER, CandleBlows.KNIFE, Answer.GUARD, 0),
                        new Try("knife", CandleEntities.ARCHER, CandleBlows.KNIFE, Answer.DASH, 0))),
                blows("sergeant", List.of(
                        new Try("staff", CandleEntities.SERGEANT, staff(), Answer.STAND, 16),
                        new Try("staff", CandleEntities.SERGEANT, staff(), Answer.GUARD, 0),
                        new Try("staff", CandleEntities.SERGEANT, staff(), Answer.BOTH, 0),
                        new Try("low", CandleEntities.SERGEANT, low(), Answer.STAND, 8),
                        new Try("low", CandleEntities.SERGEANT, low(), Answer.HOP, 0),
                        new Try("thrust", CandleEntities.SERGEANT, CandleBlows.THRUST, Answer.STAND, 11),
                        new Try("thrust", CandleEntities.SERGEANT, CandleBlows.THRUST, Answer.GUARD, 11),
                        new Try("thrust", CandleEntities.SERGEANT, CandleBlows.THRUST, Answer.DASH, 0))),
                candleLives(), archerLives(), bell(), bellCut(), bellOff(), order(), crown(), band(), ember(), switchedOff()));
    }

    private static Attack elbow() {
        return attack(Soldier.CANDLE, "candle_elbow");
    }

    private static Attack staff() {
        return attack(Soldier.SERGEANT, "sergeant_staff_high");
    }

    private static Attack low() {
        return attack(Soldier.SERGEANT, "sergeant_staff_low");
    }

    /** The one of its table that begins with this blow. */
    private static Attack attack(Soldier of, String first) {
        return (of == Soldier.CANDLE ? CandleBlows.CANDLE : CandleBlows.SERGEANT).rows().stream().map(r -> r.attack())
                .filter(a -> a.blows().getFirst().id().equals(first)).findFirst().orElseThrow();
    }

    // Helpers.

    private void watch(CandleSoldier one) {
        FoeMove move = one == null ? null : FoeMove.of(one);
        if (move != null && !move.staggered() && !Integer.valueOf(move.start()).equals(last.put(one.getId(), move.start()))) {
            made.add(new Made(one.getId(), one.level().getGameTime(), move.id()));
        }
    }

    private Scene scene(String name) {
        return new Scene("foe-candle-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            foe = other = null;
            made.clear();
            last.clear();
            hits.clear();
            took.clear();
            hurt = 0;
            t.server(p -> {
                p.serverLevel().setDayTime(18000);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 300, 0, false, false));
                p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); // It stands where it is told.
                return null;
            });
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
    }

    /** Puts back what the player had. */
    private Scene end(Scene scene, int at) {
        return scene.at(at, () -> t.server(p -> {
            p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
            return null;
        }));
    }

    private void place(double up) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + up, t.z, 0, 0);
            p.invulnerableTime = 0;
            return null;
        });
        t.player().setDeltaMovement(0, 0, 0);
        hurt = 0;
        hits.clear();
    }

    private void gone() {
        t.server(p -> {
            for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60))) {
                mob.discard();
            }
            p.serverLevel().getEntitiesOfClass(AbstractArrow.class, p.getBoundingBox().inflate(60)).forEach(AbstractArrow::discard);
            return null;
        });
        foe = other = null;
        made.clear();
    }

    /** One that goes for the player. */
    private <T extends CandleSoldier> T angry(EntityType<T> type, double ahead, double left) {
        T mob = t.spawn(type, ahead, left, true);
        t.server(p -> {
            mob.setTarget(p);
            return null;
        });
        return mob;
    }

    private void pillar(boolean there) {
        t.server(p -> {
            for (int i = 0; i < PILLAR; i++) {
                p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x, t.y + i, t.z), (there ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
            return null;
        });
        place(there ? PILLAR : 0);
    }

    private FoeMove shown() {
        return foe != null && t.mc.level.getEntity(foe.getId()) instanceof LivingEntity e ? FoeMove.of(e) : null;
    }

    private boolean doing(CandleSoldier one, String blow) {
        return t.server(p -> {
            FoeMove move = FoeMove.of(one);
            return move != null && move.id().equals(blow);
        });
    }

    private List<Long> times(String blow) {
        return t.server(p -> made.stream().filter(m -> m.blow.equals(blow)).map(Made::at).toList());
    }

    private String all(CandleSoldier of) {
        return t.server(p -> made.stream().filter(m -> m.by == of.getId()).map(Made::blow).toList().toString());
    }

    // How they look.

    /** At a glance, from 12 blocks: which of the three is which. */
    private Scene row() {
        List<CandleSoldier> three = new ArrayList<>();
        return end(scene("row").at(-8, () -> {
            three.clear();
            t.server(p -> {
                p.serverLevel().setDayTime(6000);
                p.removeEffect(MobEffects.NIGHT_VISION);
                return null;
            });
            for (int i = 0; i < 3; i++) {
                three.add(t.spawn(List.of(CandleEntities.CANDLE, CandleEntities.ARCHER, CandleEntities.SERGEANT).get(i).get(), 12, 2.4 - 2.4 * i, false));
            }
            t.pitch = 0;
        }).at(6, () -> t.shot("12-blocks")).at(8, () -> t.film(new Vec3(t.x, t.y + 1.7, t.z + 7), new Vec3(t.x, t.y + 1.1, t.z + 12)))
                .at(12, () -> t.shot("near")).at(14, () -> t.server(p -> {
                    three.forEach(m -> m.setAggressive(true));
                    p.serverLevel().setDayTime(18000);
                    return null;
                })).at(40, () -> t.shot("ready-by-night")).at(42, () -> t.film(new Vec3(t.x + 4, t.y + 2, t.z + 16), new Vec3(t.x, t.y + 1.1, t.z + 12)))
                .at(46, () -> t.shot("behind-by-night")), 48);
    }

    // What each blow does, and what is done about it.

    private Scene blows(String who, List<Try> tries) {
        Scene scene = scene("blows-" + who);
        int at = 0;
        for (Try one : tries) {
            blow(scene, at, one);
            at += APART;
        }
        return end(scene.at(at, () -> tries.forEach(one -> {
            Float got = took.get(one.name + " " + one.answer);
            t.check(one.name + ", " + one.answer.toString().toLowerCase() + ": takes " + one.wanted, got != null && Math.abs(got - one.wanted) < 0.01f, got);
        })), at + 1);
    }

    private void blow(Scene scene, int at, Try one) {
        int first = one.attack.blows().getFirst().windup();
        int second = one.attack.blows().size() > 1 ? first + one.attack.blows().get(1).windup() : 0;
        String picture = one.name + "-" + one.answer.toString().toLowerCase();
        scene.at(at, () -> {
            gone();
            place(0);
            hopped = false;
            foe = t.spawn(one.who.get(), one.name.equals("elbow") ? CLOSE : AWAY, 0, true);
            t.server(p -> {
                foe.goalSelector.removeAllGoals(g -> true);
                foe.targetSelector.removeAllGoals(g -> true);
                return null;
            });
            if (one.answer == Answer.ROLL || one.answer == Answer.BOTH) { // They go to their right: not into the camera, nor behind the foe.
                t.film(new Vec3(t.x + 3.6, t.y + 2.2, t.z - 2.2), new Vec3(t.x - 0.3, t.y + 1, t.z + 1));
            } else {
                t.film(new Vec3(t.x - 4.2, t.y + 1.5, t.z + 0.4), new Vec3(t.x, t.y + 1, t.z + 1));
            }
        }).at(at + 6, () -> {
            t.server(p -> Strikes.of(foe).start(one.attack, p));
            switch (one.answer) {
                case GUARD -> Reflex.to(foe.getId(), Move.GUARD, 1);
                case DASH -> Reflex.to(foe.getId(), Move.DASH, 2);
                case CROUCH -> t.press(keys.keyShift);
                case ROLL -> Reflex.to(foe.getId(), "candle_backhand", Move.ROLL, 1);
                case BOTH -> Reflex.to(foe.getId(), "sergeant_staff_high", Move.ROLL, 1);
                default -> { }
            }
        }).during(at + 7, at + 58, () -> {
            FoeMove move = shown();
            if ((one.answer == Answer.HOP || one.answer == Answer.BOTH) && !hopped && move != null && move.id().equals("sergeant_staff_low") && move.windup() - move.elapsed(t.mc.level.getEntity(foe.getId()), 0) <= 5) {
                hopped = true;
                t.tap(keys.keyJump);
            }
        }).at(at + 6 + first - 2, () -> t.shot(picture + "-warns")).at(at + 6 + first + 3, () -> t.shot(picture + "-lands"));
        if (second > 0 && one.answer != Answer.GUARD && one.answer != Answer.DASH) {
            scene.at(at + 6 + second - 4, () -> t.shot(picture + "-second-warns")).at(at + 6 + second + 3, () -> t.shot(picture + "-second-lands"));
        }
        scene.at(at + 60, () -> {
            took.put(one.name + " " + one.answer, hurt);
            t.release(keys.keyShift);
        });
    }

    // What they do by themselves.

    /** The common one: its two slashes, the stub for whoever stands high and the elbow for whoever is behind. */
    private Scene candleLives() {
        return end(scene("lives").at(0, () -> {
            t.orbit(35, 20, 6);
            foe = angry(CandleEntities.CANDLE.get(), 6, 0);
        }).shots(t, 20, 45, 60, 75).at(160, () -> {
            t.check("it comes and slashes, and then backhands", times("candle_slash").size() > 1 && times("candle_backhand").size() > 1, all(foe));
            t.check("six each", !hits.isEmpty() && hits.stream().allMatch(h -> Math.abs(h - 6) < 0.01f), hits);
        }).at(162, () -> {
            gone();
            pillar(true);
            foe = angry(CandleEntities.CANDLE.get(), 5, 0);
            t.film(new Vec3(t.x - 7, t.y + 3, t.z + 2), new Vec3(t.x, t.y + 2, t.z + 2));
        }).until(170, "it throws its stub", 200, () -> doing(foe, CandleBlows.STUB)).at(180, () -> t.shot("throws"))
                .until(181, "the stub flies", 40, () -> t.server(p -> !p.serverLevel().getEntitiesOfClass(CandleStub.class, p.getBoundingBox().inflate(16)).isEmpty()))
                .at(184, () -> t.shot("flies")).until(188, "and hurts", 60, () -> !hits.isEmpty()).at(189, () -> {
                    t.check("the stub takes four", Math.abs(hits.getFirst() - 4) < 0.01f, hits);
                    made.clear();
                    hits.clear();
                    t.press(keys.keyUse);
                }).until(191, "it throws another", 200, () -> times(CandleBlows.STUB).size() > 1).at(214, () -> {
                    t.check("the guard stops it", hits.isEmpty(), hits);
                    t.release(keys.keyUse);
                    gone();
                    pillar(false);
                    foe = angry(CandleEntities.CANDLE.get(), 1.4, 0);
                    t.film(new Vec3(t.x - 4, t.y + 1.6, t.z + 0.6), new Vec3(t.x, t.y + 1, t.z + 0.6));
                }).during(215, 285, () -> t.server(p -> {
                    if (!Strikes.of(foe).busy()) { // Somebody who is always at its back.
                        foe.setYRot(0);
                        foe.yBodyRot = 0;
                        foe.setYHeadRot(0);
                    }
                    return null;
                })).at(287, () -> t.check("whoever stays behind it gets an elbow", !times("candle_elbow").isEmpty(), all(foe))), 288);
    }

    /** The archer: how often, how much, from where, and what it does when they get to it. */
    private Scene archerLives() {
        return end(scene("archer-lives").at(0, () -> {
            foe = angry(CandleEntities.ARCHER.get(), 9, 0);
            t.film(new Vec3(t.x - 8, t.y + 2.5, t.z + 4.5), new Vec3(t.x, t.y + 1, t.z + 4.5));
        }).until(2, "it draws", 60, () -> doing(foe, CandleBlows.ARROW)).at(20, () -> t.shot("draws")).at(26, () -> t.shot("shot"))
                .at(28, () -> t.film(new Vec3(t.x + 1.2, t.y + 1.8, t.z + 6), new Vec3(t.x, t.y + 1.2, t.z + 9))).at(79, () -> t.shot("draws-near"))
                .at(200, () -> {
                    t.check("an arrow every 60 ticks", gaps(times(CandleBlows.ARROW), 60, 62), times(CandleBlows.ARROW));
                    t.check("five each", hits.size() > 1 && hits.stream().allMatch(h -> Math.abs(h - 5) < ABOUT), hits);
                }).at(201, () -> {
                    made.clear();
                    pillar(true);
                    t.film(new Vec3(t.x - 9, t.y + 3, t.z + 4), new Vec3(t.x, t.y + 2, t.z + 4));
                }).shots(t, 262).at(380, () -> t.check("every 40 at whoever stands high", gaps(times(CandleBlows.ARROW), 40, 42), times(CandleBlows.ARROW)))
                .at(382, () -> {
                    pillar(false);
                    made.clear();
                }).at(384, () -> t.press(keys.keyLeft)).at(442, () -> {
                    t.release(keys.keyLeft);
                    t.press(keys.keyRight);
                }).at(500, () -> {
                    t.check("whoever walks aside is missed", times(CandleBlows.ARROW).size() > 1 && hurt == 0, times(CandleBlows.ARROW).size() + " arrows, " + hits);
                    t.release(keys.keyRight);
                }).at(502, () -> {
                    gone();
                    place(0);
                    foe = angry(CandleEntities.ARCHER.get(), 1.8, 0);
                    t.film(new Vec3(t.x - 5, t.y + 2, t.z + 1), new Vec3(t.x, t.y + 1, t.z + 1.5));
                }).until(503, "the knife, up close", 60, () -> doing(foe, "archer_knife")).at(513, () -> t.shot("knife")).at(518, () -> t.shot("knife-lands"))
                .at(640, () -> {
                    double now = t.server(p -> (double) foe.distanceTo(p));
                    t.check("and then it gives ground", now > 5, now);
                }), 641);
    }

    private static boolean gaps(List<Long> times, int least, int most) {
        for (int i = 1; i < times.size(); i++) {
            long gap = times.get(i) - times.get(i - 1);
            if (gap < least || gap > most) {
                return false;
            }
        }
        return times.size() > 1;
    }

    private int candles() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(Candle.class, p.getBoundingBox().inflate(40)).size());
    }

    /** Wounded, so that it rings wherever the player is. */
    private void sergeant() {
        foe = angry(CandleEntities.SERGEANT.get(), 6, 0);
        t.server(p -> {
            foe.setHealth(35);
            return null;
        });
        t.film(new Vec3(t.x - 5, t.y + 2.2, t.z + 1), new Vec3(t.x, t.y + 1.2, t.z + 3));
    }

    private Scene bell() {
        return end(scene("bell").at(0, this::sergeant).until(2, "it takes its bell out", 300, () -> doing(foe, CandleBlows.RING))
                .at(20, () -> t.shot("rings")).at(30, () -> t.shot("about-to")).until(31, "it is heard", 40, () -> t.server(p -> ((CandleSergeant) foe).hasRung()))
                .at(33, () -> {
                    t.shot("heard");
                    t.check("three come", candles() == SergeantMind.CALLS, candles());
                    t.check("and they come for the player", t.server(p -> p.serverLevel().getEntitiesOfClass(Candle.class, p.getBoundingBox().inflate(40))
                            .stream().allMatch(c -> c.getTarget() == p)), "");
                }).at(80, () -> t.shot("they-come")).at(330, () -> t.check("only once", times(CandleBlows.RING).size() == 1, all(foe))), 331);
    }

    private Scene bellCut() {
        return end(scene("bell-cut").at(0, this::sergeant).until(2, "it takes its bell out", 300, () -> doing(foe, CandleBlows.RING))
                .at(24, () -> t.server(p -> foe.hurt(foe.damageSources().playerAttack(p), 1))).at(27, () -> {
                    t.shot("cut");
                    t.check("any hit cuts it", !doing(foe, CandleBlows.RING), "");
                }).at(50, () -> t.check("nobody comes", candles() == 0 && !t.server(p -> ((CandleSergeant) foe).hasRung()), candles())), 51);
    }

    private Scene bellOff() {
        return end(scene("bell-off").at(-9, () -> ArenaSettings.bell(false)).at(0, this::sergeant)
                .at(200, () -> t.check("switched off, it fights without it", times(CandleBlows.RING).isEmpty() && !made.isEmpty(), all(foe))), 201);
    }

    /** Whoever climbs gets an arrow at once, when it points. */
    private Scene order() {
        return end(scene("order").at(-9, () -> ArenaSettings.bell(false)).at(0, () -> {
            pillar(true);
            other = angry(CandleEntities.ARCHER.get(), 10, 2);
            foe = angry(CandleEntities.SERGEANT.get(), 5, -1);
            t.film(new Vec3(t.x - 9, t.y + 4, t.z + 2), new Vec3(t.x, t.y + 1.8, t.z + 4));
        }).until(2, "it points", 200, () -> doing(foe, CandleBlows.SENDS)).at(12, () -> t.shot("points")).at(40, () -> {
            long pointed = times(CandleBlows.SENDS).getFirst();
            List<Long> arrows = times(CandleBlows.ARROW);
            t.check("and an arrow comes at once", arrows.stream().anyMatch(a -> a > pointed && a - pointed <= 12 + 4), pointed + " and " + arrows);
        }).at(41, () -> t.shot("arrow")).at(240, () -> t.check("both go on", times(CandleBlows.SENDS).size() > 1, all(foe))), 241);
    }

    /** What is left of its posture burns on its head. */
    private Scene crown() {
        String[] seen = new String[1];
        boolean[] shown = new boolean[1]; // Broken: from then on it only gets up.
        Scene scene = scene("crown").at(-9, () -> ArenaSettings.bell(false)).at(0, () -> {
            foe = t.spawn(CandleEntities.SERGEANT.get(), AWAY, 0, true);
            t.server(p -> {
                foe.goalSelector.removeAllGoals(g -> true);
                foe.targetSelector.removeAllGoals(g -> true);
                foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                return null;
            });
            t.film(new Vec3(t.x - 2.4, t.y + 2.4, t.z + AWAY - 0.7), new Vec3(t.x, t.y + 1.6, t.z + AWAY - 0.5));
            seen[0] = "";
            shown[0] = false;
        });
        for (int i = 0; i < 4; i++) {
            int me = i;
            int at = 4 + 64 * i;
            scene.at(at, () -> {
                if (seen[0].isEmpty() && t.server(p -> Strikes.of(foe).start(staff(), p))) {
                    Reflex.to(foe.getId(), Move.GUARD, 1);
                }
            });
            for (int cut = 0; cut < 3; cut++) {
                int hit = cut;
                scene.at(at + 22 + 13 * cut, () -> {
                    boolean broken = t.server(p -> {
                        foe.setHealth(foe.getMaxHealth());
                        FoeMove move = FoeMove.of(foe);
                        return move != null && move.open() && ((CandleSergeant) foe).posture() == 0;
                    });
                    if (broken && seen[0].isEmpty()) {
                        seen[0] = "parry " + (me + 1);
                    } else if (seen[0].isEmpty()) {
                        t.tap(keys.keyAttack);
                    }
                }).at(at + 22 + 13 * cut + 8, () -> {
                    if (!shown[0]) {
                        shown[0] = !seen[0].isEmpty();
                        t.shot(me + "-" + hit + "-left-" + Math.round(((CandleSergeant) foe).posture() * 100));
                    }
                });
            }
        }
        return end(scene.at(262, () -> t.check("parries and hits break it", !seen[0].isEmpty(), seen[0] + ", left " + ((CandleSergeant) foe).posture())), 263);
    }

    /** All of them together, and the player only defends: they take turns. */
    private Scene band() {
        List<CandleSoldier> all = new ArrayList<>();
        int[] most = new int[1];
        return end(scene("band").at(-9, () -> ArenaSettings.bell(false)).at(0, () -> {
            all.clear();
            most[0] = 0;
            all.add(angry(CandleEntities.CANDLE.get(), 5, 2));
            all.add(angry(CandleEntities.CANDLE.get(), 5, -2));
            all.add(angry(CandleEntities.SERGEANT.get(), 6, 0));
            all.add(angry(CandleEntities.ARCHER.get(), 10, 1));
            t.orbit(20, 35, 8);
        }).during(1, 400, () -> t.server(p -> {
            most[0] = Math.max(most[0], (int) all.stream().filter(m -> Strikes.of(m).phase() == StrikePhase.WINDUP).count());
            all.forEach(this::watch);
            return null;
        })).shots(t, 30, 60, 90, 120, 160, 200, 260, 320).at(401, () -> {
            t.check("never more than two warn at once", most[0] == 1 || most[0] == 2, most[0]);
            List<Boolean> each = t.server(p -> all.stream().map(m -> made.stream().anyMatch(x -> x.by == m.getId())).toList());
            t.check("all of them take part", !each.contains(false), each);
        }), 402);
    }

    /** Whoever asks the Ember for the way is seen by them. */
    private Scene ember() {
        CandleSoldier[] three = new CandleSoldier[3];
        return end(scene("ember").at(-9, () -> {
            ArenaSettings.stealth(Stealth.ALL);
            t.give(1, new ItemStack(ProgressRegistry.GUIDE_EMBER.get()));
        }).at(-6, () -> {
            for (int i = 0; i < 3; i++) {
                three[i] = t.spawn(List.of(CandleEntities.CANDLE, CandleEntities.ARCHER, CandleEntities.CANDLE).get(i).get(),
                        List.of(16, 20, 29).get(i), i * 2 - 2, true);
            }
            t.server(p -> {
                for (CandleSoldier one : three) { // With their backs to the player.
                    one.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
                            || g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal || g instanceof net.minecraft.world.entity.ai.goal.LookAtPlayerGoal);
                    one.setYRot(0);
                    one.yBodyRot = 0;
                    one.setYHeadRot(0);
                }
                return null;
            });
            t.pitch = 0;
        }).at(6, () -> {
            t.shot("before");
            t.server(p -> {
                t.check("nobody knows of the player", java.util.Arrays.stream(three).allMatch(m -> Alertness.state(m, p) == Awareness.State.CALM), "");
                was = java.util.Arrays.stream(three).mapToDouble(m -> m.distanceTo(p)).toArray();
                ProgressRegistry.GUIDE_EMBER.get().use(p.level(), p, InteractionHand.MAIN_HAND);
                double[] know = java.util.Arrays.stream(three).mapToDouble(m -> Alertness.suspicion(m, p)).toArray();
                t.check("whoever is within 24 blocks suspects, and the one beyond does not", know[0] >= 60 && know[1] >= 60 && know[2] == 0, List.of(know[0], know[1], know[2]));
                return null;
            });
        }).at(16, () -> t.shot("they-turn")).at(70, () -> t.shot("they-come")).at(90, () -> {
            double[] now = t.server(p -> java.util.Arrays.stream(three).mapToDouble(m -> m.distanceTo(p)).toArray());
            t.check("they go to look", now[0] < was[0] - 2 && now[1] < was[1] - 2 && now[2] > was[2] - 1, List.of(was[0], now[0], was[1], now[1], was[2], now[2]));
        }), 91);
    }

    /** Switched off, none appears by itself, and whoever asks for one gets it. */
    private Scene switchedOff() {
        return end(scene("off").at(0, () -> t.server(p -> {
            for (var type : List.of(CandleEntities.CANDLE.get(), CandleEntities.ARCHER.get(), CandleEntities.SERGEANT.get())) {
                Soldier who = type.create(p.serverLevel()).soldier();
                BlockPos at = BlockPos.containing(t.x, t.y, t.z + 4);
                Mob usual = type.spawn(p.serverLevel(), at, MobSpawnType.NATURAL);
                t.check(who.id() + " appears", usual != null && !usual.isRemoved() && p.serverLevel().getEntity(usual.getId()) != null, usual);
                ArenaSettings.foe(who, false);
                Mob none = type.spawn(p.serverLevel(), at, MobSpawnType.NATURAL);
                t.check(who.id() + ": switched off, it does not", none == null || p.serverLevel().getEntity(none.getId()) == null, none);
                Mob egg = type.spawn(p.serverLevel(), at, MobSpawnType.SPAWN_EGG);
                t.check(who.id() + ": an egg still works", egg != null && p.serverLevel().getEntity(egg.getId()) != null, egg);
            }
            return null;
        })), 4);
    }
}
