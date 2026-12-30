package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.server.DefenseRewards;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.deep.DeepHall;
import dev.doomforge.deep.FloorMark;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.LastBlade;
import dev.doomforge.deep.Vhal;
import dev.doomforge.deep.VhalShadow;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalStages.Stage;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.gear.GearItems;
import dev.doomforge.grave.Graves;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.core.Seal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** The Deep Forge, the last smith and the ending. */
final class DeepScenes {
    private static final Vec3 MIDDLE = Hall.MIDDLE;
    private final Playtest t;
    private float before;

    DeepScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("jefes", "c0", List.of(hall(), enter(), wake(), hammer(), parry(), slag(), lit(), drawn(), chains(), judgement(), channels(), death(), fall(), rules(),
                relog(), win(), echo(), brawl(), hides(), hidesFromTheBlade(), gate(), anvilParried(), lastParried(),
                echoSeen(), leavesEarly(), lingers(), forms(false), forms(true).tags("c1"), stepped().tags("c1"), rim(), bars()));
    }

    // ---- What the scenes share

    private void server(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    /** The smith of the hall, on the server thread. */
    private <T> T smith(Function<Vhal, T> job) {
        return t.server(p -> job.apply(DeepHall.smith()));
    }

    /** Down there, looking at the anvil, from its first tick. */
    private Scene below(String name) {
        return new Scene(name).at(0, () -> {
            t.holdLook = false;
            server(p -> Progress.gate().descend(p));
        }).until(1, "the hall is ready", 200, this::ready);
    }

    private boolean ready() {
        return Hall.is(t.mc.level) && t.server(p -> Hall.is(p.level()) && DeepHall.smith() != null);
    }

    /** So far from the middle to the south and to the east, looking north. */
    private void stand(double south, double east) {
        server(p -> p.connection.teleport(MIDDLE.x + east, MIDDLE.y, MIDDLE.z + south, 180, 5));
    }

    /** Awake and in the middle of the floor, and from there he only does what he is told. Ready 50 ticks later. */
    private Scene awake(String name, int from) {
        return below(name).at(from, () -> stand(9, 0)).at(from + 2, () -> {
            smith(v -> {
                v.obey(true);
                v.hurt(v.damageSources().playerAttack(player(v)), 1);
                return null;
            });
            server(p -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 9, false, false)));
        }).at(from + 50, () -> smith(v -> {
            v.moveTo(MIDDLE.x, MIDDLE.y, MIDDLE.z + 4, 0, 0);
            return null;
        }));
    }

    private static ServerPlayer player(Vhal v) {
        return v.getServer().getPlayerList().getPlayers().getFirst();
    }

    private void perform(Function<Vhal, Attack> which) {
        smith(v -> {
            boolean done = v.perform(which.apply(v), player(v));
            t.check("he starts it", done, v.stage());
            return null;
        });
    }

    /** From his right side, near. */
    private void side() {
        t.film(MIDDLE.add(6.5, 2.6, 7.5), MIDDLE.add(0, 1.6, 6));
    }

    private void film(double x, double up, double z, double atX, double atUp, double atZ) {
        t.film(MIDDLE.add(x, up, z), MIDDLE.add(atX, atUp, atZ));
    }

    // ---- The hall

    private Scene hall() {
        long[] took = new long[1];
        return new Scene("deep-hall").at(0, () -> {
            t.holdLook = false;
            long start = System.nanoTime();
            server(p -> Progress.gate().descend(p));
            took[0] = (System.nanoTime() - start) / 1_000_000;
        }).at(40, () -> t.check("they come down", t.server(p -> Hall.is(p.level())) && Hall.is(t.mc.level), took[0] + " ms"))
                .at(41, () -> t.shot("entry"))
                .at(44, () -> t.view(CameraType.THIRD_PERSON_BACK)).at(48, () -> t.shot("behind"))
                .at(50, () -> film(16, 9, 14, 0, 3, -8)).at(54, () -> t.shot("corner"))
                .at(56, () -> film(0, 4, 13, 0, 11, -30)).at(60, () -> t.shot("mouth"))
                .at(62, () -> film(-20, 16, 14, 0, -2, -2)).at(66, () -> t.shot("above"))
                .at(68, () -> film(5, 3, 13, 0, 2.5, 23)).at(72, () -> t.shot("gate"))
                .at(74, () -> film(-2, 2.2, 4.2, -4.4, 1.9, 0)).at(78, () -> t.shot("smith"))
                .at(80, () -> film(1.5, 3.4, 2.6, -4.4, 2.2, 0)).at(88, () -> t.shot("smith2"))
                .at(90, () -> film(26, -8, 16, 0, -3, 0)).at(94, () -> t.shot("under"));
    }

    private Scene wake() {
        return below("deep-wake").at(30, () -> {
            t.check("he sleeps", smith(v -> v.stage() == Stage.ASLEEP), "");
            t.check("the way back is open", t.server(p -> DeepHall.open()), "");
            stand(12, 0);
        }).at(34, () -> t.shot("near")).at(44, () -> stand(10, 0)).at(56, () -> t.shot("sees"))
                .at(70, () -> t.shot("roars")).at(78, () -> t.shot("name")).at(80, () -> {
                    t.check("he is awake", smith(v -> v.stage() == Stage.WAKING || v.stage() == Stage.FIGHTING), smith(Vhal::stage));
                    t.check("the way back is shut", !t.server(p -> DeepHall.open()), "");
                }).at(100, () -> t.shot("fight")).at(104, () -> t.shot("fight2"));
    }

    // ---- Blows

    /** The four forms of the twin blades branch, on him. */
    private Scene forms(boolean core) {
        TwinBladesScenes forms = new TwinBladesScenes(t);
        Scene scene = awake("twin-form-foe-vhal" + (core ? "-new" : ""), 20).at(72, () -> {
            ArenaSettings.newCore(core);
            t.knowOnly(TwinBladesScenes.ALL);
            t.give(0, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
        }).at(74, () -> film(4.6, 2.6, 6.4, 0, 1.3, 4.9));
        TwinBladesFoeScenes.four(scene, t, forms, DeepHall::smith, apart -> {
            t.holdLook = false;
            stand(4 + apart + smith(v -> {
                v.moveTo(MIDDLE.x, MIDDLE.y, MIDDLE.z + 4, 0, 0);
                return v.getBbWidth() / 2;
            }), 0);
        }, 80, false);
        return scene;
    }

    /** As with Gorm: what the guide says of some of the great ones. It costs him posture, and that is all. */
    private Scene stepped() {
        float[] posture = new float[1];
        return awake("deep-stepped", 20).at(72, this::side).at(74, () -> ArenaSettings.newCore(true)).at(76, () -> {
            stand(12, 0);
            posture[0] = smith(Vhal::posture);
            perform(v -> v.blows().judgement());
        }).at(82, () -> smith(v -> {
            CombatAttachments.data(player(v)).dashed(player(v).position(), new Dir(1, 0));
            DefenseRewards.stepped(player(v), v, v.blows().judgement().blows().getFirst());
            return null;
        })).shots(t, 84).at(86, () -> {
            t.check("the streak is full", CombatAttachments.streak(t.player()) == 3, CombatAttachments.streak(t.player()));
            t.check("it shakes him", smith(Vhal::posture) < posture[0], posture[0] + " and then " + smith(Vhal::posture));
            t.check("he goes on with his blow", smith(v -> Strikes.of(v).busy() && !Stagger.active(v)), "");
            t.check("and nobody sees him open", smith(v -> FoeMove.of(v) == null || !FoeMove.of(v).open()), "");
        });
    }

    private Scene hammer() {
        return awake("deep-hammer", 20).at(72, this::side).at(76, () -> {
            stand(12, 0);
            perform(v -> v.blows().anvil());
        }).at(80, () -> t.shot("raises")).at(92, () -> t.shot("holds")).at(97, () -> t.shot("lands")).at(100, () -> t.shot("wave"))
                .at(106, () -> t.shot("rests"))
                .at(150, () -> {
                    stand(8, 0);
                    smith(v -> {
                        v.moveTo(MIDDLE.x, MIDDLE.y, MIDDLE.z + 4, 0, 0);
                        return null;
                    });
                }).at(156, () -> perform(v -> v.blows().sweep())).at(168, () -> t.shot("sweep")).at(172, () -> t.shot("swept"))
                .at(181, () -> t.shot("back")).at(185, () -> t.shot("backed"))
                .at(230, () -> perform(v -> v.blows().shove())).at(237, () -> t.shot("shove")).at(241, () -> t.shot("shoved"));
    }

    /** His blow stopped in time, and then enough of them to break him. */
    private Scene parry() {
        float[] posture = new float[1];
        return awake("deep-parry", 20).at(72, this::side).at(73, () -> t.give(0, new ItemStack(Items.NETHERITE_SWORD))).at(76, () -> {
            stand(8, 0);
            server(p -> p.removeAllEffects());
            t.player().setYRot(180);
        }).at(80, () -> {
            before = t.server(ServerPlayer::getHealth);
            perform(v -> v.blows().sweep());
        }).at(93, () -> t.press(t.mc.options.keyUse)).at(97, () -> t.shot("parried")).at(99, () -> {
            t.release(t.mc.options.keyUse);
            posture[0] = smith(Vhal::posture);
            t.check("a parry shakes him", posture[0] < 0.9F, posture[0]);
            t.check("and saves whoever does it", t.server(ServerPlayer::getHealth) >= before, t.server(ServerPlayer::getHealth));
        }).at(150, () -> {
            stand(8, 0);
            move(4);
            smith(v -> {
                for (int i = 0; i < 8 && v.posture() > 0.17F; i++) {
                    v.onParried(player(v));
                }
                return null;
            });
        }).at(152, () -> smith(v -> {
            v.onParried(player(v));
            return null;
        })).at(156, () -> t.shot("breaks")).at(175, () -> t.shot("broken")).at(176, () -> {
            float health = smith(v -> {
                v.invulnerableTime = 0;
                float had = v.getHealth();
                v.hurt(v.damageSources().playerAttack(player(v)), 20);
                return had - v.getHealth();
            });
            t.check("broken, he takes most of a blow", health > 8, health);
        }).at(180, () -> t.shot("hurt")).at(228, () -> t.shot("up"));
    }

    /** The Anvil turned back in time: neither its wave nor its line of fire comes out of the floor. */
    private Scene anvilParried() {
        Scene scene = awake("deep-parry-anvil", 20).at(72, this::side).at(73, () -> t.give(0, new ItemStack(Items.NETHERITE_SWORD)));
        parries(scene, 76, "the hammer");
        return parries(scene.at(130, () -> share(0.66F)), 230, "the hammer in the lit forge");
    }

    private Scene parries(Scene scene, int at, String what) {
        return scene.at(at, () -> {
            stand(8, 0);
            move(5);
            server(ServerPlayer::removeAllEffects);
            t.player().setYRot(180);
        }).at(at + 4, () -> {
            before = t.server(ServerPlayer::getHealth);
            shaken = smith(Vhal::posture);
            perform(v -> v.blows().anvil());
        }).at(at + 23, () -> t.press(t.mc.options.keyUse)).at(at + 28, () -> t.shot("parried" + at)).at(at + 30, () -> t.release(t.mc.options.keyUse))
                .at(at + 40, () -> {
                    t.shot("after" + at);
                    t.check(what + " is parried", smith(Vhal::posture) < shaken, smith(Vhal::posture));
                    t.check("and nothing else comes of it", t.server(ServerPlayer::getHealth) >= before, t.server(ServerPlayer::getHealth));
                    t.check("nor out of the floor", t.server(p -> p.serverLevel().getEntitiesOfClass(FloorMark.class,
                            new AABB(MIDDLE, MIDDLE).inflate(24), m -> m.kind() == FloorMark.Kind.FIRE).isEmpty()), "");
                });
    }

    private float shaken;

    /** The last cut of a chain, parried, and then the same cut from his shadow, parried too. */
    private Scene lastParried() {
        return bladed("deep-parry-echo").at(228, this::side).at(229, () -> t.give(0, new ItemStack(Items.NETHERITE_SWORD))).at(230, () -> {
            stand(8, 0);
            move(5);
            t.player().setYRot(180);
        }).at(234, () -> {
            shaken = smith(Vhal::posture);
            perform(v -> v.blows().chains().getFirst());
        }).at(272, () -> t.press(t.mc.options.keyUse)).at(277, () -> t.shot("parried")).at(279, () -> {
            t.release(t.mc.options.keyUse);
            t.check("the last cut is parried", smith(Vhal::posture) < shaken - 0.1F, smith(Vhal::posture));
            shaken = smith(Vhal::posture);
            t.check("and his shadow stays to repeat it", shadow() != null, shadow());
        }).at(286, () -> t.shot("shadow")).at(292, () -> t.press(t.mc.options.keyUse)).at(294, () -> t.shot("comes")).at(297, () -> t.shot("again")).at(299, () -> {
            t.release(t.mc.options.keyUse);
            t.check("a parry of the shadow wears him down", smith(Vhal::posture) < shaken - 0.1F, smith(Vhal::posture));
            t.check("and saves whoever does it", t.server(p -> p.hurtTime) == 0, t.server(p -> p.hurtTime));
        });
    }

    private Vec3 shadow() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(VhalShadow.class, new AABB(MIDDLE, MIDDLE).inflate(24)).stream()
                .findFirst().map(VhalShadow::position).orElse(null));
    }

    /** Whoever is about to be cut has to see which of the two does it. */
    private Scene echoSeen() {
        Scene scene = bladed("deep-echo-eyes").at(226, () -> t.view(CameraType.FIRST_PERSON));
        for (int chain = 0; chain < 3; chain++) {
            int which = chain;
            int at = 230 + 110 * chain;
            scene.at(at, () -> {
                stand(8, 0);
                move(4);
                t.player().setYRot(180);
                perform(v -> v.blows().chains().get(which));
            });
            int last = new int[] {41, 42, 53}[chain];
            for (int after : new int[] {4, 9, 14, 18, 21}) {
                scene.at(at + last + after, () -> t.shot("e" + which + "-" + (after < 10 ? "0" : "") + after));
            }
            scene.at(at + last + 10, () -> {
                Vec3 shadow = shadow();
                double apart = shadow == null ? 0 : shadow.distanceTo(smith(Vhal::position));
                t.check("he does not stand inside it", apart > 1.8, apart);
            });
        }
        return scene;
    }

    private double lowest;

    /** Twenty seconds with his anvil in between, without a step aside. */
    private Scene hides() {
        return hidden(below("deep-hides").at(20, () -> stand(10, 0)), 120, "with the hammer", 140);
    }

    /** The same against his blade, which is shorter. In 22 plays he hit 10 to 13 times, 65 to 141 ticks apart at most. */
    private Scene hidesFromTheBlade() {
        return hidden(bladed("deep-hides-blade").at(230, () -> smith(v -> {
            v.obey(false);
            return null;
        })), 232, "with the blade", 160);
    }

    private Scene hidden(Scene scene, int from, String how, int atMost) {
        int[] seen = new int[4]; // hits, ticks since the last one, the longest of those, whether it still hurts
        return scene.at(from - 1, () -> server(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100000, 3, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 9, false, false));
        })).at(from, () -> {
            stand(-2, 0);
            smith(v -> {
                v.moveTo(MIDDLE.x, MIDDLE.y, MIDDLE.z + 3, 180, 0);
                return null;
            });
            t.film(MIDDLE.add(9, 5, 0), MIDDLE.add(0, 1, 0));
        }).during(from + 1, from + 400, () -> {
            stand(-2, 0);
            boolean hurts = t.server(p -> p.hurtTime > 0);
            seen[0] += hurts && seen[3] == 0 ? 1 : 0;
            seen[3] = hurts ? 1 : 0;
            seen[1] = hurts ? 0 : seen[1] + 1;
            seen[2] = Math.max(seen[2], seen[1]);
        }).shots(t, from + 26, from + 40, from + 100, from + 160, from + 220, from + 280, from + 340, from + 400)
                .at(from + 401, () -> t.check("nobody hides behind his anvil " + how, seen[0] >= 4 && seen[2] < atMost,
                        seen[0] + " hits, at most " + seen[2] + " ticks apart"));
    }

    /** He charges at somebody in the gate, and there is no floor behind them. */
    private Scene gate() {
        Scene scene = awake("deep-gate", 20).at(70, () -> server(p -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100000, 3, false, false))))
                .at(72, () -> film(9, 4, 19, 0, 1, 24));
        List<Function<Vhal, Attack>> all = List.of(v -> v.blows().charge(), v -> v.blows().thrust(), v -> v.blows().step(6));
        for (int i = 0; i < all.size(); i++) {
            Function<Vhal, Attack> which = all.get(i);
            int from = i == 2 ? 18 : 15;
            int at = 76 + 120 * i;
            scene.at(at, () -> {
                lowest = 100;
                stand(24, 0);
                move(from);
            }).at(at + 2, () -> perform(which)).during(at + 3, at + 70, () -> lowest = Math.min(lowest, smith(v -> v.getY() - MIDDLE.y)))
                    .at(at + 38, () -> t.shot("edge" + from + at)).at(at + 70, () -> {
                        t.check("he stays on the floor", lowest > -0.1, lowest);
                        t.check("and in the hall", smith(v -> Hall.holds(v.position())), smith(Vhal::position));
                    });
        }
        return scene.at(440, () -> smith(v -> {
            v.moveTo(MIDDLE.x, MIDDLE.y - 1, MIDDLE.z + 30, 0, 0);
            return null;
        })).at(460, () -> t.shot("back")).at(465, () -> t.check("whatever throws him out, he comes back",
                smith(v -> Hall.holds(v.position()) && v.onGround()), smith(Vhal::position)));
    }

    private Scene slag() {
        return awake("deep-slag", 20).at(72, () -> film(7, 6, 16, 0, 0.5, 8)).at(76, () -> {
            stand(12, 0);
            perform(v -> v.blows().slag());
        }).at(90, () -> t.shot("raises")).at(102, () -> t.shot("thrown")).at(112, () -> t.shot("falls"))
                .at(120, () -> t.shot("falls2")).at(125, () -> t.shot("lands")).at(140, () -> t.shot("embers"))
                .at(150, () -> t.view(CameraType.FIRST_PERSON)).at(209, () -> server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 12, 180, 35)))
                .at(210, () -> perform(v -> v.blows().slag())).at(240, () -> t.shot("eyes"))
                .at(290, () -> film(7, 6, 16, 0, 0.5, 8)).at(292, () -> {
                    stand(14, 0);
                    perform(v -> v.blows().charge());
                }).at(306, () -> t.shot("charge")).at(316, () -> t.shot("charges"));
    }

    private Scene lit() {
        return awake("deep-lit", 20).at(72, () -> film(0.5, 3, 6, -3, 2, 0)).at(74, () -> {
            stand(9, 0);
            share(0.66F);
        }).at(82, () -> t.shot("leaps")).at(99, () -> t.shot("up")).at(102, () -> t.shot("first")).at(127, () -> t.shot("third"))
                .at(132, () -> t.shot("roars")).at(134, () -> film(0, 14, 24, 0, 0, 0)).at(138, () -> t.shot("floor"))
                .at(150, () -> {
                    t.check("the second phase has begun", smith(v -> v.phase() == VhalPhase.LIT_FORGE && v.fighting()), smith(Vhal::phase));
                    t.check("he has not been hurt meanwhile", smith(v -> v.getHealth() == v.getMaxHealth() * 0.66F), smith(Vhal::getHealth));
                    side();
                    stand(12, 0);
                    move(4);
                    perform(v -> v.blows().anvil());
                }).at(176, () -> t.shot("split")).at(196, () -> t.shot("fire")).at(200, () -> film(9, 8, 15, 0, 0.5, 6))
                .at(204, () -> t.shot("fire2"));
    }

    private Scene drawn() {
        return awake("deep-drawn", 20).at(72, () -> film(0.5, 3, 6, -3, 2, 0)).at(74, () -> stand(9, 0)).at(75, () -> share(0.6F))
                .at(145, () -> share(0.3F)).at(166, () -> t.shot("hammer")).at(178, () -> t.shot("grips")).at(188, () -> t.shot("pulls"))
                .at(194, () -> t.shot("out")).at(200, () -> t.shot("high")).at(218, () -> t.shot("ready")).at(222, () -> {
                    t.check("the last phase has begun", smith(v -> v.phase() == VhalPhase.LAST_BLADE && v.fighting()), smith(Vhal::phase));
                    film(-3.4, 2.4, 3.6, -4.7, 2.5, 0);
                }).at(226, () -> t.shot("face"));
    }

    /** To the last phase without looking. Ready at 230. */
    private Scene bladed(String name) {
        return awake(name, 20).at(75, () -> share(0.6F)).at(145, () -> share(0.3F));
    }

    private Scene chains() {
        Scene scene = bladed("deep-blade").at(228, this::side);
        int at = 230;
        for (int chain = 0; chain < 2; chain++) {
            int which = chain == 0 ? 0 : 1;
            scene.at(at, () -> {
                stand(8, 0);
                move(4);
                perform(v -> v.blows().chains().get(which));
            }).at(at + 9, () -> t.shot("raise" + which)).at(at + 13, () -> t.shot("cut" + which)).at(at + 24, () -> t.shot("second" + which))
                    .at(at + 43, () -> t.shot("last" + which)).at(at + 52, () -> t.shot("shadow" + which))
                    .at(at + 65, () -> t.shot("echo" + which));
            at += 100;
        }
        return scene.at(430, () -> {
            stand(13, 0);
            move(2);
            perform(v -> v.blows().thrust());
        }).at(444, () -> t.shot("thrust")).at(449, () -> t.shot("runs")).at(500, () -> {
            stand(11, 0);
            move(4);
            perform(v -> v.blows().step(7));
        }).at(510, () -> t.shot("step")).at(515, () -> t.shot("crosses")).at(530, () -> t.shot("behind")).at(534, () -> t.shot("cuts"));
    }

    private Scene judgement() {
        return bladed("deep-judgement").at(228, () -> film(5, 3.6, 9.5, 0, 1.6, 3)).at(230, () -> {
            stand(9, 0);
            move(2);
            t.player().setYRot(180);
            server(p -> p.removeAllEffects());
            before = t.server(ServerPlayer::getHealth);
            perform(v -> v.blows().judgement());
        }).at(250, () -> t.shot("gathers")).at(264, () -> t.shot("holds")).at(266, () -> t.press(t.mc.options.keyJump))
                .at(271, () -> t.shot("cuts")).at(273, () -> t.shot("sheet")).at(278, () -> t.release(t.mc.options.keyJump))
                .at(280, () -> t.check("who jumps is not touched", t.server(ServerPlayer::getHealth) >= before, t.server(ServerPlayer::getHealth)))
                .at(350, () -> perform(v -> v.blows().judgement()))
                .at(400, () -> t.check("who stands is", t.server(ServerPlayer::getHealth) < before - 8, t.server(ServerPlayer::getHealth)));
    }

    private Scene channels() {
        return awake("deep-channels", 20).at(72, () -> film(0, 17, 27, 0, 0, 1)).at(75, () -> share(0.6F)).at(140, () -> stand(3, 0))
                .during(150, 330, () -> {
                    FloorMark mark = thirds();
                    if (mark == null || seen != null) {
                        return;
                    }
                    seen = mark;
                }).at(150, () -> seen = null).at(205, () -> t.shot("warns")).at(222, () -> t.shot("warns2")).at(238, () -> t.shot("burns"))
                .at(250, () -> t.shot("burns2")).at(252, () -> {
                    t.view(CameraType.FIRST_PERSON);
                    server(p -> p.connection.teleport(MIDDLE.x + 3, MIDDLE.y, MIDDLE.z + 16, 180, 14));
                }).at(258, () -> t.shot("eyes"))
                .at(331, () -> t.check("a third of the hall has burnt", seen != null, seen))
                .at(332, () -> {
                    server(p -> p.removeAllEffects());
                    before = t.server(ServerPlayer::getHealth);
                    burnt = before;
                }).during(333, 520, () -> {
                    if (burnt < before) {
                        return;
                    }
                    burnt = t.server(ServerPlayer::getHealth);
                    if (burnt < before) {
                        // Whoever dies here leaves the scenes that follow without a hall.
                        stand(3, 0);
                        server(p -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100000, 4, false, false)));
                        return;
                    }
                    FloorMark mark = thirds();
                    if (mark != null && mark != seen && mark.tickCount > 5 && mark.tickCount < 12) {
                        seen = mark;
                        double a = HallPlan.middle((int) mark.shape().size());
                        stand(Math.cos(a) * 12, Math.sin(a) * 12);
                    }
                }).at(521, () -> t.check("whoever stays on it burns", burnt < before && t.server(ServerPlayer::isAlive), burnt));
    }

    private float burnt;

    private FloorMark seen;

    private FloorMark thirds() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(FloorMark.class, new AABB(MIDDLE, MIDDLE).inflate(3),
                m -> m.kind() == FloorMark.Kind.CHANNELS).stream().findFirst().orElse(null));
    }

    private void share(float health) {
        smith(v -> {
            v.setHealth(v.getMaxHealth() * health);
            return null;
        });
    }

    private void move(double south) {
        smith(v -> {
            v.moveTo(MIDDLE.x, MIDDLE.y, MIDDLE.z + south, 0, 0);
            return null;
        });
    }

    // ---- Coming, going and everything in between

    private Scene enter() {
        return new Scene("deep-enter").at(0, () -> {
            for (Seal seal : Seal.values()) {
                server(p -> Progress.grantSeal(p, seal));
            }
            server(p -> p.server.setDifficulty(Difficulty.PEACEFUL, true));
        }).at(3, () -> {
            t.check("nobody goes down in Peaceful", t.server(p -> Progress.gate().refusal(p).isPresent()), "");
            server(p -> p.server.setDifficulty(Difficulty.NORMAL, true));
            t.check("the seals open it", t.server(p -> Progress.gate().refusal(p).isEmpty()), "");
        }).at(5, () -> {
            t.holdLook = false;
            server(p -> Progress.gate().descend(p));
        }).at(40, () -> {
            t.check("down in the hall", t.server(p -> Hall.is(p.level())), "");
            stand(22, 0);
            server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 21.5, 0, 0));
        }).at(44, () -> t.shot("light")).at(46, () -> t.press(t.mc.options.keyUp)).at(58, () -> t.release(t.mc.options.keyUp))
                .at(100, () -> {
                    t.check("the light takes them back", t.server(p -> p.level().dimension() == Level.OVERWORLD), "");
                    double away = t.server(p -> p.position().distanceTo(new Vec3(t.x, t.y, t.z)));
                    t.check("to where they came down from", away < 2, away);
                    t.holdLook = false;
                    server(p -> Progress.gate().descend(p));
                }).at(140, () -> {
                    t.check("and down again", t.server(p -> Hall.is(p.level())), "");
                    t.check("he is there, asleep", smith(v -> v.stage() == Stage.ASLEEP), "");
                });
    }

    private Scene death() {
        return awake("deep-death", 20).at(72, () -> t.give(3, new ItemStack(Items.DIAMOND, 5))).at(76, () -> server(p -> {
            p.removeAllEffects();
            p.kill();
        })).at(80, () -> t.shot("dead")).at(90, () -> t.player().respawn()).at(110, () -> {
            t.mc.setScreen(null);
            t.check("up again in the world", t.server(p -> p.level().dimension() == Level.OVERWORLD), "");
            t.check("the tombstone waits below", t.server(p -> Graves.of(p).all().stream().anyMatch(g -> g.spot().dimension() == Hall.DEEP)),
                    t.server(p -> Graves.of(p).all()));
            t.holdLook = false;
            server(p -> Progress.gate().descend(p));
        }).until(111, "the hall is ready again", 200, this::ready).at(150, () -> t.shot("stone")).at(152, () -> {
            t.check("everything as before the fight", smith(v -> v.stage() == Stage.ASLEEP && v.getHealth() == v.getMaxHealth()), smith(Vhal::stage));
            server(p -> p.connection.teleport(MIDDLE.x + 3.5, MIDDLE.y, MIDDLE.z + 18, 180, 0));
        }).at(180, () -> t.check("their things are back", t.server(p -> p.getInventory().countItem(Items.DIAMOND)) == 5,
                t.server(p -> p.getInventory().countItem(Items.DIAMOND))));
    }

    private Scene fall() {
        return below("deep-fall").at(30, () -> {
            before = t.server(ServerPlayer::getHealth);
            server(p -> p.connection.teleport(MIDDLE.x + 28, MIDDLE.y + 2, MIDDLE.z, 180, 0));
        }).at(50, () -> {
            t.check("whoever falls comes back to the floor", t.server(p -> Hall.holds(p.position()) && p.onGround()), t.server(ServerPlayer::position));
            float now = t.server(ServerPlayer::getHealth);
            t.check("and it hurts, but not much", now < before && now > before - 9, now);
            server(p -> {
                ItemEntity item = new ItemEntity(p.level(), MIDDLE.x + 28, MIDDLE.y - 3, MIDDLE.z, new ItemStack(Items.DIAMOND, 3));
                item.setPickUpDelay(0);
                p.level().addFreshEntity(item);
                p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 18.5, 180, 0);
            });
        }).at(80, () -> {
            boolean back = t.server(p -> p.getInventory().countItem(Items.DIAMOND) == 3 || !p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(p.blockPosition()).inflate(6)).isEmpty());
            t.check("what falls comes back too", back, "");
            t.give(0, new ItemStack(Items.ENDER_PEARL, 2));
            server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 18.5, 90, -10));
        }).at(90, () -> t.tap(t.mc.options.keyUse)).at(170, () -> t.check("no pearl leaves the hall", t.server(p -> Hall.holds(p.position())),
                t.server(ServerPlayer::position)));
    }

    private Scene rules() {
        return below("deep-rules").at(30, () -> {
            t.give(0, new ItemStack(Items.STONE, 8));
            t.give(1, new ItemStack(Items.LAVA_BUCKET));
            server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 18.5, 180, 60));
        }).at(36, () -> t.tap(t.mc.options.keyUse)).at(42, () -> {
            t.check("no block is placed", t.server(p -> p.getInventory().getItem(0).getCount()) == 8, "");
            t.player().getInventory().selected = 1;
        }).at(46, () -> t.tap(t.mc.options.keyUse)).at(52, () -> {
            t.check("no bucket is emptied", t.server(p -> p.getInventory().getItem(1).is(Items.LAVA_BUCKET)), "");
            t.check("no floor is broken", t.server(p -> !p.gameMode.destroyBlock(BlockPos.containing(MIDDLE.add(0, -1, 17)))), "");
        });
    }

    /** Out to the title and in again, in the middle of the fight. */
    private Scene relog() {
        return awake("deep-relog", 20).at(80, t::leaveAndComeBack).until(82, "the hall is ready again", 200, this::ready).at(130, () -> {
            t.holdLook = false;
            t.check("still below", t.server(p -> Hall.is(p.level())), "");
            t.check("the fight is over", smith(v -> v.stage() == Stage.ASLEEP), smith(Vhal::stage));
            t.check("and the way back open", t.server(p -> DeepHall.open()), "");
            double away = t.server(p -> p.position().distanceTo(Hall.ARRIVAL));
            t.check("at the edge", away < 2, away);
            t.shot("back");
        });
    }

    // ---- The end

    private Scene win() {
        boolean[] news = new boolean[1];
        return bladed("deep-win").during(241, 598, () -> news[0] |= t.news()).at(226, () -> {
            news[0] = false;
            t.view(CameraType.FIRST_PERSON);
            stand(9, 0);
            move(3);
            share(0.1F);
            smith(v -> v.perform(v.blows().judgement(), player(v)));
        }).at(240, () -> {
            smith(v -> {
                v.endJudgement();
                v.setHealth(1);
                v.invulnerableTime = 0;
                v.hurt(v.damageSources().playerAttack(player(v)), 60);
                return null;
            });
        }).at(244, () -> t.check("he falls", smith(v -> v.stage() == Stage.FALLING), smith(Vhal::stage))).at(252, () -> t.shot("knee")).at(262, () -> film(6, 3, 6.5, 0, 1.8, 1.5)).at(306, () -> t.shot("blade"))
                .at(321, () -> t.shot("struck")).at(364, () -> t.shot("ash")).at(374, () -> t.shot("leaves")).at(384, () -> t.shot("given")).at(400, () -> t.view(CameraType.FIRST_PERSON))
                .at(402, () -> t.check("he is gone", t.server(p -> p.serverLevel().getEntitiesOfClass(Vhal.class,
                        new AABB(MIDDLE, MIDDLE).inflate(30)).isEmpty()), ""))
                .at(420, () -> t.shot("burns")).at(470, () -> t.shot("words")).at(480, () -> film(0, 6, 20, 0, 9, -30)).at(486, () -> t.shot("gold"))
                .at(550, () -> {
                    t.check("a victory", t.server(p -> DeepAttachments.of(p).victories()) == 1, "");
                    t.check("the way back opens", t.server(p -> DeepHall.open()), "");
                    LastBlade.item().ifPresent(blade -> t.check("the blade is theirs", t.server(p -> p.getInventory().countItem(blade)) == 1, ""));
                    t.check("the Murk is golden", t.server(p -> Murk.golden(p.server.overworld())), "");
                    t.view(CameraType.FIRST_PERSON);
                    server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 23.6, 180, 0));
                }).at(552, () -> film(4, 3, 12, 0, 3, 24)).at(556, () -> t.shot("light")).at(558, () -> t.view(CameraType.FIRST_PERSON)).at(600, () -> {
                    t.check("back in the world", t.server(p -> p.level().dimension() == Level.OVERWORLD), "");
                    t.check("no news before his fall and the last words", !news[0], "");
                    t.server(p -> {
                        MurkWorld.reset(p.server);
                        return null;
                    });
                }).until(602, "the news of the embers after them", 600, t::news).at(620, () -> t.shot("news"));
    }

    /** He falls to one blow, at 240. */
    Scene beaten(String name) {
        return bladed(name).at(236, () -> {
            stand(9, 0);
            move(3);
            share(0.1F);
        }).at(238, () -> smith(v -> {
            v.endJudgement();
            v.setHealth(1);
            v.invulnerableTime = 0;
            v.hurt(v.damageSources().playerAttack(player(v)), 60);
            return null;
        })).at(242, () -> t.check("he falls", smith(v -> v.stage() == Stage.FALLING), smith(Vhal::stage)));
    }

    /** Out of the world with the blade in hand and before the last words. */
    private Scene leavesEarly() {
        return beaten("deep-leaves-early").until(243, "the blade is theirs", 200,
                () -> LastBlade.item().isPresent() && t.server(p -> p.getInventory().countItem(LastBlade.item().get())) == 1)
                .at(243, () -> t.check("nothing has been said yet", t.server(p -> !DeepHall.open()), ""))
                .at(244, t::leaveAndComeBack).until(246, "the hall is ready again", 300, this::ready).at(260, () -> {
                    t.holdLook = false;
                    t.check("the victory counts", t.server(p -> DeepAttachments.of(p).victories()) == 1, "");
                    t.check("and the Murk is golden", t.server(p -> Murk.golden(p.server.overworld())), "");
                    server(p -> MurkWorld.reset(p.server));
                });
    }

    private Lingerer other;

    /** Nobody is at the other end of their connection, so they cannot really change world: they say where they were sent. */
    private static final class Lingerer extends FakePlayer {
        private ServerLevel sent;

        Lingerer(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "lingers"));
        }

        @Override
        public boolean teleportTo(ServerLevel to, double x, double y, double z, Set<RelativeMovement> relative, float yaw, float pitch) {
            sent = to;
            serverLevel().removePlayerImmediately(this, RemovalReason.CHANGED_DIMENSION);
            return true;
        }
    }

    /** Somebody who has won stays there and does nothing; another one wants to come down. */
    private Scene lingers() {
        return beaten("deep-lingers").at(250, () -> server(p -> {
            other = new Lingerer(p.serverLevel());
            other.setPos(MIDDLE.add(2, 0, 10));
            p.serverLevel().addNewPlayer(other);
        })).at(255, () -> t.check("nobody comes down while the end is told", t.server(p -> Progress.gate().refusal(p).isPresent()), ""))
                .until(256, "the way back opens", 400, () -> t.server(p -> DeepHall.open())).at(290, () ->
                        server(p -> p.connection.teleport(MIDDLE.x, MIDDLE.y, MIDDLE.z + 23.6, 180, 0)))
                .until(291, "back in the world", 100, () -> t.server(p -> p.level().dimension() == Level.OVERWORLD)).at(330, () -> {
                    t.check("the other one is still there", t.server(p -> other.sent == null && other.serverLevel().players().contains(other)), "");
                    t.check("and keeps nobody out", t.server(p -> Progress.gate().refusal(p).isEmpty()),
                            t.server(p -> Progress.gate().refusal(p).toString()));
                    t.holdLook = false;
                    server(p -> Progress.gate().descend(p));
                }).until(331, "the smith is there again", 100, this::ready).at(350, () -> {
                    t.check("asleep", smith(v -> v.stage() == Stage.ASLEEP), smith(Vhal::stage));
                    t.check("with the way back open", t.server(p -> DeepHall.open()), "");
                    t.check("and the other one has been taken back", other.sent == t.server(p -> p.server.overworld())
                            && t.server(p -> p.serverLevel().players().size() == 1), other.sent);
                    t.shot("again");
                    server(p -> MurkWorld.reset(p.server));
                });
    }

    private Scene echo() {
        return new Scene("deep-echo").at(0, () -> {
            t.holdLook = false;
            server(p -> {
                CompoundTag won = new CompoundTag();
                won.putInt("victories", 2);
                p.setData(DeepAttachments.DEEDS, DeepAttachments.read(won));
                p.syncData(DeepAttachments.DEEDS);
                Progress.gate().descend(p);
            });
        }).at(30, () -> {
            t.check("he comes back twice as hard", smith(Vhal::echo) == 2, smith(Vhal::echo));
            t.check("the invitation says so", t.server(p -> Progress.gate().invitation(p).getString()).contains("100"),
                    Progress.gate().invitation(t.player()).getString());
            stand(9, 0);
        }).at(60, () -> t.shot("name")).at(90, () -> {
            float full = smith(Vhal::getHealth);
            smith(v -> {
                v.obey(true);
                v.invulnerableTime = 0;
                return v.hurt(v.damageSources().playerAttack(player(v)), 100);
            });
            float lost = full - smith(Vhal::getHealth);
            t.check("a blow takes half as much from him", lost > 0 && lost < 21, lost);
            t.check("and his hurt more", smith(v -> v.blows().fireDamage()) == 4.5F, smith(v -> v.blows().fireDamage()));
        });
    }

    /** Whoever has their back to the border of his floor is not safe from his runs. */
    private Scene rim() {
        Scene scene = awake("deep-rim", 10);
        List<Function<Vhal, Attack>> runs = List.of(v -> v.blows().charge(), v -> v.blows().thrust());
        // His place and that of the player: along the two straight stretches, and round the border.
        double[][] places = {{19.5, -5, 20.18, 3}, {19.5, -5, 20.18, 3}, {-19.5, -5, -20.18, 3}, {-19.5, -5, -20.18, 3},
                {13.3, 13.3, 7.2, 18.4}, {-13.3, 13.3, -7.2, 18.4}, {-13.3, -13.3, -18.4, -7.2}};
        for (int i = 0; i < places.length; i++) {
            int from = 70 + i * 90;
            int which = i;
            double[] at = places[i];
            Function<Vhal, Attack> run = runs.get(i % 2);
            double[] near = {99};
            scene.at(from, () -> {
                stand(at[3], at[2]);
                smith(v -> {
                    Strikes.of(v).cut();
                    v.setDeltaMovement(Vec3.ZERO);
                    v.moveTo(MIDDLE.x + at[0], MIDDLE.y, MIDDLE.z + at[1], 0, 0);
                    return null;
                });
                double x = (at[0] + at[2]) / 2;
                double z = (at[1] + at[3]) / 2;
                film(x * 0.55, 6, z * 0.55, x, 1, z);
            }).at(from + 12, () -> {
                near[0] = 99;
                perform(run);
            }).during(from + 13, from + 80, () -> near[0] = Math.min(near[0], t.server(p -> (double) DeepHall.smith().distanceTo(p))))
                    .at(from + 28, () -> t.shot("warns" + which)).at(from + 36, () -> t.shot("run" + which)).at(from + 44, () -> t.shot("there" + which))
                    .at(from + 81, () -> t.check("his run reaches whoever leans on the border at " + at[2] + " " + at[3], near[0] < 1.9, near[0]));
        }
        return scene;
    }

    /** With his anvil in between he does not start a run: he would only hit it. */
    private Scene bars() {
        int[] seen = new int[3]; // runs, other attacks, whether one is under way
        Scene scene = below("deep-anvil-bars").at(20, () -> stand(0.5, 6)).at(30, () -> server(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100000, 4, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 9, false, false));
            Vhal v = DeepHall.smith();
            v.hurt(v.damageSources().playerAttack(p), 1);
        })).until(31, "he fights", 300, () -> smith(Vhal::fighting));
        for (int i = 0; i < 14; i++) {
            scene.at(40 + i * 60, () -> {
                stand(0.5, 4.3);
                smith(v -> {
                    Strikes.of(v).cut();
                    v.getNavigation().stop();
                    v.moveTo(MIDDLE.x - 4.2, MIDDLE.y, MIDDLE.z, -90, 0);
                    return null;
                });
                seen[2] = 0;
            });
        }
        return scene.during(41, 880, () -> {
            // Only while the anvil is still in between: he walks round it, and then he may.
            FoeMove move = smith(FoeMove::of);
            boolean starts = move != null && seen[2] == 0;
            seen[2] = move != null ? 1 : 0;
            if (starts && smith(v -> Math.abs(v.getZ() - MIDDLE.z) < 1 && v.getX() < MIDDLE.x)) {
                seen[move.id().equals(VhalBlows.CHARGE) ? 0 : 1]++;
            }
        }).at(881, () -> t.check("he never runs into his own anvil", seen[0] == 0, seen[0] + " runs and " + seen[1] + " other attacks"));
    }

    /** Forty seconds of the real fight, with somebody who does not fall. */
    private Scene brawl() {
        Scene scene = below("deep-brawl").at(20, () -> {
            stand(10, 0);
            t.give(0, new ItemStack(Items.NETHERITE_SWORD));
            server(p -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100000, 3, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 9, false, false));
            });
        }).during(70, 870, () -> {
            Vec3 way = smith(Vhal::position).subtract(t.player().position());
            t.player().setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
            t.player().setXRot(0);
            boolean near = way.horizontalDistance() < 2.6 || Math.abs(t.player().getX() - MIDDLE.x) < 3.2 && Math.abs(t.player().getZ() - MIDDLE.z) < 2.4;
            if (near) {
                t.release(t.mc.options.keyUp);
            } else {
                t.press(t.mc.options.keyUp);
            }
        });
        for (int at = 80; at < 860; at += 9) {
            scene.at(at, () -> t.tap(t.mc.options.keyAttack));
        }
        for (int at = 120; at < 860; at += 62) {
            String name = "t" + at;
            scene.at(at, () -> t.shot(name));
        }
        return scene.at(872, () -> {
            t.release(t.mc.options.keyUp);
            float left = smith(v -> v.getHealth() / v.getMaxHealth());
            t.check("he has been hurt, and not too much", left < 0.98F && left > 0.4F, left);
            t.check("and nobody has been lost", t.server(p -> p.isAlive() && Hall.holds(p.position())), "");
        });
    }
}
