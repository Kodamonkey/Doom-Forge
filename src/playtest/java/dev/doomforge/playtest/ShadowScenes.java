package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.bestiary.BestiaryEntities;
import dev.doomforge.candle.CandleEntities;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.SenseHooks;
import dev.doomforge.foe.client.SenseCues;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Awareness.State;
import dev.doomforge.foe.core.Noise;
import dev.doomforge.foe.core.SenseKind;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.murk.MurkBlocks;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.ruin.EmberTraps;
import dev.doomforge.ruin.core.TrapPlan;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Enemies that see, hear, doubt, shout and search, with {@code stealth.world} on. Husks: they do not burn by day. */
final class ShadowScenes {
    /** One way of being seen from {@code away} blocks. {@code ticks} until it is startled; below 0, never. */
    private record Sight(String what, double away, double off, double up, boolean crouches, boolean runs, boolean grass, int ticks) {
        static Sight of(String what, double away, int ticks) {
            return new Sight(what, away, 0, 0, false, false, false, ticks);
        }

        Sight aside(double degrees) {
            return new Sight(what, away, degrees, up, crouches, runs, grass, ticks);
        }

        Sight raised(double blocks) {
            return new Sight(what, away, off, blocks, crouches, runs, grass, ticks);
        }

        Sight crouching() {
            return new Sight(what, away, off, up, true, runs, grass, ticks);
        }

        Sight running() {
            return new Sight(what, away, off, up, crouches, true, grass, ticks);
        }

        Sight inGrass() {
            return new Sight(what, away, off, up, crouches, runs, true, ticks);
        }
    }

    private static final int SETTLES = 12;
    private static final int NEVER = 60;
    private static final int CLOSE_ENOUGH = 4;

    private final Playtest t;
    /** Of the mobs looked after, when each got to each state for the first time. Written on the server. */
    private final Map<Mob, Map<State, Long>> when = new HashMap<>();
    /** They neither walk nor turn. */
    private final List<Mob> statues = new ArrayList<>();
    /** What to do with a mob this many ticks after it is startled. */
    private int cutAt;
    private Consumer<Mob> cut;

    private Mob foe;
    private Mob other;
    private Vec3 from;
    private long born;
    private double most;

