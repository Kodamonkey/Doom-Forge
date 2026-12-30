package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.bestiary.BestiaryEntities;
import dev.doomforge.bestiary.BestiaryItems;
import dev.doomforge.bestiary.Cinderling;
import dev.doomforge.bestiary.LanternOrb;
import dev.doomforge.bestiary.LanternWraith;
import dev.doomforge.bestiary.MurkCreature;
import dev.doomforge.bestiary.SlagSentinel;
import dev.doomforge.bestiary.Stalker;
import dev.doomforge.combat.server.Blows;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.murk.MurkDwellers;
import dev.doomforge.murk.MurkSpawns;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** The creatures of the fog: their bodies, how each one fights and how each one is beaten. */
final class BestiaryScenes {
    private record Hit(LivingEntity target, LivingEntity by, long at, float amount, String kind) {
        @Override
        public String toString() {
            return kind + " " + amount;
        }
    }

    private final Playtest t;
    /** Written on the server thread and read while it waits. */
    private final List<Hit> hits = new ArrayList<>();
    private final List<MurkCreature> all = new ArrayList<>();
    private MurkCreature one;
    private boolean immortal;
    private long since;
    private int seen;
    private double most;
    private double least;
    private String told = "";

    BestiaryScenes(Playtest t) {
        this.t = t;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (!t.playing("bestiary-") || e.getEntity().level().isClientSide) {
                return;
            }
            Strikes.Landing landing = Strikes.landing(e.getSource());
            hits.add(new Hit(e.getEntity(), e.getSource().getEntity() instanceof LivingEntity l ? l : null,
                    e.getEntity().level().getGameTime(), e.getNewDamage(),
                    landing == null ? e.getSource().type().msgId() : landing.blow().id()));
            if (immortal && e.getEntity() instanceof ServerPlayer p) {
                p.setHealth(p.getMaxHealth());
            }
        });
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c0", List.of(bodies(), gait(), cinderling(), soles(), chain(), pack(), stalker(), stare(), torn(), stagger(), sentinel(),
                shield(), wave(), wraith(), orbs(), thread(), mixed(), roof(), stairs(), players(), dwellers(), switches()));
    }

    // What every scene needs.

    private Scene scene(String name) {
        return new Scene("bestiary-" + name).at(-10, () -> {
            hits.clear();
            all.clear();
            one = null;
            immortal = true;
            seen = 0;
            since = 0;
            most = 0;
            least = 1000;
            told = "";
        });
    }

    private void night() {
        t.server(p -> {
            p.serverLevel().setDayTime(18000);
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 120, 0, false, false));
            return null;
        });
    }

    private <T extends MurkCreature> T come(EntityType<T> type, double ahead, double left, boolean ai) {
        T mob = t.spawn(type, ahead, left, ai);
        t.server(p -> {
            all.add(mob);
            if (ai) {
                mob.setTarget(p);
            }
            return null;
        });
        return mob;
    }

    private void fog(boolean on) {
        t.server(p -> {
            MurkWorld.reset(p.server);
            if (on) {
                MurkWorld.force(p.server, new Blotch(t.x, t.z, 90, (int) t.y - 20, (int) t.y + 30));
            }
            return null;
        });
    }

    /** What the client knows of what it is doing, or null. */
    private FoeMove shown(Mob mob) {
        return t.mc.level.getEntity(mob.getId()) instanceof LivingEntity body ? FoeMove.of(body) : null;
    }

    private float shownFor(Mob mob) {
        return shown(mob).elapsed(t.mc.level.getEntity(mob.getId()), 0);
    }

    /** Pictures of the first blow of {@link #one}: warned, landing and resting. */
    private void picture(int... ticks) {
        FoeMove move = one == null ? null : shown(one);
        if (move != null && !move.staggered() && seen < ticks.length && shownFor(one) >= ticks[seen]) {
            t.shot("blow" + (ticks[seen] < 10 ? "0" : "") + ticks[seen]);
            seen++;
        }
    }

    private List<Hit> onPlayer() {
        return t.server(p -> hits.stream().filter(h -> h.target() == p).toList());
    }

    private List<Hit> on(LivingEntity who) {
        return t.server(p -> hits.stream().filter(h -> h.target() == who).toList());
    }

    private BlowResult strike(MurkCreature at, BlowKind kind, float damage) {
        return t.server(p -> {
            at.invulnerableTime = 0;
            BlowResult result = Blows.ask(p, at, kind);
            if (result == BlowResult.LANDS) {
                at.hurt(p.damageSources().playerAttack(p), damage);
            }
            return result;
        });
    }

    private void kill(MurkCreature who) {
        t.server(p -> who.hurt(p.damageSources().genericKill(), 10000));
    }

    private void move(double ahead, double left) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x + left, t.y, t.z + ahead, 0, 0);
            return null;
        });
    }

    private double distance(MurkCreature who) {
        return t.server(p -> Math.hypot(who.getX() - p.getX(), who.getZ() - p.getZ()));
    }

    // Bodies.

    private Scene bodies() {
        return scene("bodies").at(-9, () -> {
            come(BestiaryEntities.CINDERLING.get(), 2.6, 2.6, false);
            come(BestiaryEntities.STALKER.get(), 3.2, 0.9, false);
            come(BestiaryEntities.SLAG_SENTINEL.get(), 3.2, -1.2, false);
            come(BestiaryEntities.LANTERN_WRAITH.get(), 3, -3.2, false);
            t.pitch = 12;
            t.mc.options.hideGui = true;
        }).at(0, () -> t.shot("front")).at(2, () -> turn(135)).at(32, () -> t.shot("quarter")).at(34, () -> turn(90)) // A still body follows its head some 26 ticks later.
                .at(64, () -> t.shot("side")).at(66, () -> turn(0)).at(96, () -> t.shot("back")).at(98, () -> {
                    turn(150);
                    night();
                    t.server(p -> p.removeAllEffects());
                }).at(128, () -> t.shot("night")).at(129, () -> {
                    fog(true);
                }).at(172, () -> t.shot("murk")).at(173, () -> fog(false));
    }

    private void turn(float yaw) {
        t.server(p -> {
            for (MurkCreature each : all) {
                each.setYRot(yaw);
                each.setYBodyRot(yaw);
                each.setYHeadRot(yaw);
            }
            return null;
        });
    }

    /** Each one walks across the view, seen from its side. */
    private Scene gait() {
        Scene scene = scene("gait").at(-9, () -> {
            t.pitch = 8;
            t.mc.options.hideGui = true;
        });
        List<EntityType<? extends MurkCreature>> types = List.of(BestiaryEntities.CINDERLING.get(), BestiaryEntities.STALKER.get(),
                BestiaryEntities.SLAG_SENTINEL.get(), BestiaryEntities.LANTERN_WRAITH.get());
        for (int i = 0; i < types.size(); i++) {
            EntityType<? extends MurkCreature> type = types.get(i);
            String name = EntityType.getKey(type).getPath();
            int from = i * 44;
            scene.at(from, () -> {
                one = come(type, 4.5, type == BestiaryEntities.CINDERLING.get() ? 6 : type == BestiaryEntities.STALKER.get() ? 5.5 : 3, true);
                t.server(p -> {
                    one.setTarget(null);
                    one.targetSelector.removeAllGoals(g -> true);
                    one.goalSelector.removeAllGoals(g -> true);
                    return null;
                });
            }).during(from + 1, from + 42, () -> t.server(p -> {
                one.getNavigation().moveTo(t.x - 9, one.getY(), t.z + 4.5, 1);
                return null;
            }));
            for (int k = 0; k < 4; k++) {
                int at = from + (type == BestiaryEntities.CINDERLING.get() ? 15 + 3 * k : 24 + 4 * k);
                scene.at(at, () -> t.shot(name + at));
            }
            double[] was = new double[1];
            scene.at(from + 15, () -> was[0] = t.server(p -> one.getX())).at(from + 35, () -> {
                double speed = t.server(p -> was[0] - one.getX());
                t.check(name + " walks", speed > 1.5, speed + " blocks per second");
            }).at(from + 43, () -> t.server(p -> {
                one.discard();
                return null;
            }));
        }
        return scene;
    }

    // Cinderling.

    /** What whoever it jumps at sees of its paws. */
    private Scene soles() {
        return scene("soles").at(-9, () -> {
            night();
            t.view(CameraType.FIRST_PERSON);
            t.pitch = 5;
        }).at(0, () -> one = come(BestiaryEntities.CINDERLING.get(), 3.4, 0, true)).during(1, 45, () -> picture(11, 13, 14, 15, 16))
                .at(46, () -> t.check("it is seen jumping", seen >= 4, seen));
    }

    private Scene cinderling() {
        return scene("cinderling").at(-9, () -> {
            night();
            t.orbit(90, 8, 7);
        }).at(0, () -> one = come(BestiaryEntities.CINDERLING.get(), 3.4, 0, true)).during(1, 45, () -> picture(4, 8, 11, 14, 19))
                .at(46, () -> {
                    List<Hit> got = onPlayer();
                    t.check("it jumps for 4", !got.isEmpty() && got.getFirst().amount() == 4
                            && got.getFirst().kind().equals("cinderling_leap"), got);
                    t.server(p -> {
                        Strikes.of(one).cut();
                        one.setNoAi(true);
                        one.moveTo(t.x, t.y, t.z + 1.1, 180, 0);
                        hits.clear();
                        return null;
                    });
                }).at(52, () -> {
                    strike(one, BlowKind.COMBO, 100);
                    since = t.server(p -> { // Neither its jump nor this blow may have left them apart.
                        one.setDeltaMovement(Vec3.ZERO);
                        one.moveTo(p.getX(), t.y, p.getZ() + 1.4, 180, 0);
                        return p.level().getGameTime();
                    });
                }).shots(t, 54, 57, 60, 63, 65, 67, 69).at(64, () -> {
                    int loot = loot();
                    t.check("dead, it still holds what it has", onPlayer().isEmpty() && loot == 0, onPlayer() + " " + loot);
                }).at(72, () -> {
                    List<Hit> got = onPlayer();
                    t.check("it bursts 14 ticks later for 3", got.size() == 1 && got.getFirst().amount() == 3
                            && got.getFirst().at() - since >= 13 && got.getFirst().at() - since <= 15
                            && got.getFirst().kind().equals("doomforge.cinder_burst"), got + " after "
                                    + (got.isEmpty() ? -1 : got.getFirst().at() - since) + ", " + distance(one) + " blocks away");
                    t.check("and is gone", t.server(p -> one.isRemoved()), "");
                });
    }

    private int loot() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8)).size());
    }

    private Scene chain() {
        List<Cinderling> group = new ArrayList<>();
        return scene("chain").at(-9, () -> {
            group.clear();
            night();
            t.orbit(40, 25, 6.5);
            for (double left : new double[] {0, 1.4, 5}) {
                group.add(come(BestiaryEntities.CINDERLING.get(), 3.5, left, false));
            }
            t.server(p -> {
                group.get(1).setHealth(2);
                return null;
            });
        }).at(0, () -> strike(group.getFirst(), BlowKind.COMBO, 100)).shots(t, 6, 12, 15, 17, 24, 29, 31).at(20, () -> {
            List<Hit> near = on(group.get(1));
            t.check("its burst hurts its own", near.size() == 1 && near.getFirst().amount() == 2 || near.size() == 1
                    && near.getFirst().amount() == 3, near);
            t.check("whoever made it burst gets the credit", t.server(p -> !near.isEmpty() && near.getFirst().by() == p), "");
            t.check("which kills one that was weak", t.server(p -> group.get(1).isDeadOrDying()), "");
        }).at(36, () -> {
            t.check("and that one bursts too", t.server(p -> group.get(1).isRemoved()), "");
            t.check("but not one that is far", on(group.get(2)).isEmpty(), on(group.get(2)));
            t.check("nor the player, further than two blocks", onPlayer().isEmpty(), onPlayer());
        });
    }

    /** Four against somebody who stands still: how far apart their blows are. */
    private Scene pack() {
        return scene("pack").at(-9, () -> {
            night();
            t.orbit(35, 32, 9);
        }).at(0, () -> {
            for (int i = 0; i < 4; i++) {
                come(BestiaryEntities.CINDERLING.get(), 9 + i % 2, i * 1.6 - 2.4, true);
            }
        }).shots(t, 12, 30, 45, 60, 75, 90, 120, 160).during(1, 260, () -> t.server(p -> {
            most = Math.max(most, all.stream().filter(m -> Strikes.of(m).busy()).count());
            return null;
        })).at(261, () -> {
            List<Hit> got = onPlayer();
            long gap = 1000;
            for (int i = 1; i < got.size(); i++) {
                gap = Math.min(gap, got.get(i).at() - got.get(i - 1).at());
            }
            t.check("the pack keeps coming", got.size() >= 5 && got.stream().map(Hit::by).distinct().count() >= 3,
                    got.size() + " blows by " + got.stream().map(Hit::by).distinct().count());
            t.check("never two at the same time", gap >= 13 && most <= 2, "gap " + gap + ", at once " + most);
        });
    }

    // Stalker.

    private float seenNow() {
        return t.mc.level.getEntity(one.getId()) instanceof Stalker s ? s.seen(1) : -1;
    }

    private Scene stalker() {
        return scene("stalker").at(-11, () -> t.mc.options.renderDistance().set(4)).at(-9, () -> {
            night();
            t.server(p -> p.removeAllEffects());
            fog(true);
        }).at(0, () -> {
            one = come(BestiaryEntities.STALKER.get(), 11, 1, false);
            t.mc.options.hideGui = true;
            t.pitch = 0;
        }).at(40, () -> {
            t.shot("eyes-11");
            t.check("in the fog its body is not seen", seenNow() < 0.05f, seenNow());
            t.server(p -> {
                one.moveTo(t.x + 1, t.y, t.z + 5, 170, 0);
                return null;
            });
        }).at(48, () -> t.shot("eyes-5")).at(49, () -> {
            t.server(p -> {
                one.discard();
                return null;
            });
            t.orbit(150, 16, 7);
            t.forgetSounds();
            one = come(BestiaryEntities.STALKER.get(), 12, 0, true);
        }).during(50, 420, () -> {
            if (onPlayer().isEmpty()) {
                least = Math.min(least, distance(one));
                picture(3, 8, 13, 16, 24);
                if (seen == 1 && told.isEmpty()) {
                    told = String.format("whisper %b, from %.0f degrees", t.heard(SoundEvents.SOUL_ESCAPE.value()),
                            t.server(p -> Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(one.getZ() - p.getZ(),
                                    one.getX() - p.getX())) - 90))));
                }
            } else {
                picture(3, 8, 13, 16, 24);
            }
        }).at(421, () -> {
            List<Hit> got = onPlayer();
            t.check("it strikes from behind, after a whisper, for 8", !got.isEmpty() && got.getFirst().amount() == 8
                    && told.startsWith("whisper true"), got + " " + told);
            fog(false);
        });
    }

    /** The player keeps looking at it. */
    private Scene stare() {
        return scene("stare").at(-9, () -> {
            night();
            t.holdLook = false;
        }).at(0, () -> one = come(BestiaryEntities.STALKER.get(), 12, 0, true)).during(1, 300, () -> {
            if (t.mc.level.getEntity(one.getId()) instanceof Stalker s) {
                Vec3 to = s.position().add(0, 1.3, 0).subtract(t.mc.player.getEyePosition());
                t.mc.player.setYRot((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90);
                t.mc.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
            }
            double far = distance(one);
            least = Math.min(least, far);
            most = Math.max(most, far);
        }).shots(t, 6, 40).at(301, () -> {
            t.holdLook = true;
            t.check("stared at, it stays away and does not strike", onPlayer().isEmpty() && least > 8 && most > 13,
                    onPlayer() + " between " + least + " and " + most);
        });
    }

    /** The guard goes up at the last moment. */
    private Scene torn() {
        boolean[] pressed = new boolean[1];
        return scene("torn").at(-9, () -> {
            pressed[0] = false;
            night();
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.orbit(100, 10, 5);
        }).at(0, () -> {
            one = come(BestiaryEntities.STALKER.get(), 2.2, 0, true);
            t.server(p -> Strikes.of(one).start(Stalker.RAKE, p));
        }).during(1, 40, () -> {
            FoeMove move = shown(one);
            if (!pressed[0] && move != null && !move.staggered() && t.server(p -> Strikes.of(one).elapsed()) >= 10) {
                pressed[0] = true;
                t.press(t.mc.options.keyUse);
            }
            if (since == 0 && t.server(p -> Stagger.active(one))) {
                since = t.server(p -> p.level().getGameTime());
                t.release(t.mc.options.keyUse);
            }
        }).shots(t, 12, 18, 24, 34, 60).at(34, () -> {
            t.check("a parry tears its veil", onPlayer().isEmpty() && since > 0 && seenNow() == 1, onPlayer() + " " + seenNow());
        }).during(35, 100, () -> {
            if (told.isEmpty() && t.server(p -> !Stagger.active(one))) {
                told = "" + (t.server(p -> p.level().getGameTime()) - since);
            }
        }).at(101, () -> t.check("and holds it 60 ticks", !told.isEmpty() && Math.abs(Integer.parseInt(told) - 60) <= 2, told));
    }

    /** All of them staggered, and then dying. */
    private Scene stagger() {
        return scene("stagger").at(-9, () -> {
            come(BestiaryEntities.CINDERLING.get(), 3.2, 3, true);
            come(BestiaryEntities.STALKER.get(), 3.2, 1.2, true);
            come(BestiaryEntities.SLAG_SENTINEL.get(), 3.4, -0.9, true);
            come(BestiaryEntities.LANTERN_WRAITH.get(), 3, -3.2, true);
            t.pitch = 14;
            t.mc.options.hideGui = true;
        }).at(0, () -> t.server(p -> {
            all.forEach(m -> Stagger.apply(m, 26));
            return null;
        })).shots(t, 2, 8, 20).at(22, () -> t.server(p -> {
            all.forEach(m -> {
                m.setNoAi(true);
                m.hurt(p.damageSources().genericKill(), 10000);
            });
            return null;
        })).shots(t, 23, 24, 25, 28, 31, 34, 37, 40);
    }

    // Slag sentinel.

    private Scene sentinel() {
        return scene("sentinel").at(-9, () -> {
            night();
            t.orbit(75, 12, 9);
        }).at(0, () -> one = come(BestiaryEntities.SLAG_SENTINEL.get(), 2.6, 0, true)).during(1, 70, () -> {
            picture(5, 12, 17, 19, 22, 28, 36);
            t.server(p -> {
                Strikes s = Strikes.of(one);
                if (s.phase() == StrikePhase.WINDUP && s.elapsed() == 10) {
                    told += Blows.ask(p, one, BlowKind.COMBO) + " ";
                } else if (s.phase() == StrikePhase.RECOVERY && s.elapsed() == 40) {
                    told += Blows.ask(p, one, BlowKind.COMBO) + " ";
                }
                return null;
            });
        }).at(71, () -> {
            List<Hit> got = onPlayer();
            t.check("its hammer takes 9", !got.isEmpty() && got.getFirst().amount() == 9
                    && got.getFirst().kind().equals("slag_hammer"), got);
            t.check("the shield stops a blow while it warns and not after its own", told.startsWith("BLOCKED LANDS"), told);
        });
    }

    private Scene shield() {
        return scene("shield").at(-9, () -> {
            night();
            t.orbit(110, 10, 8);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            one = come(BestiaryEntities.SLAG_SENTINEL.get(), 2.4, 0, false);
        }).at(0, () -> t.tap(t.mc.options.keyAttack)).shots(t, 4, 6, 8).at(14, () ->
                t.check("a sword bounces off its front", t.health(one) == 50, t.health(one))).at(15, () -> t.server(p -> {
                    Arrow arrow = new Arrow(p.serverLevel(), t.x, t.y + 1.4, t.z + 0.5, new ItemStack(Items.ARROW), null);
                    arrow.shoot(0, 0, 1, 2, 0);
                    p.serverLevel().addFreshEntity(arrow);
                    return null;
                })).at(20, () -> t.check("and so does an arrow", t.health(one) == 50, t.health(one))).at(21, () -> {
                    turn(0);
                    strike(one, BlowKind.COMBO, 10);
                    t.check("from behind it is hurt", t.health(one) < 50, t.health(one));
                    turn(180);
                }).at(24, () -> {
                    float before = t.health(one);
                    strike(one, BlowKind.CRITICAL, 10);
                    t.check("a critical goes through", t.health(one) < before, t.health(one));
                    t.server(p -> {
                        one.setNoAi(false);
                        return null;
                    });
                }).at(50, () -> {
                    strike(one, BlowKind.PLUNGE, 1);
                    t.check("a plunge breaks the shield", t.server(p -> ((SlagSentinel) one).broken() && Stagger.active(one)), "");
                }).shots(t, 51, 53, 58, 75).at(100, () -> {
                    float before = t.health(one);
                    BlowResult now = strike(one, BlowKind.COMBO, 10);
                    t.check("and from then on its front is open", now == BlowResult.LANDS && t.health(one) < before,
                            now + " " + t.health(one));
                    t.shot("broken");
                    boolean kept = t.server(p -> {
                        var tag = one.saveWithoutId(new CompoundTag());
                        SlagSentinel again = BestiaryEntities.SLAG_SENTINEL.get().create(p.serverLevel());
                        again.load(tag);
                        boolean broken = again.broken();
                        tag.remove("ShieldBroken");
                        SlagSentinel old = BestiaryEntities.SLAG_SENTINEL.get().create(p.serverLevel());
                        old.load(tag);
                        return broken && !old.broken();
                    });
                    t.check("and it is saved", kept, "");
                });
    }

    /** Out of reach of the hammer the wave still comes, and is jumped over. */
    private Scene wave() {
        Scene scene = scene("wave").at(-9, () -> {
            night();
            t.orbit(75, 14, 10);
        }).at(0, () -> one = come(BestiaryEntities.SLAG_SENTINEL.get(), 5, 0, true));
        for (int round = 0; round < 2; round++) {
            boolean jump = round == 1;
            int from = 2 + 70 * round;
            boolean[] jumped = new boolean[1];
            scene.at(from, () -> {
                jumped[0] = false;
                t.server(p -> {
                    hits.clear();
                    one.moveTo(t.x, t.y, t.z + 4.6, 180, 0);
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                    p.setDeltaMovement(0, 0, 0);
                    return null;
                });
            }).at(from + 2, () -> t.server(p -> Strikes.of(one).start(SlagSentinel.HAMMER, p))).during(from + 3, from + 45, () -> {
                int elapsed = t.server(p -> Strikes.of(one).elapsed());
                if (jump && !jumped[0] && elapsed >= 20) {
                    jumped[0] = true;
                    t.tap(t.mc.options.keyJump);
                }
                if (!jump) {
                    picture(17, 19, 21, 23, 25);
                }
            }).at(from + 46, () -> t.check(jump ? "and is jumped over" : "it reaches four blocks for less",
                    jump ? onPlayer().isEmpty() : onPlayer().size() == 1 && onPlayer().getFirst().kind().equals("slag_wave")
                            && onPlayer().getFirst().amount() > 3 && onPlayer().getFirst().amount() < 5, onPlayer()));
        }
        return scene;
    }

    // Lantern wraith.

    private double over(MurkCreature who) {
        return t.server(p -> who.getY() - t.y);
    }

    private Scene wraith() {
        return scene("wraith").at(-9, () -> {
            night();
            t.orbit(65, 2, 12);
        }).at(0, () -> one = come(BestiaryEntities.LANTERN_WRAITH.get(), 7, 0, true)).at(48, () -> {
            t.check("it floats three blocks up", over(one) > 2.5 && over(one) < 3.3, over(one));
            t.shot("floats");
        }).during(49, 170, () -> {
            picture(6, 15, 17, 28, 40, 52, 75);
            if (shown(one) != null && !shown(one).staggered() && shownFor(one) > shown(one).windup() + 25) {
                least = Math.min(least, over(one));
            }
        }).at(171, () -> {
            List<Hit> got = onPlayer();
            t.check("three orbs of 4", got.size() == 3 && got.stream().allMatch(h -> h.amount() == 4), got);
            t.check("and then it comes down within reach", least < 0.8, least);
        }).at(215, () -> t.check("and goes up again", over(one) > 2.2, over(one)));
    }

    private Scene orbs() {
        return scene("orbs").at(-9, () -> {
            night();
            t.orbit(60, 10, 7);
        }).at(0, () -> {
            one = come(BestiaryEntities.LANTERN_WRAITH.get(), 7, 0, true);
            t.server(p -> Strikes.of(one).start(LanternWraith.ORBS, p));
        }).at(17, () -> t.tap(SorceryKeys.AEGIS)).during(18, 90, () -> {
            boolean back = t.server(p -> p.serverLevel().getEntitiesOfClass(LanternOrb.class, p.getBoundingBox().inflate(14))
                    .stream().anyMatch(LanternOrb::returned));
            if (back && seen < 3) {
                seen++;
                t.shot("back" + seen);
            }
        }).at(91, () -> t.check("the aegis sends one back to it", on(one).stream().anyMatch(h ->
                h.amount() == 6 && h.by() instanceof ServerPlayer), on(one) + " and on the player " + onPlayer()));
    }

    private Scene thread() {
        MurkCreature[] ally = new MurkCreature[1];
        return scene("thread").at(-9, () -> {
            night();
            t.orbit(35, 12, 8);
        }).at(0, () -> {
            ally[0] = come(BestiaryEntities.CINDERLING.get(), 4, 2, true);
            one = come(BestiaryEntities.LANTERN_WRAITH.get(), 7, -2, true);
            t.server(p -> {
                ally[0].goalSelector.removeAllGoals(g -> true);
                one.goalSelector.removeAllGoals(g -> true);
                return null;
            });
        }).at(20, () -> {
            boolean tied = t.server(p -> ((LanternWraith) one).ally() == ally[0]);
            t.check("its thread finds an ally", tied, tied);
            strike(ally[0], BlowKind.COMBO, 10);
            t.check("who takes 40 % less", on(ally[0]).size() == 1 && Math.abs(on(ally[0]).getFirst().amount() - 6) < 0.01, on(ally[0]));
            t.shot("thread");
        }).at(24, () -> t.shot("thread2")).at(27, () -> kill(one)).at(30, () -> {
            boolean free = t.server(p -> !ally[0].hasEffect(MobEffects.DAMAGE_RESISTANCE));
            strike(ally[0], BlowKind.COMBO, 5);
            t.check("with the wraith dead it is gone", free && on(ally[0]).getLast().amount() == 5, free + " " + on(ally[0]));
        }).shots(t, 31, 36, 42);
    }

    // All together.

    private Scene mixed() {
        return scene("mixed").at(-9, () -> {
            night();
            t.orbit(30, 24, 10);
        }).at(0, () -> {
            for (int i = 0; i < 3; i++) {
                come(BestiaryEntities.CINDERLING.get(), 8, i * 1.8 - 1.8, true);
            }
            come(BestiaryEntities.SLAG_SENTINEL.get(), 7, 4, true);
            come(BestiaryEntities.LANTERN_WRAITH.get(), 10, -3, true);
            come(BestiaryEntities.STALKER.get(), 13, 5, true);
        }).shots(t, 20, 40, 60, 80, 100, 125, 150, 180, 220, 260, 300, 340).during(1, 400, () -> t.server(p -> {
            most = Math.max(most, all.stream().filter(m -> Strikes.of(m).busy()).count());
            return null;
        })).at(401, () -> {
            List<Hit> got = onPlayer();
            Map<String, Integer> kinds = new TreeMap<>();
            got.forEach(h -> kinds.merge(h.kind(), 1, Integer::sum));
            t.check("everybody gets to fight and never all at once", kinds.size() >= 4 && most <= 3, kinds + ", at once " + most);
            String tied = t.server(p -> all.stream().filter(m -> m instanceof LanternWraith).map(m ->
                    String.valueOf(((LanternWraith) m).ally())).findFirst().orElse(""));
            t.check("the thread goes to the sentinel", tied.contains("Sentinel"), tied);
        });
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(x0, y0, z0), feet.offset(x1, y1, z1))
                    .forEach(b -> p.serverLevel().setBlockAndUpdate(b, block.defaultBlockState()));
            return null;
        });
    }

    /** By day, in a hall three blocks high: they fight as outside. */
    private Scene roof() {
        return scene("roof").at(-11, () -> {
            box(-6, 3, -3, 6, 3, 12, Blocks.STONE_BRICKS);
            for (int[] wall : new int[][] {{-6, -3, -6, 12}, {6, -3, 6, 12}, {-6, 12, 6, 12}, {-6, -3, 6, -3}}) {
                box(wall[0], 0, wall[1], wall[2], 2, wall[3], Blocks.STONE_BRICKS);
            }
            t.server(p -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false)));
            t.pitch = 4;
        }).at(0, () -> {
            come(BestiaryEntities.CINDERLING.get(), 8, 2, true);
            come(BestiaryEntities.SLAG_SENTINEL.get(), 7, -1, true);
            come(BestiaryEntities.LANTERN_WRAITH.get(), 9, 0, true);
            come(BestiaryEntities.STALKER.get(), 9, 3, true);
        }).shots(t, 20, 50, 90, 150).during(1, 660, () -> most = Math.max(most, over(all.get(2)))).at(661, () -> {
            // So long because the stalker leaves alone whoever looks at it for up to 440 ticks.
            List<String> kinds = onPlayer().stream().map(Hit::kind).distinct().sorted().toList();
            t.check("under a roof all of them reach the player", kinds.containsAll(List.of("cinderling_leap", "slag_hammer",
                    "stalker_rake", "wraith_orbs")), kinds);
            t.check("and the wraith fits", most < 1.2, most);
            box(-6, 0, -3, 6, 3, 12, Blocks.AIR);
        });
    }

    /** The player is at the top of a stair of six steps. */
    private Scene stairs() {
        return scene("stairs").at(-11, () -> {
            for (int i = 0; i < 6; i++) {
                box(-3, 0, 2 + i, 3, 5 - i, 2 + i, Blocks.STONE_BRICKS);
            }
            box(-6, 0, -9, 6, 5, 1, Blocks.STONE_BRICKS);
        }).at(-8, () -> {
            t.server(p -> {
                p.teleportTo(p.serverLevel(), t.x, t.y + 6, t.z, 0, 0);
                return null;
            });
            t.orbit(60, 18, 10);
        }).at(0, () -> {
            come(BestiaryEntities.CINDERLING.get(), 12, 1, true);
            come(BestiaryEntities.SLAG_SENTINEL.get(), 11, -1, true);
            come(BestiaryEntities.LANTERN_WRAITH.get(), 13, 0, true);
        }).shots(t, 30, 60, 100, 160).at(330, () -> {
            List<String> kinds = onPlayer().stream().map(Hit::kind).distinct().sorted().toList();
            t.check("they climb a stair and fight on it", kinds.containsAll(List.of("cinderling_leap", "slag_hammer",
                    "wraith_orbs")), kinds);
            box(-6, 0, -9, 6, 6, 8, Blocks.AIR);
        });
    }

    /** Two players: the stalker goes for one, and the other sees it. */
    private Scene players() {
        FakePlayer[] other = new FakePlayer[1];
        return scene("players").at(-9, this::night).at(0, () -> {
            t.server(p -> {
                other[0] = new FakePlayer(p.serverLevel(), new GameProfile(
                        UUID.fromString("0d00f0a6-0000-4000-8000-000000000002"), "Watcher"));
                other[0].moveTo(t.x + 3, t.y, t.z, 180, 0);
                other[0].setYHeadRot(180);
                p.serverLevel().addNewPlayer(other[0]);
                return null;
            });
            one = come(BestiaryEntities.STALKER.get(), -11, 0, true);
            come(BestiaryEntities.LANTERN_WRAITH.get(), 7, 0, true);
            come(BestiaryEntities.CINDERLING.get(), 6, 3, true);
            t.server(p -> {
                all.getLast().setTarget(other[0]);
                return null;
            });
        }).during(1, 200, () -> t.server(p -> { // It looks at the stalker all the time.
            Vec3 to = one.position().add(0, 1.3, 0).subtract(other[0].getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
            other[0].setYRot(yaw);
            other[0].setYHeadRot(yaw);
            other[0].yHeadRotO = yaw;
            other[0].yRotO = yaw;
            other[0].setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
            other[0].xRotO = other[0].getXRot();
            return null;
        })).at(201, () -> {
            List<String> kinds = onPlayer().stream().map(Hit::kind).distinct().toList();
            t.check("one who watches covers the back of another", !kinds.contains("stalker_rake"), kinds);
            t.check("and the rest fight on", kinds.contains("wraith_orbs"), kinds);
            t.server(p -> {
                other[0].discard();
                return null;
            });
        });
    }

    // Where they come from.

    private Scene dwellers() {
        Map<String, Integer> came = new TreeMap<>();
        return scene("dwellers").at(-9, () -> {
            came.clear();
            night();
            fog(true);
        }).at(0, () -> {
            for (int i = 0; i < 60; i++) {
                t.server(p -> {
                    MurkDwellers.populate(p, MurkSpawns.dwellers());
                    for (MurkCreature each : p.serverLevel().getEntitiesOfClass(MurkCreature.class, p.getBoundingBox().inflate(70))) {
                        came.merge(BuiltInRegistries.ENTITY_TYPE.getKey(each.getType()).getPath(), 1, Integer::sum);
                        each.discard();
                    }
                    return null;
                });
            }
            t.check("the fog brings the four of them", came.size() == 4, came);
            t.check("and a wraith never alone", came.getOrDefault("cinderling", 0) >= came.getOrDefault("lantern_wraith", 0) * 2, came);
        }).at(4, () -> t.server(p -> MurkDwellers.populate(p, MurkSpawns.dwellers()))).at(6, () -> {
            int before = near();
            t.server(p -> {
                p.server.setDifficulty(Difficulty.PEACEFUL, true);
                return null;
            });
            most = before;
        }).at(10, () -> {
            t.check("in Peaceful there are none", most > 0 && near() == 0, most + " and then " + near());
            t.server(p -> {
                p.server.setDifficulty(Difficulty.NORMAL, true);
                return null;
            });
            fog(false);
        });
    }

    private int near() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(MurkCreature.class, p.getBoundingBox().inflate(70)).size());
    }

    private void set(String key, Object value) {
        ModConfigSpec.ConfigValue<Object> found = ServerConfig.SPEC.getValues().get("bestiary." + key);
        found.set(value);
    }

    private Scene switches() {
        return scene("switches").at(0, () -> {
            set("cinderling.enabled", false);
            boolean named = MurkSpawns.dwellers().stream().anyMatch(d -> d.type() == BestiaryEntities.CINDERLING.get());
            t.check("switched off, the fog does not bring it", !named, named);
            t.server(p -> {
                BlockPos at = BlockPos.containing(t.x, t.y, t.z + 4);
                BestiaryEntities.CINDERLING.get().spawn(p.serverLevel(), at, MobSpawnType.SPAWNER);
                return null;
            });
            most = near();
            t.server(p -> BestiaryEntities.CINDERLING.get().spawn(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z + 4),
                    MobSpawnType.SPAWN_EGG));
            t.check("nor anything else, but an egg does", most == 0 && near() == 1, most + " " + near());
            set("cinderling.enabled", true);
            set("stalker.health", 40.0);
            set("stalker.damage", 5.0);
            String numbers = t.server(p -> {
                Mob mob = BestiaryEntities.STALKER.get().spawn(p.serverLevel(), BlockPos.containing(t.x, t.y, t.z + 4), MobSpawnType.SPAWN_EGG);
                return mob.getHealth() + " " + mob.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
            });
            t.check("their numbers come from the config", numbers.equals("40.0 5.0"), numbers);
            set("stalker.health", 28.0);
            set("stalker.damage", 8.0);
        }).at(4, () -> {
            List<ItemStack> items = List.of(new ItemStack(BestiaryItems.ASH.get(), 12), new ItemStack(BestiaryItems.VESPERITE_SHARD.get(), 9),
                    new ItemStack(BestiaryItems.CINDERLING_EGG.get()), new ItemStack(BestiaryItems.STALKER_EGG.get()),
                    new ItemStack(BestiaryItems.SLAG_SENTINEL_EGG.get()), new ItemStack(BestiaryItems.LANTERN_WRAITH_EGG.get()));
            for (int i = 0; i < items.size(); i++) {
                t.give(i, items.get(i));
            }
            t.server(p -> {
                p.serverLevel().getEntitiesOfClass(MurkCreature.class, p.getBoundingBox().inflate(70)).forEach(MurkCreature::discard);
                return null;
            });
            t.interfaceScale(4);
        }).at(8, () -> t.shot("items")).at(9, () -> {
            Map<String, Integer> loot = new TreeMap<>();
            t.server(p -> {
                for (int i = 0; i < 40; i++) {
                    MurkCreature mob = BestiaryEntities.SLAG_SENTINEL.get().create(p.serverLevel());
                    mob.moveTo(t.x, t.y, t.z + 4, 0, 0);
                    p.serverLevel().addFreshEntity(mob);
                    mob.hurt(p.damageSources().playerAttack(p), 10000);
                    mob.discard();
                }
                for (ItemEntity item : p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(9))) {
                    loot.merge(BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).getPath(), item.getItem().getCount(), Integer::sum);
                    item.discard();
                }
                return null;
            });
            t.check("a sentinel leaves ash, nuggets and now and then a shard", loot.getOrDefault("ash", 0) >= 40
                    && loot.getOrDefault("iron_nugget", 0) >= 120 && loot.getOrDefault("vesperite_shard", 0) >= 4
                    && loot.getOrDefault("vesperite_shard", 0) <= 28, "of 40: " + loot);
        });
    }
}
