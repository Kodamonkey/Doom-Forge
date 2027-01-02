package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.StrikeGoal;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import dev.doomforge.foe.WaitTurnGoal;
import dev.doomforge.foe.client.ThreatArcs;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.FoeTable;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Monsters that warn, take turns and stagger. By night: by day some of them burn and others lose interest. */
final class FoeScenes {
    /** Damage taken by somebody. {@code blow} is null when it was not a warned one. */
    private record Hit(LivingEntity target, int by, long at, float amount, String blow) {}

    private record Foe(EntityType<? extends Mob> type, Item weapon, double ahead, float camera, boolean child) {
        Foe(EntityType<? extends Mob> type, Item weapon) {
            this(type, weapon, 2.1, 4.5f, false);
        }
    }

    private static final int TURN = 62;

    private final Playtest t;
    /** Written on the server thread and read while it waits. */
    private final List<Hit> hits = new ArrayList<>();
    private final Map<Integer, Long> began = new HashMap<>();
    private final List<Integer> arrows = new ArrayList<>();
    private final Set<Integer> attacked = new HashSet<>();
    private final List<Mob> pack = new ArrayList<>();
    private Mob foe;
    private int mostAtOnce;
    private long met;
    private int seen;
    private boolean shotTaken;
    private double distance;
    private double average;
    private String furthest = "";
    private boolean pushed;

