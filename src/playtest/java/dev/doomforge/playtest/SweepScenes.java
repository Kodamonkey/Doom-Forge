package dev.doomforge.playtest;

import dev.doomforge.config.FoeConfig;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.config.SwornConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.StrikeGoal;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.WaitTurnGoal;
import dev.doomforge.foe.client.ThreatArcs;
import dev.doomforge.foe.core.Against;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowCue;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.FoeKind;
import dev.doomforge.foe.core.FoeRules;
import dev.doomforge.foe.core.FoeTable;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.rival.Oren;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.OrenBlows;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** The five high sweeps, what is drawn of a blow before it lands, the feint, and what enemies do about somebody above or behind them. */
final class SweepScenes {
    private static final int APART = 44;
    private static final float WHOLE = 20;
    private static final double AWAY = 1.9;
    /** Within reach without a step forward. */
    private static final double CLOSE = 1.3;
    /** Behind where scenes begin: room to run before the slide. */
    private static final double RUN_UP = 3.4;

    /** Who, with what in its hand, and the blow it makes with the settings of now. */
    private enum Who {
        ZOMBIE(EntityType.ZOMBIE, null, () -> wild(FoeKind.ZOMBIE)),
        VINDICATOR(EntityType.VINDICATOR, Items.IRON_AXE, () -> wild(FoeKind.VINDICATOR)),
        WITHER(EntityType.WITHER_SKELETON, Items.STONE_SWORD, () -> wild(FoeKind.WITHER_SKELETON)),
        KNIGHT(null, null, () -> KnightBlows.chain(RivalConfig.knight(), 3).blows().get(1)),
        OREN(null, null, () -> OrenBlows.four(SwornConfig.oren()).blows().get(1));

        final EntityType<? extends Mob> type;
        final Item weapon;
        final Supplier<Blow> blow;

        Who(EntityType<? extends Mob> type, Item weapon, Supplier<Blow> blow) {
            this.type = type;
            this.weapon = weapon;
            this.blow = blow;
        }

        /** The last blow of its attack is the high one. */
        private static Blow wild(FoeKind kind) {
            double reach = FoeRules.reach(0.6, kind.extraReach());
            Attack attack = FoeConfig.highSweeps() ? kind.sweeping(kind.windup(), kind.recovery(), reach, true)
                    : kind.attack(kind.windup(), kind.recovery(), reach);
            return attack.blows().getLast();
        }
    }

    private enum Move { STAND, CROUCH, JUMP, ROLL, SLIDE }

    private record Try(Who who, Move move) {}

    private final Playtest t;
    private final Options keys;
    private final Map<Try, Float> took = new LinkedHashMap<>();
    private final Map<Try, String> state = new LinkedHashMap<>();
    /** The blows it has begun, one after another. */
    private final List<String> made = new ArrayList<>();
    private final List<Mob> pack = new ArrayList<>();
    private Mob foe;
    private int lastElapsed;
    private boolean pressed;
    private float hurt;
    private int seen;
    private int hits;
    private float yaw;
    private float mostTurned;

    SweepScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (t.playing("sweep-") && e.getEntity() instanceof ServerPlayer p) {
                hurt += e.getNewDamage();
                hits++;
                p.setHealth(p.getMaxHealth());
            }
        });
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c1", List.of(high(), switchedOff(), today().tags("c0"), oneInThree(), noneToday().tags("c0"),
                cues(), gestures(), feint(), behind(true), behind(false).tags("c0"), above(), aboveToday().tags("c0"), answersUp(), aboveOthers(),
                lower()));
    }

    // Helpers.

    private Scene scene(String name, boolean newCore) {
        return new Scene("sweep-" + name).at(-10, () -> {
            ArenaSettings.newCore(newCore);
            took.clear();
            state.clear();
            made.clear();
            pack.clear();
            foe = null;
            lastElapsed = 0;
            seen = 0;
            hurt = 0;
            t.server(p -> {
                p.serverLevel().setDayTime(18000);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 300, 0, false, false));
                return null;
            });
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
    }

    private void letGo() {
        List.of(keys.keyUp, keys.keyShift, keys.keyJump).forEach(t::release);
        t.player().setSprinting(false);
    }

    private void place(double ahead) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y, t.z + ahead, 0, 0);
            p.invulnerableTime = 0;
            p.setHealth(WHOLE);
            p.removeEffect(MobEffects.WITHER);
            return null;
        });
        t.player().setDeltaMovement(0, 0, 0);
        hurt = 0;
        pressed = false;
    }

    private void gone() {
        if (foe != null) {
            t.server(p -> {
                foe.discard();
                return null;
            });
        }
        foe = null;
    }

    private Mob make(ServerLevel level, Who who) {
        return switch (who) {
            case KNIGHT -> new ArenaDefenceScenes.Doll(level); // With its sword out, as in any fight.
            case OREN -> new Oren(RivalEntities.OREN.get(), level) {
                @Override
                protected void customServerAiStep() {}

                @Override
                protected void registerGoals() {}
            };
            default -> who.type.create(level);
        };
    }

    /** It does nothing by itself. */
    private Mob doll(Who who, double ahead) {
        return t.server(p -> {
            Mob mob = make(p.serverLevel(), who);
            if (who.weapon != null) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(who.weapon));
            }
            mob.setPersistenceRequired();
            mob.moveTo(t.x, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            mob.goalSelector.removeAllGoals(g -> true);
            mob.targetSelector.removeAllGoals(g -> true);
            mob.setAggressive(who == Who.VINDICATOR); // Minecraft draws its axe only then.
            return mob;
        });
    }

    private void start(Attack attack) {
        t.server(p -> Strikes.of(foe).start(attack, p));
    }

    private FoeMove shown() {
        return foe != null && t.mc.level.getEntity(foe.getId()) instanceof LivingEntity e ? FoeMove.of(e) : null;
    }

    private float shownFor() {
        return shown().elapsed(t.mc.level.getEntity(foe.getId()), 0);
    }

    /** Ticks until this client sees it land, or a lot. */
    private int left() {
        FoeMove move = shown();
        return move == null ? 99 : move.windup() - (int) shownFor() - 1;
    }

    // The five of them, and what goes under.

    private void tries(Scene scene, List<Move> moves) {
        int at = 0;
        for (Who who : Who.values()) {
            for (Move move : moves) {
                one(scene, at, new Try(who, move));
                at += APART;
            }
        }
    }

    private void one(Scene scene, int at, Try one) {
        boolean runs = one.move == Move.SLIDE;
        String name = (one.who + "-" + one.move).toLowerCase();
        scene.at(at, () -> {
            letGo();
            gone();
            place(runs ? -RUN_UP : 0);
            foe = doll(one.who, AWAY);
            t.film(new Vec3(t.x - 4.2, t.y + 1.5, t.z + 0.6), new Vec3(t.x, t.y + 0.9, t.z + 0.9));
        }).at(at + 6, () -> {
            start(Attack.of(one.who.blow.get()));
            if (one.move == Move.CROUCH) {
                t.press(keys.keyShift);
            }
        }).during(at + 7, at + 40, () -> {
            if (runs && !pressed) {
                // From where it began, whoever runs gets there in some ten ticks.
                if (left() <= 11) {
                    t.press(keys.keyUp);
                    t.player().setSprinting(true);
                }
            }
            int early = switch (one.move) {
                case ROLL -> 2; // Low from the tick after it is asked for, and for four.
                case SLIDE -> 4;
                case JUMP -> 5;
                default -> -99;
            };
            if (!pressed && left() <= early) {
                pressed = true;
                switch (one.move) {
                    case ROLL -> {
                        t.press(keys.keyUp); // Towards it: to a side they would leave its reach, and that would prove nothing.
                        t.tap(keys.keyShift);
                    }
                    case SLIDE -> t.tap(keys.keyShift);
                    case JUMP -> t.tap(keys.keyJump);
                    default -> {
                    }
                }
            }
            t.server(p -> {
                p.removeEffect(MobEffects.WITHER); // It would go on hurting in the next try.
                Strikes strikes = Strikes.of(foe);
                if (strikes.busy() && strikes.elapsed() <= strikes.blow().windup()) {
                    state.put(one, String.format("%.2f tall, %.2f up, %.2f away", p.getBbHeight(), p.getY() - t.y,
                            Math.hypot(p.getX() - foe.getX(), p.getZ() - foe.getZ())));
                }
                return null;
            });
            if (left() == 0 || left() == -1 && one.move == Move.ROLL) {
                t.shot(name + (left() == 0 ? "" : "-b"));
            }
        }).at(at + 41, () -> {
            took.put(one, hurt);
            letGo();
        });
    }

    private float took(Who who, Move move) {
        return took.getOrDefault(new Try(who, move), -1f);
    }

    private String how(Who who, Move move) {
        return took(who, move) + ", " + state.get(new Try(who, move));
    }

    /** Rolling and sliding, nothing; crouching and jumping, the same as standing. */
    private Scene high() {
        Scene scene = scene("high", true);
        tries(scene, List.of(Move.values()));
        int end = Who.values().length * Move.values().length * APART;
        return scene.at(end, () -> {
            gone();
            for (Who who : Who.values()) {
                float whole = took(who, Move.STAND);
                t.check(who + " hurts whoever stands", whole > 0, how(who, Move.STAND));
                for (Move move : List.of(Move.CROUCH, Move.JUMP)) {
                    t.check(who + ": " + move + " is not enough", took(who, move) == whole, how(who, move));
                }
                for (Move move : List.of(Move.ROLL, Move.SLIDE)) {
                    t.check(who + ": " + move + " goes under it", took(who, move) == 0, how(who, move));
                }
            }
        });
    }

    /** The new core without them: the same rolls and slides, at the same moment, save nobody. */
    private Scene switchedOff() {
        Scene scene = scene("high-off", true).at(-9, () -> ArenaSettings.highSweeps(false));
        tries(scene, List.of(Move.ROLL, Move.SLIDE));
        return scene.at(Who.values().length * 2 * APART, () -> {
            gone();
            for (Who who : Who.values()) {
                for (Move move : List.of(Move.ROLL, Move.SLIDE)) {
                    t.check(who + ": " + move + " under a blow from the ground up is hurt", took(who, move) > 0, how(who, move));
                }
            }
        });
    }

    /** Without the new core nobody rolls, and the blows are those of the first version. */
    private Scene today() {
        Scene scene = scene("high-today", false);
        tries(scene, List.of(Move.STAND, Move.JUMP));
        return scene.at(Who.values().length * 2 * APART, () -> {
            gone();
            for (Who who : Who.values()) {
                t.check(who + " hurts", took(who, Move.STAND) > 0 && took(who, Move.JUMP) == took(who, Move.STAND),
                        how(who, Move.STAND) + "; " + how(who, Move.JUMP));
                t.check(who + " has no high blow", BlowCue.of(who.blow.get()) == BlowCue.PLAIN && who.blow.get().shape().from() == 0,
                        who.blow.get());
            }
        });
    }

    // With their own wits.

    private void fights(Who who, double ahead) {
        foe = t.server(p -> {
            Mob mob = who.type.create(p.serverLevel());
            if (who.weapon != null) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(who.weapon));
            }
            mob.setPersistenceRequired();
            mob.moveTo(t.x, t.y, t.z + ahead, 180, 0);
            p.serverLevel().addFreshEntity(mob);
            mob.setTarget(p);
            return mob;
        });
        made.clear();
        lastElapsed = 0;
    }

    /** Writes down each blow as it begins, and keeps the player where they were. */
    private void watch() {
        t.server(p -> {
            Strikes strikes = Strikes.of(foe);
            int elapsed = strikes.busy() ? strikes.elapsed() : 0;
            if (elapsed > 0 && (lastElapsed == 0 || elapsed < lastElapsed)) {
                made.add(strikes.blow().id());
            }
            lastElapsed = elapsed;
            if (!strikes.busy() && p.position().distanceTo(new Vec3(t.x, t.y, t.z)) > 0.5) {
                p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
            }
            p.removeEffect(MobEffects.WITHER);
            return null;
        });
        if (left() == 1 && shown().cue() == BlowCue.SWEEP_HIGH && seen < 6) {
            seen++;
            t.shot(shown().id() + seen);
        }
    }

    private Scene oneInThree() {
        return scene("high-fights", true).at(-9, () -> t.orbit(60, 10, 5)).at(0, () -> fights(Who.ZOMBIE, 2)).during(1, 460, this::watch).at(461, () -> {
            int rounds = made.size() / 3;
            boolean right = rounds >= 3;
            for (int i = 0; i < rounds; i++) {
                List<String> round = made.subList(i * 3, i * 3 + 3);
                right &= round.stream().filter("zombie_wide"::equals).count() == 1 && round.getFirst().equals("zombie_swing");
            }
            t.check("one blow of a zombie in three is wide, and never the first", right, made);
            gone();
            place(0);
            seen = 0;
            fights(Who.WITHER, 2);
        }).during(462, 560, this::watch).at(561, () -> {
            t.check("a wither skeleton always sweeps", made.size() >= 2 && made.stream().allMatch("wither_sweep"::equals), made);
            gone();
            place(0);
            seen = 0;
            fights(Who.VINDICATOR, 2);
        }).during(562, 660, this::watch).at(661, () -> {
            t.check("a vindicator strikes twice", made.size() >= 2 && made.getFirst().equals("vindicator_first")
                    && made.get(1).equals("vindicator_second"), made);
            gone();
        });
    }

    private Scene noneToday() {
        return scene("high-fights-today", false).at(0, () -> fights(Who.ZOMBIE, 2)).during(1, 230, () -> {
            watch();
            FoeMove move = shown();
            if (move != null && move.phase(t.mc.level.getEntity(foe.getId()), 0) == StrikePhase.WINDUP && move.elapsed(foe, 0) == 8 && seen == 0) {
                seen++;
                t.shot("no-drawing");
            }
        }).at(231, () -> {
            t.check("a zombie always strikes in the same way", made.size() >= 4 && made.stream().allMatch("zombie_swing"::equals), made);
            gone();
        });
    }

    // What is drawn.

    private Scene cues() {
        Map<String, Blow> drawn = new LinkedHashMap<>();
        Blow plain = Blow.of("test_plain", 20, 8, 2.4);
        drawn.put("plain", plain);
        drawn.put("thrust", plain.shape(BlowShape.line(3, 0.9)));
        drawn.put("thrust-red", plain.shape(BlowShape.line(3, 0.9)).power(BlowPower.UNSTOPPABLE));
        drawn.put("low", plain.shape(BlowShape.cone(3, 140).upTo(0.6)));
        drawn.put("low-red", plain.shape(BlowShape.cone(3, 140).upTo(0.6)).power(BlowPower.UNSTOPPABLE));
        drawn.put("high", plain.shape(BlowShape.cone(3, 140).above(BlowShape.HIGH_SWEEP)));
        drawn.put("ring", plain.shape(BlowShape.around(3).upTo(0.6)).power(BlowPower.STRONG));
        Map<String, BlowCue> got = new LinkedHashMap<>();
        Scene scene = scene("cues", true).at(-9, () -> {
            t.view(CameraType.FIRST_PERSON);
            t.pitch = 12;
        });
        int at = 0;
        for (Map.Entry<String, Blow> each : drawn.entrySet()) {
            scene.at(at, () -> {
                gone();
                place(0);
                foe = doll(Who.WITHER, 2.6);
            }).at(at + 5, () -> start(Attack.of(each.getValue()))).at(at + 14, () -> {
                t.shot(each.getKey());
                got.put(each.getKey(), shown() == null ? null : shown().cue());
            }).at(at + 22, () -> t.shot(each.getKey() + "-soon"));
            at += 40;
        }
        return scene.at(at, () -> {
            gone();
            for (Map.Entry<String, Blow> each : drawn.entrySet()) {
                t.check(each.getKey() + " is told as it is", got.get(each.getKey()) == BlowCue.of(each.getValue()), got.get(each.getKey()));
            }
        });
    }

    /** The two new ones, from the side and from where the player looks. */
    private Scene gestures() {
        Scene scene = scene("gestures", true);
        int at = 0;
        for (Who who : List.of(Who.ZOMBIE, Who.WITHER)) {
            for (boolean side : new boolean[] {true, false}) {
                String name = who.toString().toLowerCase() + (side ? "-side" : "-front");
                scene.at(at, () -> {
                    gone();
                    place(-1.5);
                    foe = doll(who, AWAY);
                    t.film(side ? new Vec3(t.x - 3.2, t.y + 1.5, t.z + 0.4) : new Vec3(t.x - 0.6, t.y + 1.7, t.z - 1.1),
                            new Vec3(t.x, t.y + 1, t.z + 1.7));
                }).at(at + 6, () -> start(Attack.of(who.blow.get())));
                int lands = at + 6 + (who == Who.ZOMBIE ? 16 : 12);
                for (int tick : new int[] {-9, -4, -1, 0, 1, 2, 4, 8}) {
                    scene.at(lands + tick, () -> t.shot(name + tick));
                }
                at += APART;
            }
        }
        return scene.at(at, this::gone);
    }

    /** From behind: the arc at the edge of the screen waits for the real one. */
    private Scene feint() {
        int[] arcs = new int[2];
        float[] early = new float[1];
        boolean[] told = new boolean[1];
        return scene("feint", true).at(0, () -> {
            t.view(CameraType.FIRST_PERSON);
            foe = doll(Who.ZOMBIE, -AWAY);
            t.server(p -> {
                foe.moveTo(t.x, t.y, t.z - AWAY, 0, 0);
                foe.setYHeadRot(0);
                return null;
            });
        }).at(6, () -> start(Attack.of(Blow.feint("test_feint", 8), Blow.of("zombie_swing", 14, 10, 2)))).during(7, 40, () -> {
            FoeMove move = shown();
            if (move == null) {
                return;
            }
            if (move.feint()) {
                told[0] = true;
                arcs[0] = Math.max(arcs[0], ThreatArcs.shown());
                early[0] = hurt;
                if (shownFor() == 5) {
                    t.shot("feint");
                }
            } else {
                arcs[1] = Math.max(arcs[1], ThreatArcs.shown());
                if (shownFor() == 8) {
                    t.shot("real");
                }
            }
        }).at(41, () -> {
            t.check("the client knows a feint", told[0], told[0]);
            t.check("nothing warns of it", arcs[0] == 0, arcs[0]);
            t.check("nor does it hurt", early[0] == 0, early[0]);
            t.check("the real one warns", arcs[1] > 0, arcs[1]);
            t.check("and hurts", hurt > 0, hurt);
            gone();
        });
    }

    // Behind it and above it.

    /** Somebody passes to its back as it raises its arm. */
    private Scene behind(boolean newCore) {
        return scene(newCore ? "behind" : "behind-today", newCore).at(-9, () -> t.orbit(60, 20, 6)).at(0, () -> foe = doll(Who.ZOMBIE, AWAY))
                .at(6, () -> {
                    mostTurned = 0;
                    yaw = t.server(p -> foe.getYRot());
                    start(FoeKind.ZOMBIE.attack(14, 16, FoeRules.reach(0.6, 0)));
                }).at(8, () -> t.server(p -> {
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z + AWAY + 1.4, 180, 0);
                    return null;
                })).during(9, 24, () -> t.server(p -> {
                    mostTurned = Math.max(mostTurned, Math.abs(Mth.wrapDegrees(foe.getYRot() - yaw)));
                    yaw = foe.getYRot();
                    return null;
                })).shots(t, 12, 16, 20, 22).at(30, () -> {
                    if (newCore) {
                        t.check("it turns twelve degrees a tick, not more", mostTurned > 6 && mostTurned <= 12.1, mostTurned);
                        t.check("and does not reach whoever is at its back", hurt == 0, hurt);
                    } else {
                        t.check("today it turns at once", mostTurned > 20 && hurt > 0, mostTurned + " " + hurt);
                    }
                    gone();
                });
    }

    private void pillar(boolean up) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            Block block = up ? Blocks.STONE : Blocks.AIR;
            for (int i = 0; i < 3; i++) {
                p.level().setBlockAndUpdate(feet.above(i), block.defaultBlockState());
            }
            p.teleportTo(p.serverLevel(), t.x, t.y + (up ? 3 : 0), t.z, 0, 0);
            return null;
        });
    }

    private void zombies() {
        for (int i = 0; i < 4; i++) {
            fights(Who.ZOMBIE, 6 + 0.1 * i);
            pack.add(foe);
            Mob mob = foe;
            int left = i;
            t.server(p -> {
                mob.moveTo(t.x + left * 1.5 - 2, t.y, t.z + 6, 180, 0);
                return null;
            });
        }
    }

    private String distances() {
        return t.server(p -> pack.stream().map(m -> String.format("%.1f", Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ()))).toList()).toString();
    }

    private double average() {
        return t.server(p -> pack.stream().mapToDouble(m -> Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ())).average().orElse(-1));
    }

    private double nearest() {
        return t.server(p -> pack.stream().mapToDouble(m -> Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ())).min().orElse(-1));
    }

    /** They wait for a while under whoever they cannot reach, back away, and come again when they come down. */
    private Scene above() {
        double[] at = new double[3];
        String[] where = new String[3];
        return scene("above", true).at(-9, () -> {
            pillar(true);
            t.orbit(20, 35, 13);
        }).at(0, this::zombies).during(30, 80, () -> at[0] = at[0] == 0 ? nearest() : Math.min(at[0], nearest())).at(260, () -> {
            at[1] = nearest();
            where[1] = distances();
        }).shots(t, 50, 130, 190, 260, 330, 400).at(300, () -> {
            at[1] = Math.min(at[1], nearest());
            where[1] += distances();
        }).at(301, () -> pillar(false)).during(330, 420, () -> at[2] = at[2] == 0 ? nearest() : Math.min(at[2], nearest())).at(421, () -> {
            t.check("first they gather below", at[0] < 2.5, at[0]);
            t.check("then they keep eight blocks away", at[1] > 6.5, where[1]);
            t.check("and come back for whoever comes down", at[2] < 2.5, at[2]);
        });
    }

    private Scene aboveToday() {
        return scene("above-today", false).at(-9, () -> {
            pillar(true);
            t.orbit(20, 35, 13);
        }).at(0, this::zombies).at(260, () -> {
            t.shot("t260");
            t.check("without the new core they stay below", average() < 2.5, distances());
            pillar(false);
        }).at(262, () -> { });
    }

    /** The group keeps away, and whoever can do something about the player up there still does it: a bow, a climber, one that is up there too. */
    private Scene aboveOthers() {
        List<Mob> three = new ArrayList<>();
        Map<String, Integer> did = new LinkedHashMap<>();
        double[] kept = new double[1];
        AttributeModifier rooted = new AttributeModifier(ResourceLocation.fromNamespaceAndPath("doomforge", "test_rooted"), 1,
                AttributeModifier.Operation.ADD_VALUE);
        Scene scene = scene("above-others", true).at(-9, () -> {
            three.clear();
            did.clear();
            roof(Blocks.STONE);
            t.orbit(20, 30, 12);
            t.server(p -> {
                p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).addOrUpdateTransientModifier(rooted);
                return null;
            });
        }).at(0, this::zombies).at(150, () -> kept[0] = nearest());
        List<EntityType<? extends Mob>> types = List.of(EntityType.SKELETON, EntityType.SPIDER, EntityType.ZOMBIE);
        for (int i = 0; i < types.size(); i++) {
            EntityType<? extends Mob> type = types.get(i);
            boolean above = type == EntityType.ZOMBIE;
            int from = 151 + 160 * i;
            scene.at(from, () -> t.server(p -> {
                three.forEach(Mob::discard);
                Mob mob = type.create(p.serverLevel());
                if (type == EntityType.SKELETON) {
                    mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                }
                mob.setPersistenceRequired();
                mob.moveTo(t.x, t.y + (above ? 3 : 0), t.z + (above ? 3 : -7), above ? 180 : 0, 0);
                p.serverLevel().addFreshEntity(mob);
                mob.setTarget(p);
                three.add(mob);
                return null;
            })).during(from + 1, from + 158, () -> t.server(p -> {
                FoeMove move = FoeMove.of(three.getLast());
                if (move != null && !move.staggered() && move.elapsed(three.getLast(), 0) == 3) {
                    did.merge(type.toShortString(), 1, Integer::sum);
                }
                return null;
            })).at(from + 100, () -> t.shot(type.toShortString()));
        }
        return scene.at(151 + 160 * types.size(), () -> {
            t.server(p -> {
                p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).removeModifier(rooted.id());
                return null;
            });
            t.check("the group keeps away", kept[0] > 5, kept[0]);
            t.check("a skeleton goes on shooting", did.getOrDefault("skeleton", 0) > 1, did);
            t.check("a spider climbs and bites", did.getOrDefault("spider", 0) > 0, did);
            t.check("whoever is up there too strikes", did.getOrDefault("zombie", 0) > 1, did);
            roof(Blocks.AIR);
        }).at(153 + 160 * types.size(), () -> { });
    }

    /** Five by nine, three blocks up, with the player near one end. */
    private void roof(Block block) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 6; z++) {
                    for (int y = 0; y < 3; y++) {
                        p.level().setBlockAndUpdate(feet.offset(x, y, z), block.defaultBlockState());
                    }
                }
            }
            p.teleportTo(p.serverLevel(), t.x, t.y + (block == Blocks.AIR ? 0 : 3), t.z, 0, 0);
            return null;
        });
    }

    /** From one block up a high sweep would pass over the head of whoever only stands there: it strikes as it used to. */
    private Scene lower() {
        Map<Who, String> did = new LinkedHashMap<>();
        Map<Who, Boolean> all = new LinkedHashMap<>();
        Scene scene = scene("lower", true).at(-9, () -> {
            did.clear();
            all.clear();
            step(Blocks.STONE);
            t.film(new Vec3(t.x - 3, t.y + 3.6, t.z - 0.9), new Vec3(t.x, t.y + 1.8, t.z + 0.7));
        });
        int at = 0;
        for (Who who : List.of(Who.WITHER, Who.VINDICATOR)) {
            scene.at(at, () -> {
                gone();
                place(0);
                seen = 0;
                hits = 0;
                fights(who, CLOSE);
            }).during(at + 1, at + 100, () -> {
                t.server(p -> {
                    foe.setPos(t.x, t.y + 1, t.z + CLOSE); // Or it would come down into the hole.
                    return null;
                });
                watch();
                if (List.of(0, -1, -3).contains(left()) && seen < 6) { // Two blows, from when they land.
                    t.shot(who.toString().toLowerCase() + ++seen);
                }
            }).at(at + 101, () -> {
                boolean busy = t.server(p -> Strikes.of(foe).busy());
                did.put(who, hits + " hits with " + made);
                all.put(who, hits > 1 && hits >= made.size() - (busy ? 1 : 0));
            });
            at += 103;
        }
        return scene.at(at, () -> {
            did.forEach((who, what) -> t.check("every blow of a " + who.toString().toLowerCase() + " one block up hurts whoever stands", all.get(who), what));
            gone();
            step(Blocks.AIR);
        }).at(at + 2, () -> { });
    }

    /** A floor one block higher all around the player. */
    private void step(Block block) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    if (x != 0 || z != 0) {
                        p.level().setBlockAndUpdate(feet.offset(x, 0, z), block.defaultBlockState());
                    }
                }
            }
            return null;
        });
    }

    /** One of ours whose table has something for whoever stands high: it answers, and the others stay. */
    private Scene answersUp() {
        Blow up = Blow.of("test_up", 16, 14, 6).shape(BlowShape.cone(6, 90).upTo(6)).damage(2).advance(0);
        List<String> did = new ArrayList<>();
        AttributeModifier rooted = new AttributeModifier(ResourceLocation.fromNamespaceAndPath("doomforge", "test_rooted"), 1,
                AttributeModifier.Operation.ADD_VALUE);
        return scene("above-answered", true).at(-9, () -> {
            did.clear();
            pillar(true);
            t.orbit(20, 30, 11);
        }).at(0, () -> {
            zombies();
            Mob ours = pack.getFirst();
            t.server(p -> {
                // Or the first blow throws them down.
                p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).addOrUpdateTransientModifier(rooted);
                ours.goalSelector.removeAllGoals(g -> true);
                ours.goalSelector.addGoal(1, new WaitTurnGoal((PathfinderMob) ours));
                ours.goalSelector.addGoal(2, new StrikeGoal((PathfinderMob) ours, 1, FoeTable.of("test",
                        FoeTable.Row.of(Attack.of(Blow.of("test_low", 14, 14, 1.6)), 1, 0),
                        new FoeTable.Row(Attack.of(up), 0, 6, 1, 20).against(Against.HIGH))));
                return null;
            });
        }).during(1, 260, () -> t.server(p -> {
            Strikes strikes = Strikes.of(pack.getFirst());
            if (strikes.busy() && strikes.elapsed() == 2) {
                did.add(strikes.blow().id());
            }
            return null;
        })).shots(t, 120, 260).at(261, () -> {
            t.server(p -> {
                p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).removeModifier(rooted.id());
                return null;
            });
            t.check("it strikes upwards and with nothing else", !did.isEmpty() && did.stream().allMatch("test_up"::equals), did);
            t.check("and that reaches them", hurt > 0, hurt);
            t.check("while it does, the others stay below", nearest() < 3, distances());
            pillar(false);
        }).at(263, () -> { });
    }
}
