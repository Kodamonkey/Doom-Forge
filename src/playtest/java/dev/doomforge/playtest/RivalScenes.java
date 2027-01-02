package dev.doomforge.playtest;

import dev.doomforge.anim.core.Motion;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.grave.Grave;
import dev.doomforge.grave.Graves;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.rival.RenegadeArcanist;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RivalEntities;
import dev.doomforge.rival.RivalRecord;
import dev.doomforge.rival.RivalSpawner;
import dev.doomforge.rival.RuneKnight;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Mood;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.server.SpellEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** The knight, the arcanist and the revenge. */
final class RivalScenes {
    /** Damage dealt by a rival or to one. {@code what} is its blow, or the kind of damage. */
    private record Hit(LivingEntity target, Entity by, long at, float amount, String what) {}

    private static final int POSE_TICKS = 16;

    private final Playtest t;
    private final Options keys;
    private final List<Hit> hits = new ArrayList<>();
    private Rival foe;
    private ArmorStand mark;
    private long since;
    private float before;
    private int seen;
    private double nearest;
    private double furthest;
    private UUID first;
    private int wins;

    // What the one who plays the duels remembers.
    private int guardUntil;
    private int dashReady;
    private int strikeUntil;
    private int nextStrike;
    private int clock;
    private int presses;
    private int parries;
    private boolean reels;
    private int guards;
    private float lowest;
    private String lastBlow;
    private boolean over;

    RivalScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (!t.playing("rival-") || e.getEntity().level().isClientSide) {
                return;
            }
            Strikes.Landing landing = Strikes.landing(e.getSource());
            hits.add(new Hit(e.getEntity(), e.getSource().getEntity(), e.getEntity().level().getGameTime(), e.getNewDamage(),
                    landing != null ? landing.blow().id() : e.getSource().getMsgId()));
        });
    }

    List<Scene> all() {
        return Scene.tagged("enemigos", "c0", List.of(knightPoses(), knightEyes(), arcanistPoses(), meets(), knightStrikes(), whiteGuard(), arcanistCasts(),
                arcanistFar(), ownBolt(), undoes(), aegisNear(2.1), aegisNear(2.5), punishes(), farness(), lowFloor(), unreachable(), leash(), backsAway(false), backsAway(true), leavesIt(), shotFromAfar(), firstBlow(), killsFarOff(), revenge(), fall(),
                peaceful(), saved(), comes(), bar(), sharedBar(), items(), config(), duel("rival-duel-knight", false), duel("rival-duel-arcanist", true)));
    }

    // What every scene needs.

    private void begin() {
        hits.clear();
        seen = 0;
        nearest = 99;
        furthest = 0;
        since = 0;
        over = false;
    }

    private Rival rival(EntityType<? extends Rival> type, double ahead, double left) {
        return t.spawn(type, ahead, left, true);
    }

    private Rival shown() {
        return t.mc.level.getEntity(foe.getId()) instanceof Rival rival ? rival : foe;
    }

    private long now() {
        return t.server(p -> p.level().getGameTime());
    }

    private void place(double dx, double dy, double dz) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x + dx, t.y + dy, t.z + dz, 0, 0);
            return null;
        });
    }

    private void armoured() {
        t.give(0, new ItemStack(Items.IRON_SWORD));
        t.server(p -> {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            return null;
        });
    }

    private void tough() {
        t.server(p -> {
            p.setHealth(20);
            return null;
        });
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

    /** On the server: puts it in a stance, as if it had chosen it. */
    private void take(Rival of, Stance stance, int ticks) {
        try {
            var method = Mind.class.getDeclaredMethod("take", Stance.class, long.class, int.class);
            method.setAccessible(true);
            method.invoke(mind(of), stance, of.level().getGameTime(), ticks);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <V> void show(Rival of, String field, V value) {
        try {
            var key = Rival.class.getDeclaredField(field);
            key.setAccessible(true);
            of.getEntityData().set((EntityDataAccessor<V>) key.get(null), value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // How they look.

    /** One that does only what it is told, where the player is, who is not seen. */
    private void doll(boolean knight) {
        t.server(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 600, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
            foe = knight ? new RuneKnight(RivalEntities.RUNE_KNIGHT.get(), p.serverLevel()) {
                @Override
                protected void customServerAiStep() {}

                @Override
                protected void registerGoals() {}
            } : new RenegadeArcanist(RivalEntities.RENEGADE_ARCANIST.get(), p.serverLevel()) {
                @Override
                protected void customServerAiStep() {}

                @Override
                protected void registerGoals() {}

                @Override
                public void onBlowImpact(dev.doomforge.foe.core.Blow blow, boolean hurt) {}
            };
            foe.setPersistenceRequired();
            foe.moveTo(t.x, t.y, t.z, 0, 0);
            foe.setYHeadRot(0);
            p.serverLevel().addFreshEntity(foe);
            mark = new ArmorStand(p.serverLevel(), t.x, t.y, t.z + 6);
            mark.setInvisible(true);
            p.serverLevel().addFreshEntity(mark);
            return null;
        });
    }

    private void still(Scene scene, int at, String name, Stance stance, boolean drawn, float posture, int stagger) {
        scene.at(at, () -> {
            t.orbit(150, 10, 4.2);
            t.server(p -> {
                foe.moveTo(t.x, t.y, t.z, 0, 0);
                show(foe, "DRAWN", drawn);
                show(foe, "POSTURE", posture);
                show(foe, "STANCE", (byte) stance.ordinal());
                if (stagger > 0) {
                    Stagger.apply(foe, stagger);
                }
                return null;
            });
        }).at(at + 9, () -> t.shot(name + "-front")).at(at + 10, () -> t.orbit(60, 10, 4.2))
                .at(at + 12, () -> t.shot(name + "-side")).at(at + 13, () -> t.orbit(20, 14, 4.2))
                .at(at + 15, () -> t.shot(name + "-back"));
    }

    private void blow(Scene scene, int at, String name, Attack attack) {
        int impact = attack.firstImpact();
        scene.at(at, () -> {
            t.orbit(150, 10, 4.4);
            t.server(p -> {
                foe.moveTo(t.x, t.y, t.z, 0, 0);
                mark.setPos(t.x, t.y, t.z + 6);
                show(foe, "DRAWN", true);
                show(foe, "POSTURE", 1f);
                show(foe, "STANCE", (byte) 0);
                Strikes.of(foe).start(attack, mark);
                return null;
            });
        }).at(at + impact - 3, () -> t.shot(name + "-raised")).at(at + impact - 2, () -> t.orbit(75, 10, 4.4))
                .at(at + impact - 1, () -> t.shot(name + "-raised-side")).at(at + impact, () -> t.shot(name + "-swing"))
                .at(at + impact + 2, () -> t.shot(name + "-struck")).at(at + impact + 3, () -> t.orbit(150, 10, 4.4))
                .at(at + impact + 5, () -> t.shot(name + "-struck-front"));
    }

    private Scene knightPoses() {
        KnightTuning k = KnightTuning.defaults();
        Scene scene = new Scene("rival-poses-knight").at(-10, () -> {
            begin();
            doll(true);
        });
        still(scene, 0, "idle", Stance.FREE, false, 1, 0);
        still(scene, 20, "staring", Stance.STARING, false, 1, 0);
        still(scene, 40, "ready", Stance.FREE, true, 1, 0);
        still(scene, 60, "guard", Stance.GUARD, true, 0.6f, 0);
        still(scene, 80, "shining", Stance.SHINING, true, 1, 0);
        still(scene, 100, "broken", Stance.BROKEN, true, 0, 40);
        still(scene, 150, "parried", Stance.FREE, true, 0.65f, 30);
        Attack chain = KnightBlows.chain(k, 3);
        blow(scene, 200, "slash1", new Attack(chain.blows().subList(0, 1)));
        blow(scene, 250, "slash2", new Attack(chain.blows().subList(1, 2)));
        blow(scene, 300, "slash3", new Attack(chain.blows().subList(2, 3)));
        blow(scene, 350, "strong", KnightBlows.strong(k, false));
        blow(scene, 410, "thrust", KnightBlows.thrust(k));
        blow(scene, 480, "jab", KnightBlows.jab(k));
        blow(scene, 530, "reply", KnightBlows.reply(k));
        return scene.at(570, () -> t.check("the doll is a knight", foe instanceof RuneKnight, foe));
    }

    /** What whoever fights it has before them when each blow is about to come: from the eyes, at sword range. */
    private Scene knightEyes() {
        KnightTuning k = KnightTuning.defaults();
        List<Attack> attacks = new ArrayList<>();
        KnightBlows.chain(k, 3).blows().forEach(b -> attacks.add(Attack.of(b)));
        attacks.addAll(List.of(KnightBlows.strong(k, false), KnightBlows.thrust(k), KnightBlows.jab(k), KnightBlows.reply(k)));
        Scene scene = new Scene("rival-poses-eyes").at(-10, () -> {
            begin();
            doll(true);
            t.pitch = 4;
        });
        for (int i = 0; i < attacks.size(); i++) {
            Attack attack = attacks.get(i);
            String name = attack.blows().getFirst().id().replace("knight_", "");
            int at = i * 50;
            scene.at(at, () -> t.server(p -> {
                foe.moveTo(t.x, t.y, t.z + 2.5, 180, 0);
                mark.setPos(t.x, t.y, t.z);
                show(foe, "DRAWN", true);
                Strikes.of(foe).start(attack, mark);
                return null;
            })).at(at + attack.firstImpact() - 5, () -> t.shot(name + "-5"))
                    .at(at + attack.firstImpact() - 2, () -> t.shot(name + "-2"));
        }
        return scene.at(attacks.size() * 50, () -> t.check("the doll is a knight", foe instanceof RuneKnight, foe));
    }

    private Scene arcanistPoses() {
        ArcanistTuning a = ArcanistTuning.defaults();
        Scene scene = new Scene("rival-poses-arcanist").at(-10, () -> {
            begin();
            doll(false);
        });
        still(scene, 0, "idle", Stance.FREE, false, 1, 0);
        still(scene, 20, "ready", Stance.FREE, true, 1, 0);
        still(scene, 40, "aegis", Stance.AEGIS, true, 1, 0);
        still(scene, 60, "leap", Stance.RETREAT, true, 1, 0);
        still(scene, 80, "step", Stance.STEP, true, 1, 0);
        still(scene, 100, "parried", Stance.FREE, true, 1, 30);
        blow(scene, 150, "bolt", ArcanistBlows.bolt(a));
        blow(scene, 200, "charged", ArcanistBlows.charged(a));
        blow(scene, 260, "repulsion", ArcanistBlows.repulsion(a));
        blow(scene, 310, "palm", ArcanistBlows.palm(a));
        return scene.at(350, () -> t.check("the doll is an arcanist", foe instanceof RenegadeArcanist, foe));
    }

    // How they fight.

    /** A deep tone and its name, a look of a second and a half, the sword out, and only then a blow. */
    private Scene meets() {
        return new Scene("rival-meets").at(-10, () -> {
            begin();
            t.pitch = 0;
        }).at(0, () -> {
            t.forgetSounds();
            foe = rival(RivalEntities.RUNE_KNIGHT.get(), 9, 0);
        }).during(1, 130, () -> {
            tough();
            Mood mood = t.server(p -> foe.mood());
            if (mood == Mood.STARING && since == 0) {
                since = now();
                before = t.server(p -> (float) foe.getZ());
            }
            // Minecraft looks for somebody to attack only now and then.
            if (since > 0 && !over && now() - since >= 6) {
                over = true;
                t.check("a deep tone when it sees the player", t.heard(SoundEvents.BELL_RESONATE), "");
                t.check("it looks at them first, where it is", mood == Mood.STARING
                        && Math.abs(t.server(p -> foe.getZ()) - before) < 0.2, mood);
            }
            if (since > 0 && seen == 0 && t.server(p -> Strikes.of(foe).busy())) {
                seen = (int) (now() - since);
            }
        }).shots(t, 14, 24, 32, 44, 60, 75, 90, 110, 128).at(130, () -> {
            t.check("it saw the player", over, "");
            t.check("no blow before 30 ticks", since > 0 && seen >= 30, seen);
            t.check("its sword is out", shown().drawn(), "");
            t.check("it has the health of its numbers", t.server(p -> foe.getMaxHealth()) == RivalConfig.knight().body().health(),
                    t.server(p -> foe.getMaxHealth()));
        });
    }

    /** Whoever stands still takes its blows, each after its warning; the damage is that of its numbers. */
    private Scene knightStrikes() {
        return new Scene("rival-knight-strikes").at(-10, this::begin).at(0, () -> {
            foe = rival(RivalEntities.RUNE_KNIGHT.get(), 6, 0);
        }).during(1, 260, () -> {
            // Over the shoulder of the player, whichever side it has gone round to.
            Vec3 way = shown().position().subtract(t.player().position());
            t.orbit(50 - (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 16, 6);
            tough();
            double apart = t.server(p -> foe.distanceTo(p));
            nearest = Math.min(nearest, apart);
            if (since == 0 && !hits.isEmpty()) {
                since = now();
            }
        }).shots(t, 48, 60, 72, 84, 96, 108, 120, 132, 150, 170, 190, 210).at(260, () -> {
            List<String> blows = hits.stream().filter(h -> h.by() == foe).map(h -> h.what() + " " + Math.round(h.amount())).toList();
            t.check("it strikes whoever stands still, several times", blows.size() >= 4, blows);
            t.check("with the damage of its numbers", hits.stream().filter(h -> h.by() == foe && h.what().startsWith("knight_slash"))
                    .allMatch(h -> Math.abs(h.amount() - RivalConfig.knight().slashes().damage()) < 0.1), blows);
            t.check("it does not walk into them", nearest > 0.9, nearest);
        });
    }

    /** A blow begun into the white guard is parried, and what follows can still be seen coming. */
    private Scene whiteGuard() {
        return new Scene("rival-white-guard").at(-10, () -> {
            begin();
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> {
            foe = rival(RivalEntities.RUNE_KNIGHT.get(), 2.4, 0);
            t.orbit(50, 16, 6); // Over the shoulder of the player: what matters is the front of the knight.
        }).at(40, () -> t.server(p -> {
            Strikes.of(foe).cut();
            foe.moveTo(t.x, t.y, t.z + 2.4, 180, 0);
            foe.setHealth(foe.getMaxHealth());
            take(foe, Stance.SHINING, 18);
            hits.clear();
            return null;
        })).at(44, () -> t.shot("growing")).at(49, () -> t.shot("white")).at(50, () -> t.tap(keys.keyAttack))
                .during(51, 90, () -> {
                    if (seen == 0 && t.server(p -> mind(foe).stance()) != Stance.SHINING) {
                        seen = 1;
                        t.shot("parries");
                    }
                    FoeMove move = FoeMove.of(shown());
                    if (move != null && move.id().equals(KnightBlows.REPLY) && lastBlow == null) {
                        lastBlow = move.id();
                    }
                }).shots(t, 60, 64, 68, 72).at(43, () -> lastBlow = null).at(90, () -> {
                    t.check("the blow does it no harm", hits.stream().noneMatch(h -> h.target() == foe), hits.size());
                    t.check("the combo of the player is cut", !CombatAttachments.data(t.player()).combo.active(), "");
                    t.check("and it answers with a blow that warns", lastBlow != null, lastBlow);
                });
    }

    private Scene arcanistCasts() {
        return new Scene("rival-arcanist-casts").at(-10, () -> {
            begin();
            t.pitch = 0;
        }).at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 10, 0)).during(1, 330, () -> {
            tough();
            FoeMove move = FoeMove.of(shown());
            if (move != null && move.power() == BlowPower.MAGIC && move.phase(shown(), 0) == StrikePhase.WINDUP) {
                int left = move.windup() - (int) move.elapsed(shown(), 0);
                if (left == 2 && seen < 6) {
                    seen++;
                    t.shot(move.id().replace("arcanist_", "") + seen);
                }
            }
            double apart = t.server(p -> foe.distanceTo(p));
            if (t.server(p -> foe.mood()) == Mood.FIGHTING) {
                nearest = Math.min(nearest, apart);
                furthest = Math.max(furthest, apart);
            }
        }).at(170, () -> t.film(new Vec3(t.x + 13, t.y + 4, t.z + 2), new Vec3(t.x, t.y + 1, t.z + 6))).at(331, () -> {
            List<String> bolts = hits.stream().filter(h -> h.by() == foe).map(h -> h.what() + " " + h.amount()).toList();
            t.check("its bolts reach whoever stands still", bolts.size() >= 3, bolts);
            t.check("with the damage of its numbers", hits.stream().filter(h -> h.by() == foe).allMatch(h ->
                    Math.abs(h.amount() - 7) < 0.1 || Math.abs(h.amount() - 10) < 0.1), bolts);
            t.check("it keeps its distance", nearest > 6.5 && furthest < 16, nearest + " to " + furthest);
        });
    }

    /** Beyond the 12 blocks at which others give up a blow it is still where it likes to be, and its spells are finished. */
    private Scene arcanistFar() {
        List<Integer> begun = new ArrayList<>();
        return new Scene("rival-arcanist-far").at(-10, () -> {
            begin();
            begun.clear();
            t.pitch = 0;
        }).at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 13, 0)).during(1, 330, () -> {
            tough();
            if (t.server(p -> foe.mood()) != Mood.FIGHTING) {
                return;
            }
            nearest = Math.min(nearest, t.server(p -> foe.distanceTo(p)));
            boolean busy = t.server(p -> Strikes.of(foe).busy());
            if (busy && !over) {
                begun.add(clockIn());
                if (begun.size() < 4) {
                    t.shot("spell" + begun.size());
                }
            }
            over = busy;
        }).at(331, () -> {
            long landed = hits.stream().filter(h -> h.by() == foe).count();
            t.check("it stays further than 12 blocks", nearest > 12, nearest);
            t.check("and every spell it begins reaches whoever stands still", landed >= 3 && begun.size() - landed <= 1,
                    begun.size() + " begun, " + landed + " landed");
        });
    }

    /** The player's Aegis sends its bolt back, and it hurts. */
    private Scene ownBolt() {
        return new Scene("rival-own-bolt").at(-10, () -> {
            begin();
            t.holdLook = false;
            wins = 0;
        }).at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 9, 0)).during(1, 300, () -> {
            tough();
            lookAt(shown());
            FoeMove move = FoeMove.of(shown());
            if (move != null && move.id().startsWith("arcanist_") && move.elapsed(shown(), 0) == move.windup() - 1) {
                t.tap(SorceryKeys.AEGIS);
                seen++;
            }
            int hurt = (int) hits.stream().filter(h -> h.target() == foe).count();
            if (hurt > wins) {
                wins = hurt;
                t.shot("returned" + hurt);
            }
        }).at(301, () -> {
            long through = hits.stream().filter(h -> h.target() instanceof ServerPlayer).count();
            t.check("its own bolts come back and hurt it", wins >= 2, wins + " of the " + seen + " times that the Aegis was asked for; "
                    + through + " bolts got through while it could not be raised");
        });
    }

    /** Its shield takes the sphere apart; its spells go by other monsters. */
    private Scene undoes() {
        Mob[] other = new Mob[1];
        return new Scene("rival-aegis").at(-10, this::begin).at(0, () -> {
            foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 8, 0);
            other[0] = t.spawn(EntityType.HUSK, 5, 0, false);
        }).at(8, () -> t.orbit(60, 14, 8)).at(45, () -> t.server(p -> {
            Strikes.of(foe).cut();
            foe.moveTo(t.x, t.y, t.z + 8, 180, 0);
            before = other[0].getHealth();
            SpellEffects.fireBolt(foe, new Vec(0, -0.05, -1), 7, dev.doomforge.config.ServerConfig.sorcery());
            return null;
        })).at(52, () -> {
            t.check("its bolt goes by another monster", t.health(other[0]) == before, t.health(other[0]));
            t.server(p -> {
                p.serverLevel().getEntitiesOfClass(ArcaneBolt.class, p.getBoundingBox().inflate(40)).forEach(Entity::discard);
                p.setHealth(20);
                other[0].discard();
                Strikes.of(foe).cut();
                foe.moveTo(t.x, t.y, t.z + 6, 180, 0);
                foe.setHealth(foe.getMaxHealth());
                take(foe, Stance.AEGIS, 60);
                hits.clear();
                SpellEffects.launchConvergence(p, new Vec(0, 0, 1), 200, false,
                        dev.doomforge.sorcery.core.ConvergenceTuning.defaults());
                return null;
            });
        }).shots(t, 54, 56, 58, 62, 68).during(53, 80, () -> t.server(p -> {
            if (mind(foe).stance() != Stance.AEGIS) {
                take(foe, Stance.AEGIS, 40);
            }
            Strikes.of(foe).cut();
            foe.moveTo(t.x, t.y, t.z + 6, 180, 0);
            return null;
        })).at(81, () -> {
            int spheres = t.server(p -> p.serverLevel().getEntities((Entity) null, new AABB(p.blockPosition()).inflate(60),
                    e -> e.getType() == dev.doomforge.sorcery.SorceryEntities.CONVERGENCE_SPHERE.get()).size());
            t.check("the sphere is undone against its shield", spheres == 0
                    && hits.stream().noneMatch(h -> h.target() == foe), spheres + " " + hits.size());
            t.check("and does not come back", hits.isEmpty(), hits);
        });
    }

    /** Whoever strikes it from this near has its glyphs and sparks right in front of their own eyes. */
    private Scene aegisNear(double away) {
        AegisSpecks specks = new AegisSpecks(t);
        Scene s = new Scene("rival-aegis-near-" + Math.round(away * 10)).at(-10, () -> {
            begin();
            specks.forget();
        }).at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), away, 0)).during(2, 122, () -> {
            t.server(p -> {
                p.setHealth(20);
                p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                Strikes.of(foe).cut();
                foe.moveTo(t.x, t.y, t.z + away, 180, 0);
                take(foe, Stance.AEGIS, 20);
                return null;
            });
            specks.measure();
        });
        for (int blow = 30; blow <= 110; blow += 20) {
            s.at(blow, () -> t.server(p -> foe.hurt(p.damageSources().playerAttack(p), 4)));
        }
        return s.shots(t, 20, 32, 35, 40, 52, 60, 72, 80, 92, 100, 112, 120).at(124, () -> {
            t.check("its shield stops every blow", hits.stream().noneMatch(h -> h.target() == foe), hits);
            specks.checkClear();
        });
    }

    /** Eating within reach is an invitation. */
    private Scene punishes() {
        return new Scene("rival-punishes").at(-10, () -> {
            begin();
            lastBlow = null;
            t.give(0, new ItemStack(Items.GOLDEN_CARROT, 5));
        }).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 5, 0)).during(1, 160, () -> {
            tough();
            t.server(p -> {
                p.getFoodData().setFoodLevel(10);
                return null;
            });
            if (clockIn() > 34) {
                t.press(keys.keyUse);
            }
            FoeMove move = FoeMove.of(shown());
            if (move != null && move.id().equals(KnightBlows.JAB) && lastBlow == null) {
                lastBlow = move.id();
                t.release(keys.keyUse);
                t.check("it jabs at whoever eats", true, clockIn());
                t.endScene();
            }
        }).at(161, () -> t.check("it jabs at whoever eats", lastBlow != null, lastBlow));
    }

    private int clockIn() {
        return foe == null ? 0 : t.server(p -> foe.tickCount);
    }

    // Against tricks.

    private Scene farness() {
        return new Scene("rival-farness").at(-10, () -> {
            begin();
            t.pitch = 0;
        }).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 6, 0)).at(42, () -> {
            t.press(SorceryKeys.FARNESS);
            t.server(p -> {
                foe.setHealth(50);
                return null;
            });
        }).until(56, "it ends the blow it had begun and steps out", 120, () -> t.server(p -> !Strikes.of(foe).busy()
                && foe.distanceTo(p) > FarnessField.radius() + 0.5)).during(56, 92, () -> {
            boolean up = t.server(p -> FarnessField.isUp(p));
            if (up) {
                seen++;
                double apart = t.server(p -> foe.distanceTo(p));
                nearest = Math.min(nearest, apart);
                furthest = Math.max(furthest, apart);
                t.server(p -> {
                    if (Strikes.of(foe).busy()) {
                        since++;
                    }
                    return null;
                });
            }
        }).at(70, () -> t.orbit(0, 30, 9)).shots(t, 60, 68, 76, 84, 92).at(93, () -> { // From behind: it may go round either way.
            t.check("Farness was up", seen > 20, seen);
            t.check("it walks around the edge", nearest > FarnessField.radius() + 0.2 && furthest < FarnessField.radius() + 6,
                    nearest + " to " + furthest);
            t.check("it neither strikes nor heals", since == 0 && t.health(foe) == 50, since + " " + t.health(foe));
            t.release(SorceryKeys.FARNESS);
        });
    }

    private static final List<String> FLOORS = List.of("path", "farmland", "slabs", "soul sand", "mud", "shallow water", "shore");

    private static BlockState floor(String name, int dx) {
        return switch (name) {
            case "path" -> Blocks.DIRT_PATH.defaultBlockState();
            case "farmland" -> Blocks.FARMLAND.defaultBlockState();
            case "slabs" -> Blocks.STONE_SLAB.defaultBlockState();
            case "soul sand" -> Blocks.SOUL_SAND.defaultBlockState();
            case "mud" -> Blocks.MUD.defaultBlockState();
            case "shallow water" -> Blocks.WATER.defaultBlockState();
            // Lanes of two blocks between ditches of one: there is always water at hand.
            default -> Math.floorMod(dx, 3) == 2 ? Blocks.WATER.defaultBlockState() : Blocks.STONE.defaultBlockState();
        };
    }

    /** Ground lower than a whole block, or beside water, is ground too: it makes room as anywhere else. */
    private Scene lowFloor() {
        Map<BlockPos, BlockState> old = new java.util.HashMap<>();
        Scene scene = new Scene("rival-low-floor").at(-10, () -> {
            begin();
            old.clear();
        });
        for (int i = 0; i < FLOORS.size(); i++) {
            String name = FLOORS.get(i);
            int at = i * 150; // It may take two seconds to notice them, and it stares and casts before it moves.
            scene.at(at, () -> {
                t.server(p -> {
                    BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
                    BlockPos.betweenClosed(feet.offset(-9, -1, -5), feet.offset(9, -1, 16)).forEach(b -> {
                        old.putIfAbsent(b.immutable(), p.serverLevel().getBlockState(b));
                        p.serverLevel().setBlock(b, floor(name, b.getX() - feet.getX()), 2);
                    });
                    p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                    p.setHealth(20);
                    return null;
                });
                foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 4, 0);
                furthest = 0;
            }).during(at + 1, at + 144, () -> {
                tough();
                // Once there is room enough it goes round, and may come back a little.
                furthest = Math.max(furthest, t.server(p -> foe.getZ() - t.z - 4));
            }).at(at + 128, () -> {
                // From the side, with both of them in it: it does not stay straight ahead.
                Vec3 it = shown().position();
                Vec3 middle = new Vec3((t.x + it.x) / 2, t.y, (t.z + it.z) / 2);
                t.film(middle.add(-6, 2.5, 0), middle.add(0, 1, 0));
            }).at(at + 130, () -> t.shot(name.replace(' ', '-'))).at(at + 145, () -> {
                t.check("it makes room on " + name, furthest > (name.equals("shallow water") ? 1.5 : 2.5), furthest);
                t.server(p -> {
                    p.serverLevel().getEntitiesOfClass(ArcaneBolt.class, p.getBoundingBox().inflate(40)).forEach(Entity::discard);
                    foe.discard();
                    return null;
                });
            });
        }
        return scene.at(FLOORS.size() * 150, () -> t.server(p -> {
            old.forEach((b, state) -> p.serverLevel().setBlock(b, state, 2));
            return null;
        }));
    }

    /** From the top of a tower nobody wins: it covers itself, leaves and heals. */
    private Scene unreachable() {
        return new Scene("rival-unreachable").at(-10, () -> {
            begin();
            t.server(p -> {
                for (int y = 0; y < 5; y++) {
                    p.serverLevel().setBlockAndUpdate(BlockPos.containing(t.x, t.y + y, t.z), Blocks.STONE.defaultBlockState());
                }
                // Something to hide behind.
                BlockPos.betweenClosed(BlockPos.containing(t.x - 3, t.y, t.z + 9), BlockPos.containing(t.x + 3, t.y + 4, t.z + 9))
                        .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
                return null;
            });
            place(0, 5, 0);
        }).at(0, () -> {
            foe = rival(RivalEntities.RUNE_KNIGHT.get(), 5, 0);
            t.pitch = 35;
        }).at(20, () -> t.server(p -> {
            foe.setTarget(p);
            foe.setHealth(40);
            return null;
        })).during(21, 420, () -> {
            Mood mood = t.server(p -> foe.mood());
            if (mood == Mood.HIDING && seen == 0) {
                seen = clockIn();
                before = t.health(foe);
            }
        }).shots(t, 60, 120, 160, 200, 260, 320, 400).at(421, () -> {
            t.check("after five seconds it gives up", seen > 100 && seen < 240, seen);
            t.check("and heals out of sight", t.health(foe) > before + 8, before + " to " + t.health(foe));
            t.server(p -> {
                BlockPos.betweenClosed(BlockPos.containing(t.x - 3, t.y, t.z), BlockPos.containing(t.x + 3, t.y + 5, t.z + 9))
                        .forEach(b -> p.serverLevel().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState()));
                return null;
            });
        });
    }

    /** One that waits does not follow anybody further than its leash. */
    private Scene leash() {
        return new Scene("rival-leash").at(-10, this::begin).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 3, 0))
                .at(3, () -> kill(foe)).at(9, this::comeBack).at(15, () -> t.mc.setScreen(null)).at(16, () -> {
                    place(0, 0, -4);
                    t.server(p -> {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
                        return null;
                    });
                }).during(30, 330, () -> {
                    if (t.server(p -> foe.mood()) == Mood.FIGHTING && !over) {
                        // A slow walk away, with it behind.
                        t.server(p -> {
                            foe.setHealth(60);
                            p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ() - 0.16, 0, 0);
                            return null;
                        });
                    }
                    double away = t.server(p -> foe.position().distanceTo(foe.home()));
                    furthest = Math.max(furthest, away);
                    if (t.server(p -> foe.mood()) == Mood.RETURNING) {
                        over = true;
                    }
                }).at(450, () -> {
                    double away = t.server(p -> foe.position().distanceTo(foe.home()));
                    t.check("it lets go at the end of its leash", over && furthest > 20 && furthest < 27, furthest);
                    t.check("goes back to its place", away < 2.5, away);
                    t.check("and is whole again", t.health(foe) == t.server(p -> foe.getMaxHealth()), t.health(foe));
                });
    }

    /** Pressed by somebody who follows it, it is the arcanist who leaves: it fights on, far beyond its leash, and does not heal. */
    private Scene backsAway(boolean waiting) {
        Vec3[] from = new Vec3[1];
        float[] life = new float[2];
        String[] broke = new String[1];
        float[] leans = new float[2];
        double beyond = waiting ? 34 : 50; // Of 24 and of 40.
        Scene scene = new Scene(waiting ? "rival-backs-away-waiting" : "rival-backs-away").at(-10, this::begin)
                .at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 4, 0));
        if (waiting) {
            scene.at(3, () -> kill(foe)).at(9, this::comeBack).at(15, () -> t.mc.setScreen(null)).at(16, () -> place(0, 0, -1));
        }
        return scene.at(20, () -> {
            t.check(waiting ? "it waits" : "it wanders", t.server(p -> foe.waiting()) == waiting, "");
            t.server(p -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
                foe.setTarget(p);
                foe.setHealth(40);
                return null;
            });
        }).until(21, "it fights", 200, () -> t.server(p -> foe.mood()) == Mood.FIGHTING).at(22, () -> {
            from[0] = t.server(p -> foe.position());
            life[0] = t.health(foe);
        }).during(23, 2400, () -> {
            if (over) {
                return;
            }
            press();
            if (t.mc.level.getEntity(foe.getId()) instanceof Rival seen) {
                Motion.Now how = seen.body.motion.at(1);
                if (how.backward() == 1) {
                    leans[0]++;
                    leans[1] = Math.max(leans[1], how.sprint());
                }
            }
            double before = furthest;
            furthest = Math.max(furthest, t.server(p -> foe.position()).subtract(from[0]).horizontalDistance());
            for (int blocks : new int[] {10, 30, (int) beyond - 2}) {
                if (before < blocks && furthest >= blocks) {
                    t.shot("after " + blocks);
                }
            }
            Mood mood = t.server(p -> foe.mood());
            if (mood != Mood.FIGHTING || t.health(foe) > life[0]) {
                broke[0] = String.format(Locale.ROOT, "%s with %.0f of life after %.1f blocks", mood, t.health(foe), furthest);
            }
            over = broke[0] != null || furthest > beyond;
            if (over) {
                t.check("it fights on wherever it backs off to, and does not heal", broke[0] == null,
                        broke[0] != null ? broke[0] : String.format(Locale.ROOT, "%.1f blocks", furthest));
                t.check("walking backwards it does not lean as if it ran", leans[0] > 20 && leans[1] < 0.25, // What is left of a run.
                        leans[1] + " in " + leans[0] + " ticks");
                t.endScene();
            }
        }).at(2401, () -> t.check("it was taken beyond its leash", over, furthest));
    }

    /** But whoever runs from a wandering one is let go, and finds it whole. */
    private Scene leavesIt() {
        Vec3[] from = new Vec3[1];
        return new Scene("rival-runs-from").at(-10, this::begin).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 3, 0))
                .at(10, () -> t.server(p -> {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
                    foe.setTarget(p);
                    return null;
                })).until(11, "it fights", 200, () -> t.server(p -> foe.mood()) == Mood.FIGHTING).at(12, () -> {
                    from[0] = t.server(p -> foe.position());
                }).during(13, 600, () -> {
                    if (over) {
                        nearest = Math.min(nearest, t.server(p -> foe.position()).subtract(from[0]).horizontalDistance());
                        return;
                    }
                    t.server(p -> {
                        foe.setHealth(60);
                        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ() - 0.16, 0, 0);
                        return null;
                    });
                    furthest = Math.max(furthest, t.server(p -> foe.position()).subtract(from[0]).horizontalDistance());
                    over = t.server(p -> foe.mood()) == Mood.RETURNING;
                }).at(601, () -> {
                    t.check("it lets go of whoever runs", over && furthest > 34 && furthest < 46, furthest);
                    t.check("goes back to where it began", nearest < 8, nearest);
                    t.check("and is whole again", t.health(foe) == t.server(p -> foe.getMaxHealth()), t.health(foe));
                });
    }

    /** One that waits is shot from afar by somebody who does not move: it goes for them, and that is not letting it go. */
    private Scene shotFromAfar() {
        float[] life = new float[1];
        String[] broke = new String[1];
        return new Scene("rival-shot-from-afar").at(-10, this::begin).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 3, 0))
                .at(3, () -> kill(foe)).at(9, this::comeBack).at(15, () -> t.mc.setScreen(null)).at(16, () -> place(0, 0, -29))
                // It may have seen them come back by its side; and whoever is there and then here has run.
                .at(30, this::waitsAgain).at(40, () -> {
                    t.server(p -> {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
                        var arrow = new net.minecraft.world.entity.projectile.Arrow(p.level(), p, new ItemStack(Items.ARROW), null);
                        foe.hurt(p.damageSources().arrow(arrow, p), 20);
                        return null;
                    });
                    life[0] = t.health(foe);
                    t.check("the arrow hurts it", life[0] < t.server(p -> foe.getMaxHealth()), life[0]);
                }).until(41, "it comes for them", 100, () -> t.server(p -> foe.mood()) == Mood.FIGHTING).during(42, 400, () -> {
                    tough();
                    double apart = t.server(p -> foe.position().subtract(p.position()).horizontalDistance());
                    if (nearest > 4 && apart <= 4) {
                        t.shot("there");
                    }
                    nearest = Math.min(nearest, apart);
                    Mood mood = t.server(p -> foe.mood());
                    if (broke[0] == null && (mood != Mood.FIGHTING || t.health(foe) > life[0])) {
                        broke[0] = String.format(Locale.ROOT, "%s with %.0f of life, %.1f blocks from them", mood, t.health(foe), nearest);
                    }
                }).at(401, () -> {
                    t.check("it reaches them", nearest < 4, nearest);
                    t.check("and neither leaves nor heals", broke[0] == null, broke[0]);
                });
    }

    /** As if it had just killed them again. */
    private void waitsAgain() {
        t.server(p -> {
            try {
                var waits = Rival.class.getDeclaredMethod("await", ServerPlayer.class);
                waits.setAccessible(true);
                waits.invoke(foe, p);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            foe.invulnerableTime = 0;
            return null;
        });
    }

    /** The first blow at one that waits is not undone, whichever tick it comes in: it is not yet in a fight by then. */
    private Scene firstBlow() {
        int[] undone = new int[1];
        Scene scene = new Scene("rival-first-blow").at(-10, this::begin)
                .at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 3, 0)).at(3, () -> kill(foe)).at(9, this::comeBack)
                .at(15, () -> t.mc.setScreen(null)).at(16, () -> place(0, 0, -25));
        for (int i = 0; i < 8; i++) {
            scene.at(30 + i * 13, this::waitsAgain).at(35 + i * 13, () -> t.server(p -> {
                var arrow = new net.minecraft.world.entity.projectile.Arrow(p.level(), p, new ItemStack(Items.ARROW), null);
                return foe.hurt(p.damageSources().arrow(arrow, p), 20);
            })).at(40 + i * 13, () -> undone[0] += t.health(foe) < t.server(p -> foe.getMaxHealth()) ? 0 : 1);
        }
        return scene.at(136, () -> t.check("the first blow counts", undone[0] == 0, undone[0] + " of 8 were undone"));
    }

    /** One that waits is taken far from its post, by backing off, and kills there: it waits by the new tombstone. */
    private Scene killsFarOff() {
        Vec3[] post = new Vec3[1];
        return new Scene("rival-kills-far-off").at(-10, this::begin)
                .at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 4, 0)).at(3, () -> kill(foe)).at(9, this::comeBack)
                .at(15, () -> t.mc.setScreen(null)).at(16, () -> place(0, 0, -1)).at(20, () -> t.server(p -> {
                    post[0] = foe.home();
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
                    foe.setTarget(p);
                    return null;
                })).until(21, "it fights", 200, () -> t.server(p -> foe.mood()) == Mood.FIGHTING)
                .until(22, "it backs off far from its post", 2400, () -> {
                    press();
                    return t.server(p -> foe.position()).subtract(post[0]).horizontalDistance() > 32;
                }).at(23, () -> {
                    t.server(p -> p.removeAllEffects());
                    kill(foe);
                }).at(27, () -> {
                    waits("far from its post");
                    double moved = t.server(p -> foe.home().distanceTo(post[0]));
                    double grave = t.server(p -> foe.position().distanceTo(p.position()));
                    t.check("it waits where it killed them now", moved > 26 && grave < 8, moved + " from its post, " + grave + " from them");
                    double marked = RivalRecord.marks(t.player()).getFirst().at().distanceTo(t.server(p -> foe.position()));
                    t.check("and the mark is there", marked < 1, marked);
                }).at(31, this::comeBack).at(37, () -> t.mc.setScreen(null)).at(41, () -> t.server(p -> {
                    p.teleportTo(p.serverLevel(), foe.getX() + 2, foe.getY(), foe.getZ() - 7, 0, 0);
                    return null;
                })).at(53, () -> t.shot("waits"));
    }

    /** Follows it, always from the same side and near enough for it to give ground, as whoever presses it does. */
    private void press() {
        t.server(p -> {
            Vec3 at = foe.position();
            double z = Math.max(p.getZ(), at.z - 3.2);
            p.teleportTo(p.serverLevel(), at.x, p.getY(), Math.min(z, p.getZ() + 0.28), 0, 0);
            p.setHealth(20);
            return null;
        });
    }

    // The revenge.

    private void kill(Rival by) {
        t.server(p -> {
            mortal(p);
            Strikes.harm(by, KnightBlows.chain(KnightTuning.defaults(), 1).blows().getFirst(), p);
            return null;
        });
    }

    /** One blow from death, without the three seconds that Minecraft gives to whoever has just come back. */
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

    private void comeBack() {
        t.player().respawn();
        t.mc.gui.getChat().clearMessages(true);
    }

    private static String named(Grave grave) {
        try {
            var foe = Grave.class.getDeclaredField("foe");
            foe.setAccessible(true);
            return foe.get(grave) instanceof net.minecraft.network.chat.Component name ? name.getString() : "nobody";
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private int marks() {
        return RivalRecord.marks(t.player()).size();
    }

    private void waits(String when) {
        t.check(when + ": it waits, whole and still there", t.server(p -> foe.waiting() && foe.isAlive()
                && foe.getHealth() == foe.getMaxHealth()), t.server(p -> foe.waiting() + " " + foe.getHealth()));
        t.check(when + ": one mark on the map of who died", marks() == 1, marks());
    }

    /** Twice in a row the same one, and then it is defeated. */
    private Scene revenge() {
        return new Scene("rival-revenge").at(-10, () -> {
            begin();
            wins = t.server(p -> RivalRecord.victories(p, EmberSource.KNIGHT));
            place(20, 0, 0);
            t.give(0, new ItemStack(Items.IRON_SWORD));
        }).at(0, () -> {
            foe = rival(RivalEntities.RUNE_KNIGHT.get(), 3, 20);
            first = t.server(p -> foe.getUUID());
        }).at(20, () -> t.server(p -> {
            foe.setHealth(30);
            return null;
        })).at(22, () -> kill(foe)).at(24, () -> {
            waits("first death");
            String named = t.server(p -> Graves.of(p).all().stream().map(RivalScenes::named).toList().toString());
            t.check("the tombstone names who waits", named.contains(foe.getDisplayName().getString()), named);
        }).at(28, this::comeBack).at(34, () -> t.mc.setScreen(null)).at(40, () -> {
            t.check("it stays when they are gone", t.server(p -> p.serverLevel().getEntity(first)) == foe, first);
            t.check("only a player can hurt it", !t.server(p -> foe.hurt(p.damageSources().lava(), 10))
                    && !t.server(p -> foe.hurt(p.damageSources().mobAttack(EntityType.IRON_GOLEM.create(p.serverLevel())), 10)), "");
            place(16, 0, -6); // To one side, or the tombstone hides it.
        }).at(44, () -> t.shot("waiting")).at(60, () -> t.shot("sees")).at(84, () -> t.shot("fights")).at(85, () -> {
            t.check("it fights again whoever comes near", t.server(p -> foe.mood()) == Mood.FIGHTING, t.server(p -> foe.mood()));
            kill(foe);
        }).at(88, () -> waits("second death")).at(92, this::comeBack).at(98, () -> t.mc.setScreen(null)).at(100, () -> {
            t.check("still the same one", t.server(p -> p.serverLevel().getEntity(first)) == foe, first);
            place(16, 0, -5);
        }).at(104, () -> t.server(p -> {
            foe.setHealth(1);
            Stagger.apply(foe, 40);
            foe.invulnerableTime = 0;
            hits.clear();
            foe.hurt(p.damageSources().playerAttack(p), 500);
            return null;
        })).shots(t, 110, 118).at(130, () -> {
            t.check("defeated", t.server(p -> !foe.isAlive()), "");
            t.check("the mark is gone", marks() == 0, marks());
            t.check("and the victory is written down", t.server(p -> RivalRecord.victories(p, EmberSource.KNIGHT)) == wins + 1,
                    t.server(p -> RivalRecord.victories(p, EmberSource.KNIGHT)));
            t.check("it leaves iron nuggets", t.server(p -> p.getInventory().countItem(Items.IRON_NUGGET)
                    + p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(foe.blockPosition()).inflate(12),
                    i -> i.getItem().is(Items.IRON_NUGGET)).size()) > 0, "");
        });
    }

    /** A fall in the middle of the fight is its work too. */
    private Scene fall() {
        return new Scene("rival-fall").at(-10, this::begin).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 4, 0))
                // It is only its work if the two were already fighting.
                .at(49, () -> t.server(p -> foe.hurt(p.damageSources().playerAttack(p), 0.1F))).at(50, () -> t.server(p -> {
                    mortal(p);
                    p.hurt(p.damageSources().fall(), 30);
                    return null;
                })).at(53, () -> waits("a fall")).at(56, this::comeBack).at(62, () -> t.mc.setScreen(null)).at(66, () -> {
                });
    }

    private Scene peaceful() {
        return new Scene("rival-peaceful").at(-10, this::begin).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 4, 0))
                .at(3, () -> kill(foe)).at(9, this::comeBack).at(15, () -> t.mc.setScreen(null)).at(18, () -> {
                    place(0, 0, -2);
                    t.server(p -> {
                        p.server.setDifficulty(Difficulty.PEACEFUL, true);
                        return null;
                    });
                }).at(70, () -> {
                    t.check("in Peaceful it is still there and does not attack", t.server(p -> foe.waiting() && foe.isAlive() && !foe.isRemoved()
                            && foe.mood() == Mood.IDLE), t.server(p -> foe.mood()));
                    t.server(p -> {
                        p.server.setDifficulty(Difficulty.NORMAL, true);
                        return null;
                    });
                });
    }

    /** What is written down when the world closes is what is read when it opens. */
    private Scene saved() {
        return new Scene("rival-saved").at(-10, this::begin).at(0, () -> foe = rival(RivalEntities.RENEGADE_ARCANIST.get(), 4, 0))
                .at(3, () -> kill(foe)).at(9, this::comeBack).at(15, () -> t.mc.setScreen(null)).at(20, () -> {
                    String got = t.server(p -> {
                        CompoundTag tag = new CompoundTag();
                        foe.save(tag);
                        Entity again = EntityType.loadEntityRecursive(tag, p.serverLevel(), e -> e);
                        boolean same = again instanceof Rival r && r.waiting() && r.home().distanceTo(foe.home()) < 0.01
                                && r.getHealth() == foe.getHealth() && r.requiresCustomPersistence();
                        tag.remove("Home");
                        tag.putString("Watches", "nonsense");
                        Entity torn = EntityType.loadEntityRecursive(tag, p.serverLevel(), e -> e);
                        return same + " " + (torn instanceof Rival r && !r.waiting());
                    });
                    t.check("it comes back from the disk as it was, and nonsense does no harm", got.equals("true true"), got);
                });
    }

    // Coming by themselves.

    private Scene comes() {
        List<Rival> came = new ArrayList<>();
        return new Scene("rival-comes").at(-10, () -> {
            begin();
            came.clear();
        }).at(0, () -> {
            String got = t.server(p -> {
                for (int i = 0; i < 6; i++) {
                    Rival one = RivalSpawner.bring(p);
                    if (one != null) {
                        came.add(one);
                    }
                }
                return came.size() + " " + (came.isEmpty() ? "" : Math.round(came.getFirst().distanceTo(p)));
            });
            t.check("one comes, and no other while it is near", came.size() == 1, got);
            t.check("neither beside the player nor out of the world they see", !came.isEmpty()
                    && t.server(p -> came.getFirst().distanceTo(p)) > 24 && t.server(p -> came.getFirst().distanceTo(p)) < 50, got);
            BlockPos at = BlockPos.containing(t.x, t.y, t.z + 40);
            boolean dark = t.server(p -> RivalSpawner.fits(p.serverLevel(), at));
            t.server(p -> p.serverLevel().setBlockAndUpdate(at.east(), Blocks.TORCH.defaultBlockState()));
            t.check("a place like that is good", dark, dark);
        }).at(10, () -> {
            BlockPos at = BlockPos.containing(t.x, t.y, t.z + 40);
            t.check("but not beside a torch", !t.server(p -> RivalSpawner.fits(p.serverLevel(), at)), "");
            t.server(p -> p.serverLevel().setBlockAndUpdate(at.east(), Blocks.AIR.defaultBlockState()));
        });
    }

    private static java.util.Collection<ServerPlayer> watching(Rival of) {
        try {
            var bar = Rival.class.getDeclaredField("bar");
            bar.setAccessible(true);
            return List.copyOf(((ServerBossEvent) bar.get(of)).getPlayers());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Its health and its posture on the screen, at the distance where it is hit; and those of another one, with its own colour. */
    private Scene bar() {
        Rival[] other = new Rival[1];
        return new Scene("rival-bar").at(-10, () -> {
            begin();
            t.pitch = 0;
        }).at(0, () -> foe = rival(RivalEntities.RUNE_KNIGHT.get(), 2.4, 0)).during(1, 170, () -> {
            tough();
            t.server(p -> {
                Strikes.of(foe).cut();
                foe.moveTo(t.x, t.y, t.z + 2.4, 180, 0);
                return null;
            });
        }).at(50, () -> t.shot("whole")).at(52, () -> t.server(p -> {
            foe.setHealth(foe.getMaxHealth() * 0.7f);
            foe.onParried(p);
            return null;
        })).at(56, () -> t.shot("parried")).at(70, () -> t.shot("parried-later")).at(72, () -> t.server(p -> {
            foe.setHealth(foe.getMaxHealth() * 0.35f);
            for (int i = 0; i < 6 && mind(foe).stance() != Stance.BROKEN; i++) {
                foe.onParried(p);
            }
            return null;
        })).at(76, () -> t.shot("broken")).at(80, () -> t.shot("broken2")).at(81, () -> t.orbit(150, 8, 5))
                .at(84, () -> t.shot("outside")).at(85, () -> {
                    t.view(net.minecraft.client.CameraType.FIRST_PERSON);
                    t.server(p -> {
                        other[0] = new RuneKnight(RivalEntities.RUNE_KNIGHT.get(), p.serverLevel()) {
                            @Override
                            protected net.minecraft.world.BossEvent.BossBarColor barColor() {
                                return net.minecraft.world.BossEvent.BossBarColor.PURPLE;
                            }

                            @Override
                            protected net.minecraft.world.BossEvent.BossBarOverlay barOverlay() {
                                return net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_6;
                            }
                        };
                        other[0].setCustomName(net.minecraft.network.chat.Component.literal("Another one"));
                        other[0].moveTo(t.x + 3, t.y, t.z + 6, 180, 0);
                        p.serverLevel().addFreshEntity(other[0]);
                        other[0].setTarget(p);
                        return null;
                    });
                }).at(130, () -> t.server(p -> {
                    other[0].setHealth(other[0].getMaxHealth() * 0.6f);
                    other[0].onParried(p);
                    return null;
                })).at(134, () -> t.shot("two")).at(136, () -> t.interfaceScale(3)).at(140, () -> t.shot("two-big"))
                .at(171, () -> t.check("whoever fights them has both bars",
                        t.server(p -> watching(foe).contains(p) && watching(other[0]).contains(p)), ""));
    }

    /** Two against one: whoever is not its target fights it too. */
    private Scene sharedBar() {
        FakePlayer[] other = new FakePlayer[1];
        return new Scene("rival-shared-bar").at(-10, this::begin).at(0, () -> {
            foe = rival(RivalEntities.RUNE_KNIGHT.get(), 5, 0);
            t.server(p -> {
                other[0] = new FakePlayer(p.serverLevel(), new com.mojang.authlib.GameProfile(
                        UUID.fromString("0d00f0a6-0000-4000-8000-000000000003"), "Second"));
                other[0].moveTo(t.x, t.y, t.z - 7, 0, 0);
                p.serverLevel().addNewPlayer(other[0]);
                return null;
            });
        }).during(1, 60, this::tough).at(10, () -> t.server(p -> {
            foe.setLastHurtByMob(p); // It answers the first one, and stays with them.
            return null;
        })).at(50, () -> {
            t.check("who only looks on has no bar", t.server(p -> watching(foe).size() == 1 && watching(foe).contains(p)),
                    t.server(p -> watching(foe)));
            t.server(p -> {
                other[0].moveTo(foe.getX(), foe.getY(), foe.getZ() + 2, 180, 0);
                foe.invulnerableTime = 0;
                foe.hurt(p.damageSources().playerAttack(other[0]), 1);
                return null;
            });
        }).at(52, () -> {
            t.check("it is still after the first one", t.server(p -> foe.getTarget() == p), t.server(p -> foe.getTarget()));
            t.check("who hits it has the bar all the same", t.server(p -> watching(foe).contains(other[0])),
                    t.server(p -> watching(foe)));
        })
                .at(60, () -> t.server(p -> {
                    other[0].discard();
                    return null;
                }));
    }

    private Scene items() {
        return new Scene("rival-items").at(-10, () -> {
            begin();
            t.give(0, new ItemStack(RivalEntities.RUNE_SWORD.get()));
            t.give(1, new ItemStack(BuiltInRegistries.ITEM.get(id("rune_knight_spawn_egg"))));
            t.give(2, new ItemStack(BuiltInRegistries.ITEM.get(id("renegade_arcanist_spawn_egg"))));
        }).at(5, () -> t.shot("hand")).at(6, () -> t.orbit(150, 10, 3)).at(12, () -> t.shot("held"))
                .at(13, () -> t.orbit(60, 10, 3)).at(15, () -> t.shot("held-side")).at(16, () -> {
                    List<String> names = new ArrayList<>();
                    for (int slot = 0; slot < 3; slot++) {
                        names.add(t.player().getInventory().getItem(slot).getHoverName().getString());
                    }
                    t.check("the sword and the eggs have their names", names.stream().noneMatch(n -> n.contains(".")
                            || n.equals("Air")), names);
                });
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("doomforge", path);
    }

    private Scene config() {
        return new Scene("rival-config").at(0, () -> {
            t.check("the config gives the numbers of the design: knight", RivalConfig.knight().equals(KnightTuning.defaults()),
                    RivalConfig.knight());
            t.check("arcanist", RivalConfig.arcanist().equals(ArcanistTuning.defaults()), RivalConfig.arcanist());
            t.check("both come and come back", RivalConfig.knightAppears() && RivalConfig.arcanistAppears()
                    && RivalConfig.knightReturns() && RivalConfig.arcanistReturns(), "");
        });
    }

    // A whole duel, with the keys and with nothing but what can be seen.

    private Scene duel(String name, boolean arcanist) {
        return new Scene(name).at(-10, () -> {
            begin();
            armoured();
            t.holdLook = false;
            guardUntil = 0;
            dashReady = 0;
            strikeUntil = 0;
            nextStrike = 0;
            clock = 0;
            parries = 0;
            presses = 0;
            reels = false;
            guards = 0;
            lowest = 20;
            lastBlow = null;
        }).at(0, () -> foe = rival(arcanist ? RivalEntities.RENEGADE_ARCANIST.get() : RivalEntities.RUNE_KNIGHT.get(), 9, 0))
                .during(1, 2400, () -> play(arcanist)).at(2401, () -> t.check("the duel ends", over, t.health(foe)));
    }

    private void play(boolean arcanist) {
        if (over) {
            return;
        }
        clock++;
        Rival it = shown();
        var me = t.player();
        lowest = Math.min(lowest, me.getHealth());
        if (!foe.isAlive() || me.isDeadOrDying()) {
            over = true;
            release();
            t.check("whoever reads it wins", !me.isDeadOrDying(), String.format(Locale.ROOT,
                    "%d ticks, lowest health %.1f, %d parries of %d presses, its guard seen for %d ticks, it has %.0f left; %s", clock, lowest,
                    parries, presses, guards, t.health(foe), summary()));
            if (me.isDeadOrDying()) {
                comeBack();
                t.mc.setScreen(null);
            }
            t.endScene();
            return;
        }
        if (clock % 40 == 0 && clock < 800) {
            t.shot("t" + clock);
        }
        double apart = lookAt(it);
        FoeMove move = FoeMove.of(it);
        boolean staggered = move != null && move.staggered();
        parries += staggered && !reels && guardUntil + 4 > clock ? 1 : 0;
        reels = staggered;
        boolean warns = move != null && move.phase(it, 0) == StrikePhase.WINDUP;
        int left = warns ? move.windup() - (int) move.elapsed(it, 0) : 99;
        boolean covered = it.stance().covers();
        guards += covered ? 1 : 0;
        for (var key : List.of(keys.keyUp, keys.keyDown, keys.keyLeft, keys.keyRight)) {
            t.release(key);
        }
        boolean close = apart < 6;

        if (warns && left <= 4 && move.power() == BlowPower.NORMAL && close && guardUntil <= clock) {
            guardUntil = clock + left + 3;
            presses++;
        } else if (warns && left <= 4 && move.power() != BlowPower.NORMAL && close && dashReady <= clock) {
            dash(move.id().equals(ArcanistBlows.REPULSION) ? keys.keyDown : keys.keyRight);
        } else if (arcanist && dashReady <= clock && boltNear()) {
            dash(keys.keyRight);
        }
        if (guardUntil > clock) {
            hold(keys.keyUse);
            t.release(keys.keyAttack);
            return;
        }
        t.release(keys.keyUse);

        if (strikeUntil > clock) {
            hold(keys.keyAttack); // The critical of a full streak.
        } else {
            t.release(keys.keyAttack);
            // Between two blows of a chain there is no room for one of its own.
            boolean open = staggered || it.stance() == Stance.BROKEN;
            boolean calm = move == null && !covered;
            if (apart < 3.2 && staggered && CombatAttachments.streak(me) >= 3) {
                strikeUntil = clock + 16;
            } else if (apart < 3.4 && (open && !covered || calm && nextStrike <= clock || arcanist && calm)) {
                t.tap(keys.keyAttack);
                nextStrike = clock + 24;
            }
        }
        if (arcanist) {
            // Never in a straight line, and always closer.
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

    /** @return how far away it is */
    private double lookAt(Entity it) {
        var me = t.player();
        Vec3 to = it.position().add(0, 1.2, 0).subtract(me.getEyePosition());
        me.setYRot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90);
        me.setXRot((float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
        return to.horizontalDistance();
    }

    private void dash(net.minecraft.client.KeyMapping towards) {
        t.press(towards);
        t.tap(MobilityKeys.DASH);
        dashReady = clock + 14;
    }

    /** Pressed once and kept down: pressing again and again closes the window of the parry. */
    private void hold(net.minecraft.client.KeyMapping key) {
        if (!key.isDown()) {
            t.press(key);
        }
    }

    private boolean boltNear() {
        var me = t.player();
        return !t.mc.level.getEntitiesOfClass(ArcaneBolt.class, me.getBoundingBox().inflate(6), b -> {
            Vec3 speed = b.getDeltaMovement();
            return speed.lengthSqr() > 0.01 && speed.normalize().dot(me.getEyePosition().subtract(b.position()).normalize()) > 0.85;
        }).isEmpty();
    }

    private void release() {
        for (var key : List.of(keys.keyUp, keys.keyDown, keys.keyLeft, keys.keyRight, keys.keyUse, keys.keyAttack)) {
            t.release(key);
        }
    }

    private String summary() {
        Map<String, Long> taken = new java.util.TreeMap<>();
        hits.stream().filter(h -> h.target() instanceof ServerPlayer).forEach(h -> taken.merge(h.what(), 1L, Long::sum));
        return "it landed " + taken + ", and took " + hits.stream().filter(h -> h.target() == foe).count();
    }
}
