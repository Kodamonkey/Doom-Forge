package dev.doomforge.playtest;

import dev.doomforge.candle.CandleArcher;
import dev.doomforge.candle.CandleEntities;
import dev.doomforge.candle.CandleSergeant;
import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.foe.FacesOff;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.FaceOffSign;
import dev.doomforge.foe.core.FaceOff;
import dev.doomforge.foe.core.FaceOff.State;
import dev.doomforge.playtest.Reflex.Move;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The face-off: who takes it and when, its feints, how it is won, lost and left, and what the others do meanwhile. */
final class FaceOffScenes {
    /** In every scene the enemy has accepted at this tick. */
    private static final int ON = 5;
    /** Ticks from there in which it is over for sure. */
    private static final int OVER = ON + 150;
    private static final double AHEAD = 6;

    private final Playtest t;
    private final Options keys;
    /** Each state the face-off of {@link #foe} has been in, one after another, and when it began. */
    private final List<State> states = new ArrayList<>();
    private final List<Long> since = new ArrayList<>();
    /** The blows of the enemy, and those that others began while it was on. */
    private final List<String> made = new ArrayList<>();
    private final List<String> meanwhile = new ArrayList<>();
    private final Map<Integer, Integer> last = new HashMap<>();
    private final List<Float> hits = new ArrayList<>();
    private final List<Mob> pack = new ArrayList<>();
    private final Set<String> shown = new HashSet<>();
    private CandleSoldier foe;
    /** Written on the server and read here on every tick: to ask it each time would leave this game without pictures. */
    private volatile State now = State.NONE;
    private volatile boolean won;
    private volatile boolean cancelled;
    private volatile float posture = 1;
    /** How many blows it had begun when it was won. */
    private volatile int madeToWin;
    /** On the server, after this many ticks of looking, once. */
    private int stopAt;
    private Consumer<ServerPlayer> stop;
    private int looked;
    private double[] was;

    FaceOffScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (playing() && e.getEntity() instanceof ServerPlayer p) {
                hits.add(e.getNewDamage());
                p.setHealth(p.getMaxHealth());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> watch());
    }

    private boolean playing() {
        return t.playing("face-") || t.playing("pair-face");
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c1", List.of(ticks(), distances(), wins("candle", CandleEntities.CANDLE.get()),
                wins("sergeant", CandleEntities.SERGEANT.get()), hit("candle", CandleEntities.CANDLE.get(), 8), hit("sergeant", CandleEntities.SERGEANT.get(), 11),
                hasty(), held(), leaves(), others(), guardless(), refused(), struckFirst(), high(), creeper(), off().tags("c0"), pair().tags("pair", "red")));
    }

    // Helpers.

    private void watch() {
        if (!playing() || foe == null) {
            return;
        }
        State now = state();
        this.now = now;
        cancelled |= now == State.CANCELLED;
        if (now == State.WON && !won) {
            madeToWin = made.size();
            won = true;
        }
        if (foe instanceof CandleSergeant one) {
            posture = Math.min(posture, one.posture());
        }
        if (states.isEmpty() || states.getLast() != now) {
            states.add(now);
            since.add(foe.level().getGameTime());
        }
        looked = now == State.LOOKING ? looked + 1 : 0;
        if (stop != null && looked == stopAt) {
            stop.accept((ServerPlayer) foe.level().players().getFirst());
            stop = null;
        }
        String begun = begun(foe);
        if (begun != null) {
            made.add(begun);
        }
        for (Mob one : pack) {
            begun = begun(one);
            if (begun != null && (now == State.WALKING || now == State.STRIKING)) {
                meanwhile.add(one.getType().toShortString() + " " + begun);
            }
        }
    }

    private State state() {
        return foe instanceof FacesOff one ? one.faceOff().state() : State.NONE;
    }

    private String begun(Mob one) {
        FoeMove move = FoeMove.of(one);
        return move == null || move.staggered() || Integer.valueOf(move.start()).equals(last.put(one.getId(), move.start())) ? null : move.id();
    }

    private Scene scene(String name) {
        return new Scene("face-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            forget();
            t.server(p -> {
                p.serverLevel().setDayTime(18000);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 300, 0, false, false));
                return null;
            });
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.pitch = 0;
        });
    }

    private void forget() {
        foe = null;
        pack.clear();
        states.clear();
        since.clear();
        made.clear();
        meanwhile.clear();
        last.clear();
        hits.clear();
        shown.clear();
        stop = null;
        looked = 0;
        now = State.NONE;
        won = false;
        cancelled = false;
        posture = 1;
        madeToWin = 0;
    }

    /** A new one that goes for the player, who is where scenes begin. */
    private void fresh(EntityType<? extends CandleSoldier> type, double ahead) {
        t.server(p -> {
            if (foe != null) {
                foe.discard();
            }
            pack.forEach(Mob::discard);
            p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
            p.invulnerableTime = 0;
            return null;
        });
        t.player().setDeltaMovement(0, 0, 0);
        forget();
        CandleSoldier mob = t.spawn(type, ahead, 0, true);
        t.server(p -> {
            mob.setTarget(p);
            foe = mob;
            return null;
        });
    }

    /** The enemy, the guard, and the wait until it takes it. */
    private Scene begins(Scene scene, int at, EntityType<? extends CandleSoldier> type) {
        return scene.at(at, () -> {
            fresh(type, AHEAD);
            t.press(keys.keyUse);
        }).until(at + ON, "it takes it", 80, () -> t.server(p -> states.contains(State.WALKING)));
    }

    private FoeMove move() {
        return foe != null && t.mc.level.getEntity(foe.getId()) instanceof LivingEntity e ? FoeMove.of(e) : null;
    }

    /** A picture the first time that this blow is so many ticks from landing on this screen. */
    private void picture(String blow, int left, String name) {
        FoeMove move = move();
        if (move != null && move.id().equals(blow) && move.windup() - move.elapsed(t.mc.level.getEntity(foe.getId()), 0) <= left && shown.add(name)) {
            t.shot(name);
        }
    }

    private String duel() {
        return foe instanceof FacesOff one ? one.faceBlow().id() : "";
    }

    private String feint() {
        return foe instanceof FacesOff one ? one.faceFeint() : "";
    }

    private void pictures() {
        picture(feint(), 2, "feint");
        picture(duel(), 9, "blow-begins");
        picture(duel(), 4, "blow-warns");
        picture(duel(), -2, "blow-lands");
    }

    private List<State> went() {
        return t.server(p -> List.copyOf(states));
    }

    /** It has struck, nobody has won and nobody has left, and it has not taken another. */
    private boolean lost() {
        List<State> all = went();
        return all.contains(State.STRIKING) && !all.contains(State.WON) && !all.contains(State.CANCELLED) && all.getLast() == State.NONE
                && all.stream().filter(s -> s == State.WALKING).count() == 1;
    }

    /** One or two feints and the blow, and nothing else. */
    private boolean asPlanned() {
        List<String> all = t.server(p -> List.copyOf(won ? made.subList(0, madeToWin) : made));
        return (all.size() == 2 || all.size() == 3) && all.getLast().equals(duel()) && all.subList(0, all.size() - 1).stream().allMatch(feint()::equals);
    }

    // When.

    /** Nineteen ticks are not enough and twenty are. */
    private Scene ticks() {
        long[] took = new long[2];
        return scene("ticks").at(0, () -> {
            fresh(CandleEntities.CANDLE.get(), AHEAD);
            t.server(p -> {
                stopAt = FaceOff.ACCEPTED - 1;
                stop = who -> {
                    took[0] = looked;
                    who.teleportTo(who.serverLevel(), t.x + 0.6, t.y, t.z, 0, 0);
                };
                return null;
            });
            t.press(keys.keyUse);
        }).until(2, "they have stood there for nineteen", 80, () -> t.server(p -> stop == null)).at(5, () -> {
            t.check("with nineteen it does not take it", took[0] == 19 && !went().contains(State.WALKING), took[0] + ", " + went());
            t.shot("moved");
        }).until(6, "with twenty more it does", 60, () -> t.server(p -> states.contains(State.WALKING))).at(7, () -> {
            long asked = t.server(p -> since.get(states.indexOf(State.WALKING)) - since.get(states.indexOf(State.WALKING) - 1));
            t.check("on the twentieth", asked == FaceOff.ACCEPTED - 1, asked + " after the first");
            t.shot("taken");
        }).at(10, () -> t.release(keys.keyUse)).at(20, () -> t.server(p -> {
            foe.discard();
            return null;
        })).at(24, () -> t.check("whoever is gone leaves no bars behind", FaceOffSign.mob() == -1, FaceOffSign.mob())).at(36, () -> {
            t.check("and they go out", FaceOffSign.shown() == 0, FaceOffSign.shown());
            t.shot("gone");
        }).at(38, () -> {
            fresh(CandleEntities.CANDLE.get(), AHEAD);
            t.press(keys.keyUse);
        }).at(52, () -> t.release(keys.keyUse)).at(60, () -> t.check("nor whoever lets go of the guard before", !went().contains(State.WALKING), went()));
    }

    /** From four to eight blocks, and neither nearer nor further. */
    private Scene distances() {
        Scene scene = scene("distances");
        double[] far = {3.9, 4, 8, 8.1};
        for (int i = 0; i < far.length; i++) {
            double away = far[i];
            boolean takes = away >= FaceOff.NEAREST && away <= FaceOff.FARTHEST;
            int at = 40 * i;
            scene.at(at, () -> {
                fresh(CandleEntities.CANDLE.get(), away);
                t.server(p -> { // Or it would be somewhere else before it has looked.
                    foe.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                    return null;
                });
                t.press(keys.keyUse);
            }).at(at + 36, () -> {
                t.shot(("at-" + away).replace('.', '_'));
                t.check("from " + away + (takes ? ", it takes it" : ", it does not"), went().contains(State.WALKING) == takes, went());
            });
        }
        return scene.at(40 * far.length, () -> t.release(keys.keyUse));
    }

    // How it ends.

    /** What the player sees of it, and the parry of the true blow. */
    private Scene wins(String name, EntityType<? extends CandleSoldier> type) {
        List<Float> seen = new ArrayList<>();
        return begins(scene(name + "-wins"), 0, type).at(ON + 1, () -> {
            t.release(keys.keyUse); // A parry is pressed again.
            Reflex.to(foe.getId(), duel(), Move.GUARD, 1);
            t.check("its sound", t.heard(SoundEvents.LODESTONE_COMPASS_LOCK), "");
            t.check("the bars are for it", FaceOffSign.mob() == foe.getId(), FaceOffSign.mob());
        }).at(ON + 9, () -> t.shot("bars")).at(ON + 24, () -> t.shot("comes")).during(ON + 25, OVER, () -> {
            pictures();
            if (won && shown.add("won")) {
                seen.addAll(hits);
                t.shot("won");
            }
        }).at(OVER + 1, () -> {
            t.check("a feint or two, and then the blow", asPlanned(), made);
            t.check("a parry of the blow wins it", won && seen.isEmpty(), went() + ", " + seen);
            if (foe instanceof CandleSergeant) {
                t.check("half of its posture, and no more", foe.isAlive() && Math.abs(posture - 0.5f) < 0.02f, posture);
            } else {
                t.check("and it falls", !foe.isAlive(), foe.getHealth());
            }
            t.check("the bars are gone", FaceOffSign.shown() == 0, FaceOffSign.shown());
        });
    }

    /** Whoever only looks takes that blow, once, and the fight goes on. Seen from the side. */
    private Scene hit(String name, EntityType<? extends CandleSoldier> type, float wanted) {
        return begins(scene(name + "-hits"), 0, type).at(ON + 1, () -> {
            t.release(keys.keyUse);
            t.film(new Vec3(t.x - 4.4, t.y + 1.7, t.z + 0.8), new Vec3(t.x, t.y + 1.1, t.z + 1.3));
        }).during(ON + 2, OVER, () -> {
            pictures();
            if (!hits.isEmpty() && shown.add("over")) {
                t.check("a feint or two, and then the blow", asPlanned(), made);
                t.check("it takes " + wanted, hits.size() == 1 && Math.abs(hits.getFirst() - wanted) < 0.01f, hits);
            }
        }).at(OVER + 1, () -> t.check("lost, and there is no second one", lost() && shown.contains("over"), went()));
    }

    /** The main danger: somebody who takes the feint for the blow. The feint does nothing to them; the blow finds them open. */
    private Scene hasty() {
        return begins(scene("hasty"), 0, CandleEntities.CANDLE.get()).at(ON + 1, () -> {
            t.release(keys.keyUse);
            Reflex.to(foe.getId(), CandleBlows.CANDLE_FEINT, Move.GUARD, 3);
            t.film(new Vec3(t.x - 4.4, t.y + 1.7, t.z + 0.8), new Vec3(t.x, t.y + 1.1, t.z + 1.3));
        }).during(ON + 2, OVER, () -> {
            pictures();
            if (move() != null && move().id().equals(CandleBlows.CANDLE_DUEL.id()) && shown.add("before")) {
                t.check("the feint takes nothing and ends nothing", hits.isEmpty() && now == State.STRIKING, hits + ", " + went());
            }
        }).at(OVER + 1, () -> t.check("the blow does", lost() && !hits.isEmpty() && Math.abs(hits.getFirst() - 8) < 0.01f, went() + ", " + hits));
    }

    /** A guard that never comes down stops the blow and wins nothing. */
    private Scene held() {
        return begins(scene("held"), 0, CandleEntities.CANDLE.get()).during(ON + 2, OVER, () -> {
            pictures();
            if (shown.contains("blow-lands") && now == State.NONE && shown.add("over")) {
                t.check("nothing is lost and nothing is won", foe.isAlive() && hits.isEmpty(), hits);
                t.release(keys.keyUse);
            }
        }).at(OVER + 1, () -> t.check("it is over", lost() && shown.contains("over"), went()));
    }

    /** Every way of leaving it, and none has a price. */
    private Scene leaves() {
        Scene scene = scene("leaves");
        int every = 170;
        List<String> how = List.of("a step aside", "an attack", "somebody else wounds it", "a dash with the blow on its way");
        for (int i = 0; i < how.size(); i++) {
            int me = i;
            int at = i * every;
            begins(scene, at, CandleEntities.CANDLE.get()).at(at + ON + 1, () -> t.release(keys.keyUse)).at(at + ON + 14, () -> {
                switch (me) {
                    case 0 -> t.press(keys.keyLeft);
                    case 1 -> t.tap(keys.keyAttack);
                    case 2 -> t.server(p -> foe.hurt(foe.damageSources().generic(), 1));
                    default -> Reflex.to(foe.getId(), duel(), Move.DASH, 5);
                }
            }).at(at + ON + 19, () -> {
                t.release(keys.keyLeft);
                if (me < 3) {
                    t.shot("left-" + me);
                    t.check(how.get(me) + " ends it, without a blow", now == State.NONE && !went().contains(State.STRIKING) && !made.contains(duel()) && hits.isEmpty(), went() + ", " + made);
                }
            }).during(at + ON + 20, at + ON + 110, () -> {
                if (me == 3 && cancelled && shown.add("cancelled")) {
                    t.shot("dashed");
                    t.check(how.get(3) + " ends it, without a blow", hits.isEmpty() && !went().contains(State.WON), went() + ", " + hits);
                }
            }).at(at + ON + 111, () -> t.check(how.get(me) + ": the bars went out", FaceOffSign.shown() == 0 && (me != 3 || shown.contains("cancelled")), went()));
        }
        return scene;
    }

    /** Nobody else begins a blow until it is over, and the common ones step back from whoever wins. */
    private Scene others() {
        double[] now = new double[3];
        return begins(scene("others"), 0, CandleEntities.CANDLE.get()).at(ON + 1, () -> {
            t.release(keys.keyUse);
            Reflex.to(foe.getId(), duel(), Move.GUARD, 1);
            List<Mob> three = List.of(t.spawn(CandleEntities.CANDLE.get(), 5, 3, true), t.spawn(EntityType.ZOMBIE, 5, -3, true),
                    t.spawn(CandleEntities.ARCHER.get(), 9, 2, true));
            t.server(p -> {
                three.forEach(m -> m.setTarget(p));
                pack.addAll(three);
                return null;
            });
            t.film(new Vec3(t.x - 1, t.y + 7, t.z - 5), new Vec3(t.x, t.y + 0.5, t.z + 3));
            was = null;
        }).at(ON + 25, () -> t.shot("they-wait")).during(ON + 26, OVER, () -> {
            pictures();
            if (was == null && won) {
                was = t.server(p -> pack.stream().mapToDouble(m -> m.distanceTo(p)).toArray());
            } else if (was != null && now[0] == 0 && t.server(p -> p.serverLevel().getGameTime() - since.get(states.indexOf(State.WON))) >= 18) {
                System.arraycopy(t.server(p -> pack.stream().mapToDouble(m -> m.distanceTo(p)).toArray()), 0, now, 0, 3);
                t.shot("they-step-back");
            }
        }).at(OVER + 1, () -> {
            t.check("nobody else begins a blow", meanwhile.isEmpty() && won, meanwhile + ", " + went());
            t.check("the common soldier steps back", was != null && now[0] > was[0] + 0.8, was == null ? "" : was[0] + " to " + now[0]);
        });
    }

    /** With the guard switched off in the world, it is won with a perfect step. */
    private Scene guardless() {
        Scene scene = scene("guardless").at(-9, () -> ArenaSettings.guard(false)).at(0, () -> fresh(CandleEntities.CANDLE.get(), AHEAD))
                .until(ON, "it takes it from whoever stands there", 80, () -> t.server(p -> states.contains(State.WALKING)))
                .at(ON + 1, () -> Reflex.to(foe.getId(), duel(), Move.DASH, 2));
        return scene.during(ON + 2, OVER, () -> {
            pictures();
            if (won && shown.add("won")) {
                t.shot("won");
            }
        }).at(OVER + 1, () -> t.check("a perfect step wins it", won && hits.isEmpty() && !foe.isAlive(), went() + ", " + hits));
    }

    /** An archer never does, and nobody takes it from whoever has struck first. */
    private Scene refused() {
        return scene("refused").at(0, () -> {
            fresh(CandleEntities.ARCHER.get(), AHEAD);
            t.press(keys.keyUse);
        }).at(40, () -> {
            t.check("an archer goes on shooting", !FaceOff.accepts(foe) && foe instanceof CandleArcher && FaceOffSign.mob() == -1 && !made.isEmpty(), made);
            t.release(keys.keyUse);
        }).at(44, () -> {
            fresh(CandleEntities.SERGEANT.get(), AHEAD);
            t.server(p -> foe.hurt(foe.damageSources().playerAttack(p), 1));
            t.press(keys.keyUse);
        }).at(84, () -> {
            t.check("whoever has been hurt does not take it", FaceOff.accepts(foe) && !went().contains(State.WALKING), went());
            t.release(keys.keyUse);
        });
    }

    /** A blow at one that knew of nobody is a blow too, although it had no target yet. */
    private Scene struckFirst() {
        return scene("struck-first").at(0, () -> {
            fresh(CandleEntities.CANDLE.get(), AHEAD);
            t.server(p -> {
                foe.setTarget(null);
                foe.hurt(foe.damageSources().playerAttack(p), 1);
                return null;
            });
            t.press(keys.keyUse);
        }).at(50, () -> {
            t.release(keys.keyUse);
            t.check("whoever strikes first is not offered a duel", !went().contains(State.WALKING), went());
        });
    }

    /** Where it cannot get to them it would keep everybody else away for nothing. */
    private Scene high() {
        return scene("high").at(-9, () -> ArenaSettings.bell(false)).at(0, () -> {
            pillar(Blocks.STONE);
            fresh(CandleEntities.SERGEANT.get(), 5);
            t.server(p -> {
                p.teleportTo(p.serverLevel(), t.x, t.y + 3, t.z, 0, 0);
                return null;
            });
            t.film(new Vec3(t.x - 7, t.y + 3, t.z + 2), new Vec3(t.x, t.y + 2, t.z + 2));
            t.press(keys.keyUse);
        }).shots(t, 60).at(260, () -> {
            t.release(keys.keyUse);
            t.check("nobody duels with a player who stands high", !went().contains(State.WALKING), went());
            pillar(Blocks.AIR);
        }).at(262, () -> { });
    }

    private void pillar(Block block) {
        t.server(p -> {
            for (int i = 0; i < 3; i++) {
                p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x, t.y + i, t.z), block.defaultBlockState());
            }
            return null;
        });
    }

    /** The silence takes the voices of the others away, but not the one warning of somebody who takes no turns. */
    private Scene creeper() {
        return begins(scene("creeper"), 0, CandleEntities.CANDLE.get()).at(ON + 1, () -> {
            t.forgetSounds();
            t.server(p -> {
                p.serverLevel().playSound(null, t.x, t.y, t.z - 6, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 1, 1);
                Creeper one = EntityType.CREEPER.create(p.serverLevel());
                one.moveTo(t.x, t.y, t.z - 6, 0, 0);
                p.serverLevel().addFreshEntity(one);
                one.ignite();
                pack.add(one);
                return null;
            });
        }).at(ON + 9, () -> {
            t.check("no other voice", !t.heard(SoundEvents.ZOMBIE_AMBIENT) && FaceOffSign.mob() == foe.getId(), FaceOffSign.mob());
            t.check("a creeper about to blow up is heard", t.heard(SoundEvents.CREEPER_PRIMED), "");
            t.server(p -> {
                pack.forEach(Mob::discard);
                return null;
            });
            t.release(keys.keyUse);
        });
    }

    /** Without the new core there is nothing of this. */
    private Scene off() {
        return scene("off").at(-9, () -> ArenaSettings.newCore(false)).at(0, () -> {
            fresh(CandleEntities.CANDLE.get(), AHEAD);
            t.press(keys.keyUse);
        }).at(60, () -> {
            t.release(keys.keyUse);
            t.check("it fights as anybody", went().equals(List.of(State.NONE)) && FaceOffSign.mob() == -1, went());
        });
    }

    /** The second player, four ticks away there and back, faces one off and wins it by what they see. */
    private Scene pair() {
        int from = 190; // Until the server knows how far away they are.
        int over = from + OVER;
        boolean[] sign = new boolean[1];
        return new Scene("pair-face-off").at(-10, () -> {
            ArenaSettings.newCore(true);
            t.other().play(o -> ArenaSettings.newCore(true));
            forget();
            t.delay(2, 2);
            t.server(p -> {
                p.serverLevel().setDayTime(18000);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 300, 0, false, false));
                return null;
            });
            t.other().server(p -> {
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            t.film(new Vec3(t.x + Other.LEFT + 5, t.y + 1.8, t.z + 1.5), new Vec3(t.x + Other.LEFT, t.y + 1, t.z + 1.5));
        }).at(from, () -> {
            CandleSoldier mob = t.spawn(CandleEntities.CANDLE.get(), AHEAD, Other.LEFT, true);
            t.server(p -> {
                p.teleportTo(p.serverLevel(), t.x - 14, t.y, t.z, 0, 0);
                return null;
            });
            t.other().server(p -> {
                mob.setTarget(p);
                foe = mob;
                return null;
            });
            t.other().play(o -> o.press(o.mc.options.keyUse));
        }).until(from + ON, "it takes it", 100, () -> t.server(p -> states.contains(State.WALKING))).at(from + ON + 1, () -> {
            int id = foe.getId();
            t.other().play(o -> {
                o.release(o.mc.options.keyUse);
                Reflex.to(id, "candle_duel", Move.GUARD, 1);
            });
        }).at(from + ON + 12, () -> {
            int id = foe.getId();
            sign[0] = t.other().ask(o -> FaceOffSign.mob() == id && FaceOffSign.shown() == 1);
            t.check("their bars are up, and the first player has none", sign[0] && FaceOffSign.mob() == -1, sign[0] + ", " + FaceOffSign.mob());
            t.other().shot("bars");
        }).during(from + ON + 13, over, () -> {
            pictures();
            if (won && shown.add("won")) {
                t.shot("won");
            }
        }).at(over + 1, () -> {
            float health = t.other().server(LivingEntity::getHealth);
            t.check("the parry they made by what they saw wins it", won && health == 20 && !foe.isAlive(), went() + ", " + health + ", " + made);
        });
    }
}
