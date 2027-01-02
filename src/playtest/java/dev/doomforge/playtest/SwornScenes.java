package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.config.SwornConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.grave.Graves;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.rival.Arena;
import dev.doomforge.rival.Oren;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RivalRecord;
import dev.doomforge.rival.Ysra;
import dev.doomforge.rival.client.Blackout;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Mood;
import dev.doomforge.rival.core.OrenBlows;
import dev.doomforge.rival.core.OrenMind;
import dev.doomforge.rival.core.OrenTuning;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.rival.core.YsraBlows;
import dev.doomforge.rival.core.YsraTuning;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.RuinPiece;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.Spot;
import dev.doomforge.ruin.core.TrapClock.Phase;
import dev.doomforge.sorcery.ArcaneBolt;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Oren the Sworn and Ysra the Veiled: how they look, what their blows do, and the places that are theirs. */
final class SwornScenes {
    private record Hit(LivingEntity target, Entity by, float amount, String what) {}

    /** Above the ground, in the tower of the ruins. */
    private static final int TOP = 34;

    private final Playtest t;
    private final Options keys;
    private final List<Hit> hits = new ArrayList<>();
    private Rival foe;
    private ArmorStand mark;
    private Arena arena;
    private BlockPos middle;
    /** Each ruin on the flat world is a new one: nobody is left there from another scene. */
    private int places;
    private int seen;
    private int since;
    private float before;
    private float second;
    private double nearest;
    private boolean over;
    private boolean flag;
    private final List<String> notes = new ArrayList<>();

    // What the one who plays the duels remembers.
    private int clock;
    private int guardUntil;
    private int dashReady;
    private int strikeUntil;
    private int nextStrike;
    private int presses;
    private int parries;
    private int flasks;
    private int oaths;
    private int blinks;
    private boolean reels;
    private boolean wasSworn;
    private boolean wasGone;

    SwornScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (!t.playing("sworn-") || e.getEntity().level().isClientSide) {
                return;
            }
            Strikes.Landing landing = Strikes.landing(e.getSource());
            hits.add(new Hit(e.getEntity(), e.getSource().getEntity(), e.getNewDamage(),
                    landing != null ? landing.blow().id() : e.getSource().getMsgId()));
        });
    }

    List<Scene> all() {
        return Scene.tagged("jefes", "c0", List.of(orenPoses(), orenBlows(), ysraPoses(), ysraBlows(), dies(true), dies(false), diesFading(), salutes(), chain(), ceremony(),
                oathCosts(), courtesy(), alone(), letsGo(), fan(9), fan(1.8), without(), data(), saved(), duel(true), duel(false), towerBlinks(), towerDark(),
                towerFall(), towerThrows(), story("sworn-story-bastion", RuinKind.FALLEN_BASTION, false),
                story("sworn-story-tower", RuinKind.VEILED_TOWER, false),
                story("sworn-land-bastion", RuinKind.FALLEN_BASTION, true), story("sworn-land-tower", RuinKind.VEILED_TOWER, true)));
    }

    // What every scene needs.

    private void begin() {
        hits.clear();
        notes.clear();
        seen = 0;
        since = 0;
        nearest = 99;
        over = false;
        flag = false;
    }

    private Rival shown() {
        return t.mc.level.getEntity(foe.getId()) instanceof Rival rival ? rival : foe;
    }

    private void change(java.util.function.Consumer<ServerPlayer> what) {
        t.server(p -> {
            what.accept(p);
            return null;
        });
    }

    private void tough() {
        change(p -> p.setHealth(20));
    }

    private void go(Vec3 to, Vec3 at) {
        Vec3 way = at.subtract(to);
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        change(p -> p.teleportTo(p.serverLevel(), to.x, to.y, to.z, yaw, 0));
        t.player().setYRot(yaw);
        t.player().setXRot(5);
    }

    private Mind mind(Rival of) {
        try {
            var method = Rival.class.getDeclaredMethod("mind");
            method.setAccessible(true);
            return (Mind) method.invoke(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <V> void show(Class<?> owner, Rival of, String field, V value) {
        try {
            var key = owner.getDeclaredField(field);
            key.setAccessible(true);
            of.getEntityData().set((EntityDataAccessor<V>) key.get(null), value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void mortal(ServerPlayer p) {
        try {
            var spared = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            spared.setAccessible(true);
            spared.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.setHealth(1);
        p.invulnerableTime = 0;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("doomforge", path);
    }

    // How they look.

    /** One that does only what it is told, where the player is, who is not seen. */
    private void doll(boolean oren) {
        change(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 600, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
            foe = puppet(p.serverLevel(), oren);
            foe.moveTo(t.x, t.y, t.z, 0, 0);
            foe.setYHeadRot(0);
            p.serverLevel().addFreshEntity(foe);
            mark = new ArmorStand(p.serverLevel(), t.x, t.y, t.z + 6);
            mark.setInvisible(true);
            p.serverLevel().addFreshEntity(mark);
        });
    }

    private static Rival puppet(ServerLevel level, boolean oren) {
        return oren ? new Oren(RivalEntities.OREN.get(), level) {
            @Override
            protected void customServerAiStep() {}

            @Override
            protected void registerGoals() {}
        } : new Ysra(RivalEntities.YSRA.get(), level) {
            @Override
            protected void customServerAiStep() {}

            @Override
            protected void registerGoals() {}

            @Override
            public void onBlowImpact(Blow blow, boolean hurt) {}
        };
    }

    private void still(Scene scene, int at, String name, Stance stance, boolean drawn, int stagger, boolean sworn) {
        scene.at(at, () -> {
            t.orbit(150, 8, 8.4);
            change(p -> {
                foe.moveTo(t.x, t.y, t.z, 0, 0);
                show(Rival.class, foe, "DRAWN", drawn);
                show(Rival.class, foe, "STANCE", (byte) stance.ordinal());
                if (foe instanceof Oren) {
                    show(Oren.class, foe, "OATH_UNTIL", sworn ? p.level().getGameTime() + 200 : 0L);
                }
                if (stagger > 0) {
                    Stagger.apply(foe, stagger);
                }
            });
        }).at(at + 16, () -> t.shot(name + "-front")).at(at + 17, () -> t.orbit(60, 8, 8.4))
                .at(at + 19, () -> t.shot(name + "-side")).at(at + 20, () -> t.orbit(20, 14, 8.4))
                .at(at + 22, () -> t.shot(name + "-back"));
    }

    private void blow(Scene scene, int at, String name, Attack attack) {
        int impact = attack.firstImpact();
        scene.at(at, () -> {
            t.orbit(150, 8, 8.4);
            change(p -> {
                foe.moveTo(t.x, t.y, t.z, 0, 0);
                mark.setPos(t.x, t.y, t.z + 6);
                show(Rival.class, foe, "DRAWN", true);
                show(Rival.class, foe, "STANCE", (byte) 0);
                Strikes.of(foe).start(attack, mark);
            });
        }).at(at + impact - 3, () -> t.shot(name + "-raised")).at(at + impact - 2, () -> t.orbit(75, 8, 8.4))
                .at(at + impact - 1, () -> t.shot(name + "-raised-side")).at(at + impact, () -> t.shot(name + "-swing"))
                .at(at + impact + 2, () -> t.shot(name + "-struck")).at(at + impact + 3, () -> t.orbit(150, 8, 8.4))
                .at(at + impact + 5, () -> t.shot(name + "-struck-front"));
    }

    private Scene orenPoses() {
        Scene scene = new Scene("sworn-oren-poses").at(-10, () -> {
            begin();
            doll(true);
        });
        still(scene, 0, "idle", Stance.FREE, false, 0, false);
        still(scene, 25, "salute", Stance.STARING, false, 0, false);
        still(scene, 50, "ready", Stance.FREE, true, 0, false);
        still(scene, 75, "guard", Stance.GUARD, true, 0, false);
        still(scene, 100, "sworn", Stance.FREE, true, 0, true);
        still(scene, 125, "courtesy", Stance.COURTESY, true, 0, false);
        still(scene, 150, "broken", Stance.BROKEN, true, 24, false);
        return scene.at(180, () -> t.check("he is bigger than a rune knight", foe.getBbHeight() > 2.2, foe.getBbHeight()));
    }

    private Scene orenBlows() {
        OrenTuning o = OrenTuning.defaults();
        Attack four = OrenBlows.four(o);
        Scene scene = new Scene("sworn-oren-blows").at(-10, () -> {
            begin();
            doll(true);
        });
        for (int i = 0; i < 4; i++) {
            blow(scene, 50 * i, "slash" + (i + 1), new Attack(four.blows().subList(i, i + 1)));
        }
        blow(scene, 210, "strong", KnightBlows.strong(o.knight(), false));
        blow(scene, 270, "thrust", KnightBlows.thrust(o.knight()));
        blow(scene, 340, "oath", OrenBlows.oath(o));
        return scene.at(400, () -> t.check("the doll is Oren", foe instanceof Oren, foe));
    }

    private Scene ysraPoses() {
        Scene scene = new Scene("sworn-ysra-poses").at(-10, () -> {
            begin();
            doll(false);
        });
        still(scene, 0, "idle", Stance.FREE, false, 0, false);
        still(scene, 25, "wakes", Stance.STARING, false, 0, false);
        still(scene, 50, "ready", Stance.FREE, true, 0, false);
        still(scene, 75, "aegis", Stance.AEGIS, true, 0, false);
        scene.at(99, () -> change(p -> show(Ysra.class, foe, "MARK", new org.joml.Vector3f((float) t.x + 3, (float) t.y, (float) t.z + 1))))
                .at(100, () -> {
                    t.orbit(150, 12, 8.4);
                    change(p -> show(Rival.class, foe, "STANCE", (byte) Stance.FADING.ordinal()));
                }).at(103, () -> t.shot("fading-3")).at(106, () -> t.shot("fading-6")).at(111, () -> t.shot("fading-11"))
                .at(114, () -> change(p -> show(Rival.class, foe, "STANCE", (byte) 0))).at(116, () -> t.shot("comes-out"));
        still(scene, 125, "parried", Stance.FREE, true, 24, false);
        return scene.at(160, () -> t.check("the doll is Ysra", foe instanceof Ysra, foe));
    }

    private Scene ysraBlows() {
        YsraTuning y = YsraTuning.defaults();
        Scene scene = new Scene("sworn-ysra-blows").at(-10, () -> {
            begin();
            doll(false);
        });
        blow(scene, 0, "bolt", ArcanistBlows.bolt(y.arcanist()));
        blow(scene, 50, "charged", ArcanistBlows.charged(y.arcanist()));
        blow(scene, 110, "fan", YsraBlows.fan(y));
        blow(scene, 170, "repulsion", ArcanistBlows.repulsion(y.arcanist()));
        blow(scene, 230, "dark", YsraBlows.dark(y));
        return scene.at(300, () -> t.check("the doll is Ysra", foe instanceof Ysra, foe));
    }

    private Scene dies(boolean oren) {
        Scene scene = new Scene("sworn-dies-" + (oren ? "oren" : "ysra")).at(-10, () -> {
            begin();
            doll(oren);
            t.orbit(140, 8, 8.4);
        }).at(5, () -> change(p -> {
            show(Rival.class, foe, "DRAWN", true);
            foe.kill();
        })).shots(t, 8, 13, 18, 24, 32, 40, 50, 58);
        return scene.at(30, () -> t.check("the end takes its time", t.server(p -> !foe.isRemoved() && foe.isDeadOrDying()), ""))
                .at(75, () -> t.check("and then it is gone", t.server(p -> foe.isRemoved()), ""));
    }

    /** On her way elsewhere, by a fire or a poison that asks nothing: she comes back to be seen falling. */
    private Scene diesFading() {
        return new Scene("sworn-dies-fading").at(-10, () -> {
            begin();
            doll(false);
            t.orbit(140, 8, 8.4);
        }).at(5, () -> change(p -> {
            show(Rival.class, foe, "DRAWN", true);
            show(Rival.class, foe, "STANCE", (byte) Stance.FADING.ordinal());
        })).at(15, () -> {
            t.check("she is nowhere", ((Ysra) shown()).folded(1) == 1, ((Ysra) shown()).folded(1));
            change(p -> foe.kill());
        }).shots(t, 14, 17, 20, 24, 32, 40, 50, 58)
                .at(26, () -> t.check("and she is there to fall", ((Ysra) shown()).folded(1) == 0, ((Ysra) shown()).folded(1)));
    }

    // How they fight.

    /** The salute: nothing before it is over, and then the guard. */
    private Scene salutes() {
        return new Scene("sworn-salutes").at(-10, () -> {
            begin();
            t.pitch = 0;
        }).at(0, () -> foe = t.spawn(RivalEntities.OREN.get(), 8, 0, true)).during(1, 130, () -> {
            tough();
            if (since == 0 && t.server(p -> foe.mood()) == Mood.STARING) {
                since = t.server(p -> foe.tickCount);
            }
            if (since > 0 && seen == 0 && t.server(p -> Strikes.of(foe).busy())) {
                seen = t.server(p -> foe.tickCount) - since;
            }
        }).shots(t, 12, 24, 36, 50, 62, 80, 100, 128).at(131, () -> {
            t.check("he greets whoever comes in", since > 0, since);
            t.check("and strikes nobody before his salute is over", seen >= SwornConfig.salute() - 2, seen);
            t.check("160 of health", t.server(p -> foe.getMaxHealth()) == 160, t.server(p -> foe.getMaxHealth()));
        });
    }

    /** The knight of the gate leaves whoever fights a guardian to him, unless they strike him. */
    private Scene alone() {
        Rival[] knight = new Rival[1];
        return new Scene("sworn-alone").at(-10, this::begin).at(0, () -> knight[0] = t.spawn(RivalEntities.RUNE_KNIGHT.get(), 9, 3, true))
                .during(1, 400, this::tough).at(60, () -> {
                    t.check("the knight fights at first", t.server(p -> knight[0].getTarget() == p), "");
                    foe = t.spawn(RivalEntities.OREN.get(), 8, -2, true);
                }).during(100, 240, () -> {
                    seen += t.server(p -> knight[0].getTarget() == p) ? 1 : 0;
                    since += t.server(p -> foe.getTarget() == p) ? 1 : 0;
                }).at(170, () -> t.shot("alone")).at(241, () -> {
                    t.check("Oren fights", since > 130, since);
                    t.check("the knight leaves them alone", seen == 0, seen);
                    change(p -> knight[0].hurt(p.damageSources().playerAttack(p), 1));
                }).at(275, () -> {
                    t.check("he answers whoever strikes him", t.server(p -> knight[0].getTarget() == p), "");
                    change(p -> foe.discard());
                });
    }

    /** Only whoever sees a guardian fall is left alone for a while: one that lets them go leaves them to the others at once. */
    private Scene letsGo() {
        Rival[] knight = new Rival[1];
        return new Scene("sworn-lets-go").at(-10, this::begin).at(0, () -> foe = t.spawn(RivalEntities.OREN.get(), 8, -2, true))
                .during(1, 260, this::tough).at(40, () -> knight[0] = t.spawn(RivalEntities.RUNE_KNIGHT.get(), 9, 3, true))
                .during(60, 139, () -> seen += t.server(p -> knight[0].getTarget() == p) ? 1 : 0).at(140, () -> {
                    t.check("the knight leaves whoever fights him alone", seen == 0 && t.server(p -> foe.getTarget() == p), seen);
                    change(p -> foe.discard());
                }).during(141, 260, () -> since += t.server(p -> knight[0].getTarget() == null) ? 1 : 0)
                .at(261, () -> t.check("without him, the knight comes", since < 60, since + " ticks later"));
    }

    /** The four, against somebody who stands still: each one lands, with its number. */
    private Scene chain() {
        return new Scene("sworn-chain").at(-10, () -> {
            begin();
            foe = t.server(p -> puppet(p.serverLevel(), true));
        }).at(0, () -> {
            change(p -> {
                foe.moveTo(t.x, t.y, t.z + 2.4, 180, 0);
                p.serverLevel().addFreshEntity(foe);
                show(Rival.class, foe, "DRAWN", true);
            });
            t.orbit(110, 12, 6);
        }).at(5, () -> change(p -> Strikes.of(foe).start(OrenBlows.four(SwornConfig.oren()), p))).during(6, 90, this::tough)
                .shots(t, 12, 17, 24, 28, 34, 40, 46, 52, 56, 62).at(91, () -> {
                    List<String> got = hits.stream().filter(h -> h.by() == foe).map(h -> h.what() + " " + h.amount()).toList();
                    t.check("four blows", got.size() == 4, got);
                    t.check("with the damage of their numbers", got.size() == 4 && Math.abs(hits.get(0).amount() - 7.5) < 0.1
                            && Math.abs(hits.get(3).amount() - 10) < 0.1, got);
                });
    }

    /** At half health he swears. Standing on it hurts; jumping over it, or being elsewhere, does not. */
    private Scene ceremony() {
        return new Scene("sworn-ceremony").at(-10, () -> {
            begin();
            t.pitch = 5;
        }).at(0, () -> foe = t.spawn(RivalEntities.OREN.get(), 5, 0, true)).during(1, 400, () -> {
            if (!flag) {
                tough();
            }
            String now = t.server(p -> Strikes.of(foe).busy() ? Strikes.of(foe).blow().id() + " " + Strikes.of(foe).elapsed() : "");
            if (since == 0 && clockOf() > 70) {
                since = 1;
                change(p -> foe.setHealth(69));
            }
            if (since == 1 && now.startsWith(OrenBlows.OATH)) {
                since = 2;
                clock = 0;
                hits.clear();
            }
            if (since >= 2) {
                clock++;
                if (clock == 2) {
                    change(p -> p.teleportTo(p.serverLevel(), foe.getX(), foe.getY(), foe.getZ() - 2.5, 0, 0));
                }
                if (clock == 15 || clock == 30 || clock == 39 || clock == 43 || clock == 47 || clock == 60 || clock == 100) {
                    t.shot("c" + clock);
                }
                if (clock == 12) {
                    before = t.health(foe);
                    change(p -> {
                        foe.invulnerableTime = 0;
                        foe.hurt(p.damageSources().playerAttack(p), 20);
                    });
                }
                if (clock == 14) {
                    t.check("nothing hurts him while he swears", t.health(foe) == before, t.health(foe) + " of " + before);
                }
                if (clock == 42 && over) {
                    t.tap(keys.keyJump);
                }
                if (clock == 56) {
                    long shocks = hits.stream().filter(h -> h.what().equals(OrenBlows.SHOCK)).count();
                    t.check(over ? "jumped over it does nothing" : "it hurts whoever stands on it", over ? shocks == 0 : shocks == 1
                            && hits.stream().anyMatch(h -> Math.abs(h.amount() - 8) < 0.1), hits);
                    t.check("the oath is on for everybody to see", ((Oren) shown()).oathLeft() > 200, ((Oren) shown()).oathLeft());
                }
                if (clock == 104) {
                    if (over) {
                        t.endScene();
                        return;
                    }
                    // Once more, over it.
                    over = true;
                    change(p -> {
                        foe.discard();
                    });
                    foe = t.spawn(RivalEntities.OREN.get(), 5, 0, true);
                    since = 0;
                    change(p -> p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0));
                }
            }
        }).at(401, () -> t.check("he swore twice", over && since == 2 && clock > 56, since + " " + clock));
    }

    private int clockOf() {
        return t.server(p -> foe.tickCount);
    }

    /** The same slash, parried and guarded, with and without the oath. */
    private Scene oathCosts() {
        float[] posture = new float[2];
        float[] stamina = new float[2];
        Scene scene = new Scene("sworn-oath-costs").at(-10, () -> {
            begin();
            t.give(0, new ItemStack(Items.IRON_SWORD));
            foe = t.server(p -> puppet(p.serverLevel(), true));
        }).at(-8, () -> change(p -> {
            foe.moveTo(t.x, t.y, t.z + 2.4, 180, 0);
            p.serverLevel().addFreshEntity(foe);
            show(Rival.class, foe, "DRAWN", true);
        }));
        for (int i = 0; i < 2; i++) {
            int oath = i;
            int at = 120 * i;
            scene.at(at, () -> {
                if (oath == 1) {
                    change(p -> {
                        ((OrenMind) mind(foe)).swear(p.level().getGameTime());
                        show(Oren.class, foe, "OATH_UNTIL", p.level().getGameTime() + 240);
                    });
                }
                change(p -> Strikes.of(foe).start(new Attack(OrenBlows.four(SwornConfig.oren()).blows().subList(0, 1)), p));
                before = t.server(p -> mind(foe).posture());
            }).at(at + 8, () -> t.press(keys.keyUse)).at(at + 14, () -> {
                posture[oath] = before - t.server(p -> mind(foe).posture());
                t.shot("parry" + oath);
            }).at(at + 20, () -> t.release(keys.keyUse)).at(at + 50, () -> {
                change(p -> {
                    p.setData(dev.doomforge.stamina.Stamina.STATE, dev.doomforge.stamina.core.StaminaState.full(ServerConfig.stamina()));
                    foe.moveTo(t.x, t.y, t.z + 2.4, 180, 0);
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                });
                t.press(keys.keyUse);
            }).at(at + 70, () -> {
                second = t.stamina();
                change(p -> Strikes.of(foe).start(new Attack(OrenBlows.four(SwornConfig.oren()).blows().subList(0, 1)), p));
            }).at(at + 85, () -> {
                stamina[oath] = second - t.stamina();
                t.shot("guard" + oath);
                double apart = t.server(p -> Math.hypot(foe.getX() - p.getX(), foe.getZ() - p.getZ()));
                t.check("his body does not cover the eyes of whoever guards", apart > 1.2, apart);
            }).at(at + 90, () -> t.release(keys.keyUse));
        }
        return scene.at(230, () -> {
            t.check("no blow got through", hits.isEmpty(), hits);
            t.check("a parry takes posture", posture[0] > 0.05, posture[0]);
            t.check("and twice as much under the oath", Math.abs(posture[1] - 2 * posture[0]) < 0.02, posture[1]);
            t.check("a guarded blow costs stamina", stamina[0] > 1, stamina[0]);
            t.check("and twice as much under the oath", Math.abs(stamina[1] - 2 * stamina[0]) < 0.1, stamina[1]);
        });
    }

    /** Whoever is on the floor has nothing to fear from him. */
    private Scene courtesy() {
        int[] free = new int[1]; // Ticks since he ended the blow that he was making when the player fell.
        return new Scene("sworn-courtesy").at(-10, () -> {
            begin();
            free[0] = 0;
        }).at(0, () -> {
            foe = t.spawn(RivalEntities.OREN.get(), 4, 0, true);
            t.film(new Vec3(t.x - 8, t.y + 4, t.z + 1), new Vec3(t.x, t.y + 1, t.z + 1));
        }).during(1, 100, this::tough).during(101, 220, () -> {
            tough();
            if (clockOf() % 10 == 0) {
                change(p -> Stagger.apply(p, 30));
            }
            boolean busy = t.server(p -> Strikes.of(foe).busy() && Strikes.of(foe).elapsed() < 2 && Strikes.of(foe).index() == 0);
            if (busy && since++ == 0 && seen > 20) {
                notes.add("began a blow after " + seen);
            }
            boolean waiting = t.server(p -> foe.stance()) == Stance.COURTESY;
            if (waiting) {
                seen++;
            }
            if (waiting || free[0] > 0) {
                free[0]++;
            }
        }).shots(t, 130, 160, 190).at(221, () -> {
            t.check("he steps back and waits", seen > 40 && seen > free[0] - 3, seen + " of " + free[0]);
            t.check("and begins no blow", notes.isEmpty(), notes);
            hits.clear();
        }).during(222, 330, this::tough).at(331, () ->
                t.check("then it goes on", hits.stream().anyMatch(h -> h.by() == foe), hits.size()));
    }

    /** Three bolts, and room between them; those who stand still take one. */
    /** @param away blocks from her: however near, the three are one blow. */
    private Scene fan(double away) {
        int[] most = new int[1];
        return new Scene(away < 5 ? "sworn-fan-near" : "sworn-fan").at(-10, () -> {
            begin();
            most[0] = 0;
            foe = t.server(p -> new Ysra(RivalEntities.YSRA.get(), p.serverLevel()) {
                @Override
                protected void customServerAiStep() {}

                @Override
                protected void registerGoals() {}
            });
        }).at(0, () -> {
            change(p -> {
                foe.moveTo(t.x, t.y, t.z + away, 180, 0);
                p.serverLevel().addFreshEntity(foe);
                show(Rival.class, foe, "DRAWN", true);
            });
            t.pitch = 0;
        }).at(5, () -> change(p -> Strikes.of(foe).start(YsraBlows.fan(SwornConfig.ysra()), p))).shots(t, 10, 18, 24, 27, 30)
                .during(20, 45, () -> most[0] = Math.max(most[0], t.server(p -> p.serverLevel()
                        .getEntitiesOfClass(ArcaneBolt.class, p.getBoundingBox().inflate(30)).size()))).at(50, () -> {
                    t.check("three bolts", away < 5 || most[0] == 3, most[0]);
                    t.check("only one of them reaches whoever stands still", hits.size() == 1
                            && Math.abs(hits.getFirst().amount() - 6.5) < 0.1, hits);
                });
    }

    /** Out of an egg, with neither tower nor pillars: she goes round a circle of her own, and never on top of anybody. */
    private Scene without() {
        int[] back = new int[1]; // Ticks since she came out.
        return new Scene("sworn-without-pillars").at(-10, () -> {
            begin();
            blinks = 0;
            wasGone = false;
            promised = null;
        }).at(0, () -> foe = t.spawn(RivalEntities.YSRA.get(), 6, 0, true)).at(10, () -> t.orbit(20, 30, 9)).during(1, 940, () -> {
            tough();
            boolean was = wasGone;
            watchBlink();
            if (promised != null) { // She may come out anywhere: from the side, with the player and the light in the picture.
                Vec3 way = promised.subtract(t.player().position());
                Vec3 middle = t.player().position().add(way.scale(0.5));
                double far = way.horizontalDistance() / 2 + 3;
                t.film(middle.add(new Vec3(way.z, 0, -way.x).normalize().scale(far)).add(0, far / 2, 0), middle.add(0, 1, 0));
            }
            back[0] = was && !wasGone ? 1 : back[0] > 0 ? back[0] + 1 : 0;
            if (back[0] == 8 && blinks <= 3) {
                t.shot("blink" + blinks + "-out");
            }
            if (clockOf() > 80 && clockOf() % 30 == 0) {
                // On the far side of her, so that she backs off towards her place: driven too far from it she gives up
                // and begins again, which is not what is looked at here.
                change(p -> {
                    Vec3 home = foe.home() == null ? foe.position() : foe.home();
                    Vec3 out = foe.position().subtract(home).multiply(1, 0, 1);
                    Vec3 beside = foe.position().add((out.length() < 0.1 ? new Vec3(0, 0, -1) : out.normalize()).scale(2));
                    p.teleportTo(p.serverLevel(), beside.x, foe.getY(), beside.z, 0, 0);
                });
            }
            flag |= t.server(p -> foe.mood() == Mood.RETURNING);
        }).at(941, () -> {
            t.check("nobody has driven her away from her place", !flag, foe.position());
            t.check("she goes from place to place", blinks >= 2, blinks);
            t.check("with room, and where the light said", notes.isEmpty(), notes);
        });
    }

    /** Each time she goes: how far from the player the light is, and whether she comes out there. */
    private Vec3 promised;

    private void watchBlink() {
        boolean gone = t.server(p -> foe.stance() == Stance.FADING);
        if (gone && !wasGone) {
            blinks++;
            promised = t.server(p -> ((Ysra) foe).mark());
            double room = t.server(p -> Math.hypot(p.getX() - promised.x, p.getZ() - promised.z));
            if (room < 4.4) {
                notes.add("the light was " + room + " from the player");
            }
            if (arena != null && arena.pillars().stream().noneMatch(b -> Math.hypot(b.getX() + 0.5 - promised.x, b.getZ() + 0.5 - promised.z) < 2)) {
                notes.add("not at a pillar: " + promised);
            }
        }
        if (gone && blinks <= 3 && t.server(p -> foe.tickCount) % 4 == 0) {
            t.shot("blink" + blinks + "-" + shown().stanceAge());
        }
        if (!gone && wasGone && t.server(p -> foe.position().distanceTo(promised)) > 1.6 && !t.server(p -> Stagger.active(foe))) {
            notes.add("she came out somewhere else: " + t.server(p -> foe.position()) + " instead of " + promised);
        }
        wasGone = gone;
    }

    private Scene data() {
        return new Scene("sworn-data").at(-10, () -> {
            begin();
            t.give(0, new ItemStack(BuiltInRegistries.ITEM.get(id("oren_spawn_egg"))));
            t.give(1, new ItemStack(BuiltInRegistries.ITEM.get(id("ysra_spawn_egg"))));
        }).at(0, () -> {
            t.check("the config gives the numbers of the design: Oren", SwornConfig.oren().equals(OrenTuning.defaults()), SwornConfig.oren());
            t.check("Ysra", SwornConfig.ysra().equals(YsraTuning.defaults()), SwornConfig.ysra());
            t.check("both wake", SwornConfig.wakes(id("oren")) && SwornConfig.wakes(id("ysra")), "");
            for (EntityType<? extends Rival> type : List.of(RivalEntities.OREN.get(), RivalEntities.YSRA.get())) {
                String name = type.getDescription().getString();
                t.check("it has a name", !name.contains("."), name);
                t.check("a boss for the rest", type.is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"))), name);
                Rival one = t.spawn(type, 4, 2, false);
                String kept = t.server(p -> {
                    Boat boat = new Boat(p.serverLevel(), t.x, t.y, t.z + 4);
                    String got = one.startRiding(boat) + " " + one.canUsePortal(true) + " " + one.canBeLeashed() + " "
                            + one.removeWhenFarAway(1e6) + " " + one.requiresCustomPersistence();
                    var table = p.server.reloadableRegistries().getLootTable(one.getLootTable());
                    return got + " " + (table != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
                });
                t.check(name + ": no boat, no portal, no lead, it stays, and it leaves something", kept.endsWith("true true")
                        && kept.startsWith("false false false"), kept);
                change(p -> one.discard());
            }
            for (int slot = 0; slot < 2; slot++) {
                String name = t.player().getInventory().getItem(slot).getHoverName().getString();
                t.check("the egg has a name", !name.contains(".") && !name.equals("Air"), name);
            }
        }).at(3, () -> t.shot("eggs"));
    }

    private Scene saved() {
        return new Scene("sworn-saved").at(0, () -> {
            for (EntityType<? extends Rival> type : List.of(RivalEntities.OREN.get(), RivalEntities.YSRA.get())) {
                String got = t.server(p -> {
                    Rival one = type.create(p.serverLevel());
                    one.moveTo(t.x, t.y, t.z + 4);
                    Arena place = new Arena(p.blockPosition(), p.blockPosition().above(), 9, p.blockPosition().north(), List.of(p.blockPosition().east()));
                    ((dev.doomforge.rival.Guardian) one).settle(place);
                    p.serverLevel().addFreshEntity(one);
                    one.setHealth(20);
                    CompoundTag tag = new CompoundTag();
                    one.save(tag);
                    Rival again = (Rival) EntityType.loadEntityRecursive(tag, p.serverLevel(), e -> e);
                    boolean same = place.equals(((dev.doomforge.rival.Guardian) again).arena()) && again.home().distanceTo(one.home()) < 0.01;
                    one.discard();
                    again.setUUID(java.util.UUID.randomUUID());
                    p.serverLevel().addFreshEntity(again);
                    boolean whole = again.getHealth() == again.getMaxHealth();
                    tag.putString("Arena", "nonsense");
                    tag.putString("OathLeft", "nonsense");
                    tag.putString("Dark", "nonsense");
                    Rival torn = (Rival) EntityType.loadEntityRecursive(tag, p.serverLevel(), e -> e);
                    again.discard();
                    return same + " " + whole + " " + (torn != null && ((dev.doomforge.rival.Guardian) torn).arena() == null);
                });
                t.check("it comes back with its place, whole if nobody was fighting it, and nonsense does no harm",
                        got.equals("true true true"), got);
            }
        });
    }

    // A whole duel, with the keys and with nothing but what can be seen. Iron on, iron in hand, three draughts.

    private Scene duel(boolean oren) {
        return new Scene("sworn-duel-" + (oren ? "oren" : "ysra")).at(-10, () -> {
            begin();
            t.give(0, new ItemStack(Items.IRON_SWORD));
            change(p -> {
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            });
            t.holdLook = false;
            arena = null;
            clock = guardUntil = dashReady = strikeUntil = nextStrike = presses = parries = flasks = oaths = blinks = 0;
            reels = wasSworn = wasGone = false;
        }).at(0, () -> foe = oren ? t.spawn(RivalEntities.OREN.get(), 9, 0, true) : t.spawn(RivalEntities.YSRA.get(), 9, 0, true))
                .during(1, 4200, () -> play(oren)).at(4201, () -> t.check("the duel ends", over, t.health(foe)));
    }

    private void play(boolean oren) {
        if (over) {
            return;
        }
        clock++;
        Rival it = shown();
        var me = t.player();
        if (!foe.isAlive() || me.isDeadOrDying()) {
            over = true;
            release();
            Map<String, Long> taken = new TreeMap<>();
            hits.stream().filter(h -> h.target() instanceof ServerPlayer).forEach(h -> taken.merge(h.what(), 1L, Long::sum));
            t.check("whoever reads it wins", !me.isDeadOrDying(), String.format(Locale.ROOT,
                    "%.0f seconds, %d of 3 draughts, %d parries of %d presses, %d oaths, %d blinks, it has %.0f left; it landed %s and took %d",
                    clock / 20.0, flasks, parries, presses, oaths, blinks, t.health(foe), taken,
                    hits.stream().filter(h -> h.target() == foe).count()));
            if (me.isDeadOrDying()) {
                me.respawn();
                t.mc.setScreen(null);
            }
            t.endScene();
            return;
        }
        if (clock % 90 == 0 && clock < 1700) {
            t.shot("t" + clock);
        }
        boolean sworn = it instanceof Oren one && one.sworn();
        oaths += sworn && !wasSworn ? 1 : 0;
        wasSworn = sworn;
        boolean gone = it.stance() == Stance.FADING;
        blinks += gone && !wasGone ? 1 : 0;
        wasGone = gone;
        double apart = lookAt(it);
        FoeMove move = FoeMove.of(it);
        boolean staggered = move != null && move.staggered();
        parries += staggered && !reels && guardUntil + 4 > clock ? 1 : 0;
        reels = staggered;
        boolean warns = move != null && move.phase(it, 0) == StrikePhase.WINDUP;
        int left = warns ? move.windup() - (int) move.elapsed(it, 0) : 99;
        boolean covered = it.stance().covers();
        for (KeyMapping key : List.of(keys.keyUp, keys.keyDown, keys.keyLeft, keys.keyRight)) {
            t.release(key);
        }
        if (me.getHealth() < 9 && flasks < 3 && apart > 4 && !warns) {
            flasks++;
            change(p -> p.heal(10));
        }
        boolean close = apart < 6;
        boolean swears = move != null && move.id().equals(OrenBlows.OATH);
        if (swears) {
            t.release(keys.keyUse);
            t.release(keys.keyAttack);
            if (warns && apart < 6.5) {
                t.press(keys.keyDown);
            } else if (!warns && apart > 2.4) {
                t.press(keys.keyUp);
            } else if (!warns && nextStrike <= clock) {
                t.tap(keys.keyAttack);
                nextStrike = clock + 10;
            }
            return;
        }
        if (warns && left <= 4 && move.power() == BlowPower.NORMAL && close && guardUntil <= clock) {
            guardUntil = clock + left + 3;
            presses++;
        } else if (warns && left <= 4 && move.power() != BlowPower.NORMAL && close && dashReady <= clock) {
            dash(move.id().equals(ArcanistBlows.REPULSION) ? keys.keyDown : keys.keyRight);
        } else if (!oren && dashReady <= clock && boltNear()) {
            dash(keys.keyRight);
        }
        if (guardUntil > clock) {
            if (!keys.keyUse.isDown()) {
                t.press(keys.keyUse); // Pressing it again and again closes the window of the parry.
            }
            t.release(keys.keyAttack);
            return;
        }
        t.release(keys.keyUse);
        if (strikeUntil > clock) {
            if (!keys.keyAttack.isDown()) {
                t.press(keys.keyAttack);
            }
        } else {
            t.release(keys.keyAttack);
            boolean open = staggered || it.stance() == Stance.BROKEN;
            boolean calm = move == null && !covered && !gone;
            if (apart < 3.2 && staggered && CombatAttachments.streak(me) >= 3) {
                strikeUntil = clock + 16;
            } else if (apart < 3.4 && (open && !covered || calm && nextStrike <= clock || !oren && !covered && !gone)) {
                t.tap(keys.keyAttack);
                nextStrike = clock + 24;
            }
        }
        if (!oren) {
            if (apart > 2.4) {
                t.press(keys.keyUp);
                me.setSprinting(true);
            }
            if (apart > 5) {
                t.press(clock / 14 % 2 == 0 ? keys.keyRight : keys.keyLeft);
            }
        } else if (apart > 2.7) {
            t.press(keys.keyUp);
        } else if (apart < 1.8) {
            t.press(keys.keyDown);
        }
    }

    private double lookAt(Entity it) {
        var me = t.player();
        Vec3 to = it.position().add(0, 1.3, 0).subtract(me.getEyePosition());
        me.setYRot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90);
        me.setXRot((float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
        return to.horizontalDistance();
    }

    private void dash(KeyMapping towards) {
        t.press(towards);
        t.tap(MobilityKeys.DASH);
        dashReady = clock + 14;
    }

    private boolean boltNear() {
        var me = t.player();
        return !t.mc.level.getEntitiesOfClass(ArcaneBolt.class, me.getBoundingBox().inflate(6), b -> {
            Vec3 speed = b.getDeltaMovement();
            return speed.lengthSqr() > 0.01 && speed.normalize().dot(me.getEyePosition().subtract(b.position()).normalize()) > 0.85;
        }).isEmpty();
    }

    private void release() {
        for (KeyMapping key : List.of(keys.keyUp, keys.keyDown, keys.keyLeft, keys.keyRight, keys.keyUse, keys.keyAttack)) {
            t.release(key);
        }
    }

    // In their own places.

    /** Puts the ruin on the flat world, or finds one in the land, and learns where its arena is. The player is far over it. */
    private Scene ruin(Scene scene, RuinKind kind, boolean land) {
        return scene.at(-11, () -> {
            begin();
            arena = null;
            t.renderDistance(6);
            middle = land ? t.server(p -> RuinScenes.nearest(p.serverLevel(), kind, p.serverLevel().getSharedSpawnPos(), 1).getFirst()
                    .at(new Spot(0, 0, 0))) : BlockPos.containing(t.x + 600 + 150 * places++, t.y, t.z);
            t.travel(middle.getX() + 0.5, middle.getY() + 60, middle.getZ() + 0.5, GameType.SPECTATOR);
        }).until(-6, "the land is there", 2400, t::loaded).at(-5, () -> {
            if (!land) {
                change(p -> RuinScenes.put(p.serverLevel(), new RuinPiece(kind, 11 + kind.ordinal(), 0, middle)));
            }
            arena = t.server(p -> {
                for (int y = -2; y <= TOP + 2; y++) {
                    if (p.serverLevel().getBlockEntity(middle.above(y)) instanceof EmberTrapEntity trap) {
                        CompoundTag tag = trap.saveWithFullMetadata(p.registryAccess());
                        if (tag.contains("arena")) {
                            return Arena.CODEC.parse(NbtOps.INSTANCE, tag.get("arena")).result().orElse(null);
                        }
                    }
                }
                return null;
            });
            t.check("its trap keeps an arena", arena != null, arena);
        }).at(0, () -> {
            t.holdLook = false;
            change(p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            });
        });
    }

    private Vec3 centre() {
        return Vec3.atBottomCenterOf(arena.centre());
    }

    /** On its floor, this far from the middle on the side of the entrance. */
    private void enter(double away) {
        Vec3 side = Vec3.atBottomCenterOf(arena.entrance()).subtract(centre()).multiply(1, 0, 1).normalize();
        go(centre().add(side.scale(away)), centre());
    }

    private Phase phase() {
        return t.server(p -> p.serverLevel().getBlockEntity(arena.trap()) instanceof EmberTrapEntity trap ? trap.phase() : null);
    }

    private Rival out() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(Rival.class, new AABB(arena.centre()).inflate(24),
                r -> r instanceof dev.doomforge.rival.Guardian && r.isAlive()).stream().findFirst().orElse(null));
    }

    /** From pillar to pillar; one that has been broken is not a way any more. */
    private Scene towerBlinks() {
        return ruin(new Scene("sworn-tower-blinks"), RuinKind.VEILED_TOWER, false).at(1, () -> enter(9)).at(60, () -> {
            foe = out();
            blinks = 0;
            wasGone = false;
            t.check("the embers wake her", foe instanceof Ysra, foe);
            t.film(centre().add(2, 13, 13), centre());
            // Two of the five are gone.
            change(p -> arena.pillars().subList(0, 2).forEach(foot -> {
                for (int y = 0; y < 7; y++) {
                    p.serverLevel().setBlockAndUpdate(foot.above(y), Blocks.AIR.defaultBlockState());
                }
            }));
            arena = new Arena(arena.trap(), arena.centre(), arena.radius(), arena.entrance(), arena.pillars().subList(2, 5));
            // She goes for the first time after 300 ticks, and again within 420 more, once her hands are free.
        }).during(61, 960, () -> {
            tough();
            lookAt(shown());
            watchBlink();
            if (clockOf() > 100 && clockOf() % 40 == 0) {
                change(p -> {
                    Vec3 beside = foe.position().add(centre().subtract(foe.position()).multiply(1, 0, 1).normalize().scale(2));
                    p.teleportTo(p.serverLevel(), beside.x, beside.y, beside.z, p.getYRot(), p.getXRot());
                });
            }
        }).at(961, () -> {
            t.check("she goes from pillar to pillar", blinks >= 2, blinks);
            t.check("with room, where the light said, and only to those that stand", notes.isEmpty(), notes);
        });
    }

    /** The light goes out, and there is no way of being left without it. */
    private Scene towerDark() {
        return ruin(new Scene("sworn-tower-dark"), RuinKind.VEILED_TOWER, false).at(1, () -> enter(9)).at(50, () -> foe = out())
                .during(51, 260, () -> {
                    tough();
                    lookAt(shown());
                    if (since == 0 && t.server(p -> foe.mood()) == Mood.FIGHTING) {
                        since = 1;
                        t.shot("a-before");
                        change(p -> foe.setHealth(54));
                    }
                    if (since == 1 && ((Ysra) shown()).dark()) {
                        since = 2;
                        clock = 0;
                    }
                    if (since == 2) {
                        clock++;
                        if (clock == 10 || clock == 40 || clock == 60 || clock == 80) {
                            t.shot("b-dark" + clock);
                        }
                        if (clock == 41) {
                            t.check("she puts out the light", Blackout.shown(1) == 1, Blackout.shown(1));
                        }
                    }
                }).at(261, () -> {
                    t.check("at half her health", since == 2, since);
                    Vec3 rim = centre().add(0, 0, 9.5);
                    go(rim, centre().add(0, -3, 14));
                    t.player().setXRot(25);
                }).at(264, () -> t.shot("c-edge")).at(266, () -> t.film(centre().add(9, 7, 9), centre())).at(268, () -> t.shot("c-above"))
                .at(269, () -> t.view(net.minecraft.client.CameraType.FIRST_PERSON))
                .at(270, () -> go(centre().add(0, -TOP, 40), centre())).at(276, () -> {
                    t.check("there is light for whoever leaves", Blackout.shown(1) == 0, Blackout.shown(1));
                    t.shot("d-left");
                }).at(277, () -> enter(8)).at(310, () -> {
                    tough();
                    t.check("and not for whoever comes back", Blackout.shown(1) == 1, Blackout.shown(1));
                }).at(311, t::leaveAndComeBack).until(312, "in the world again", 1200, t::loaded).at(339, () -> {
                    since = 0;
                    flag = false;
                    foe = out();
                }).until(340, "she has made up her mind, and the light with her", 400, () -> {
                    tough();
                    foe = foe == null ? out() : foe;
                    boolean dark = foe != null && ((Ysra) shown()).dark();
                    // She was put away in the dark, walks home and begins again: from then on the light takes 24 ticks.
                    since = foe != null && dark == flag ? since + 1 : 0;
                    flag = dark;
                    return since > 26;
                }).at(340, () -> {
                    tough();
                    t.check("the world opens again, and she is there", foe != null, foe);
                    notes.add("after coming back: " + Blackout.shown(1) + " and she says " + ((Ysra) shown()).dark());
                    t.check("it is dark only if she says so", Blackout.shown(1) == (((Ysra) shown()).dark() ? 1 : 0), notes);
                }).at(341, () -> change(p -> {
                    mortal(p);
                    p.hurt(p.damageSources().genericKill(), 1000);
                })).at(346, () -> {
                    t.player().respawn();
                    t.mc.setScreen(null);
                }).at(360, () -> t.check("death gives the light back", Blackout.shown(1) == 0, Blackout.shown(1)))
                .at(362, () -> enter(8)).until(363, "back at the top", 1200, t::loaded).at(364, () -> {
                    since = 0;
                    foe = out();
                }).during(365, 560, () -> {
                    tough();
                    if (foe == null) {
                        foe = out();
                        return;
                    }
                    if (since == 0 && t.server(p -> foe.mood()) == Mood.FIGHTING) {
                        since = 1;
                        change(p -> foe.setHealth(54));
                    }
                }).at(561, () -> {
                    t.check("dark once more", Blackout.shown(1) == 1, Blackout.shown(1));
                    change(p -> foe.kill());
                }).at(575, () -> t.shot("e-dies")).at(595, () -> {
                    t.check("she takes the dark with her", Blackout.shown(1) == 0, Blackout.shown(1));
                    t.shot("f-after");
                });
    }

    /** Whoever falls and lives finds her where she was, as she was. */
    private Scene towerFall() {
        return ruin(new Scene("sworn-tower-fall"), RuinKind.VEILED_TOWER, false).at(1, () -> enter(9)).at(50, () -> foe = out())
                .during(51, 140, this::tough).at(141, () -> {
                    change(p -> foe.setHealth(80));
                    go(centre().add(0, 0.5, 15.5), centre().add(0, 0, 40));
                }).at(165, () -> t.press(keys.keyJump)).at(168, () -> t.shot("falls")).at(180, () -> t.shot("glides"))
                .during(166, 330, () -> {
                    if (seen == 0 && t.player().onGround()) {
                        seen = 1;
                        before = t.server(p -> p.getHealth());
                        t.release(keys.keyJump);
                    }
                }).at(331, () -> {
                    t.check("a glide saves whoever falls", seen == 1 && !t.player().isDeadOrDying() && before > 10, before);
                    double y = t.server(p -> foe.getY());
                    t.check("she does not come down", y > centre().y - 1, y);
                    t.check("she waits, as she was", t.health(foe) <= 80 && t.server(p -> foe.mood()) == Mood.FIGHTING,
                            t.health(foe) + " " + t.server(p -> foe.mood()));
                    t.check("casting at nobody", t.server(p -> !Strikes.of(foe).busy()), "");
                }).at(470, () -> {
                    // The last of the stair, which she does not see: it took them more than what she remembers of others.
                    change(p -> p.setNoGravity(true));
                    go(centre().add(0, -3, 20), centre());
                }).at(474, () -> {
                    change(p -> p.setNoGravity(false));
                    enter(8);
                }).during(475, 570, () -> {
                    tough();
                    over |= t.server(p -> Strikes.of(foe).busy());
                }).at(571, () -> t.check("and goes on when they come back up", over && t.health(foe) <= 80, t.health(foe)));
    }

    /** A step does not take anybody over the rim; her Repulsion may, and it can be lived through. */
    private Scene towerThrows() {
        return ruin(new Scene("sworn-tower-throws"), RuinKind.VEILED_TOWER, false).at(1, () -> enter(9)).at(50, () -> {
            foe = out();
            change(p -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 9, false, false)));
            go(centre().add(0, 0, 9), centre().add(0, 0, 40));
            t.press(keys.keyUp);
        }).at(90, () -> {
            t.release(keys.keyUp);
            double y = t.server(p -> p.getY());
            t.check("the rim stops a walk", y > centre().y - 0.5, y);
            t.shot("rim");
            change(p -> {
                foe.discard();
                foe = new Ysra(RivalEntities.YSRA.get(), p.serverLevel()) {
                    @Override
                    protected void customServerAiStep() {}

                    @Override
                    protected void registerGoals() {}
                };
                p.teleportTo(p.serverLevel(), centre().x, centre().y, centre().z + 7.4, 0, 0);
                foe.moveTo(centre().x, centre().y, p.getZ() - 1.8, 0, 0);
                p.serverLevel().addFreshEntity(foe);
                p.removeAllEffects();
                p.setHealth(20);
                hits.clear();
                Strikes.of(foe).start(ArcanistBlows.repulsion(SwornConfig.ysra().arcanist()), p);
            });
        }).during(91, 350, () -> {
                    nearest = Math.min(nearest, t.server(p -> p.getY()) - centre().y);
                    // Late: wings held from the top run out of stamina half way down, and the rest is a fall.
                    if (!over && nearest < -17) {
                        over = true;
                        t.press(keys.keyJump);
                    }
                    if (t.player().getY() > centre().y + 0.01 && notes.size() < 16) {
                        notes.add(String.format(Locale.ROOT, "%.2f out, %.2f up", t.player().getZ() - centre().z, t.player().getY() - centre().y));
                    }
                }).at(108, () -> t.shot("thrown"))
                .at(118, () -> t.shot("over")).at(360, () -> {
                    t.release(keys.keyJump);
                    notes.add("lowest " + nearest + ", now " + (t.server(p -> p.getY()) - centre().y) + ", health " + t.server(p -> p.getHealth()));
                    t.check("her Repulsion takes the careless over it", nearest < -10, nearest + " " + notes);
                    t.check("whoever opens the wings in time lands almost whole", !t.player().isDeadOrDying()
                            && t.server(p -> p.getHealth()) > 14, notes);
                });
    }

    /** From waking it to never seeing it again, by way of dying and of leaving. */
    private Scene story(String name, RuinKind kind, boolean land) {
        boolean tower = kind == RuinKind.VEILED_TOWER;
        Seal seal = tower ? Seal.YSRA : Seal.OREN;
        double inside = tower ? 8.5 : 10;
        boolean[] news = new boolean[1];
        int[] others = new int[1];
        Scene scene = new Scene(name).during(801, 880, () -> news[0] |= t.news() && t.mc.level.getEntity(foe.getId()) != null)
                .during(801, 934, () -> others[0] += t.server(p -> p.serverLevel().getEntitiesOfClass(Rival.class,
                        p.getBoundingBox().inflate(40), r -> r != foe && r.getTarget() == p).size()));
        if (land) {
            scene.inTerrain();
        }
        return ruin(scene, kind, land).at(1, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            enter(inside);
        }).at(20, () -> t.shot("a-rises")).at(45, () -> {
            foe = out();
            t.check("the embers wake it", foe != null && ((dev.doomforge.rival.Guardian) foe).arena() != null, foe);
            t.check("the trap waits for it", phase() == Phase.OUT, phase());
            t.shot("b-out");
        }).at(70, () -> t.shot("c-salutes")).during(46, 170, this::tough).at(120, () -> t.shot("d-fights"))
                .at(150, () -> t.shot("e-fights")).at(171, () -> change(p -> {
                    foe.setHealth(60);
                    mortal(p);
                    Strikes.harm(foe, KnightBlows.chain(dev.doomforge.rival.core.KnightTuning.defaults(), 1).blows().getFirst(), p);
                })).at(174, () -> {
                    String got = t.server(p -> Graves.of(p).all().stream().map(g -> g.spot().at().toString()).toList().toString());
                    double away = t.server(p -> Graves.of(p).all().stream().mapToDouble(g -> g.spot().at()
                            .distanceTo(Vec3.atBottomCenterOf(arena.entrance()))).min().orElse(99));
                    t.check("the tombstone is at the entrance", away < 2, got + " and the entrance is " + arena.entrance());
                }).at(178, () -> {
                    t.player().respawn();
                    t.mc.setScreen(null);
                }).at(200, () -> {
                    Vec3 door = Vec3.atBottomCenterOf(arena.entrance());
                    Vec3 back = door.subtract(centre()).multiply(1, 0, 1).normalize().scale(5);
                    change(p -> p.setGameMode(GameType.SPECTATOR));
                    go(door.add(back).add(0, 1.5, 0), door);
                }).until(202, "the land is there again", 2400, t::loaded).at(210, () -> t.shot("f-tombstone")).at(320, () -> {
                    foe = out();
                    t.check("it is there, whole again", foe != null && t.health(foe) == t.server(p -> foe.getMaxHealth()),
                            foe == null ? null : t.health(foe));
                    change(p -> p.setGameMode(GameType.SURVIVAL));
                    enter(inside);
                }).during(321, 440, this::tough).at(380, () -> lookAt(shown())).at(382, () -> t.shot("g-again")).at(440, () -> {
                    t.check("it fights whoever comes back", t.server(p -> foe.mood()) == Mood.FIGHTING, t.server(p -> foe.mood()));
                    change(p -> {
                        foe.setHealth(50);
                        p.setGameMode(GameType.SPECTATOR);
                    });
                    go(centre().add(0, 4, 44), centre());
                }).at(700, () -> {
                    double away = t.server(p -> foe.position().distanceTo(foe.home()));
                    t.check("whoever leaves leaves it whole, in its place", t.health(foe) == t.server(p -> foe.getMaxHealth()) && away < 2.5,
                            t.health(foe) + " at " + away);
                    t.check("and nobody else comes out", phase() == Phase.OUT, phase());
                    change(p -> p.setGameMode(GameType.SURVIVAL));
                    enter(inside);
                    flag = t.server(p -> RivalRecord.victories(p, tower ? EmberSource.YSRA : EmberSource.OREN)) == 0;
                    before = t.server(p -> ProgressAttachments.of(p).state().earned());
                }).during(701, 935, this::tough).during(801, 860, () -> change(p -> {
                    // Until one gets past his guard.
                    if (foe.isAlive()) {
                        foe.setHealth(1);
                        foe.invulnerableTime = 0;
                        foe.hurt(p.damageSources().playerAttack(p), 500);
                    }
                })).at(803, () -> lookAt(shown())).at(815, () -> t.shot("h-falls")).at(840, () -> t.shot("i-falls")).at(920, () -> t.shot("i-news")).at(930, () -> {
                    t.check("no news before its fall", !news[0], "");
                    t.check("and after it, the embers", t.news(), "");
                }).at(935, () -> {
                    t.check("defeated", t.server(p -> !foe.isAlive()), "");
                    t.check("and no other rival comes for them until it is told", others[0] == 0, others[0]);
                    t.check("its seal", t.server(p -> Progress.hasSeal(p, seal)), "");
                    float now = t.server(p -> ProgressAttachments.of(p).state().earned());
                    t.check("four embers", now - before == 4, before + " to " + now);
                    ResourceLocation trophy = id(tower ? "veiled_needle" : "oath");
                    String got = t.server(p -> p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(arena.centre()).inflate(20)).stream()
                            .map(i -> i.getItem().toString()).toList() + " " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
                    t.check("its trophy the first time, if this version has it", !flag || !BuiltInRegistries.ITEM.containsKey(trophy) || got.contains(trophy.getPath()), got);
                    t.check("and something else", got.contains("vesperite"), got);
                    t.check("the embers are spent", phase() == Phase.SPENT, phase());
                    t.shot("j-over");
                }).at(938, () -> {
                    go(centre().add(0, 4, 60), centre());
                    change(p -> p.setGameMode(GameType.SPECTATOR));
                }).at(1010, () -> {
                    change(p -> p.setGameMode(GameType.SURVIVAL));
                    enter(inside);
                }).at(1080, () -> t.check("nothing comes back", out() == null && phase() == Phase.SPENT, phase()));
    }
}