    FoeScenes(Playtest t) {
        this.t = t;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (t.playing("foe-") && e.getSource().getEntity() instanceof Mob by && !by.level().isClientSide) {
                Strikes.Landing landing = Strikes.landing(e.getSource());
                hits.add(new Hit(e.getEntity(), by.getId(), by.level().getGameTime(), e.getNewDamage(),
                        landing == null ? null : landing.blow().id()));
                if (e.getEntity() instanceof ServerPlayer p) {
                    p.setHealth(p.getMaxHealth()); // Nobody dies half way through a scene.
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide && e.getEntity() instanceof AbstractArrow) {
                arrows.add((int) e.getLevel().getGameTime());
            }
        });
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c0", List.of(
                gallery("foe-warnings-dead", new Foe(EntityType.ZOMBIE, null),
                        new Foe(EntityType.ZOMBIE, null, 2.1, 4.5f, true), new Foe(EntityType.HUSK, Items.IRON_SHOVEL),
                        new Foe(EntityType.ZOMBIE_VILLAGER, null), new Foe(EntityType.DROWNED, null),
                        new Foe(EntityType.ZOMBIFIED_PIGLIN, Items.GOLDEN_SWORD),
                        new Foe(EntityType.SKELETON, Items.IRON_SWORD), new Foe(EntityType.STRAY, Items.STONE_SWORD),
                        new Foe(EntityType.BOGGED, null), new Foe(EntityType.WITHER_SKELETON, Items.STONE_SWORD)),
                gallery("foe-warnings-others", new Foe(EntityType.PIGLIN, Items.GOLDEN_SWORD),
                        new Foe(EntityType.PIGLIN_BRUTE, Items.GOLDEN_AXE), new Foe(EntityType.VINDICATOR, Items.IRON_AXE),
                        new Foe(EntityType.ENDERMAN, null), new Foe(EntityType.SPIDER, null, 1.6, 4.5f, false),
                        new Foe(EntityType.CAVE_SPIDER, null, 1.5, 4.5f, false),
                        new Foe(EntityType.ENDERMITE, null, 1.4, 4, false), new Foe(EntityType.SILVERFISH, null, 1.4, 4, false)),
                gallery("foe-warnings-beasts", new Foe(EntityType.HOGLIN, null, 3, 6, false),
                        new Foe(EntityType.ZOGLIN, null, 3, 6, false), new Foe(EntityType.RAVAGER, null, 2.6, 7, false),
                        new Foe(EntityType.BLAZE, null, 1.8, 5, false)),
                gallery("foe-warnings-blazes", new Foe(EntityType.BLAZE, null, 1.8, 5, false), new Foe(EntityType.BLAZE, null, 1.8, 5, false),
                        new Foe(EntityType.BLAZE, null, 1.8, 5, false), new Foe(EntityType.BLAZE, null, 1.8, 5, false),
                        new Foe(EntityType.BLAZE, null, 1.8, 5, false), new Foe(EntityType.BLAZE, null, 1.8, 5, false)),
                sequence(), spam(), dash(), stepBack(), stagger(), creeper(), group(), lowFloor(), pillar(), others(), leap(), bow(),
                cues(), cuesBehindTheBlade(), chain(), ownGroup(), defences(), arc(), arcByMap(), off(), wave()));
    }

    // What every scene needs.

    private void night() {
        hits.clear();
        began.clear();
        arrows.clear();
        attacked.clear();
        pack.clear();
        mostAtOnce = 0;
        seen = 0;
        shotTaken = false;
        pushed = false;
        distance = 0;
        average = 0;
        t.server(p -> {
            p.serverLevel().setDayTime(18000);
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 120, 0, false, false));
            return null;
        });
    }

    private Mob foe(EntityType<? extends Mob> type, double ahead, double left, Item weapon) {
        Mob mob = t.spawn(type, ahead, left, true);
        return t.server(p -> {
            if (mob instanceof Blaze && t.playing("foe-warnings-blazes")) {
                rises(mob);
            }
            if (weapon != null) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
            }
            angry(mob, p);
            return mob;
        });
    }

    /** A blaze that wants to be over its target, as they do now and then. */
    private static void rises(Mob blaze) {
        try {
            var height = Blaze.class.getDeclaredField("allowedHeightOffset");
            height.setAccessible(true);
            height.setFloat(blaze, -4);
            var again = Blaze.class.getDeclaredField("nextHeightOffsetChangeTick");
            again.setAccessible(true);
            again.setInt(blaze, 1000);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void angry(Mob mob, ServerPlayer at) {
        mob.setTarget(at);
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET,
                MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, at);
        }
        if (mob.getBrain().checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.REGISTERED)) {
            // Or a piglin forgets it at once, until it looks around for the first time.
            mob.getBrain().setMemory(MemoryModuleType.ANGRY_AT, at.getUUID());
        }
    }

    /** The player where scenes begin, standing still. */
    private void back() {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
            p.setDeltaMovement(0, 0, 0);
            p.invulnerableTime = 0;
            return null;
        });
        t.mc.player.setDeltaMovement(0, 0, 0);
    }

    private void discard(Mob mob) {
        t.server(p -> {
            mob.discard();
            return null;
        });
    }

    private long now() {
        return t.server(p -> p.level().getGameTime());
    }

    /** What the client knows of what it is doing, or null. */
    private FoeMove shown(Mob mob) {
        return t.mc.level.getEntity(mob.getId()) instanceof LivingEntity seen ? FoeMove.of(seen) : null;
    }

    private float shownFor(Mob mob) {
        return shown(mob).elapsed(t.mc.level.getEntity(mob.getId()), 0);
    }

    private List<Hit> onPlayer() {
        return t.server(p -> hits.stream().filter(h -> h.target() == p).toList());
    }

    /** Runs once, the first time this blow has been going on for that many ticks. */
    private void when(Mob mob, int elapsed, Runnable what) {
        if (!shotTaken && t.server(p -> Strikes.of(mob).busy() && Strikes.of(mob).elapsed() >= elapsed)) {
            shotTaken = true;
            what.run();
        }
    }

    // Each kind of monster, one after another: raised and struck.

    private Scene gallery(String name, Foe... foes) {
        Scene scene = new Scene(name).at(-10, this::night);
        for (int i = 0; i < foes.length; i++) {
            Foe kind = foes[i];
            // The same one several times: each with its own pictures, or the last would be seen in place of all.
            boolean repeated = List.of(foes).indexOf(kind) != List.of(foes).lastIndexOf(kind);
            String who = (kind.child ? "baby_" : "") + EntityType.getKey(kind.type).getPath() + (repeated ? i + 1 : "");
            int from = i * TURN;
            scene.at(from, () -> {
                hits.clear();
                began.clear();
                seen = 0;
                back();
                t.orbit(35, 14, kind.camera);
                foe = foe(kind.type, kind.ahead, 0, kind.weapon);
                if (kind.child) {
                    t.server(p -> {
                        ((Zombie) foe).setBaby(true);
                        return null;
                    });
                }
            });
            scene.during(from + 1, from + TURN - 2, () -> {
                t.server(p -> {
                    if (Strikes.of(foe).busy() && Strikes.of(foe).index() == 0) {
                        began.putIfAbsent(foe.getId(), p.level().getGameTime() - Strikes.of(foe).elapsed());
                    }
                    return null;
                });
                FoeMove move = shown(foe);
                if (move != null && move.phase(t.mc.level.getEntity(foe.getId()), 0) == StrikePhase.WINDUP
                        && seen == 0 && shownFor(foe) >= move.windup() - 3) {
                    seen = 1;
                    t.shot(who + "-1");
                } else if (seen == 1 && move != null && shownFor(foe) >= move.windup() + 1) {
                    seen = 2;
                    t.shot(who + "-2");
                }
            });
            scene.at(from + TURN - 1, () -> {
                List<Hit> got = onPlayer();
                Long start = began.get(foe.getId());
                int warned = got.isEmpty() || start == null ? -1 : (int) (got.getFirst().at() - start);
                t.check(who + " warns and then hurts whoever stands still", warned >= 9 && warned <= 24
                        && got.getFirst().blow() != null && seen == 2,
                        "after " + warned + " ticks, " + got.stream().map(h -> h.blow() + " " + h.amount()).toList());
                discard(foe);
            });
        }
        return scene;
    }

    /** A whole blow, tick by tick. */
    private Scene sequence() {
        return new Scene("foe-zombie-blow").at(-10, () -> {
            night();
            t.orbit(75, 8, 4);
        }).at(0, () -> foe = foe(EntityType.ZOMBIE, 2.1, 0, null)).during(1, 44, () -> frames("side"))
                .at(45, () -> {
                    discard(foe);
                    back();
                    t.view(CameraType.FIRST_PERSON);
                    t.pitch = 0;
                }).at(47, () -> foe = foe(EntityType.ZOMBIE, 2.1, 0, null)).during(48, 90, () -> frames("eyes"));
    }

    private void frames(String name) {
        if (shown(foe) != null) {
            int at = Math.round(shownFor(foe));
            if (List.of(1, 3, 6, 10, 13, 14, 16, 20).contains(at)) {
                t.shot(name + (at < 10 ? "0" : "") + at);
            }
        }
    }

    // What the player can do about it.

    private Scene spam() {
        Scene scene = new Scene("foe-spam").at(-10, () -> {
            night();
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> {
            foe = foe(EntityType.ZOMBIE, 2, 0, null);
            began.clear();
            t.server(p -> {
                met = p.serverLevel().getGameTime();
                foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
                foe.setHealth(400);
                return null;
            });
        }).during(1, 161, () -> t.server(p -> {
            if (Strikes.of(foe).busy()) {
                began.putIfAbsent(foe.getId(), p.level().getGameTime() - Strikes.of(foe).elapsed());
            }
            // Until it is hit by the critical that three hits earn, which does push.
            if (Strikes.of(foe).busy() && !Stagger.active(foe)) {
                distance = Math.max(distance, foe.distanceTo(p));
            }
            return null;
        })).shots(t, 20, 30).at(162, () -> {
            float health = t.health(foe);
            t.check("clicking without moving still gets hits", onPlayer().size() >= 2, onPlayer().size() + " hits");
            Long first = began.get(foe.getId());
            t.check("it does not stand there before its first blow", first != null && first - met < 30,
                    first == null ? "none" : first - met + " ticks");
            t.check("the clicks hurt it all the same", health < 385, health);
            t.check("and do not push it away while it strikes", distance > 0 && distance < 2.6, distance);
        });
        // Five clicks a second, let go in between: without a pause it is holding the button, which is the critical.
        for (int tick = 5; tick <= 160; tick += 4) {
            scene.at(tick, () -> t.tap(t.mc.options.keyAttack));
        }
        return scene;
    }

    /** A shock along the ground, twice: standing still, and jumped over. */
    private Scene wave() {
        Scene scene = new Scene("foe-wave").at(-10, () -> {
            night();
            t.orbit(160, 25, 9);
            pushed = false;
        });
        for (int start : new int[] {0, 40}) {
            scene.at(start, () -> t.server(p -> {
                pushed = false;
                GroundWave.start(p.serverLevel(), null,
                        new Vec3(t.x, t.y, t.z + 6), new WaveRing(10, 0.8), e -> pushed |= e == p);
                return null;
            }));
        }
        return scene.shots(t, 2, 4, 6, 8, 10).at(20, () -> t.check("it reaches who stands still", pushed, ""))
                .at(43, () -> t.tap(t.mc.options.keyJump)).shots(t, 47).at(60, () ->
                        t.check("and is jumped over", !pushed, ""));
    }

    private Scene dash() {
        return new Scene("foe-dash").at(-10, () -> {
            night();
            t.view(CameraType.THIRD_PERSON_BACK);
        }).at(0, () -> foe = foe(EntityType.ZOMBIE, 2.1, 0, null)).during(1, 50, () -> when(foe, 11, () -> {
            t.press(t.mc.options.keyLeft);
            t.tap(MobilityKeys.DASH);
            attacked.add(foe.getId());
            seen = (int) now();
        })).during(1, 50, () -> {
            if (!attacked.isEmpty() && ++mostAtOnce <= 4) {
                t.shot("dash" + mostAtOnce);
            }
        }).at(51, () -> {
            t.release(t.mc.options.keyLeft);
            // It lands three ticks after the dash; what it does later is another blow.
            t.check("it began a blow and the dash dodged it", !attacked.isEmpty()
                    && onPlayer().stream().noneMatch(h -> h.at() < seen + 8), onPlayer() + " since " + seen);
        });
    }

    private Scene stepBack() {
        return new Scene("foe-step-back").at(-10, this::night)
                .at(0, () -> foe = foe(EntityType.ZOMBIE, 2.1, 0, null))
                .during(1, 34, () -> when(foe, 1, () -> {
                    t.press(t.mc.options.keyDown);
                    seen = (int) now();
                }))
                .at(35, () -> {
                    t.release(t.mc.options.keyDown);
                    t.check("walking away from the warning is enough", seen > 0 && onPlayer().isEmpty(),
                            onPlayer() + " since " + seen);
                });
    }

    private Scene stagger() {
        return new Scene("foe-stagger").at(-10, () -> {
            night();
            t.orbit(75, 8, 4.5);
        }).at(0, () -> {
            foe = foe(EntityType.ZOMBIE, 2.1, 0, null);
            pack.add(t.spawn(EntityType.SPIDER, 1.5, 2, false));
        }).during(1, 30, () -> when(foe, 8, () -> {
            seen = (int) now();
            t.server(p -> {
                Stagger.apply(foe, 30);
                Stagger.apply(pack.getFirst(), 30);
                distance = foe.distanceTo(p);
                return null;
            });
            t.check("a stagger cuts the blow", t.server(p -> !Strikes.of(foe).busy() && Stagger.active(foe)), "");
        })).during(1, 70, () -> {
            int since = (int) now() - seen;
            if (seen > 0 && List.of(1, 3, 8, 16, 26, 29, 32).contains(since)) {
                t.shot("s" + (since < 10 ? "0" : "") + since);
            }
            if (seen > 0 && since >= 27 && attacked.isEmpty()) {
                attacked.add(1);
                t.check("it does not strike or walk meanwhile", onPlayer().isEmpty()
                        && Math.abs(t.server(p -> foe.distanceTo(p)) - distance) < 0.05, onPlayer() + " " + distance);
                boolean touched = t.server(p -> p.hurt(p.damageSources().mobAttack(foe), 3));
                t.check("nor hurts by touching", !touched, touched);
                t.server(p -> {
                    foe.push(0, 0.3, 0.4);
                    return null;
                });
            }
            if (seen > 0 && since >= 31 && !pushed) {
                pushed = true;
                double moved = t.server(p -> foe.distanceTo(p)) - distance;
                t.check("but it can be pushed", moved > 0.3, moved);
            }
        }).at(120, () -> t.check("then it attacks again", !onPlayer().isEmpty(), onPlayer().size() + " "
                + t.server(p -> foe.distanceTo(p) + " " + foe.getTarget() + " " + foe.getHealth() + " "
                + foe.getAttributeValue(Attributes.MOVEMENT_SPEED) + " " + Strikes.of(foe).ready())));
    }

    private Scene creeper() {
        return new Scene("foe-stagger-creeper").at(-10, () -> {
            night();
            t.orbit(75, 8, 4.5);
        }).at(0, () -> foe = foe(EntityType.CREEPER, 2, 0, null)).at(20, () -> {
            seen = t.server(p -> ((Creeper) foe).getSwellDir());
            t.server(p -> {
                Stagger.apply(foe, 30);
                return null;
            });
        }).shots(t, 19, 26, 34).at(49, () -> {
            int dir = t.server(p -> ((Creeper) foe).getSwellDir());
            t.check("a staggered creeper stops swelling", seen == 1 && dir == -1 && t.server(p -> foe.isAlive()),
                    seen + " then " + dir);
            discard(foe);
        });
    }

    // In a group.

    private Scene group() {
        return new Scene("foe-group").at(-10, () -> {
            night();
            t.orbit(20, 50, 9);
        }).at(0, () -> {
            for (int i = 0; i < 6; i++) {
                pack.add(foe(EntityType.ZOMBIE, 5 + i % 2 * 2, i * 1.2 - 3, null));
            }
        }).during(1, 420, () -> t.server(p -> {
            int warning = 0;
            for (Mob m : pack) {
                if (Strikes.of(m).phase() == StrikePhase.WINDUP) {
                    warning++;
                }
                if (Strikes.of(m).busy()) {
                    attacked.add(m.getId());
                }
            }
            mostAtOnce = Math.max(mostAtOnce, warning);
            return null;
        })).shots(t, 40, 70, 100, 140, 180, 220, 300, 380).at(421, () -> {
            List<Hit> got = onPlayer();
            long closest = 100;
            for (int i = 1; i < got.size(); i++) {
                closest = Math.min(closest, got.get(i).at() - got.get(i - 1).at());
            }
            t.check("never more than two warn at once", mostAtOnce == 1 || mostAtOnce == 2, mostAtOnce);
            t.check("all six end up attacking", attacked.size() == 6, attacked.size());
            t.check("their blows keep apart", got.size() > 8 && closest >= 15, got.size() + " hits, closest " + closest);
            String where = t.server(p -> pack.stream().map(m -> String.format("%.1f", m.distanceTo(p))).toList().toString());
            t.check("the others stay near", t.server(p -> pack.stream().allMatch(m -> m.distanceTo(p) < 7)), where);
        });
    }

    /** The ones that wait walk around the player on a village path or on slabs as they do on grass, which comes first. */
    private Scene lowFloor() {
        Map<BlockPos, BlockState> old = new HashMap<>();
        Map<Integer, Vec3> last = new HashMap<>();
        double[] walked = new double[2];
        Scene scene = new Scene("foe-low-floor").at(-10, () -> {
            night();
            old.clear();
            t.orbit(20, 50, 9);
        });
        List<Block> floors = List.of(Blocks.GRASS_BLOCK, Blocks.DIRT_PATH, Blocks.STONE_SLAB);
        for (int i = 0; i < floors.size(); i++) {
            Block floor = floors.get(i);
            int at = i * 200;
            scene.at(at, () -> {
                t.server(p -> {
                    pack.forEach(Entity::discard);
                    return null;
                });
                pack.clear();
                last.clear();
                walked[0] = 0;
                walked[1] = 0;
                t.server(p -> {
                    BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
                    BlockPos.betweenClosed(feet.offset(-9, -1, -9), feet.offset(9, -1, 9)).forEach(b -> {
                        old.putIfAbsent(b.immutable(), p.serverLevel().getBlockState(b));
                        p.serverLevel().setBlock(b, floor.defaultBlockState(), 2);
                    });
                    return null;
                });
                for (int j = 0; j < 6; j++) {
                    pack.add(foe(EntityType.ZOMBIE, 5 + j % 2 * 2, j * 1.2 - 3, null));
                }
            }).during(at + 60, at + 195, () -> t.server(p -> {
                for (Mob m : pack) {
                    Vec3 before = last.put(m.getId(), m.position());
                    double apart = Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ());
                    if (before != null && !Strikes.of(m).busy() && Turns.mustWait(m, p) && apart > 3 && apart < 5.2) {
                        walked[0] += before.distanceTo(m.position()) > 0.01 ? 1 : 0;
                        walked[1]++;
                    }
                }
                return null;
            })).at(at + 90, () -> t.shot("floor" + at)).at(at + 196, () -> t.check("they walk around on " + floor,
                    walked[1] > 100 && walked[0] / walked[1] > 0.6, walked[0] + " of " + walked[1] + " ticks"));
        }
        return scene.at(floors.size() * 200, () -> t.server(p -> {
            old.forEach((b, state) -> p.serverLevel().setBlock(b, state, 2));
            return null;
        }));
    }

    /** Nobody walks around a player who cannot be reached. */
    private Scene pillar() {
        return new Scene("foe-pillar").at(-10, () -> {
            night();
            t.server(p -> {
                BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
                for (int i = 0; i < 3; i++) {
                    p.level().setBlockAndUpdate(feet.above(i), Blocks.STONE.defaultBlockState());
                }
                p.teleportTo(p.serverLevel(), t.x, t.y + 3, t.z, 0, 0);
                return null;
            });
            t.orbit(20, 30, 8);
        }).at(0, () -> {
            for (int i = 0; i < 4; i++) {
                pack.add(foe(EntityType.ZOMBIE, 6, i * 1.5 - 2, null));
            }
        }).during(120, 259, () -> t.server(p -> {
            for (Mob m : pack) {
                double away = Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ());
                average += away / pack.size() / 140;
                List<String> doing = m.goalSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning)
                        .map(g -> g.getGoal().getClass().getSimpleName()).toList();
                if (doing.contains(WaitTurnGoal.class.getSimpleName())) {
                    seen++;
                }
                if (away > distance) {
                    distance = away;
                    furthest = doing.toString();
                }
            }
            return null;
        })).shots(t, 60, 120, 190, 260).at(261, () -> {
            t.check("nobody walks around who cannot be reached", seen == 0, seen + " ticks");
            // As in Minecraft, one of them may stroll a few steps before it looks for the way again.
            t.check("all gather at the foot of the pillar", average < 2.2, "on average " + average + ", furthest " + distance
                    + " while " + furthest);
        });
    }

    /** Against somebody who is not a player everything is as in Minecraft. */
    private Scene others() {
        return new Scene("foe-villager").at(-10, () -> {
            night();
            t.orbit(90, 10, 5);
        }).at(0, () -> {
            Mob villager = t.spawn(EntityType.VILLAGER, 3, 1, false);
            foe = t.spawn(EntityType.ZOMBIE, 3, -1, true);
            pack.add(villager);
            t.server(p -> {
                p.setGameMode(GameType.CREATIVE);
                foe.setTarget(villager);
                return null;
            });
        }).during(1, 60, () -> {
            if (shown(foe) != null) {
                seen++;
            }
        }).shots(t, 20, 40).at(61, () -> {
            t.check("a zombie hurts a villager without a warning", seen == 0 && t.server(p ->
                    hits.stream().anyMatch(h -> h.target() == pack.getFirst() && h.blow() == null)), hits.size());
            Mob golem = t.spawn(EntityType.IRON_GOLEM, 3, 3, true);
            t.server(p -> {
                golem.setTarget(foe);
                return null;
            });
        }).at(120, () -> t.check("and a golem hurts the zombie", t.server(p ->
                !foe.isAlive() || foe.getHealth() < foe.getMaxHealth()), t.health(foe)));
    }

    // Leaps and arrows.

    private Scene leap() {
        int[] first = new int[1]; // It may leap twice: only one of them is for the pictures.
        return new Scene("foe-spider-leap").at(-10, () -> {
            first[0] = -1;
            night();
            t.orbit(90, 8, 8);
        }).at(0, () -> foe = foe(EntityType.SPIDER, 3.8, 0, null)).during(1, 60, () -> {
            FoeMove move = shown(foe);
            if (move != null && move.id().equals("spider_leap")) {
                first[0] = first[0] < 0 ? move.start() : first[0];
                int at = Math.round(shownFor(foe));
                if (move.start() == first[0] && List.of(2, 6, 11, 13, 14, 16, 18, 22).contains(at)) {
                    t.shot("l" + (at < 10 ? "0" : "") + at);
                }
                seen = 1;
            }
            t.server(p -> {
                // Pinned until it leaps, or it would come close enough to bite.
                if (!Strikes.of(foe).busy() && onGroundAlone()) {
                    foe.moveTo(t.x, t.y, t.z + 3.4, 180, 0);
                }
                return null;
            });
        }).at(61, () -> t.check("a spider leaps with a warning and hurts once", seen == 1 && t.server(p ->
                hits.stream().filter(h -> "spider_leap".equals(h.blow())).count()) >= 1, onPlayer()));
    }

    private boolean onGroundAlone() {
        return hits.isEmpty() && foe.onGround();
    }

    private Scene bow() {
        return new Scene("foe-bow").at(-10, () -> {
            night();
            t.view(CameraType.FIRST_PERSON);
            t.pitch = 0;
        }).at(0, () -> foe = foe(EntityType.SKELETON, 7, 0, Items.BOW)).during(1, 120, () -> {
            FoeMove move = shown(foe);
            if (move != null && move.id().equals(FoeMove.BOW)) {
                if (seen < 3) {
                    seen++;
                    t.shot("bow" + seen);
                }
                t.server(p -> {
                    FoeMove told = FoeMove.of(foe);
                    if (told != null) {
                        began.putIfAbsent(foe.getId(), p.level().getGameTime() - (long) told.elapsed(foe, 0));
                    }
                    return null;
                });
            }
        }).at(121, () -> {
            Long warned = began.get(foe.getId());
            t.check("the string is heard six ticks before the arrow", warned != null && !arrows.isEmpty()
                    && Math.abs(arrows.getFirst() - warned - 6) <= 1, warned + " and " + arrows);
        });
    }

    // Our own blows, on a husk that has been given other goals.

    private void own(double ahead, double left, FoeTable.Row... options) {
        foe = foe(EntityType.HUSK, ahead, left, Items.IRON_AXE);
        t.server(p -> {
            foe.goalSelector.removeAllGoals(g -> true);
            foe.goalSelector.addGoal(1, new WaitTurnGoal((PathfinderMob) foe));
            foe.goalSelector.addGoal(2, new StrikeGoal((PathfinderMob) foe, 1, new FoeTable("own", List.of(options))));
            return null;
        });
    }

    private static Attack one(BlowPower power) {
        return Attack.of(Blow.of("test_" + power.name(), 16, 14, 1.6).power(power).damage(5));
    }

    private Scene cues() {
        Scene scene = new Scene("foe-cues").at(-10, () -> {
            night();
            t.view(CameraType.FIRST_PERSON);
            t.pitch = -4;
        });
        BlowPower[] powers = {BlowPower.STRONG, BlowPower.UNSTOPPABLE, BlowPower.MAGIC};
        for (int i = 0; i < powers.length; i++) {
            BlowPower power = powers[i];
            scene.at(i * 50, this::back).at(i * 50, () -> own(2.1, 0, FoeTable.Row.of(one(power), 1, 0)));
            scene.during(i * 50 + 1, i * 50 + 48, () -> {
                FoeMove move = shown(foe);
                if (move != null) {
                    int at = Math.round(shownFor(foe));
                    if (List.of(1, 3, 7, 13).contains(at)) {
                        t.shot(power.name().toLowerCase() + "-" + (at < 10 ? "0" : "") + at);
                    }
                }
            });
            scene.at(i * 50 + 49, () -> {
                t.check(power + " blow of our own lands", t.server(p -> hits.stream()
                        .anyMatch(h -> ("test_" + power.name()).equals(h.blow()))), onPlayer());
                hits.clear();
                discard(foe);
            });
        }
        return scene;
    }

    /** The light of each kind of warning, with this player's own blow going across it. */
    private Scene cuesBehindTheBlade() {
        Scene scene = new Scene("body-eyes-warned").at(-10, () -> {
            night();
            t.view(CameraType.FIRST_PERSON);
            t.pitch = -4;
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
        BlowPower[] powers = {BlowPower.STRONG, BlowPower.UNSTOPPABLE, BlowPower.MAGIC};
        for (int i = 0; i < powers.length; i++) {
            BlowPower power = powers[i];
            int hit = i;
            scene.at(i * 50, () -> {
                seen = 0;
                back();
                own(2.1, 0, FoeTable.Row.of(one(power), 1, 0));
            });
            scene.during(i * 50 + 1, i * 50 + 48, () -> {
                FoeMove move = shown(foe);
                if (move == null || seen > 0) {
                    return;
                }
                int at = Math.round(shownFor(foe));
                seen = at > 8 ? 1 : 0; // One warning of each kind is enough.
                if (at == 1) {
                    PlayerAnimations.play(t.player().getId(), CombatClips.hit(hit), false);
                } else if (at <= 8) {
                    t.shot(power.name().toLowerCase() + "-" + at);
                }
            });
            scene.at(i * 50 + 49, () -> discard(foe));
        }
        return scene;
    }

    /** Three blows in a row, the last one all around, and a charge from afar that nothing stops. */
    private Scene chain() {
        Attack three = Attack.of(Blow.of("test_first", 12, 4, 1.8).damage(2), Blow.of("test_second", 10, 4, 1.8).damage(2),
                Blow.of("test_third", 16, 20, 2.2).shape(BlowShape.around(2.4)).sweeps().power(BlowPower.STRONG).damage(3));
        Attack charge = Attack.of(Blow.of("test_charge", 18, 20, 1).charge(0.8, 14).power(BlowPower.UNSTOPPABLE).damage(4));
        return new Scene("foe-chain").at(-10, () -> {
            night();
            t.orbit(75, 12, 6);
        }).at(0, () -> own(2, 0, FoeTable.Row.of(three, 1, 200))).during(1, 70, () -> chainFrames("test_")).at(75, () -> {
            List<String> got = onPlayer().stream().map(Hit::blow).toList();
            t.check("the three blows of a chain land in order",
                    got.equals(List.of("test_first", "test_second", "test_third")), onPlayer());
            discard(foe);
            hits.clear();
            attacked.clear();
            back();
            t.orbit(20, 15, 6);
        }).at(80, () -> own(7, 0, new FoeTable.Row(charge, 5, 9, 1, 200))).during(81, 135, () -> chainFrames("test_charge"))
                .at(136, () -> t.check("a charge crosses the field and hurts once", onPlayer().size() == 1
                        && "test_charge".equals(onPlayer().getFirst().blow()), onPlayer()));
    }

    private void chainFrames(String ids) {
        FoeMove move = shown(foe);
        if (move != null && move.id().startsWith(ids)) {
            int at = Math.round(shownFor(foe));
            if ((at == move.windup() - 3 || at == move.windup() + 1 || at == move.windup() + 6)
                    && attacked.add(move.id().hashCode() + at)) {
                t.shot(move.id().substring(5) + "-" + at);
            }
        }
    }

    /** The goals meant for our own mobs share the turns as the monsters of Minecraft do. */
    private Scene ownGroup() {
        return new Scene("foe-own-group").at(-10, () -> {
            night();
            t.orbit(20, 50, 9);
        }).at(0, () -> {
            for (int i = 0; i < 4; i++) {
                own(6, i * 1.5 - 2, FoeTable.Row.of(one(BlowPower.NORMAL), 1, 0));
                pack.add(foe);
            }
        }).during(1, 360, () -> t.server(p -> {
            int busy = 0;
            for (Mob m : pack) {
                if (Strikes.of(m).busy()) {
                    busy++;
                    attacked.add(m.getId());
                }
            }
            mostAtOnce = Math.max(mostAtOnce, busy);
            return null;
        })).shots(t, 100, 200, 300).at(361, () -> {
            t.check("no more than two of our own attack at once", mostAtOnce == 1 || mostAtOnce == 2, mostAtOnce);
            t.check("and all four get their turn", attacked.size() == 4, attacked.size());
        });
    }

    /** The aegis against each power. The guard and the parry have scenes of their own. */
    private Scene defences() {
        return new Scene("foe-defences").at(-10, () -> {
            night();
            t.orbit(150, 5, 4);
        }).at(0, () -> foe = t.spawn(EntityType.HUSK, 1.6, 0, false)).at(2, () -> t.tap(SorceryKeys.AEGIS)).at(6, () -> {
            boolean strong = harm(BlowPower.STRONG);
            boolean red = harm(BlowPower.UNSTOPPABLE);
            t.check("the aegis stops a strong blow", !strong, strong);
            t.check("but not an unstoppable one", red, red);
        }).at(30, () -> {
            t.server(p -> {
                p.invulnerableTime = 0;
                var state = SorceryAttachments.state(p);
                state.raiseFarness();
                p.setData(SorceryAttachments.STATE, state);
                p.setData(SorceryAttachments.FARNESS, true);
                return null;
            });
            boolean red = harm(BlowPower.UNSTOPPABLE);
            t.check("Farness stops an unstoppable one", !red, red);
            t.server(p -> {
                p.setData(SorceryAttachments.FARNESS, false);
                return null;
            });
        });
    }

    private boolean harm(BlowPower power) {
        return t.server(p -> Strikes.harm(foe, one(power).blows().getFirst(), p));
    }

    // Out of sight.

    private Scene arc() {
        return new Scene("foe-arc").at(-10, this::night).at(0, () -> {
            t.view(CameraType.FIRST_PERSON);
            pack.add(foe(EntityType.ZOMBIE, -2.1, 0.4, null));
            pack.add(foe(EntityType.SPIDER, -0.4, 1.8, null));
            pack.add(foe(EntityType.SKELETON, -4, -7, Items.BOW));
        }).during(1, 90, () -> {
            int arcs = ThreatArcs.shown();
            if (arcs > mostAtOnce) {
                mostAtOnce = arcs;
            }
            if (arcs > 0 && seen < 11 && ++seen % 2 == 0) {
                t.shot("arc" + (seen < 10 ? "0" : "") + seen);
            }
        }).at(91, () -> {
            t.check("an arc warns of whoever strikes from behind", mostAtOnce >= 1, mostAtOnce);
            pack.forEach(this::discard);
            seen = 0;
            back();
        }).at(95, () -> foe = foe(EntityType.ZOMBIE, 2.1, 0, null)).during(96, 140, () -> {
            if (shown(foe) != null) {
                seen++;
                if (ThreatArcs.shown() > 0 && !shotTaken) {
                    shotTaken = true;
                    t.shot("wrong");
                }
            }
        }).at(141, () -> {
            t.check("nothing at the edge for whoever is in sight", seen > 5 && !shotTaken, seen + " " + shotTaken);
            discard(foe);
            back();
            shotTaken = false;
            // Straight behind, where the hearts and the bars are.
            foe = foe(EntityType.ZOMBIE, -2.1, 0, null);
        }).during(142, 180, () -> {
            if (ThreatArcs.shown() > 0 && !shotTaken && shownFor(foe) >= 8) {
                shotTaken = true;
                t.shot("behind");
            }
        }).at(181, () -> t.check("and one for whoever is right behind", shotTaken, shotTaken));
    }

    /** Somebody on the side of the map: the arc goes beside it. */
    private Scene arcByMap() {
        return new Scene("foe-arc-map").at(-10, this::night).at(0, () -> {
            t.view(CameraType.FIRST_PERSON);
            shotTaken = false;
            foe = foe(EntityType.ZOMBIE, -0.6, -2, null);
        }).during(1, 60, () -> {
            if (ThreatArcs.shown() > 0 && !shotTaken && shownFor(foe) >= 8) {
                shotTaken = true;
                t.shot("right");
            }
        }).at(61, () -> {
            t.check("an arc warns of whoever is on that side", shotTaken, shotTaken);
            discard(foe);
        });
    }

    private static void set(boolean enemies) {
        ((ModConfigSpec.BooleanValue) ServerConfig.SPEC.getValues().get("enemies.enemiesEnabled")).set(enemies);
    }

    private Scene off() {
        return new Scene("foe-off").at(-10, () -> {
            night();
            set(false);
        }).at(0, () -> foe = foe(EntityType.ZOMBIE, 1.3, 0, null)).during(1, 40, () -> {
            if (shown(foe) != null) {
                seen++;
            }
        }).at(41, () -> {
            set(true);
            t.check("switched off, a zombie hits as in Minecraft", seen == 0 && !onPlayer().isEmpty()
                    && onPlayer().getFirst().blow() == null, seen + " " + onPlayer());
        });
    }
}
