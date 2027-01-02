package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.net.GuardPayload;
import dev.doomforge.combat.server.DefenseListener;
import dev.doomforge.combat.server.ServerGuard;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.client.StruckPause;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.server.ServerMobility;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RuneKnight;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.stamina.core.StaminaState;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.client.Options;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** The new combat core, defending: parry, direct critical, perfect step, high sweep and spells at hand. */
final class ArenaDefenceScenes {
    private final Playtest t;
    private final Options keys;
    private Doll doll;
    private Sparring rival;
    /** Ticks of the scene since {@link #count} was reset. */
    private int count;
    private float before;
    private Vec3 from;
    /** How far whoever the last bolt of a player reached was from them. */
    private volatile float boltFrom;

    ArenaDefenceScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((ProjectileImpactEvent e) -> {
            if (!e.getEntity().level().isClientSide && e.getProjectile().getOwner() instanceof ServerPlayer p
                    && e.getRayTraceResult() instanceof EntityHitResult hit) {
                boltFrom = hit.getEntity().distanceTo(p);
            }
        });
    }

    List<Scene> all() {
        return Scene.tagged("core", "c1", List.of(highSweep().tags("enemigos"), rollsUnder(), knightSteps().tags("enemigos"),
                knightFollows(true).tags("enemigos"), knightFollows(false).tags("enemigos", "c0"), knightTurns().tags("enemigos"),
                knightChases().tags("enemigos"), parryWindow(), parrySeen(), parryInDash(), parryInDashOnce(),
                criticalSeen(), criticalSteps(), criticalTired(), criticalOnce(), criticalDash(), criticalRoll(), dashCritical(),
                criticalBreaks(), stepWindow(), stepSeen(), stepStrikes(), useOrder(), cast(), castOnTheEdge(), castGivenUp(), quickInCreative(),
                cutHit(), cutCritical(), cutParry(), cutDeflected(), off().tags("c0")));
    }

    /** A knight that does only what it is told, and tells what happens in each tick of its blows. */
    static final class Doll extends RuneKnight {
        /** Called with the ticks since its blow began, after what the blow did in this one. */
        IntConsumer eachTick = elapsed -> {};
        long hurtAt;
        float took;

        Doll(Level level) {
            super(RivalEntities.RUNE_KNIGHT.get(), level);
            try {
                var moods = Rival.class.getDeclaredField("moods");
                var drawn = Rival.class.getDeclaredField("DRAWN");
                drawn.setAccessible(true); // It has no wits to draw by itself, and would strike with an empty hand.
                @SuppressWarnings("unchecked")
                var key = (EntityDataAccessor<Boolean>) drawn.get(null);
                entityData.set(key, true);
                moods.setAccessible(true); // In a fight already: otherwise it has no posture to lose.
                ((Moods) moods.get(this)).update(level.getGameTime(), new Moods.Facts(true, true, false, 0, 0, true), Moods.Tuning.defaults());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        protected void customServerAiStep() {}

        @Override
        protected void registerGoals() {}

        @Override
        public void tick() {
            if (!level().isClientSide && Strikes.of(this).busy()) {
                eachTick.accept(Strikes.of(this).elapsed());
            }
            super.tick();
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            float had = getHealth();
            boolean hurt = super.hurt(source, amount);
            if (hurt) {
                hurtAt = level().getGameTime();
                took = had - getHealth();
            }
            return hurt;
        }
    }

    // Helpers.

    private Scene scene(String name) {
        return new Scene("arena-" + name).at(-10, () -> {
            ArenaSettings.newCore(true);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        });
    }

    /** The last step of every scene. */
    private Scene ends(Scene scene, int at) {
        return scene.at(at, () -> ArenaSettings.newCore(false));
    }

    private CombatData mine() {
        return CombatAttachments.data(t.player());
    }

    /** What the feet do, whatever the hands are at. */
    private String stepping() {
        return PlayerAnimations.feet(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private String playing() {
        return PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private int streak() {
        return CombatAttachments.streak(t.player());
    }

    private Doll doll(double ahead) {
        return t.server(p -> {
            Doll mob = new Doll(p.serverLevel());
            mob.setPersistenceRequired();
            mob.moveTo(t.x, t.y, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    private static Sparring sparring(ServerPlayer p, double ahead) {
        Sparring mob = new Sparring(p.serverLevel());
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.moveTo(p.getX(), p.getY(), p.getZ() + ahead, 180, 0);
        mob.setYHeadRot(180);
        p.serverLevel().addFreshEntity(mob);
        return mob;
    }

    private static boolean strikes(LivingEntity by, ServerPlayer p) {
        p.invulnerableTime = 0;
        return ((Mob) by).doHurtTarget(p);
    }

    private boolean blow(LivingEntity by) {
        return t.server(p -> strikes(by, p));
    }

    static float postureOf(Rival of) {
        try {
            var method = Rival.class.getDeclaredMethod("mind");
            method.setAccessible(true);
            return ((Mind) method.invoke(of)).posture() * RivalConfig.knight().posture().max();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.02;
    }

    /** With room to be given stamina and essence. */
    private static void tire(ServerPlayer p) {
        p.setData(Stamina.STATE, StaminaState.full(ServerConfig.stamina()));
        Stamina.spend(p, 8);
        SorceryAttachments.state(p).setEssence(60);
        p.syncData(SorceryAttachments.STATE);
    }

    // The high sweep of the Rune Knight.

    private Scene highSweep() {
        List<String> got = new ArrayList<>();
        float[] took = new float[4];
        String[] how = {"standing", "low", "crouched", "jumping"};
        Scene scene = scene("high-sweep").at(-9, () -> {
            t.orbit(90, 5, 5);
            t.check("the second slash is high and the others are not", KnightBlows.chain(RivalConfig.knight(), 3).blows().stream()
                    .map(b -> b.shape().from()).toList().equals(List.of(0.0, 1.2, 0.0)), "");
        });
        for (int i = 0; i < how.length; i++) {
            int me = i;
            int at = i * 50;
            scene.at(at, () -> {
                t.server(p -> {
                    p.setHealth(20);
                    p.invulnerableTime = 0;
                    p.setForcedPose(me == 1 ? Pose.SWIMMING : null);
                    return null;
                });
                t.player().setForcedPose(me == 1 ? Pose.SWIMMING : null);
                if (me == 2) {
                    t.press(keys.keyShift);
                }
                doll = doll(2);
            }).at(at + 8, () -> t.server(p -> {
                Attack sweep = Attack.of(KnightBlows.chain(RivalConfig.knight(), 3).blows().get(1));
                doll.eachTick = elapsed -> {
                    if (elapsed == sweep.firstImpact()) {
                        took[me] = 20 - p.getHealth();
                        got.add(how[me] + " " + took[me] + " (" + p.getBbHeight() + " high, " + (p.getY() - t.y) + " up)");
                    }
                };
                Strikes.of(doll).start(sweep, p);
                return null;
            })).at(at + 13, () -> {
                if (me == 3) {
                    t.tap(keys.keyJump);
                }
            }).at(at + 16, () -> t.shot(how[me] + "-raised")).at(at + 18, () -> t.shot(how[me] + "-swing"))
                    .at(at + 20, () -> t.shot(how[me] + "-after")).at(at + 24, () -> {
                        t.release(keys.keyShift);
                        t.server(p -> {
                            p.setForcedPose(null);
                            doll.discard();
                            p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                            return null;
                        });
                        t.player().setForcedPose(null);
                    });
        }
        return ends(scene.at(200, () -> {
            t.check("whoever is low goes under it", got.size() == 4 && took[1] == 0, got);
            t.check("standing, crouched or in the air it hits in full", took[0] > 0 && took[0] == took[2] && took[0] == took[3], got);
        }), 201);
    }

    /** With the keys: the same roll at the same moment of its first slash and of its second. */
    private Scene rollsUnder() {
        float[] took = new float[2];
        boolean[] rolled = new boolean[2];
        Scene scene = scene("sweep-roll").at(-9, () -> t.orbit(90, 8, 5));
        for (int i = 0; i < 2; i++) {
            int me = i;
            int at = i * 50;
            boolean[] asked = new boolean[1];
            scene.at(at, () -> {
                t.server(p -> {
                    p.setHealth(20);
                    p.invulnerableTime = 0;
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                    return null;
                });
                doll = doll(2);
            }).at(at + 8, () -> t.server(p -> Strikes.of(doll).start(
                    Attack.of(KnightBlows.chain(RivalConfig.knight(), 3).blows().get(1 - me)), p))).during(at + 9, at + 26, () -> {
                boolean now = t.server(p -> Strikes.of(doll).busy()
                        && Strikes.of(doll).blow().windup() - Strikes.of(doll).elapsed() <= 2);
                if (now && !asked[0]) {
                    asked[0] = true;
                    t.press(keys.keyUp);
                    t.tap(keys.keyShift);
                }
                rolled[me] |= t.server(p -> p.getBbHeight() == 0.6F);
            }).at(at + 26, () -> {
                t.release(keys.keyUp);
                t.release(keys.keyShift);
                took[me] = t.server(p -> 20 - p.getHealth());
                t.server(p -> {
                    doll.discard();
                    return null;
                });
            }).shots(t, at + 15, at + 17, at + 18, at + 19, at + 20, at + 22);
        }
        return ends(scene.at(90, () -> {
            t.check("it rolled both times", rolled[0] && rolled[1], rolled[0] + " " + rolled[1]);
            t.check("a roll goes under the second slash", took[0] == 0, took[0]);
            t.check("and not under the first", took[1] > 0, took[1]);
        }), 91);
    }

    // The longer steps of the Rune Knight.

    /** How far each slash takes it, on its way and up to whoever is already near. */
    private Scene knightSteps() {
        double[] far = {4.8, 3.9, 3.9, 2, 1.5};
        int[] slash = {0, 1, 2, 0, 1};
        Scene scene = scene("knight-steps").at(-9, () -> t.film(new Vec3(t.x + 4, t.y + 1.4, t.z + 2.4), new Vec3(t.x, t.y + 0.9, t.z + 2.4)));
        double[] start = new double[1];
        for (int i = 0; i < far.length; i++) {
            int me = i;
            int at = i * 40;
            scene.at(at, () -> {
                t.server(p -> {
                    p.setHealth(20);
                    p.invulnerableTime = 0;
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                    return null;
                });
                doll = doll(far[me]);
            }).at(at + 8, () -> t.server(p -> {
                start[0] = doll.getZ();
                Attack attack = Attack.of(KnightBlows.chain(RivalConfig.knight(), 3).blows().get(slash[me]));
                // A fifth more than in the list of its blows, as everybody who duels (D-076), but no nearer than before.
                double step = Math.min(slash[me] == 0 ? 3.0 : 1.92, far[me] - 1.3);
                doll.eachTick = elapsed -> {
                    if (elapsed == attack.firstImpact()) {
                        double went = start[0] - doll.getZ();
                        double apart = Math.sqrt(doll.distanceToSqr(p));
                        t.check("slash " + (slash[me] + 1) + " from " + far[me] + " steps " + step, Math.abs(went - step) < 0.05, went);
                        t.check("and stops at 1.3 at the nearest", apart > 1.29, apart);
                    }
                };
                return Strikes.of(doll).start(attack, p);
            })).at(at + 30, () -> t.server(p -> {
                doll.discard();
                return null;
            }));
            if (me < 3) {
                scene.shots(t, at + 14, at + 16, at + 17, at + 18, at + 19, at + 20, at + 22);
            }
        }
        return ends(scene, 200);
    }

    /** Whoever only walks back from its chain: caught now, and as free as ever with the switch off. */
    private Scene knightFollows(boolean on) {
        Scene scene = scene(on ? "knight-follows" : "knight-follows-off").at(-9, () -> {
            ArenaSettings.newCore(on);
            t.orbit(90, 12, 6);
            doll = doll(3.8);
        }).at(0, () -> t.server(p -> {
            p.setHealth(20);
            p.invulnerableTime = 0;
            return Strikes.of(doll).start(KnightBlows.chain(RivalConfig.knight(), 2), p);
        })).at(6, () -> t.press(keys.keyDown)).at(30, () -> {
            t.release(keys.keyDown);
            float lost = t.server(p -> 20 - p.getHealth());
            t.check(on ? "it reaches whoever walks back" : "whoever walks back is out of its reach", lost > 0 == on, lost);
        });
        if (on) {
            scene.shots(t, 6, 9, 11, 13, 16, 19, 21, 24);
        }
        return ends(scene, 31);
    }

    /** Whoever runs round it is followed up to the tick before the contact. */
    private Scene knightTurns() {
        float[] yaw = new float[4];
        return ends(scene("knight-turns").at(-9, () -> {
            t.orbit(180, 30, 6);
            doll = doll(1.6);
        }).at(0, () -> t.server(p -> {
            Attack attack = KnightBlows.chain(RivalConfig.knight(), 1);
            doll.eachTick = elapsed -> {
                int left = attack.firstImpact() - elapsed;
                if (left >= 0 && left <= 3) {
                    yaw[left] = doll.getYRot();
                }
            };
            return Strikes.of(doll).start(attack, p);
        })).at(1, () -> t.press(keys.keyLeft)).shots(t, 6, 9, 11, 13).at(20, () -> {
            t.release(keys.keyLeft);
            t.check("two ticks before the contact it still turns", yaw[2] != yaw[3], yaw[3] + " " + yaw[2]);
            t.check("and no more from the last one on", yaw[1] == yaw[2] && yaw[0] == yaw[2], yaw[2] + " " + yaw[1] + " " + yaw[0]);
        }), 21);
    }

    /**
     * The real one at whoever has just thrown a bolt at it from afar, faster than they do. It takes a while by chance to
     * notice them, and has no reason to run if the bolt lands before that.
     */
    private Scene knightChases() {
        Rival[] foe = new Rival[1];
        Vec3[] was = new Vec3[1];
        double[] seen = {0, 99};
        return ends(scene("knight-chases").at(-9, () -> {
            boltFrom = 0;
            foe[0] = t.spawn(RivalEntities.RUNE_KNIGHT.get(), 16, 0, true);
            t.pitch = 0;
        }).until(19, "it comes for them", 200, () -> t.server(p -> foe[0].distanceTo(p) < 15.5))
                .at(20, () -> t.press(SorceryKeys.QUICK_1)).at(44, () -> t.release(SorceryKeys.QUICK_1))
                .until(51, "the bolt gets to it", 40, () -> boltFrom > 0).at(52, () -> {
            t.server(p -> { // It is always the same way that they look, so they run on from its other side.
                p.teleportTo(p.serverLevel(), t.x, t.y, foe[0].getZ() + 6, 0, 0);
                return null;
            });
            t.orbit(90, 20, 9);
            t.press(keys.keySprint);
            t.press(keys.keyUp);
        }).during(53, 230, () -> t.server(p -> {
            if (was[0] != null) {
                seen[0] = Math.max(seen[0], foe[0].position().subtract(was[0]).horizontalDistance() * 20);
            }
            was[0] = foe[0].position();
            seen[1] = Math.min(seen[1], foe[0].distanceTo(p));
            p.setHealth(20);
            return null;
        })).shots(t, 110, 130, 150, 170, 190, 210).at(231, () -> {
            t.release(keys.keyUp);
            t.release(keys.keySprint);
            t.check("the bolt found it far away", boltFrom > 4.6, boltFrom);
            t.check("it runs faster than a player", seen[0] > 6, seen[0]);
            t.check("and gets to them", seen[1] < 2.6, seen[1]);
        }), 232);
    }

    // Parry.

    /** On the server alone: a press so many ticks ago and a real blow. */
    private void answers(int sincePress, Parry expected) {
        float[] gained = new float[2];
        String got = t.server(p -> {
            p.removeData(CombatAttachments.DATA);
            p.setData(CombatAttachments.STREAK, 0);
            tire(p);
            CombatData data = CombatAttachments.data(p);
            long pressed = p.level().getGameTime() - sincePress;
            data.guard.pressPerfect(pressed, GuardConfig.guard(), true);
            data.guard.update(pressed, Set.of(), false, GuardConfig.guard());
            Sparring by = sparring(p, 2);
            float stamina = Stamina.state(p).amount();
            float essence = SorceryAttachments.state(p).essence();
            boolean hurt = strikes(by, p);
            gained[0] = Stamina.state(p).amount() - stamina;
            gained[1] = SorceryAttachments.state(p).essence() - essence;
            FoeMove move = FoeMove.of(by);
            String answer = data.guard.lastParry() + (hurt ? " hurt" : "") + (by.parried == 1 ? " told" : "")
                    + (move != null && move.open() ? " open" : "") + " streak " + CombatAttachments.streak(p);
            by.discard();
            return answer;
        });
        String wanted = expected == Parry.NONE ? "NONE streak 0" : expected + " told open streak 3";
        boolean paid = switch (expected) {
            case NONE -> gained[0] < 0 && gained[1] == 0;
            case NORMAL -> near(gained[0], 1) && near(gained[1], 5);
            case PERFECT -> near(gained[0], 3) && near(gained[1], 10);
        };
        t.check("a blow " + sincePress + " ticks after the press: " + expected, got.equals(wanted) && paid,
                got + ", stamina " + gained[0] + ", essence " + gained[1]);
    }

    private Scene parryWindow() {
        return ends(scene("parry-window").at(0, () -> {
            t.knowOnly();
            answers(0, Parry.PERFECT);
            answers(2, Parry.PERFECT);
            answers(3, Parry.NORMAL);
            answers(5, Parry.NORMAL);
            answers(6, Parry.NONE);
        }).at(10, () -> {
            t.knowOnly(Ability.STEADY_PULSE);
            answers(2, Parry.PERFECT);
            answers(3, Parry.NORMAL);
            answers(6, Parry.NORMAL);
            answers(7, Parry.NORMAL);
            answers(8, Parry.NONE);
        }), 20);
    }

    /** What has just been struck is drawn a moment late. */
    private boolean struckLate;

    private void watchPause(LivingEntity who) {
        struckLate |= t.mc.level.getEntity(who.getId()) instanceof LivingEntity e && StruckPause.partial(e, 0) < 0;
    }

    private Scene parrySeen() {
        return ends(scene("parry").at(-9, () -> {
            t.orbit(150, 10, 3.6);
            rival = t.server(p -> sparring(p, 2));
            t.server(p -> {
                tire(p);
                return null;
            });
        }).at(0, () -> t.press(keys.keyUse)).at(1, () -> {
            boolean hurt = blow(rival);
            Parry how = t.server(p -> CombatAttachments.data(p).guard.lastParry());
            t.check("a real press parries perfectly", !hurt && how == Parry.PERFECT, how);
        }).at(-1, () -> struckLate = false).during(2, 5, () -> watchPause(rival)).shots(t, 1, 2, 3, 4, 5, 7, 10, 14).at(6, () -> {
            t.check("it is seen and heard, and the streak is full", playing().endsWith("_parry") && streak() == 3
                    && t.heard(CombatSounds.PERFECT_PARRY.get(1).sound()), playing() + " " + streak());
            t.check("and the rival stops for a moment", struckLate, struckLate);
            t.check("the client sees the opening", t.mc.level.getEntity(rival.getId()) instanceof LivingEntity e
                    && FoeMove.of(e) != null && FoeMove.of(e).open(), "");
        }).at(16, () -> t.release(keys.keyUse)), 18);
    }

    private Scene parryInDash() {
        return ends(scene("cut-dash-parry").at(-9, () -> {
            t.orbit(130, 8, 4.4);
            rival = t.server(p -> sparring(p, 4));
        }).at(0, () -> t.tap(MobilityKeys.DASH)).at(3, () -> t.press(keys.keyUse)).at(4, () -> {
            String first = t.server(p -> DefenseListener.choose(p, p.damageSources().mobAttack(rival)).toString());
            boolean shielded = t.server(p -> MobilityAttachments.state(p).invulnerableAt(p.level().getGameTime()));
            t.check("the parry is there in the tick after the click, inside the dash", first.equals("PARRY"), first);
            t.check("and it has ended the protection of the dash", !shielded, shielded);
            t.check("a real blow is parried there", !blow(rival) && rival.parried == 1, rival.parried);
        }).shots(t, 1, 3, 4, 5, 6, 8).at(12, () -> t.release(keys.keyUse)), 14);
    }

    /** On the server, where the ticks are exact: a dash that would be a perfect step, and the parry on top of it. */
    private Scene parryInDashOnce() {
        return ends(scene("dash-parry-once").at(0, () -> {
            t.server(p -> {
                tire(p);
                return null;
            });
            doll = doll(2);
        }).at(6, () -> t.server(p -> {
            Attack jab = KnightBlows.jab(RivalConfig.knight());
            doll.eachTick = elapsed -> {
                if (elapsed == jab.firstImpact() - 3) {
                    before = Stamina.state(p).amount();
                    ServerMobility.request(p, MobilityMove.DASH, new Dir(0, -1), MobilityAttachments.state(p).flight());
                } else if (elapsed == jab.firstImpact() - 1) {
                    ServerGuard.onButton(p, new GuardPayload(GuardPayload.Change.PRESS, 0));
                }
            };
            postureBefore = postureOf(doll);
            return Strikes.of(doll).start(jab, p);
        })).at(18, () -> {
            float cost = ServerConfig.tuning().cost(MobilityMove.DASH);
            expect("a parry inside a dash pays as a parry and not as a perfect step too",
                    "health 20.0, streak 3, stamina " + (3 - cost) + ", posture 42.0, open 30");
        }), 20);
    }

    // The direct critical.

    private int landedAfter;
    private int startedAfter;

    /** Counts the ticks from the click, at 0 of {@link #count}, until the client's critical lands. */
    private void watchCritical() {
        // This runs before the combo: what is seen now happened in the tick before.
        if (mine().combo.active() && mine().combo.move() == Move.CRITICAL) {
            if (startedAfter < 0) {
                startedAfter = count - 1;
            }
            if (landedAfter < 0 && mine().combo.landed()) {
                landedAfter = count - 1;
            }
        }
        count++;
    }

    private void click() {
        count = 0;
        landedAfter = -1;
        startedAfter = -1;
        t.tap(keys.keyAttack);
    }

    /** A parry with the button and the click, with the rival so far away once it is parried. */
    private Scene critical(String name, double away) {
        float[] seen = new float[4];
        return ends(scene(name).at(-9, () -> doll = doll(2)).at(0, () -> t.press(keys.keyUse)).at(1, () -> {
            blow(doll);
            seen[0] = t.server(p -> postureOf(doll));
            if (away > 2) {
                t.server(p -> {
                    doll.teleportTo(t.x, t.y, t.z + away);
                    return null;
                });
            }
        }).at(3, () -> t.release(keys.keyUse)).at(7, () -> {
            from = t.player().position();
            click();
            struckLate = false;
        }).during(12, 18, () -> watchPause(doll)).during(7, 26, this::watchCritical).during(8, 26, () -> {
            if (doll.hurtAt > 0 && seen[1] == 0) {
                seen[1] = t.server(p -> doll.hurtAt - CombatAttachments.data(p).combo.hitStart());
                seen[2] = t.server(p -> postureOf(doll));
                seen[3] = t.server(p -> CombatAttachments.streak(p)) + 1;
            }
        }).at(27, () -> {
            t.check("one click gives the critical in the same tick", startedAfter == 0, startedAfter);
            t.check("it lands in 6 ticks", landedAfter == 6, landedAfter);
            t.check("and stops its rival for a moment", struckLate, struckLate);
            t.check("on the server too", seen[1] == 6, seen[1]);
            t.check("it takes 15 of posture", near(seen[0] - seen[2], 15), seen[0] + " to " + seen[2]);
            t.check("the streak is empty", seen[3] == 1 && streak() == 0, seen[3] - 1);
            double gone = t.player().position().subtract(from).horizontalDistance();
            t.check("it has stepped up to its rival", away > 2 ? gone > 1.2 && gone <= 1.65 : gone <= 1.15, gone);
        }), 28);
    }

    private Scene criticalSeen() {
        return critical("critical", 2).at(-8, () -> t.orbit(130, 10, 4.2)).shots(t, 6, 8, 9, 10, 11, 12, 13, 14, 16, 18, 21, 25);
    }

    private Scene criticalSteps() {
        return critical("critical-far", 4.4).at(-8, () -> t.orbit(90, 8, 5.5)).shots(t, 6, 8, 10, 12, 13, 14, 17, 21);
    }

    private void opens(LivingEntity who) {
        t.server(p -> {
            Stagger.apply(who, 60);
            Stagger.open(who);
            return null;
        });
    }

    private Scene criticalTired() {
        return ends(scene("critical-tired").at(-9, () -> {
            rival = t.server(p -> sparring(p, 2));
            t.server(p -> Stamina.spend(p, 13));
        }).at(0, () -> opens(rival)).at(3, this::click).at(5, () -> t.check("without stamina the chain comes out",
                mine().combo.active() && mine().combo.move() != Move.CRITICAL, mine().combo.move())), 14);
    }

    private Scene criticalOnce() {
        List<Move> moves = new ArrayList<>();
        return ends(scene("critical-once").at(-9, () -> rival = t.server(p -> {
            Sparring mob = sparring(p, 2);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            mob.setHealth(200);
            return mob;
        })).at(0, () -> opens(rival)).at(3, this::click).at(5, () -> moves.add(mine().combo.move()))
                .at(26, this::click).at(28, () -> {
                    moves.add(mine().combo.active() ? mine().combo.move() : null);
                    t.check("the first click is the critical, the next the chain", moves.get(0) == Move.CRITICAL
                            && moves.get(1) != null && moves.get(1) != Move.CRITICAL, moves);
                    t.check("though it is still staggered", t.server(p -> Stagger.active(rival)), "");
                }), 40);
    }

    /** Somebody open so far away, and a click on them in tick 3. */
    private Scene onOpen(String name, double away) {
        return scene(name).at(-9, () -> {
            t.orbit(180, 14, 6);
            rival = t.server(p -> sparring(p, away));
        }).at(0, () -> opens(rival)).at(2, () -> from = t.player().position());
    }

    private double wentAside() {
        return Math.abs(t.player().getX() - from.x);
    }

    private double gap() {
        return rival.getBoundingBox().minZ - t.player().getZ();
    }

    /** A dash out of the critical goes its whole way: nothing pulls it back to the rival. */
    private Scene criticalDash() {
        return ends(onOpen("critical-dash", 4.4).at(3, this::click).at(5, () -> t.press(keys.keyRight))
                .at(6, () -> t.tap(MobilityKeys.DASH)).at(7, () -> t.check("the dash cuts the critical", !mine().combo.active(), playing()))
                .at(8, () -> t.release(keys.keyRight)).shots(t, 4, 6, 7, 8, 10, 12).at(15, () -> {
                    t.check("and goes as far as any", wentAside() > 4.3 && wentAside() < 5.6, wentAside());
                    t.check("with nobody struck", rival.asked.isEmpty(), rival.asked);
                }), 17);
    }

    /** A roll asked for in the middle of it waits for the contact, and is whole. */
    private Scene criticalRoll() {
        return ends(onOpen("critical-roll", 4.4).at(3, this::click).at(6, () -> t.press(keys.keyRight))
                .at(6, () -> t.tap(keys.keyShift)).at(12, () -> t.release(keys.keyRight)).shots(t, 4, 7, 9, 10, 11, 12, 14)
                .at(18, () -> {
                    t.check("the critical has struck", rival.asked.equals(List.of("CRITICAL NORMAL 0")), rival.asked);
                    t.check("and the roll goes as far as any", wentAside() > 2.4 && wentAside() < 3.1, wentAside());
                }), 20);
    }

    /** A dash towards somebody open and a click: it stops before them, not beyond. */
    private Scene dashCritical() {
        double[] nearest = {9};
        return ends(onOpen("dash-critical", 5).at(-8, () -> t.orbit(90, 10, 5)).at(2, () -> t.press(keys.keyUp)).at(3, () -> t.tap(MobilityKeys.DASH))
                .at(5, this::click).during(4, 20, () -> nearest[0] = Math.min(nearest[0], gap())).at(6, () -> t.release(keys.keyUp))
                .shots(t, 4, 6, 8, 10, 12, 13, 14, 16).at(22, () -> {
                    t.check("the critical has struck", rival.asked.equals(List.of("CRITICAL NORMAL 0")), rival.asked);
                    t.check("and it has kept its distance", nearest[0] > 0.8 && nearest[0] < 1.3, nearest[0]);
                }), 24);
    }

    /** The blow that breaks a posture lets the critical out at once: here the second, on the beat. */
    private Scene criticalBreaks() {
        List<String> began = new ArrayList<>();
        long[] seen = {-1};
        return ends(scene("critical-breaks").at(-9, () -> {
            t.orbit(130, 10, 4.2);
            doll = doll(1.8);
        }).at(-6, () -> t.server(p -> {
            doll.onStepped(p, 97);
            return null;
        })).at(0, this::click).at(5, () -> t.tap(keys.keyAttack)).at(11, () -> t.tap(keys.keyAttack)).during(1, 24, () -> {
            if (mine().combo.active() && mine().combo.hitStart() != seen[0]) {
                began.add(mine().combo.move() + " " + (seen[0] < 0 ? 0 : mine().combo.hitStart() - seen[0]));
                seen[0] = mine().combo.hitStart();
            }
        }).shots(t, 3, 5, 9, 11, 12, 14, 16, 18, 20).at(25, () -> {
            t.check("chain, chain on the beat, and the critical without waiting for its end", began.size() == 3
                    && began.subList(0, 2).equals(List.of("CHAIN 0", "CHAIN 7")) && began.get(2).matches("CRITICAL [3-6]"), began);
            t.check("for the server too", t.server(p -> CombatAttachments.data(p).combo.move() == Move.CRITICAL), "");
        }), 27);
    }

    // The perfect step.

    /**
     * A blow and a dash so many ticks before it lands, both on the server, where the ticks are exact. The player does
     * not leave the place: only the protection of the dash saves them.
     */
    private void steps(Scene scene, int at, String name, boolean red, double ahead, Dir dir, int early, IntConsumer judge) {
        scene.at(at, () -> {
            t.server(p -> {
                p.setHealth(20);
                p.invulnerableTime = 0;
                p.removeData(CombatAttachments.DATA);
                p.setData(CombatAttachments.STREAK, 0);
                tire(p);
                return null;
            });
            doll = doll(ahead);
        }).at(at + 6, () -> t.server(p -> {
            Attack attack = red ? KnightBlows.thrust(RivalConfig.knight()) : KnightBlows.jab(RivalConfig.knight());
            postureBefore = postureOf(doll);
            doll.eachTick = elapsed -> {
                if (elapsed == attack.firstImpact() - early) {
                    before = Stamina.state(p).amount();
                    ServerMobility.request(p, MobilityMove.DASH, dir, MobilityAttachments.state(p).flight());
                }
            };
            t.check(name + ": the blow begins", Strikes.of(doll).start(attack, p), "");
            return null;
        })).at(at + 6 + (red ? 23 : 12), () -> {
            judge.accept(early);
            t.server(p -> {
                doll.discard();
                return null;
            });
        });
    }

    private float postureBefore;

    private String stepState() {
        return t.server(p -> {
            FoeMove move = FoeMove.of(doll);
            return "health " + p.getHealth() + ", streak " + CombatAttachments.streak(p) + ", stamina "
                    + (Stamina.state(p).amount() - before) + ", posture " + (postureBefore - postureOf(doll))
                    + (move != null && move.open() ? ", open " + move.recovery() : "");
        });
    }

    private void expect(String what, String wanted) {
        String got = stepState();
        t.check(what, got.equals(wanted), got + " (wanted " + wanted + ")");
    }

    private Scene stepWindow() {
        Scene scene = scene("step");
        Dir back = new Dir(0, -1);
        Dir ahead = new Dir(0, 1);
        float cost = ServerConfig.tuning().cost(MobilityMove.DASH);
        for (int early = 1; early <= 4; early++) {
            boolean perfect = early <= 3;
            steps(scene, (early - 1) * 45, "a dash " + early + " before", false, 2, back, early, n -> expect(
                    "a dash " + n + " ticks before a blow " + (perfect ? "is perfect" : "only protects"),
                    "health 20.0, streak " + (perfect ? 1 : 0) + ", stamina " + (perfect ? 0f : -cost) + ", posture 0.0"));
        }
        steps(scene, 180, "far away", false, 7, back, 3, n -> expect("far from the blow it is just a dash",
                "health 20.0, streak 0, stamina " + -cost + ", posture 0.0"));
        steps(scene, 225, "red", true, 2, back, 3, n -> expect("out of a red one, the rival is open",
                "health 20.0, streak 3, stamina 0.0, posture 25.0, open 20"));
        steps(scene, 280, "red, ahead", true, 2, ahead, 3, n -> expect("and for longer towards the thrust",
                "health 20.0, streak 3, stamina 0.0, posture 25.0, open 30"));
        return ends(scene, 320);
    }

    /** With the keys: out of a red blow, and a critical on whoever threw it. */
    private Scene stepSeen() {
        int[] dashed = {-1};
        return ends(scene("step-seen").at(-9, () -> {
            t.film(new Vec3(t.x + 1.5, t.y + 3.5, t.z - 5), new Vec3(t.x + 1.5, t.y + 0.8, t.z + 1.5));
            doll = doll(3);
            before = t.stamina();
        }).at(0, () -> t.server(p -> {
            postureBefore = postureOf(doll);
            Strikes.of(doll).start(KnightBlows.thrust(RivalConfig.knight()), p);
            return null;
        })).at(1, () -> {
            t.press(keys.keyLeft);
        }).during(2, 40, () -> {
            boolean now = t.server(p -> Strikes.of(doll).busy() && Strikes.of(doll).blow().windup() - Strikes.of(doll).elapsed() <= 3);
            if (now && dashed[0] < 0) {
                dashed[0] = 0;
                t.tap(MobilityKeys.DASH);
            } else if (dashed[0] >= 0) {
                t.release(keys.keyLeft);
                dashed[0]++;
                if (List.of(1, 2, 3, 4, 5, 7, 9, 12).contains(dashed[0])) {
                    t.shot(String.format("d%02d", dashed[0]));
                }
                if (dashed[0] == 6) {
                    t.check("a dash with the key steps out of it perfectly", t.server(p -> p.getHealth() == 20
                            && FoeMove.of(doll) != null && FoeMove.of(doll).open()), stepState());
                    t.check("and the client knows", !MobilityAttachments.state(t.player())
                            .groundDashTooSoon(t.player().level().getGameTime(), ServerConfig.tuning(), 0), "");
                }
            }
        }), 42);
    }

    /** With the keys: after a perfect step the sword does not wait for the end of the dash. */
    private Scene stepStrikes() {
        int[] dashed = {-1};
        return ends(scene("step-hit").at(-9, () -> {
            // It stays: the step takes the player away from him.
            t.film(new Vec3(t.x - 5, t.y + 1.7, t.z - 1.8), new Vec3(t.x, t.y + 1, t.z - 1.8));
            doll = doll(2);
        }).at(0, () -> t.server(p -> Strikes.of(doll).start(KnightBlows.jab(RivalConfig.knight()), p)))
                .at(1, () -> t.press(keys.keyDown)).during(2, 30, () -> {
                    boolean now = t.server(p -> Strikes.of(doll).busy()
                            && Strikes.of(doll).blow().windup() - Strikes.of(doll).elapsed() <= 2);
                    if (now && dashed[0] < 0) {
                        dashed[0] = 0;
                        t.tap(MobilityKeys.DASH);
                        return;
                    }
                    if (dashed[0] < 0) {
                        return;
                    }
                    dashed[0]++;
                    t.release(keys.keyDown);
                    if (dashed[0] == 3) {
                        t.check("the dash goes on", MobilityAttachments.state(t.player())
                                .dashPushActive(t.player().level().getGameTime(), ServerConfig.tuning()), playing());
                        t.tap(keys.keyAttack);
                    } else if (dashed[0] == 4) {
                        t.check("and a click strikes at once", mine().combo.active(), playing());
                    }
                    if (dashed[0] <= 12) {
                        t.shot(String.format("d%02d", dashed[0]));
                    }
                }), 32);
    }

    // The right button.

    private boolean guards() {
        boolean up = mine().guard.stance();
        t.release(keys.keyUse);
        return up;
    }

    private Scene useOrder() {
        return ends(scene("use").at(-9, () -> t.server(p -> {
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            return null;
        })).at(0, () -> t.press(keys.keyUse)).at(4, () -> {
            boolean shield = t.player().isUsingItem();
            t.check("a shield in the other hand still wins", !guards() && shield, shield);
        }).at(8, () -> t.server(p -> {
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            return null;
        })).at(12, () -> t.press(keys.keyUse)).at(16, () -> t.check("nothing around: guard", guards(), playing()))
                .at(20, () -> {
                    rival = t.server(p -> sparring(p, 3));
                    t.press(keys.keyShift);
                }).at(24, () -> t.press(keys.keyUse)).at(28, () -> {
                    t.check("crouched before a rival: guard", guards(), playing());
                    t.release(keys.keyShift);
                }), 30);
    }

    // Spells at hand.

    private static List<ArcaneBolt> bolts(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(ArcaneBolt.class, p.getBoundingBox().inflate(40));
    }

    private boolean flies() {
        return t.server(p -> !bolts(p).isEmpty());
    }

    private double slowest;
    private double usual;
    private Vec3 last;

    private void speed() {
        double now = t.player().position().subtract(last).horizontalDistance();
        last = t.player().position();
        slowest = Math.min(slowest, now);
    }

    private Scene cast() {
        int[] charge = new int[2];
        return ends(scene("cast").at(-9, () -> {
            t.orbit(110, 8, 4.4);
            t.press(keys.keySprint);
            t.press(keys.keyUp);
        }).at(-1, () -> last = t.player().position()).at(0, () -> {
            usual = t.player().position().subtract(last).horizontalDistance();
            last = t.player().position();
            slowest = 9;
            before = t.essence();
            t.press(SorceryKeys.QUICK_1);
        }).during(1, 34, this::speed).at(10, () -> {
            t.check("X charges the bolt", t.server(p -> SorceryAttachments.charge(p).spell() != null), "");
            t.tap(keys.keyAttack);
        }).at(12, () -> {
            t.check("a click strikes while it charges", mine().combo.active(), playing());
            charge[0] = charged();
        }).at(15, () -> {
            charge[1] = charged();
            t.check("and the charge waits", charge[0] == charge[1], charge[0] + " and " + charge[1]);
        }).at(27, () -> t.check("the blow has not taken the charge, and it grows again", charged() > charge[1], charged()))
                .at(28, () -> t.release(SorceryKeys.QUICK_1)).at(30, () -> t.check("letting go, the bolt leaves",
                        flies() && t.essence() < before, t.essence()))
                .shots(t, 4, 9, 12, 14, 16, 19, 23, 27, 29, 31).at(34, () -> t.check("the feet never slow down",
                        usual > 0.25 && slowest > usual * 0.98, slowest + " of " + usual)), 35);
    }

    private int charged() {
        return t.server(p -> (int) (p.level().getGameTime() - SorceryAttachments.charge(p).startOf(Spell.BOLT)));
    }

    /** There C and X keep and bring back toolbars: Minecraft comes first. The own keys of the spells still cast. */
    private Scene quickInCreative() {
        return ends(scene("quick-creative").at(-9, () -> t.server(p -> p.setGameMode(GameType.CREATIVE)))
                .at(0, () -> t.press(SorceryKeys.QUICK_1)).at(3, () -> t.check("X charges nothing in creative",
                        t.server(p -> SorceryAttachments.charge(p).spell() == null), "")).at(12, () -> t.release(SorceryKeys.QUICK_1))
                .at(14, () -> t.tap(SorceryKeys.QUICK_2)).at(18, () -> t.check("nor does C cast", casts() == 0, casts()))
                .at(20, () -> t.tap(SorceryKeys.REPULSION)).at(24, () -> t.check("the key of the spell does", casts() == 1, casts()))
                .at(26, () -> t.server(p -> p.setGameMode(GameType.SURVIVAL))).at(148, () -> t.check("nothing was kept for later", casts() == 1, casts()))
                .at(150, () -> t.tap(SorceryKeys.QUICK_2)).at(154, () -> t.check("once it has cooled, C casts in survival", casts() == 2, casts())), 156);
    }

    private int casts() {
        return t.server(p -> SorceryAttachments.state(p).castCount());
    }

    private Scene castOnTheEdge() {
        int[] at = {-1, -1};
        return ends(scene("cast-edge").at(-9, () -> {
            t.orbit(110, 8, 4.4);
            rival = t.server(p -> sparring(p, 2));
        }).at(0, () -> t.press(SorceryKeys.QUICK_1)).at(10, this::click).at(12, () -> t.release(SorceryKeys.QUICK_1))
                .during(11, 24, () -> {
                    if (at[0] < 0 && mine().combo.landed()) {
                        at[0] = count;
                    }
                    if (at[1] < 0 && (flies() || t.server(p -> rival.asked.stream().anyMatch(a -> a.contains("BOLT"))))) {
                        at[1] = count;
                    }
                    count++;
                }).shots(t, 9, 11, 13, 14, 15, 16, 18, 21).at(25, () -> {
                    t.check("let go of in the warning, the bolt leaves with the edge", at[0] >= 0 && at[1] >= at[0]
                            && at[1] - at[0] <= 2, at[0] + " and " + at[1]);
                    t.check("and the sword has landed too", t.server(p -> rival.asked.stream().anyMatch(a -> a.contains("COMBO"))),
                            rival.asked);
                }), 26);
    }

    private Scene castGivenUp() {
        return ends(scene("cast-guard").at(-9, () -> t.orbit(150, 8, 3.8)).at(0, () -> {
            before = t.essence();
            t.press(SorceryKeys.QUICK_1);
        }).at(10, () -> t.press(keys.keyUse)).at(11, () -> t.check("the guard is up in the next tick", mine().guard.stance(), playing()))
                .shots(t, 9, 11, 13).at(14, () -> {
                    t.check("and the bolt is let go of for free", !flies() && t.essence() >= before
                            && t.server(p -> SorceryAttachments.charge(p).spell() == null), t.essence());
                    t.release(SorceryKeys.QUICK_1);
                    t.release(keys.keyUse);
                }).at(24, () -> {
                    rival = t.server(p -> sparring(p, 2));
                    t.tap(SorceryKeys.QUICK_2);
                }).at(30, () -> t.check("C pushes them away", rival.asked.contains("REPULSION NORMAL 0"), rival.asked)), 32);
    }

    // What cuts what.

    private Scene cutHit() {
        return ends(scene("cut-hit-guard").at(-9, () -> t.orbit(150, 8, 3.8)).at(0, () -> t.tap(keys.keyAttack))
                .at(2, () -> t.press(keys.keyUse)).at(3, () -> t.check("the guard cuts the hit before its contact",
                        !mine().combo.active() && mine().guard.stance(), playing())).shots(t, 2, 3, 4)
                .at(8, () -> t.release(keys.keyUse)).at(20, () -> t.tap(keys.keyAttack)).at(26, () -> {
                    t.check("this one has landed", mine().combo.landed(), mine().combo.landed());
                    t.press(keys.keyUse);
                }).at(27, () -> t.check("and after its contact too", !mine().combo.active() && mine().guard.stance(), playing()))
                .shots(t, 26, 27, 28).at(30, () -> t.release(keys.keyUse)), 31);
    }

    private Scene cutCritical() {
        return ends(scene("cut-critical-guard").at(-9, () -> {
            t.orbit(150, 8, 3.8);
            rival = t.server(p -> sparring(p, 2));
        }).at(0, () -> opens(rival)).at(3, this::click).at(5, () -> {
            t.check("a critical is on its way", mine().combo.move() == Move.CRITICAL && mine().combo.active(), playing());
            t.press(keys.keyUse);
        }).at(6, () -> t.check("the guard cuts it at once", !mine().combo.active() && mine().guard.stance(), playing()))
                .shots(t, 5, 6, 7).at(14, () -> {
                    t.check("and it lands nothing", t.server(p -> rival.asked.isEmpty()), rival.asked);
                    t.release(keys.keyUse);
                }), 16);
    }

    private Scene cutParry() {
        return ends(scene("cut-parry-hit").at(-9, () -> {
            t.orbit(150, 8, 3.8);
            rival = t.server(p -> sparring(p, 2));
        }).at(0, () -> t.press(keys.keyUse)).at(1, () -> blow(rival)).at(4, this::click).at(5, () -> t.check(
                "right after a parry a click strikes at once", mine().combo.active(), playing())).shots(t, 4, 5, 6)
                .at(8, () -> t.release(keys.keyUse)), 16);
    }

    private Scene cutDeflected() {
        return ends(scene("cut-deflected-dash").at(-9, () -> {
            t.orbit(150, 8, 3.8);
            rival = t.server(p -> sparring(p, 2));
            rival.answer = BlowResult.PARRIED;
        }).at(0, () -> t.tap(keys.keyAttack)).at(8, () -> {
            t.check("the blow is turned back", !mine().combo.active(), playing());
            t.press(keys.keyDown);
            t.tap(MobilityKeys.DASH);
        }).at(9, () -> t.check("and a dash gets out of it at once", stepping().startsWith("doomforge:dash"), stepping()))
                .shots(t, 7, 8, 9, 10, 12).at(12, () -> t.release(keys.keyDown)), 14);
    }

    // The switch off.

    private Scene off() {
        return new Scene("arena-off-defence").at(-10, () -> {
            ArenaSettings.newCore(false);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            rival = t.server(p -> sparring(p, 2));
            t.server(p -> {
                tire(p);
                return null;
            });
        }).at(0, () -> t.press(SorceryKeys.QUICK_1)).at(5, () -> {
            t.check("X does nothing", t.server(p -> SorceryAttachments.charge(p).spell() == null), "");
            t.release(SorceryKeys.QUICK_1);
        }).at(8, () -> t.press(keys.keyUse)).at(9, () -> {
            float stamina = t.stamina();
            float essence = t.essence();
            boolean hurt = blow(rival);
            Parry how = t.server(p -> CombatAttachments.data(p).guard.lastParry());
            t.check("a parry is as it was, and gives nothing more", !hurt && rival.parried == 1 && how == Parry.NONE
                    && t.stamina() == stamina && t.essence() < essence + 2, hurt + " " + rival.parried + " " + how + " "
                            + (t.stamina() - stamina) + " " + (t.essence() - essence));
            t.check("nobody is open", t.server(p -> FoeMove.of(rival).staggered() && !FoeMove.of(rival).open()), "");
        }).at(11, () -> t.release(keys.keyUse)).at(14, this::click).at(16, () -> t.check("a click is the first hit of the chain",
                mine().combo.active() && mine().combo.hitIndex() == 0, mine().combo.hitIndex())).at(17, () -> t.check(
                "no slash of the knight is high", KnightBlows.chain(RivalConfig.knight(), 3).blows().stream()
                        .allMatch(b -> b.shape().from() == 0), "")).at(18, () -> t.check("and its numbers are those of today",
                                RivalConfig.knight().equals(KnightTuning.defaults())
                                        && GuardConfig.guard().missedPressTicks() == 20, RivalConfig.knight()));
    }
}