    ShadowScenes(Playtest t) {
        this.t = t;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> watch());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (EntityTickEvent.Pre e) -> before());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (EntityTickEvent.Pre e) -> after());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerTickEvent.Pre e) -> before());
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Pre e) -> after());
    }

    List<Scene> all() {
        return Scene.tagged("sombra", "c1", List.of(byDay(), byNight(), villager(), pillager(), shout(), trap(), heart(), pack(), raid(),
                search(), searchers(), noises(), noisesReal(), low(true), low(false), plunge(), cues(), knight(), everyKind(), cover(), death(), off(), switched(), hundred(),
                ofEach().tags("pair")));
    }

    // ---- What the scenes share

    private void watch() {
        for (Map.Entry<Mob, Map<State, Long>> each : when.entrySet()) {
            Mob mob = each.getKey();
            if (!(mob.level() instanceof ServerLevel level) || level.players().isEmpty()) {
                continue;
            }
            ServerPlayer player = level.players().getFirst();
            each.getValue().putIfAbsent(Alertness.state(mob, player), level.getGameTime());
            Long startled = each.getValue().get(State.STARTLED);
            if (cut != null && startled != null && level.getGameTime() - startled == cutAt) {
                cut.accept(mob);
            }
            most = Math.max(most, Alertness.suspicion(mob, player));
        }
        for (Mob mob : statues) {
            mob.goalSelector.removeAllGoals(goal -> true);
        }
    }

    private void begin() {
        when.clear();
        statues.clear();
        cut = null;
        most = 0;
        ArenaSettings.stealth(Stealth.ALL);
        t.view(CameraType.FIRST_PERSON);
    }

    private void night() {
        change(level -> level.setDayTime(18000));
    }

    private void change(Consumer<ServerLevel> change) {
        t.server(p -> {
            change.accept(p.serverLevel());
            return null;
        });
    }

    private void place(double left, double up, double ahead) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x + left, t.y + up, t.z + ahead, 0, 0);
            return null;
        });
    }

    /** Looking towards the starting point, or with its back to it. */
    private Mob husk(double ahead, double left, boolean faces, boolean statue) {
        return mob(EntityType.HUSK, ahead, left, faces, statue);
    }

    private <T extends Mob> T mob(EntityType<T> type, double ahead, double left, boolean faces, boolean statue) {
        return t.server(p -> {
            T mob = type.create(p.serverLevel());
            float yaw = faces ? 180 : 0;
            mob.setPersistenceRequired();
            mob.moveTo(t.x + left, t.y, t.z + ahead, yaw, 0);
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            mob.goalSelector.removeAllGoals(goal -> statue || goal instanceof RandomStrollGoal || goal instanceof RandomLookAroundGoal);
            p.serverLevel().addFreshEntity(mob);
            when.put(mob, new EnumMap<>(State.class));
            if (statue) {
                statues.add(mob);
            }
            born = p.serverLevel().getGameTime();
            return mob;
        });
    }

    private State state(Mob mob) {
        return t.server(p -> Alertness.state(mob, p));
    }

    private double knows(Mob mob) {
        return t.server(p -> Alertness.suspicion(mob, p));
    }

    private Map<State, Long> since(Mob mob) {
        return t.server(p -> Map.copyOf(when.get(mob)));
    }

    private boolean huntsMe(Mob mob) {
        return t.server(p -> mob.getTarget() == p);
    }

    private void wall(double ahead, int tall, Block block) {
        change(level -> {
            for (int x = -4; x <= 4; x++) {
                for (int y = 0; y < tall; y++) {
                    level.setBlockAndUpdate(BlockPos.containing(t.x + x, t.y + y, t.z + ahead), block.defaultBlockState());
                }
            }
        });
    }

    // ---- What they see

    private Scene byDay() {
        return sights("shadow-sight-day", false, List.of(
                Sight.of("running at 8, straight ahead", 8, 12).running(),
                Sight.of("standing at 16", 16, 30),
                Sight.of("standing at 23", 23, 44),
                Sight.of("standing at 26", 26, -1),
                Sight.of("standing at 2, never sooner than this", 2, 6),
                Sight.of("crouching at 8", 8, 30).crouching(),
                Sight.of("crouching at 13", 13, -1).crouching(),
                Sight.of("crouching in tall grass at 3", 3, 38).crouching().inGrass(),
                Sight.of("crouching in tall grass at 4.5", 4.5, -1).crouching().inGrass(),
                Sight.of("standing in tall grass at 8", 8, 21).inGrass(),
                Sight.of("at 60 degrees to one side, at 8", 8, 30).aside(60),
                Sight.of("at 60 degrees to the other", 8, 30).aside(-60),
                Sight.of("behind, at 3", 3, -1).aside(180),
                Sight.of("on a wall of 7, at 6", 6, -1).raised(7)));
    }

    private Scene byNight() {
        return sights("shadow-sight-night", true, List.of(
                Sight.of("by night, standing at 8", 8, 38),
                Sight.of("by night, standing at 10.5", 10.5, -1),
                Sight.of("by night, crouching at 4", 4, 38).crouching(),
                Sight.of("by night, crouching at 5.5", 5.5, -1).crouching()));
    }

    private Scene sights(String name, boolean dark, List<Sight> sights) {
        Scene scene = new Scene(name).at(-11, () -> {
            begin();
            if (dark) {
                night();
            }
        });
        int at = 0;
        for (Sight sight : sights) {
            int from = at;
            scene.at(from, () -> {
                from(sight);
                if (sight.crouches) {
                    t.press(t.mc.options.keyShift);
                } else {
                    t.release(t.mc.options.keyShift);
                }
            });
            if (sight.runs) {
                scene.during(from, from + SETTLES + sight.ticks + 10, () -> t.server(p -> {
                    p.setSprinting(true);
                    return null;
                }));
            }
            scene.at(from + SETTLES, () -> foe = looker(sight));
            int lasts = sight.ticks < 0 ? NEVER : sight.ticks + 8;
            scene.at(from + SETTLES + 5, () -> t.shot("see-" + from));
            scene.at(from + SETTLES + lasts, () -> {
                Map<State, Long> got = since(foe);
                Long startled = got.get(State.STARTLED);
                if (sight.ticks < 0) {
                    t.check(sight.what + ": it sees nothing", knows(foe) == 0 && startled == null, got + " " + knows(foe));
                } else {
                    long took = startled == null ? -1 : startled - born;
                    t.check(sight.what + ": found out in " + sight.ticks + " ticks", startled != null
                            && Math.abs(took - sight.ticks) <= CLOSE_ENOUGH, took);
                }
                t.server(p -> {
                    when.clear();
                    statues.clear();
                    foe.discard();
                    p.setSprinting(false);
                    return null;
                });
            });
            at = from + SETTLES + lasts + 2;
        }
        return scene.at(at, () -> t.release(t.mc.options.keyShift));
    }

    private void from(Sight sight) {
        change(level -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            for (int y = 0; y < 8; y++) {
                level.setBlock(feet.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (int y = 0; y < sight.up; y++) {
                level.setBlockAndUpdate(feet.above(y), Blocks.STONE.defaultBlockState());
            }
            if (sight.grass) {
                BlockState grass = Blocks.TALL_GRASS.defaultBlockState();
                level.setBlock(feet, grass, Block.UPDATE_CLIENTS);
                level.setBlock(feet.above(), grass.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
            }
        });
        place(0, sight.up, 0);
    }

    private Mob looker(Sight sight) {
        Mob mob = husk(sight.away, 0, true, true);
        t.server(p -> {
            float yaw = 180 + (float) sight.off;
            mob.setYRot(yaw);
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            return null;
        });
        return mob;
    }

    // ---- Whom Minecraft would not leave alone

    private Scene villager() {
        boolean[] kept = new boolean[2];
        Villager[] prey = new Villager[1];
        Scene scene = new Scene("shadow-villager").at(-11, () -> {
            begin();
            night();
            t.press(t.mc.options.keyShift);
            prey[0] = t.spawn(EntityType.VILLAGER, 4, 0, false);
            t.server(p -> prey[0].addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10000, 4)));
        }).at(0, () -> {
            foe = mob(EntityType.ZOMBIE, 2.6, 0, false, false);
            place(0, 0, 1.1);
            kept[0] = true;
            t.orbit(140, 20, 6);
        }).until(12, "it goes for the villager", 100, () -> t.server(p -> foe.getTarget() == prey[0]));
        scene.during(30, 212, () -> {
            // It has got to its prey; whenever it sways, somebody goes on crouching right behind it.
            if (Math.abs(foe.getZ() - t.player().getZ() - 1.4) > 0.25) {
                place(0, 0, foe.getZ() - 1.4 - t.z);
            }
        });
        scene.during(12, 212, () -> kept[0] &= t.server(p -> foe.getTarget() == prey[0]));
        return scene.shots(t, 20, 60, 140).at(212, () -> {
            t.check("and with somebody crouching at a step it does not let it go", kept[0], state(foe) + " " + knows(foe));
            t.check("they are that near", foe.distanceTo(t.player()) < 1.7, foe.distanceTo(t.player()));
            ArenaSettings.stealth(Stealth.OFF);
        }).until(214, "as in Minecraft it turns", 200, () -> huntsMe(foe)).at(214, () -> t.release(t.mc.options.keyShift));
    }

    private Scene pillager() {
        double[] turned = new double[1];
        return new Scene("shadow-pillager").at(-11, this::begin).at(0, () -> {
            foe = mob(EntityType.PILLAGER, 6, 0, false, false);
            t.server(p -> {
                foe.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                return null;
            });
        }).during(1, 200, () -> turned[0] = Math.max(turned[0], Math.abs(Mth.wrapDegrees(foe.getYHeadRot()))))
                .shots(t, 40, 190).at(200, () -> {
                    t.check("calm, it does not turn to whoever stands behind it", turned[0] < 10, turned[0]);
                    t.check("and knows nothing of them", state(foe) == State.CALM, state(foe));
                    t.check("so that they are in no fight", !t.server(Alertness::inFight), "");
                    ArenaSettings.stealth(Stealth.OFF);
                }).until(202, "as in Minecraft it would have", 200, () -> huntsMe(foe)).at(208, () -> { // It is asked anew every five ticks.
                    t.check("and that is a fight", t.server(Alertness::inFight), "");
                });
    }

    // ---- The shout

    private Scene shout() {
        Scene scene = new Scene("shadow-shout").at(-11, this::begin);
        for (int i = 0; i < 2; i++) {
            boolean early = i == 0;
            int from = i * 80;
            scene.at(from, () -> {
                t.server(p -> {
                    when.keySet().forEach(Mob::discard);
                    when.clear();
                    statues.clear();
                    return null;
                });
                t.forgetSounds();
                foe = husk(6, 0, true, true);
                other = husk(14, 1, false, true);
                cutAt = early ? 13 : 15;
                cut = mob -> {
                    if (mob == foe) {
                        mob.discard();
                    }
                };
            }).at(from + 14, () -> t.shot(early ? "a-breath" : "c-breath")).at(from + 40, () -> {
                Map<State, Long> got = since(foe);
                if (early) {
                    t.check("cut in tick 13, nobody hears it", state(other) == State.CALM, state(other) + " " + knows(other));
                    t.check("and it never got to fight", !got.containsKey(State.FIGHT), got);
                } else {
                    t.check("in tick 15 the other is warned", most >= Awareness.HEARD_AT_MOST && since(other).containsKey(State.DOUBT)
                            && knows(other) < Awareness.FULL, knows(other) + " " + since(other));
                    t.check("it shouts after 14", got.get(State.FIGHT) - got.get(State.STARTLED) == Awareness.BREATH, got);
                }
                t.check("whoever is found out hears it", t.heard(SoundEvents.NOTE_BLOCK_BASEDRUM.value()), "");
            }).at(from + 41, () -> t.shot(early ? "b-silence" : "d-warned"));
        }
        return scene;
    }

    // ---- Nobody sleeps for ever

    private Scene trap() {
        return new Scene("shadow-trap").at(-11, () -> {
            begin();
            // No archer: whoever gets its arrow in the back turns on it, as in Minecraft.
            change(level -> EmberTraps.place(level, BlockPos.containing(t.x, t.y, t.z + 5),
                    TrapPlan.of(7, new TrapPlan.Group("minecraft:husk", 3)), null));
        }).shots(t, 30, 45).at(60, () -> {
            List<Monster> out = around();
            t.check("the trap opens", out.size() == 3, out.size());
            t.check("and all of them are in a fight", out.stream().allMatch(m -> state(m) == State.FIGHT && huntsMe(m)),
                    out.stream().map(m -> m.getType().toShortString() + " " + state(m) + " " + m.getTarget()).toList());
        });
    }

    private List<Monster> around() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(Monster.class, new AABB(BlockPos.containing(t.x, t.y, t.z)).inflate(20)));
    }

    private Scene heart() {
        return new Scene("shadow-heart").at(-11, () -> {
            begin();
            t.server(p -> {
                MurkWorld.reset(p.server);
                p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x, t.y, t.z + 3), MurkBlocks.MURK_HEART.get().defaultBlockState());
                return null;
            });
        }).at(1, () -> t.server(p -> {
            p.setInvulnerable(false);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10000, 4));
            return null;
        })).shots(t, 40, 60).at(62, () -> {
            List<Monster> out = around();
            t.check("the heart calls its own", out.size() == 3, out.size());
            t.check("and all of them fight", out.stream().allMatch(m -> state(m) == State.FIGHT && huntsMe(m)),
                    out.stream().map(m -> m.getType().toShortString() + " " + state(m) + " " + huntsMe(m)).toList());
        }).at(63, () -> t.server(p -> {
            around().forEach(Monster::discard);
            p.serverLevel().removeBlock(BlockPos.containing(t.x, t.y, t.z + 3), false);
            return null;
        }));
    }

    private Scene pack() {
        List<Mob> pack = new ArrayList<>();
        return new Scene("shadow-pack").at(-11, () -> {
            begin();
            pack.clear();
        }).at(0, () -> {
            for (int i = 0; i < 3; i++) {
                pack.add(mob(BestiaryEntities.CINDERLING.get(), 8 + i, 2 - 2 * i, false, true));
            }
        }).at(20, () -> {
            t.check("with their backs to them they know nothing", pack.stream().allMatch(m -> state(m) == State.CALM),
                    pack.stream().map(this::state).toList());
            t.shot("calm");
            t.server(p -> pack.getFirst().hurt(p.damageSources().playerAttack(p), 1));
        }).at(23, () -> {
            t.check("one is hurt and all of them come", pack.stream().allMatch(m -> state(m) == State.FIGHT && huntsMe(m)),
                    pack.stream().map(this::state).toList());
            t.shot("awake");
        });
    }

    private Scene raid() {
        return new Scene("shadow-raid").at(-11, this::begin).at(0, () -> {
            Raider raider = mob(EntityType.VINDICATOR, 8, -2, false, false);
            t.server(p -> {
                raider.setCurrentRaid(new Raid(1000, p.serverLevel(), p.blockPosition()));
                return null;
            });
            foe = raider;
            other = mob(EntityType.VINDICATOR, 8, 2, false, false);
        }).shots(t, 20).until(25, "one of a raid goes for whoever is behind it", 200, () -> huntsMe(foe)).at(25, () -> {
            t.check("one of none does not", !huntsMe(other), other.getTarget());
            t.check("and the first makes it a fight", t.server(p -> Alertness.fights(foe, p) && Alertness.inFight(p)), "");
        });
    }

    // ---- When they lose somebody

    private Scene search() {
        return new Scene("shadow-search").at(-11, this::begin).at(0, () -> {
            wall(4, 3, Blocks.STONE);
            foe = husk(9, 0, false, false);
        }).at(10, () -> {
            t.server(p -> foe.hurt(p.damageSources().playerAttack(p), 1));
        }).at(12, () -> {
            t.check("hurt, it knows by whom", state(foe) == State.FIGHT && huntsMe(foe), state(foe));
            t.check("without a shout", since(foe).get(State.STARTLED) == null, since(foe));
            place(0, 0, -45);
        }).until(13, "it loses them", 200, () -> state(foe) == State.SEARCH).at(13, () -> {
            Map<State, Long> got = since(foe);
            long took = got.get(State.SEARCH) - got.get(State.FIGHT);
            t.check("in five seconds", took >= 95 && took <= 115, took);
            from = foe.position();
        }).at(14, () -> t.check("and lets them go", !huntsMe(foe), foe.getTarget())).at(16, () -> {
            t.film(new Vec3(t.x + 7, t.y + 6, t.z - 9), new Vec3(t.x, t.y, t.z + 2));
        }).shots(t, 20, 60, 120).at(100, () -> t.check("it walks around", from.distanceTo(foe.position()) > 1
                || foe.getNavigation().isInProgress(), from.distanceTo(foe.position())))
                .until(130, "it gives up", 200, () -> state(foe) == State.CALM)
                .at(131, () -> t.check("and still goes for nobody", foe.getTarget() == null, foe.getTarget()));
    }

    private Scene searchers() {
        List<Mob> pack = new ArrayList<>();
        List<Vec3> stood = new ArrayList<>();
        return new Scene("shadow-searchers").at(-11, () -> {
            begin();
            pack.clear();
            stood.clear();
        }).at(0, () -> {
            for (int i = 0; i < 4; i++) {
                pack.add(husk(8, 3 - 2 * i, true, false));
            }
            t.server(p -> {
                pack.forEach(mob -> Alertness.reveal(mob, p));
                return null;
            });
        }).at(2, () -> place(0, 0, -60)).until(3, "they all lose them", 220, () -> pack.stream().allMatch(m -> state(m) == State.SEARCH))
                .at(6, () -> change(level -> pack.forEach(mob -> stood.add(mob.position())))).during(7, 160, () -> {
                    for (int i = 0; i < 4; i++) {
                        if (pack.get(i).position().distanceTo(stood.get(i)) > 1) {
                            walked.put(pack.get(i), true);
                        }
                    }
                }).at(5, walked::clear).at(160, () -> t.check("two of them go around, and the others look from where they are",
                        walked.size() == 2, walked.size()));
    }

    private final Map<Mob, Boolean> walked = new HashMap<>();

    // ---- What they hear

    private Scene noises() {
        return new Scene("shadow-noise").at(-11, this::begin).at(0, () -> {
            foe = husk(4, 0, false, true);
            other = husk(12, 2, false, true);
        }).at(5, () -> noise(Noise.WALK)).at(6, () -> {
            t.check("a step adds a little to whoever is near", knows(foe) > 5 && knows(foe) <= 12, knows(foe));
            t.check("and nothing to whoever is far", knows(other) == 0, knows(other));
            noise(Noise.STEEL);
        }).at(7, () -> t.check("steel on steel, much, and further", knows(foe) >= 60 && knows(other) >= 30, knows(foe) + " " + knows(other)))
                .at(8, () -> {
                    for (int i = 0; i < 10; i++) {
                        noise(Noise.EXPLOSION);
                    }
                }).at(12, () -> {
                    t.check("no noise finds anybody out", knows(foe) == Awareness.HEARD_AT_MOST && state(foe) == State.DOUBT,
                            knows(foe) + " " + state(foe));
                    t.server(p -> {
                        foe.discard();
                        other.discard();
                        return null;
                    });
                    wall(5, 3, Blocks.STONE);
                    foe = husk(7.5, 0, false, true);
                }).at(16, () -> noise(Noise.RUN)).at(17, () -> t.check("a wall takes the noise of running away", knows(foe) == 0, knows(foe)))
                .at(18, () -> noise(Noise.PLUNGE)).at(19, () -> t.check("but not that of a plunge", knows(foe) >= 20, knows(foe)))
                .at(20, () -> {
                    discard(foe);
                    foe = husk(7.5, 0, false, true);
                }).at(24, () -> t.server(p -> {
                    p.server.getLevel(Level.NETHER).gameEvent(p, GameEvent.EXPLODE, foe.position());
                    return null;
                })).at(25, () -> t.check("nor is what they left burning in another world heard in this one", knows(foe) == 0, knows(foe)));
    }

    private void discard(Mob mob) {
        t.server(p -> {
            mob.discard();
            return null;
        });
    }

    private void noise(Noise noise) {
        t.server(p -> {
            SenseHooks.noise(p, noise);
            return null;
        });
    }

    /** What the player really does, from the keys. */
    private Scene noisesReal() {
        double[] walked = new double[3];
        Scene scene = new Scene("shadow-steps").at(-11, () -> {
            begin();
            place(0, 0, -30);
        }).at(0, () -> {
            foe = husk(-23, 2.5, false, true);
            t.press(t.mc.options.keyShift);
        }).at(5, () -> {
            from = t.player().position();
            t.press(t.mc.options.keyUp);
        }).at(25, () -> {
            walked[0] = t.player().position().distanceTo(from);
            t.check("crouching, not a step is heard", knows(foe) == 0, knows(foe));
            t.release(t.mc.options.keyShift);
            t.release(t.mc.options.keyUp);
            place(0, 0, -30);
        }).at(30, () -> {
            from = t.player().position();
            t.press(t.mc.options.keyUp);
        }).at(50, () -> {
            walked[1] = t.player().position().distanceTo(from);
            t.release(t.mc.options.keyUp);
            t.check("crouching is three quarters as fast as walking", Math.abs(walked[0] / walked[1] - 0.75) < 0.06, walked[0] / walked[1]);
        }).at(52, () -> {
            t.check("standing, its steps are", knows(foe) > 0, knows(foe));
            t.server(p -> {
                foe.discard();
                return null;
            });
            place(0, 0, -30);
        }).at(56, () -> {
            foe = husk(-23, 0, false, true);
            change(level -> level.setBlockAndUpdate(BlockPos.containing(t.x, t.y, t.z - 29), Blocks.OAK_FENCE_GATE.defaultBlockState()));
            t.pitch = 40;
        }).at(62, () -> t.tap(t.mc.options.keyUse)).at(66, () -> {
            t.check("a gate that opens is not heard from 7", knows(foe) == 0, knows(foe));
            t.server(p -> p.serverLevel().destroyBlock(BlockPos.containing(t.x, t.y, t.z - 29), false, p));
        }).at(68, () -> t.check("one that breaks is", knows(foe) >= 30, knows(foe))).at(70, () -> {
            t.server(p -> {
                foe.discard();
                return null;
            });
            foe = husk(-27, 0, false, true);
            place(0, 4.2, -30);
        }).at(90, () -> t.check("a fall is heard", knows(foe) >= 30, knows(foe))).at(92, () -> {
            t.server(p -> {
                foe.discard();
                p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x, t.y - 1, t.z - 30), Blocks.HAY_BLOCK.defaultBlockState());
                return null;
            });
            foe = husk(-27, 0, false, true);
            place(0, 4.2, -30);
        }).at(112, () -> {
            t.check("on hay it is not", knows(foe) == 0, knows(foe));
            change(level -> level.setBlockAndUpdate(BlockPos.containing(t.x, t.y - 1, t.z - 30), Blocks.GRASS_BLOCK.defaultBlockState()));
        });
        return scene;
    }

    /** A slide and a roll go low: Minecraft tells of the steps of somebody who runs all the same. */
    private Scene low(boolean slides) {
        Mob[] all = new Mob[2];
        double[] most = new double[1];
        return new Scene(slides ? "shadow-slide" : "shadow-roll").at(-11, () -> {
            begin();
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            place(0, 0, -30);
        }).at(0, () -> t.press(t.mc.options.keyUp)).during(1, 7, () -> {
            if (slides) {
                t.player().setSprinting(true);
            }
        }).at(5, () -> {
            if (!slides) {
                t.tap(t.mc.options.keyAttack); // In a fight the key rolls.
            }
        }).at(8, () -> {
            most[0] = 0;
            double z = t.player().getZ() - t.z;
            all[0] = husk(z + 9.5, 0, false, true);
            all[1] = husk(z - 2, 0, true, true);
            t.tap(t.mc.options.keyShift);
        }).at(10, () -> t.release(t.mc.options.keyUp)).at(11, () -> t.check("it is on its way",
                t.server(p -> MobilityAttachments.stance(p)) == (slides ? Stance.SLIDE : Stance.ROLL), t.server(p -> MobilityAttachments.stance(p))))
                .during(9, 24, () -> most[0] = Math.max(most[0], knows(all[0]))).at(24, () -> {
                    t.check("whoever is five blocks from its end hears nothing", most[0] == 0, most[0]);
                    t.check("whoever was two from its start does", knows(all[1]) > 0, knows(all[1]));
                    ArenaSettings.newCore(false);
                });
    }

    /** The ground shakes the same whichever side sees the landing first. */
    private Scene plunge() {
        boolean[] dived = new boolean[1];
        List<Double> heard = new ArrayList<>();
        return new Scene("shadow-plunge").at(-11, () -> {
            begin();
            dived[0] = false;
            heard.clear();
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.pitch = 80;
            t.server(p -> {
                p.teleportTo(p.serverLevel(), t.x, t.y + 14, t.z, 0, 80);
                return null;
            });
            foe = husk(10, 0, false, true);
        }).during(-8, 40, () -> {
            if (!dived[0] && t.player().getDeltaMovement().y < -0.4) {
                dived[0] = true;
                t.tap(t.mc.options.keyAttack);
            }
            heard.add(knows(foe));
        }).at(41, () -> {
            double most = heard.stream().mapToDouble(d -> d).max().orElse(0);
            t.check("whoever is ten blocks away hears the landing", most >= 20, most);
            long rises = IntStream.range(1, heard.size()).filter(i -> heard.get(i) > heard.get(i - 1) + 1).count();
            t.check("once", rises == 1, rises);
        });
    }

    // ---- How it looks

    private Scene cues() {
        List<Mob> row = new ArrayList<>();
        return new Scene("shadow-cues").at(-11, () -> {
            begin();
            row.clear();
        }).at(0, () -> {
            for (int i = 0; i < 5; i++) {
                row.add(husk(5.5, 3 - 1.5 * i, false, true));
            }
            row.add(husk(-5, 4, true, true));
            t.server(p -> {
                row.getLast().setYHeadRot(0);
                return null;
            });
            t.pitch = 0;
        }).during(3, 60, () -> t.server(p -> {
            for (int i = 0; i < 5; i++) {
                Alertness.suspect(row.get(i), p, 32 + 14 * i);
            }
            Alertness.suspect(row.get(5), p, 80);
            return null;
        })).at(20, () -> {
            t.check("each eye opens as far as its owner is sure", row.subList(0, 5).stream().map(m -> step(m)).toList().equals(List.of(1, 2, 3, 4, 5)),
                    row.stream().map(m -> step(m)).toList());
            t.check("and an arc tells of the one behind", SenseCues.arcs() == 1, SenseCues.arcs());
            t.check("a heart beats", t.heard(SoundEvents.WARDEN_HEARTBEAT), "");
            t.shot("a-doubts");
        }).at(24, () -> t.server(p -> {
            Alertness.suspect(row.get(2), p, 100);
            return null;
        })).at(27, () -> t.shot("b-found-out")).at(33, () -> t.shot("c-found-out")).at(34, () -> t.check("the one found out is red", step(row.get(2)) == 6, step(row.get(2))))
                .at(50, () -> {
                    t.check("in a fight there is nothing over its head", step(row.get(2)) == 7, step(row.get(2)));
                    t.shot("d-fight");
                }).at(54, () -> t.server(p -> {
                    row.getLast().kill();
                    return null;
                })).at(58, () -> {
                    t.check("the dead look at nobody", SenseCues.arcs() == 0 && step(row.getLast()) == 0, SenseCues.arcs() + " " + step(row.getLast()));
                    t.check("and the living go on", step(row.getFirst()) > 0, step(row.getFirst()));
                }).at(61, () -> row.forEach(this::discard)).at(66, () -> t.check("nothing is left of those that are gone", SenseCues.arcs() == 0, SenseCues.arcs()));
    }

    private int step(Mob mob) {
        return t.mc.level.getEntity(mob.getId()) instanceof LivingEntity own ? SenseCues.step(own) : 0;
    }

    // ---- A rival

    private Scene knight() {
        return new Scene("shadow-knight").at(-11, this::begin).at(0, () -> {
            foe = mob(RivalEntities.RUNE_KNIGHT.get(), 8, 0, false, false);
        }).at(40, () -> {
            t.check("a knight with its back turned knows nothing either", state(foe) == State.CALM && !huntsMe(foe), state(foe));
            t.shot("calm");
            t.server(p -> {
                Alertness.suspect(foe, p, 50);
                return null;
            });
        }).until(42, "it turns, sees and fights", 60, () -> state(foe) == State.FIGHT).at(42, () -> {
            Map<State, Long> got = since(foe);
            t.check("it needs less to shout", got.get(State.FIGHT) - got.get(State.STARTLED) == Awareness.HARD_BREATH, got);
        }).at(44, () -> {
            t.check("and it comes", huntsMe(foe), foe.getTarget());
            t.shot("fights");
            place(0, 0, -70);
        }).until(46, "its fight ends when it says so", 700, () -> foe.getTarget() == null && state(foe) == State.CALM);
    }

    // ---- Nobody is asleep for ever

    private static final List<Supplier<? extends EntityType<? extends Mob>>> KINDS = List.of(() -> EntityType.ZOMBIE, () -> EntityType.HUSK,
            () -> EntityType.ZOMBIE_VILLAGER, () -> EntityType.DROWNED, () -> EntityType.SKELETON, () -> EntityType.STRAY,
            () -> EntityType.BOGGED, () -> EntityType.WITHER_SKELETON, () -> EntityType.CREEPER, () -> EntityType.WITCH,
            () -> EntityType.VINDICATOR, () -> EntityType.PILLAGER, BestiaryEntities.CINDERLING, BestiaryEntities.LANTERN_WRAITH,
            BestiaryEntities.SLAG_SENTINEL, CandleEntities.CANDLE, CandleEntities.ARCHER, CandleEntities.SERGEANT, RivalEntities.RUNE_KNIGHT, RivalEntities.RENEGADE_ARCANIST);
    /** The rivals, at the end, let go when they say so. */
    private static final int COMMON = KINDS.size() - 2;

    /** Each of those who obey, one by one: it finds out whoever is before it, loses them and goes back to nothing. */
    private Scene everyKind() {
        List<Mob> all = new ArrayList<>();
        Scene scene = new Scene("shadow-every-kind").at(-11, () -> {
            begin();
            night();
            all.clear();
            t.server(p -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10000, 4));
                long tagged = BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> type.create(p.serverLevel()) instanceof Mob mob
                        && Alertness.kind(mob) != SenseKind.NONE).count();
                t.check("they are all here", tagged == KINDS.size(), tagged);
                return null;
            });
        });
        for (int i = 0; i < KINDS.size(); i++) {
            Supplier<? extends EntityType<? extends Mob>> kind = KINDS.get(i);
            int at = 6 * i;
            scene.at(at, () -> foe = mob(kind.get(), 6, 0, true, false)).until(at + 2, "number " + i + " finds them out and fights", 120,
                    () -> state(foe) == State.FIGHT && huntsMe(foe)).at(at + 2, () -> {
                        Map<State, Long> got = since(foe);
                        t.check(foe.getType().toShortString() + " breathes in first", got.containsKey(State.STARTLED), got);
                    }).at(at + 3, () -> discard(foe));
        }
        int from = 6 * KINDS.size() + 4;
        return scene.at(from, () -> {
            for (int i = 0; i < COMMON; i++) {
                all.add(mob(KINDS.get(i).get(), 10 + 3 * (i / 5), 6 - 3 * (i % 5), false, false));
            }
            place(0, 0, -45);
            t.server(p -> {
                all.forEach(mob -> Alertness.reveal(mob, p));
                return null;
            });
        }).at(from + 2, () -> t.check("struck or warned, all of them fight", all.stream().allMatch(m -> state(m) == State.FIGHT), states(all)))
                .until(from + 4, "all of them lose whoever is gone", 260, () -> all.stream().noneMatch(m -> state(m) == State.FIGHT))
                .at(from + 5, () -> t.check("and go for nobody", all.stream().noneMatch(this::huntsMe), states(all)))
                .until(from + 6, "and forget", 260, () -> all.stream().allMatch(m -> state(m) == State.CALM))
                .at(from + 7, () -> t.check("for good", all.stream().noneMatch(this::huntsMe), states(all)));
    }

    private List<String> states(List<Mob> mobs) {
        return mobs.stream().map(m -> m.getType().toShortString() + " " + state(m) + (huntsMe(m) ? " hunts" : "")).toList();
    }

    // ---- Behind something, and too close

    private Scene cover() {
        return new Scene("shadow-cover").at(-11, () -> {
            begin();
            wall(1, 1, Blocks.STONE);
            t.press(t.mc.options.keyShift);
        }).at(0, () -> foe = husk(6, 0, true, true)).at(8, () -> t.film(new Vec3(t.x + 6, t.y + 2.5, t.z + 1), new Vec3(t.x, t.y + 0.8, t.z + 2)))
                .at(40, () -> {
                    t.check("whoever crouches behind one block is not seen", knows(foe) == 0, knows(foe));
                    t.shot("a-crouching");
                    t.release(t.mc.options.keyShift);
                }).at(44, () -> t.shot("b-standing")).at(62, () -> {
                    t.check("whoever stands behind it is", since(foe).containsKey(State.STARTLED), since(foe));
                    discard(foe);
                    foe = husk(6, 0, false, true);
                }).at(66, () -> place(0, 0, 5.38)).at(74, () -> t.check("whoever runs into its back is noticed, once", knows(foe) == 25, knows(foe)));
    }

    /** Whoever comes back to life is somebody else for it. */
    private Scene death() {
        return new Scene("shadow-death").at(-11, this::begin).at(0, () -> foe = husk(12, 0, false, true)).at(4, () -> t.server(p -> {
            Alertness.reveal(foe, p);
            return null;
        })).at(8, () -> {
            t.check("it fights", state(foe) == State.FIGHT && step(foe) == Awareness.STEP_FIGHT, state(foe) + " " + step(foe));
            t.server(p -> {
                p.kill();
                return null;
            });
        }).at(16, () -> t.player().respawn()).at(28, () -> {
            t.mc.setScreen(null);
            t.mc.gui.getChat().clearMessages(true);
            place(0, 0, 0);
        }).at(40, () -> {
            t.check("it knows nothing of whoever comes back", state(foe) == State.CALM && !huntsMe(foe) && step(foe) == 0,
                    state(foe) + " " + step(foe));
            t.server(p -> {
                Alertness.suspect(foe, p, Awareness.FULL);
                return null;
            });
        }).until(42, "and finds them out again", 60, () -> state(foe) == State.FIGHT && huntsMe(foe)).at(42, () -> { });
    }

    // ---- Two players

    /** What it knows of one says nothing of the other. */
    private Scene ofEach() {
        return new Scene("pair-shadow").at(-11, this::begin).at(0, () -> foe = husk(7, Other.LEFT / 2, false, true))
                .during(3, 40, () -> t.other().server(p -> {
                    Alertness.suspect(foe, p, 75);
                    return null;
                })).at(30, () -> {
                    int id = foe.getId();
                    int theirs = t.other().ask(o -> SenseCues.step((LivingEntity) o.mc.level.getEntity(id)));
                    t.check("whoever it suspects is told", theirs == 4, theirs);
                    t.check("the other is not", step(foe) == 0 && state(foe) == State.CALM, step(foe) + " " + state(foe));
                    t.shot("t30");
                    t.other().shot("t30");
                }).at(41, () -> t.server(p -> {
                    Alertness.reveal(foe, p);
                    return null;
                })).at(48, () -> {
                    t.check("one is in a fight", t.server(Alertness::inFight) && huntsMe(foe), foe.getTarget());
                    boolean theirs = t.other().server(Alertness::inFight);
                    t.check("and the other is not", !theirs, theirs);
                });
    }

    // ---- Off

    private Scene off() {
        return new Scene("shadow-off").at(-11, () -> {
            begin();
            ArenaSettings.stealth(Stealth.OFF);
        }).at(0, () -> foe = husk(10, 0, false, false)).until(30, "without it a husk goes for whoever is behind", 200, () -> huntsMe(foe)).at(30, () -> {
            t.check("nothing is told", step(foe) == 0, step(foe));
            t.check("it has the goals of Minecraft", t.server(p -> foe.goalSelector.getAvailableGoals().stream()
                    .noneMatch(goal -> goal.getGoal().getClass().getSimpleName().equals("SenseGoal"))), "");
            t.check("nobody crouches faster", t.server(p -> p.getAttributeValue(Attributes.SNEAKING_SPEED)) == 0.3,
                    t.player().getAttributeValue(Attributes.SNEAKING_SPEED));
            String kept = t.server(p -> { // Somebody who has just come in.
                ServerPlayer guest = FakePlayerFactory.get(p.serverLevel(), new GameProfile(new UUID(7, 9), "Newcomer"));
                NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(guest));
                return guest.getAttributes().save().toString();
            });
            t.check("and nothing of it is saved with them", !kept.contains("sneaking_speed"), kept);
        });
    }

    private Scene switched() {
        return new Scene("shadow-switched").at(-11, this::begin).at(0, () -> foe = husk(10, 0, false, true)).at(5, () -> {
            t.server(p -> {
                Alertness.suspect(foe, p, 70);
                return null;
            });
        }).at(9, () -> {
            t.check("it doubts", step(foe) > 0, step(foe));
            t.check("whoever crouches does it faster", Math.abs(t.player().getAttributeValue(Attributes.SNEAKING_SPEED) - 0.75) < 1e-6,
                    t.player().getAttributeValue(Attributes.SNEAKING_SPEED));
            ArenaSettings.stealth(Stealth.OFF);
        }).until(30, "it goes for them as ever", 200, () -> huntsMe(foe)).at(30, () -> {
            t.check("turned off, nobody doubts any more", step(foe) == 0 && state(foe) == State.CALM, step(foe) + " " + state(foe));
            t.check("and nobody crouches faster", t.player().getAttributeValue(Attributes.SNEAKING_SPEED) == t.player()
                    .getAttributeBaseValue(Attributes.SNEAKING_SPEED), t.player().getAttributeValue(Attributes.SNEAKING_SPEED));
        });
    }

    // ---- What it costs

    /** Java runs what is new to it slowly, five times or more, for the first seconds. That is not what it costs to play. */
    private static final int WARM = 260;
    private long started;
    private long spent;
    private final List<Long> ticks = new ArrayList<>();
    private boolean counts;

    private void before() {
        if (counts) {
            started = System.nanoTime();
        }
    }

    private void after() {
        if (counts) {
            spent += System.nanoTime() - started;
        }
    }

    private final List<ServerPlayer> guests = new ArrayList<>();

    /** Three more to look at, whom nobody plays. */
    private void guests(ServerLevel level) {
        for (int i = 0; i < 3; i++) {
            ServerPlayer guest = FakePlayerFactory.get(level,
                    new GameProfile(new UUID(7, i), "Guest" + i));
            guest.moveTo(t.x + 2 * i - 3, t.y, t.z - 1, 0, 0);
            level.addNewPlayer(guest);
            guests.add(guest);
        }
    }

    /** Between the first and the last of those who listen to the tick of the server and of each entity: whatever else listens counts too. */
    private Scene hundred() {
        double[] took = new double[2];
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (counts) {
                ticks.add(spent);
                spent = 0;
            }
        });
        Scene scene = new Scene("shadow-hundred").at(-11, () -> {
            begin();
            t.server(p -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10000, 4));
                return null;
            });
        }).at(0, () -> {
            change(this::guests);
            for (int i = 0; i < 100; i++) {
                husk(12 + i / 10, i % 10 - 4.5, false, true);
            }
        }).shots(t, 10).at(115, () -> {
            long awake = t.server(p -> statues.stream().filter(mob -> Alertness.state(mob, p) == State.FIGHT).count());
            t.check("not one of them is left without its look", awake == statues.size(), awake + " of " + statues.size());
        });
        scene.at(16, () -> ArenaSettings.stealth(Stealth.ALL)).at(20, () -> t.server(p -> {
            statues.forEach(mob -> mob.setYHeadRot(180)); // All of them have somebody to look at.
            statues.forEach(mob -> mob.setYBodyRot(180));
            statues.forEach(mob -> mob.setYRot(180));
            return null;
        })).at(WARM + 105, () -> ArenaSettings.stealth(Stealth.OFF));
        for (int i = 0; i < 2; i++) {
            int from = WARM + i * 110;
            int which = i;
            scene.at(from, () -> t.server(p -> {
                ticks.clear();
                spent = 0;
                counts = true;
                return null;
            })).at(from + 100, () -> took[which] = t.server(p -> {
                counts = false;
                return ticks.stream().mapToLong(Long::longValue).sorted().skip(ticks.size() / 2).findFirst().orElse(0) / 1.0E6;
            }));
        }
        return scene.at(WARM + 211, () -> change(level -> {
            guests.forEach(guest -> level.removePlayerImmediately(guest, Entity.RemovalReason.DISCARDED));
            guests.clear();
        })).at(WARM + 212, () -> t.check("a hundred of them and four players take less than 0.3 ms per tick", took[0] - took[1] < 0.3,
                took[0] + " with it, " + took[1] + " without"));
    }
}
