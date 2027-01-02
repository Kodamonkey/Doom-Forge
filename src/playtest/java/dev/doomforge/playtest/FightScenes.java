package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.bestiary.BestiaryEntities;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.net.GuardPayload;
import dev.doomforge.combat.server.ServerGuard;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.stamina.Stamina;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What once went wrong where two parts of a fight meet: a blow and what follows it, both sides of a button, two players. */
final class FightScenes {
    private static final float FULL = 200;
    private static final float IRON = 6;

    private final Playtest t;
    private final Options keys;
    private Sparring a;
    private Sparring b;
    private Sparring c;
    private Mob foe;
    private Opponent other;
    private int count;
    private float least;
    private int late;
    private boolean seen;
    private final Set<LivingEntity> reached = new HashSet<>();

    FightScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return Scene.tagged("core", "c0", List.of(boltAfterHit(), guardAfterClick(), guardAfterClickInDash(), turnedBack("fight-parried-third", true),
                turnedBack("fight-blocked-third", false), wave("fight-wave-guarded", false), wave("fight-wave-parried", true),
                refusedCritical(), plungeInWeb(), sentinelTurns().tags("enemigos"), plungeThroughWraith(), plungeThrough(), waveAndWall(),
                messages(), boltInTheFace()));
    }

    // Helpers.

    /** Another player, who can be hurt like a real one. Nobody drives it: the scene gives it its ticks. */
    private static final class Opponent extends FakePlayer {
        Opponent(ServerLevel level) {
            super(level, new GameProfile(UUID.fromString("0d00f0a6-0000-4000-8000-000000000003"), "Opponent"));
            try {
                var field = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
                field.setAccessible(true);
                field.setInt(this, 0);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public boolean isInvulnerableTo(DamageSource source) {
            return false;
        }

        @Override
        public boolean canHarmPlayer(Player player) {
            return true;
        }
    }

    private void opponent(double ahead) {
        t.server(p -> {
            other = new Opponent(p.serverLevel());
            Playtest.teachUsual(other);
            other.moveTo(t.x, t.y, t.z + ahead, 180, 0);
            other.setYHeadRot(180);
            other.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
            p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(other)));
            p.serverLevel().addNewPlayer(other);
            return null;
        });
    }

    private void opponentTick() {
        t.server(p -> NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(other)));
    }

    private void opponentLeaves() {
        t.server(p -> {
            other.discard();
            p.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(other.getUUID())));
            return null;
        });
    }

    private Sparring dummy(double ahead, double left, double up) {
        return t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setNoGravity(up > 0);
            mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(FULL);
            mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
            mob.setHealth(FULL);
            mob.moveTo(t.x + left, t.y + up, t.z + ahead, 180, 0);
            mob.setYHeadRot(180);
            p.serverLevel().addFreshEntity(mob);
            return mob;
        });
    }

    private void arm(ItemLike weapon) {
        t.give(0, new ItemStack(weapon));
    }

    private void build(Block block, double left, int up, double ahead, double toLeft, int toUp, double toAhead) {
        t.server(p -> {
            BlockPos.betweenClosed(BlockPos.containing(t.x + left, t.y + up, t.z + ahead),
                    BlockPos.containing(t.x + toLeft, t.y + toUp, t.z + toAhead))
                    .forEach(q -> p.serverLevel().setBlockAndUpdate(q, block.defaultBlockState()));
            return null;
        });
    }

    private void lift(double height) {
        t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + height, t.z, 0, t.pitch);
            return null;
        });
    }

    private float lost(Mob mob) {
        return FULL - t.health(mob);
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.06F;
    }

    private CombatData mine() {
        return CombatAttachments.data(t.player());
    }

    private String playing() {
        return PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }

    private boolean diving() {
        return MobilityAttachments.state(t.player()).plunging();
    }

    // Scenes.

    /** The spell cuts the recovery of the hit, and what it threw is worth all it cost. */
    private Scene boltAfterHit() {
        return new Scene("fight-hit-bolt").at(-10, () -> {
            arm(Items.IRON_SWORD);
            a = dummy(2.2, 0, 0);
        }).at(0, () -> t.tap(keys.keyAttack)).at(5, () -> {
            t.check("the hit landed", near(lost(a), 0.75F * IRON), lost(a));
            t.tap(SorceryKeys.BOLT);
        }).shots(t, 4, 6, 7, 8, 9, 11).at(18, () ->
                t.check("the bolt right after it does all its damage too", lost(a) >= 0.75F * IRON + 5, lost(a)));
    }

    /** The last button pressed wins: the guard, over a click that was still waiting for its turn. */
    private Scene guardAfterClick() {
        return new Scene("fight-guard-after-click").at(-10, () -> {
            arm(Items.IRON_SWORD);
            a = dummy(2, 0, 0);
            a.answer = BlowResult.BLOCKED;
            seen = false;
        }).at(0, () -> t.tap(keys.keyAttack)).at(5, () -> t.check("the hit bounced", playing().equals(CombatClips.BOUNCE), playing()))
                .at(6, () -> t.tap(keys.keyAttack)).at(7, () -> t.check("the click is kept", mine().combo.buffered(), ""))
                .at(9, () -> t.press(keys.keyUse)).during(11, 30, () -> seen |= mine().combo.active() || !mine().guard.stance()
                        || t.server(p -> CombatAttachments.data(p).combo.active() || !CombatAttachments.data(p).guard.stance()))
                .shots(t, 8, 12, 16, 20).at(31, () -> {
                    t.check("the guard stays up on both sides", !seen, playing());
                    t.tap(keys.keyAttack);
                }).at(32, () -> t.check("a click after it still strikes", mine().combo.active(), playing()));
    }

    private Scene guardAfterClickInDash() {
        return new Scene("fight-guard-after-click-dash").at(-10, () -> {
            arm(Items.IRON_SWORD);
            seen = false;
        }).at(0, () -> t.tap(MobilityKeys.DASH)).at(1, () -> t.tap(keys.keyAttack))
                .at(2, () -> t.check("the click is kept", mine().combo.buffered(), "")).at(2, () -> t.press(keys.keyUse))
                .during(3, 24, () -> seen |= mine().combo.active() || t.server(p -> CombatAttachments.data(p).combo.active()))
                .at(25, () -> t.check("no hit comes out of the raised guard", !seen && mine().guard.stance()
                        && t.server(p -> CombatAttachments.data(p).guard.stance()), playing()));
    }

    /** Whoever stops the third hit has stopped the cut that it throws. */
    private Scene turnedBack(String name, boolean parry) {
        float[] view = {9, 0};
        return new Scene(name).at(-10, () -> {
            arm(GearItems.LAST_BLADE);
            t.orbit(70, 14, 5);
            opponent(2.2);
            seen = false;
        }).during(-9, 45, this::opponentTick).during(0, 26, () -> t.tap(keys.keyAttack)).during(1, 40, () -> t.server(p -> {
            CombatData his = CombatAttachments.data(p);
            long since = p.level().getGameTime() - his.combo.hitStart();
            boolean now = parry ? his.combo.hitIndex() == 2 && his.combo.active() && since >= his.combo.hit().impactTick() - 2
                    : his.combo.hitIndex() == 1 && since > his.combo.hit().impactTick();
            if (now && !seen) {
                seen = true;
                other.setHealth(20);
                ServerGuard.onButton(other, new GuardPayload(parry ? GuardPayload.Change.PRESS : GuardPayload.Change.HOLD, 0));
            }
            return null;
        })).during(1, 45, () -> {
            float now = t.player().getFieldOfViewModifier();
            view[0] = Math.min(view[0], now);
            view[1] = Math.max(view[1], now);
        }).shots(t, 16, 18, 19, 20, 21, 22, 23, 24, 26, 28).at(46, () -> {
            t.check("the view neither closes nor opens", view[0] > 0.9 && view[1] < 1.1, view[0] + " to " + view[1]);
            float hp = t.server(p -> other.getHealth());
            t.check("it was stopped, and with it the cut", seen && hp == 20, hp);
            if (parry) {
                boolean full = t.server(p -> CombatAttachments.data(other).streak.charged(CriticalTuning.defaults()));
                t.check("the streak of whoever parried is full", full, full);
            }
            opponentLeaves();
        });
    }

    /** Against the sky, so that all the green there is comes from it. The dust falls by chance: once proves nothing. */
    private Scene boltInTheFace() {
        int bolts = 8;
        float[] before = new float[1];
        Scene scene = new Scene("fight-bolt-face").at(-10, () -> {
            count = 0;
            late = 0;
            t.view(CameraType.FIRST_PERSON);
            t.pitch = -50;
        });
        for (int i = 0; i < bolts; i++) {
            int at = 24 * i;
            // It arrives on the 6th, and what it leaves is widest then and in the next one.
            scene.at(at, () -> before[0] = t.server(p -> {
                Vec3 look = p.getLookAngle();
                Vec3 from = p.getEyePosition().add(look.scale(6));
                Mob thrower = EntityType.HUSK.create(p.serverLevel());
                thrower.setNoAi(true);
                thrower.moveTo(t.x + 6, t.y, t.z, 0, 0);
                p.serverLevel().addFreshEntity(thrower);
                p.serverLevel().addFreshEntity(ArcaneBolt.create(p.serverLevel(), thrower, new Vec(from.x, from.y, from.z),
                        new Vec(-look.x, -look.y, -look.z), 2, 20));
                p.setHealth(20);
                return p.getHealth();
            })).during(at + 5, at + 8, () -> t.shot(String.format("t%02d", ++count)))
                    .at(at + 12, () -> late += t.server(p -> p.getHealth() < before[0]) ? 1 : 0);
        }
        return scene.at(24 * bolts, () -> {
            t.develop();
            List<Double> most = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                double green = green(String.format("t%02d", i));
                if ((i - 1) % 4 == 0) {
                    most.add(green);
                } else {
                    most.set(most.size() - 1, Math.max(most.getLast(), green));
                }
            }
            t.check("each one struck", late == bolts, late);
            t.check("whoever it strikes in the face still sees", most.stream().allMatch(m -> m > 0 && m < 0.08), most);
        });
    }

    /** How much of a picture is of the green of the arcane. */
    private double green(String name) {
        try {
            var image = javax.imageio.ImageIO.read(t.picture(name).toFile());
            int found = 0;
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    int c = image.getRGB(x, y);
                    if ((c >> 8 & 255) > (c >> 16 & 255) + 40 && (c >> 8 & 255) > (c & 255) + 15) {
                        found++;
                    }
                }
            }
            return (double) found / image.getWidth() / image.getHeight();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The wave of the Anvilbreaker arrives from afar: a guard stops it, a parry does not, and no hand is thrown back. */
    private Scene wave(String name, boolean parry) {
        return new Scene(name).at(-10, () -> {
            arm(GearItems.ANVILBREAKER);
            t.pitch = 80;
            t.orbit(110, 18, 10.5); // So far that whoever it goes for is in the picture too.
            opponent(4.2);
            least = 15;
            count = 0;
            seen = false;
        }).at(-2, () -> lift(8)).during(-9, 45, this::opponentTick).at(-1, () -> {
            if (!parry) {
                t.server(p -> {
                    ServerGuard.onButton(other, new GuardPayload(GuardPayload.Change.HOLD, 0));
                    return null;
                });
            }
        }).at(4, () -> t.tap(keys.keyAttack)).during(5, 40, () -> {
            seen |= playing().equals(CombatClips.BOUNCE) || playing().equals(CombatClips.REELING);
            t.server(p -> {
                least = Math.min(least, Stamina.state(other).amount());
                if (MobilityAttachments.state(p).recovering(p.level().getGameTime()) && ++count == 3 && parry) {
                    ServerGuard.onButton(other, new GuardPayload(GuardPayload.Change.PRESS, 0));
                }
                return null;
            });
        }).shots(t, 10, 12, 14, 16, 18, 20).at(42, () -> {
            t.check("it came down", count > 3, count);
            t.check("the hands of whoever sent it, far away, feel nothing", !seen, playing());
            float hp = t.server(p -> other.getHealth());
            if (parry) {
                boolean won = t.server(p -> CombatAttachments.data(other).streak.hits() > 0);
                t.check("it is not parried", !won, won);
            } else {
                t.check("a guard stops it", hp == 20 && least < 15, hp + ", stamina down to " + least);
            }
            opponentLeaves();
        });
    }

    /** The server knows of a lost streak before the client: what the client paid is given back at once. */
    private Scene refusedCritical() {
        return new Scene("fight-critical-refused").at(-10, () -> {
            arm(Items.IRON_SWORD);
            count = 0;
            seen = false;
        }).at(-1, () -> t.player().setData(CombatAttachments.STREAK, CriticalTuning.defaults().streakHits()))
                .at(0, () -> t.press(keys.keyAttack)).during(1, 30, () -> {
                    if (mine().combo.hitIndex() == ComboState.CRITICAL) {
                        seen = true;
                        t.release(keys.keyAttack);
                    }
                    count += t.staminaShown() < t.stamina() - 0.5F ? 1 : 0;
                }).at(31, () -> {
                    t.check("the client had started it", seen, "");
                    t.check("and what it paid is back at once", count <= 3, "short for " + count + " ticks, now " + t.staminaShown());
                });
    }

    /** Held by a cobweb, both sides give the plunge up together. */
    private Scene plungeInWeb() {
        return new Scene("fight-plunge-web").at(-10, () -> {
            arm(Items.IRON_SWORD);
            t.pitch = 80;
            count = 0;
            late = 0;
            build(Blocks.COBWEB, -1, 2, -1, 1, 4, 1);
        }).at(-2, () -> lift(9)).at(4, () -> t.tap(keys.keyAttack)).during(5, 30, () -> {
            boolean mine = diving();
            boolean its = t.server(p -> MobilityAttachments.state(p).plunging());
            count += mine ? 1 : 0;
            late += !mine && its && count > 0 ? 1 : 0;
        }).at(31, () -> {
            t.check("it dived", count > 2, count);
            t.check("the server stops when the client does", late <= 2, late + " ticks later");
        });
    }

    /** Alone against whoever stays at its back: it turns, slowly, and strikes. */
    private Scene sentinelTurns() {
        return new Scene("fight-sentinel-turns").at(-10, () -> {
            t.orbit(75, 14, 8);
            t.server(p -> {
                p.serverLevel().setDayTime(18000);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400, 4, false, false));
                return null;
            });
            seen = false;
            late = 0;
        }).at(0, () -> {
            foe = t.spawn(BestiaryEntities.SLAG_SENTINEL.get(), 2, 0, false);
            t.server(p -> {
                foe.moveTo(t.x, t.y, t.z + 2, 0, 0);
                foe.setNoAi(false);
                foe.setTarget(p);
                return null;
            });
        }).at(12, () -> t.check("it takes its time to turn", aside() > 90, aside())).during(1, 80, () -> t.server(p -> {
            if (!seen && Strikes.of(foe).busy()) {
                seen = true;
                late = p.server.getTickCount();
            }
            return null;
        })).shots(t, 2, 14, 26, 38, 46, 52, 58, 64).at(81, () -> t.check("but it turns, and strikes", seen, aside() + " degrees off"));
    }

    private double aside() {
        return t.server(p -> {
            double yaw = Mth.atan2(p.getZ() - foe.getZ(), p.getX() - foe.getX()) * Mth.RAD_TO_DEG - 90;
            return (double) Math.abs(Mth.wrapDegrees(yaw - foe.getYRot()));
        });
    }

    private Scene dive(String name, double height) {
        return new Scene(name).at(-10, () -> {
            arm(Items.IRON_SWORD);
            t.pitch = 80;
            count = 0;
        }).at(-2, () -> lift(height)).at(4, () -> t.tap(keys.keyAttack)).during(5, 25, () -> count += diving() ? 1 : 0);
    }

    private Scene plungeThroughWraith() {
        return dive("fight-plunge-wraith", 10).at(-9, () -> {
            t.orbit(70, 6, 7);
            foe = t.spawn(BestiaryEntities.LANTERN_WRAITH.get(), 0.2, 0, false);
            t.server(p -> {
                foe.setNoGravity(true);
                foe.moveTo(t.x, t.y + 3, t.z + 0.2, 180, 0);
                return null;
            });
        }).shots(t, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14).at(30, () -> {
            t.check("it fell to the ground", count > 2 && t.player().onGround(), count);
            float hp = t.health(foe);
            t.check("and struck the wraith it went through", hp < foe.getMaxHealth(), hp + " of " + foe.getMaxHealth());
        });
    }

    /** One crossed out of reach of the landing, one within it, and one standing: each is struck once. */
    private Scene plungeThrough() {
        return dive("fight-plunge-through", 10).at(-9, () -> {
            a = dummy(0.2, 0, 3.2);
            b = dummy(-0.3, 0.3, 1.2);
            c = dummy(1.4, 0, 0);
        }).at(30, () -> {
            t.check("one high up on the way is struck", lost(a) > 0, lost(a) + " " + a.asked);
            t.check("each of them once", a.asked.size() == 1 && b.asked.size() == 1 && c.asked.size() == 1,
                    a.asked + " " + b.asked + " " + c.asked);
            float wanted = IRON * (1.5F + 0.08F * 10);
            t.check("the one on the ground as always", near(lost(c), wanted), lost(c) + " of " + wanted);
            int streak = t.server(p -> CombatAttachments.data(p).streak.hits());
            t.check("and all of it is one blow", streak == 1, streak);
        });
    }

    /** A wall is cover from the shock on the ground; a step or an open floor is not. */
    private Scene waveAndWall() {
        return new Scene("fight-wave-wall").at(-10, () -> {
            t.film(new Vec3(t.x + 7, t.y + 6, t.z - 3), new Vec3(t.x, t.y, t.z + 3));
            build(Blocks.STONE_BRICKS, -3, 0, 4, -1, 2, 4);
            build(Blocks.STONE_BRICKS, 1, 0, 4, 3, 0, 4);
            a = dummy(5, -2, 0);
            b = dummy(5, 2, 0);
            c = dummy(1, -2.5, 0);
            reached.clear();
        }).at(0, () -> t.server(p -> {
            GroundWave.start(p.serverLevel(), null, new Vec3(t.x, t.y, t.z + 2), new WaveRing(6, 0.6), reached::add);
            return null;
        })).shots(t, 2, 5, 8, 10).at(20, () -> {
            List<Boolean> got = new ArrayList<>(t.server(p -> List.of(reached.contains(a), reached.contains(b), reached.contains(c))));
            t.check("whoever is behind a wall is safe, not behind a step nor in the open", got.equals(List.of(false, true, true)), got);
        });
    }

    /** The line of text over the hotbar with every bar that may be there. */
    private Scene messages() {
        return new Scene("fight-messages").at(-10, () -> arm(Items.IRON_SWORD)).at(0, () -> {
            drain(15, 60);
            say();
        }).shots(t, 2).at(4, () -> drain(6, 100)).at(5, this::say).shots(t, 7).at(9, () -> drain(6, 60)).at(10, this::say).shots(t, 12)
                .at(14, () -> t.server(p -> {
                    p.setData(CombatAttachments.STREAK, 2);
                    return null;
                })).at(15, this::say).shots(t, 17).at(19, () -> drain(6, 100)).at(20, () -> t.tap(SorceryKeys.ARCANE_EDGE))
                .at(30, this::say).shots(t, 32).at(33, () -> t.interfaceScale(3)).at(34, this::say).shots(t, 36);
    }

    private void say() {
        t.mc.gui.setOverlayMessage(Component.translatable("item.minecraft.iron_sword")
                .append(" · ").append(Component.translatable("block.minecraft.respawn_anchor")), false);
    }

    private void drain(float stamina, float essence) {
        t.server(p -> {
            var state = Stamina.state(p);
            state.spend(state.amount() - stamina, Stamina.tuning(p));
            Stamina.sync(p);
            SorceryAttachments.state(p).setEssence(essence);
            p.syncData(SorceryAttachments.STATE);
            return null;
        });
    }
}
