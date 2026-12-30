package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.server.ServerCombat;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.ConvergenceSphere;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.client.ClientSorcery;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.net.SorceryAction;
import dev.doomforge.sorcery.net.SorceryRequestPayload;
import dev.doomforge.sorcery.server.ServerSorcery;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What Farness and Convergence do to the world. How their hands move is in {@link SpellScenes}. */
final class NewSpellScenes {
    /** Enough to survive a sphere and tell how much it took. */
    private static final double TOUGH = 200;
    private static final int WALL_AHEAD = 13;

    private final Playtest t;
    private Mob a;
    private Mob b;
    private Mob c;
    private Mob behind;
    private Mob pet;
    private final List<Projectile> shots = new ArrayList<>();
    private Vec3 from;
    private float before;
    private double nearest;
    private FakePlayer other;

    NewSpellScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("core", "c0", List.of(farnessArrows("farness-arrows", false), farnessArrows("farness-arrows-orbit", true),
                farnessFireball(), farnessHusks(), farnessWolf(), farnessRunsOut(), farnessFall(), farnessExplosion(),
                farnessStuck(), farnessDeath(), farnessBlocksSword(), farnessBlocksSpells(), farnessOther(),
                farnessSeenLate(), farnessAgainstRepulsion(), farnessAndCrossbow(), farnessFromAbove(),
                farnessHidesNoCharge(), convergenceTap(), convergenceLine(), convergenceFull(),
                convergenceSide(), convergenceCharge(), convergenceCancelled(), convergenceBlocksSword(),
                convergenceBlocksSpells(), convergenceLeftHanded(), convergencePassesBy(), convergenceCarves(), convergenceOther(), convergenceHits(), convergenceAgainstAegis(), convergenceAgainstFarness(), convergenceBystander(), convergenceOtherAfterHit()));
    }

    private float hp() {
        return t.server(p -> p.getHealth());
    }

    private void shoot(Projectile shot, Vec3 offset, double speed) {
        t.server(p -> {
            Vec3 at = new Vec3(p.getX(), p.getY() + 1.2, p.getZ()).add(offset);
            shot.setPos(at);
            shot.setOwner(a);
            shot.shoot(-offset.x, -offset.y, -offset.z, (float) speed, 0);
            p.serverLevel().addFreshEntity(shot);
            shots.add(shot);
            return null;
        });
    }

    private Arrow arrow() {
        return new Arrow(EntityType.ARROW, t.server(ServerPlayer::serverLevel));
    }

    private Scene farnessArrows(String name, boolean orbit) {
        Scene s = new Scene(name).at(-10, () -> {
            shots.clear();
            a = t.spawn(EntityType.SKELETON, 14, 3, false);
            if (orbit) {
                t.orbit(70, 18, 5.5);
            }
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).at(5, () -> {
            shoot(arrow(), new Vec3(0.4, 0.3, 9), 1.6);
            shoot(arrow(), new Vec3(-0.3, 0.2, -8), 1.6);
            shoot(arrow(), new Vec3(0, 8, 0.01), 1.6);
            shoot(arrow(), new Vec3(9, 0.5, 5), 3);
        }).at(38, () -> {
            List<Double> gaps = t.server(p -> shots.stream().map(x -> x.isRemoved() ? -1 : FarnessField.gap(x, p)).toList());
            t.check("four arrows hang near, none touches", gaps.stream().allMatch(g -> g > 0.9 && g < 1.6), gaps);
            t.check("they do no harm", hp() == 20, hp());
            from = t.server(p -> shots.get(0).position());
            // Each client brakes them by itself: what it draws must be where the server has it.
            List<Double> apart = shots.stream().map(x -> {
                Entity mine = t.mc.level.getEntity(x.getId());
                return mine == null ? 99.0 : mine.position().distanceTo(t.server(p -> x.position()));
            }).toList();
            t.check("the client sees them in the same place", apart.stream().allMatch(d -> d < 0.35), apart);
        }).at(44, () -> {
            double moved = t.server(p -> shots.get(0).position().distanceTo(from));
            t.check("they hang still", moved < 0.05, moved);
            t.release(SorceryKeys.FARNESS);
        }).at(75, () -> {
            boolean down = t.server(p -> shots.stream().allMatch(x -> x.getY() < p.getY() + 0.3));
            t.check("they fall when it drops", down, "");
            t.check("and still do no harm", hp() == 20, hp());
        });
        return orbit ? s.shots(t, 1, 4, 7, 8, 9, 10, 12, 16, 24, 36, 47, 50, 54, 60, 74)
                : s.shots(t, 1, 2, 4, 6, 8, 10, 11, 12, 14, 18, 24, 36, 46, 50, 54, 62);
    }

    private Scene farnessFireball() {
        return new Scene("farness-fireball").at(-10, () -> {
            shots.clear();
            // It bursts beside the player, and the next scenes need this ground.
            rule(GameRules.RULE_MOBGRIEFING, false);
            a = t.spawn(EntityType.SKELETON, 14, 3, false);
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).at(4, () -> shoot(new LargeFireball(EntityType.FIREBALL,
                t.server(ServerPlayer::serverLevel)), new Vec3(0, 0.6, 9), 0.9)).at(5, () -> shoot(ArcaneBolt.create(
                t.server(ServerPlayer::serverLevel), a, Vec.ZERO, new Vec(1, 0, 0), 5, 100), new Vec3(6, 0.2, 6), 2)).shots(t, 8, 14, 20, 36).at(38, () -> {
                    double gap = t.server(p -> FarnessField.gap(shots.get(0), p));
                    t.check("a fireball hangs too", gap > 0.9 && gap < 1.8 && hp() == 20, gap);
                    double bolt = t.server(p -> FarnessField.gap(shots.get(1), p));
                    t.check("and a bolt", bolt > 0.9 && bolt < 1.8, bolt);
                    t.release(SorceryKeys.FARNESS);
                }).shots(t, 42, 46).at(70, () -> t.check("neither hangs after the drop",
                        t.server(p -> shots.stream().allMatch(x -> x.isRemoved() || FarnessField.gap(x, p) > 2)), hp()))
                        .at(71, () -> rule(GameRules.RULE_MOBGRIEFING, true));
    }

    private void rule(GameRules.Key<GameRules.BooleanValue> rule, boolean on) {
        t.server(p -> {
            p.serverLevel().getGameRules().getRule(rule).set(on, p.server);
            return null;
        });
    }

    private Scene farnessHusks() {
        return new Scene("farness-husks").at(-10, () -> {
            a = t.spawn(EntityType.HUSK, 6, 0.5, true);
            b = t.spawn(EntityType.HUSK, 3, 5, true);
            nearest = 99;
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).during(1, 60, () -> nearest = Math.min(nearest,
                t.server(p -> Math.min(FarnessField.gap(a, p), FarnessField.gap(b, p)))))
                .shots(t, 10, 20, 30, 40, 50).at(51, () -> t.orbit(60, 15, 5)).shots(t, 52, 54, 56, 58).at(60, () -> {
                    double last = t.server(p -> Math.max(FarnessField.gap(a, p), FarnessField.gap(b, p)));
                    t.check("husks come close", last < 3.2, last);
                    t.check("but never arrive in 3 seconds", nearest > 0.95, nearest);
                    t.check("nor hurt", hp() == 20, hp());
                    // Even right against the body, which only the holder's own steps can bring about.
                    t.server(p -> {
                        a.setPos(p.getX(), p.getY(), p.getZ() + 0.7);
                        return a.doHurtTarget(p);
                    });
                    t.check("a blow at arm's length does no harm", hp() == 20, hp());
                    t.release(SorceryKeys.FARNESS);
                    t.view(CameraType.FIRST_PERSON);
                }).shots(t, 61, 63).at(110, () -> t.check("without it they do hurt", hp() < 20, hp()));
    }

    private Scene farnessWolf() {
        return new Scene("farness-wolf").at(-10, () -> {
            pet = wolf(4, 0, true);
            a = t.spawn(EntityType.PIG, 0, 4, true);
            nearest = 99;
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).during(1, 40, () -> t.server(p -> {
            pet.getNavigation().moveTo(p, 1.3);
            a.getNavigation().moveTo(p, 1.3);
            nearest = Math.min(nearest, FarnessField.gap(pet, p));
            return null;
        })).shots(t, 8, 16, 30).at(41, () -> {
            // It stops by itself, not always as near; whoever the field holds stays beyond 1.3.
            t.check("the own wolf walks through", nearest < 1.1, nearest);
            double pig = t.server(p -> FarnessField.gap(a, p));
            t.check("a pig does not", pig > 0.95, pig);
            t.release(SorceryKeys.FARNESS);
        });
    }

    private Wolf wolf(double ahead, double left, boolean ai) {
        Wolf wolf = t.spawn(EntityType.WOLF, ahead, left, ai);
        t.server(p -> {
            wolf.tame(p);
            return null;
        });
        return wolf;
    }

    private Scene farnessRunsOut() {
        return new Scene("farness-runs-out").at(0, () -> t.press(SorceryKeys.FARNESS)).at(2, () -> before = t.essence())
                .shots(t, 3).at(22, () -> {
                    float drunk = before - t.essence();
                    t.check("drinks 12 a second", Math.abs(drunk - 12) < 0.7, drunk);
                    float seen = Math.abs(SorceryAttachments.state(t.player()).essence() - t.essence());
                    t.check("the bar keeps up", seen < 1.5, seen);
                    t.server(p -> {
                        SorceryAttachments.state(p).setEssence(9);
                        p.syncData(SorceryAttachments.STATE);
                        return null;
                    });
                }).shots(t, 30).at(42, () -> {
                    t.check("drops by itself with the key still down", t.server(p -> !FarnessField.isUp(p)),
                            t.essence());
                    t.check("the client knows", !FarnessField.isUp(t.player()) && !ClientSorcery.holdingSpell(), "");
                    int wait = t.server(p -> SorceryAttachments.state(p).cooldown(Spell.FARNESS));
                    t.check("and has to wait", wait > 0, wait);
                }).shots(t, 42).at(50, () -> t.release(SorceryKeys.FARNESS));
    }

    private Scene farnessFall() {
        return new Scene("farness-fall").at(0, () -> t.press(SorceryKeys.FARNESS)).at(4, () -> t.server(p -> {
            p.teleportTo(t.x, t.y + 9, t.z);
            return null;
        })).at(34, () -> {
            t.check("a fall still hurts", hp() < 20, hp());
            t.check("and Farness stays up", t.server(p -> FarnessField.isUp(p)), "");
            t.release(SorceryKeys.FARNESS);
        });
    }

    private void explode() {
        t.server(p -> p.serverLevel().explode(a, t.x, t.y + 0.5, t.z + 2.6, 3, Level.ExplosionInteraction.NONE));
    }

    private Scene farnessExplosion() {
        return new Scene("farness-explosion").at(-10, () -> a = t.spawn(EntityType.CREEPER, 14, 4, false))
                .at(0, () -> t.press(SorceryKeys.FARNESS)).at(6, () -> {
                    from = t.player().position();
                    explode();
                }).shots(t, 7, 9, 11, 13).at(16, () -> {
                    t.check("an explosion outside does no harm", hp() == 20, hp());
                    double moved = t.player().position().distanceTo(from);
                    t.check("nor pushes", moved < 0.05, moved);
                    t.release(SorceryKeys.FARNESS);
                }).at(24, this::explode).at(28, () -> t.check("without it, it does", hp() < 20, hp()));
    }

    /** An arrow that ends up in a block while it is held belongs to the block, also after the player has left. */
    private Scene farnessStuck() {
        return new Scene("farness-stuck").at(-10, () -> {
            shots.clear();
            a = t.spawn(EntityType.SKELETON, 14, 3, false);
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).at(4, () -> shoot(arrow(), new Vec3(0, 0.4, 8), 1.6)).at(24, () -> {
            from = t.server(p -> shots.get(0).position());
            t.server(p -> p.serverLevel().setBlockAndUpdate(BlockPos.containing(from), Blocks.STONE.defaultBlockState()));
        }).at(30, () -> {
            t.check("a stuck arrow is no longer held", t.server(p -> !FarnessField.isHeld(shots.get(0))), "");
            t.release(SorceryKeys.FARNESS);
        }).at(34, () -> t.server(p -> {
            p.teleportTo(t.x + 9, t.y, t.z);
            return p.serverLevel().setBlockAndUpdate(BlockPos.containing(from), Blocks.AIR.defaultBlockState());
        })).at(60, () -> {
            double flown = t.server(p -> shots.get(0).position().subtract(from).horizontalDistance());
            t.check("and falls there when the block goes", flown < 1, flown);
        });
    }

    private Scene farnessDeath() {
        return new Scene("farness-death").at(-10, () -> rule(GameRules.RULE_DO_IMMEDIATE_RESPAWN, true)).at(0, () -> t.press(SorceryKeys.FARNESS)).at(5, () -> {
            t.check("up", t.server(FarnessField::isUp), "");
            t.server(p -> p.setGameMode(GameType.SPECTATOR));
        }).at(10, () -> {
            t.check("a spectator loses it", t.server(p -> !FarnessField.isUp(p)) && !ClientSorcery.holdingSpell(), "");
            t.release(SorceryKeys.FARNESS);
            t.server(p -> p.setGameMode(GameType.SURVIVAL));
        }).at(40, () -> t.press(SorceryKeys.FARNESS)).at(45, () -> {
            t.check("up again", t.server(FarnessField::isUp), "");
            t.server(p -> {
                p.kill();
                return null;
            });
        }).at(70, () -> {
            t.check("death takes it down", t.server(p -> p.isAlive() && !FarnessField.isUp(p))
                    && !FarnessField.isUp(t.player()), "");
            t.check("and nobody holds the key's spell", !ClientSorcery.holdingSpell(), "");
            rule(GameRules.RULE_DO_IMMEDIATE_RESPAWN, false);
            t.release(SorceryKeys.FARNESS);
        });
    }

    private Scene farnessBlocksSpells() {
        return new Scene("farness-blocks-spells").at(-10, () -> a = t.spawn(EntityType.HUSK, 2, 0, false))
                .at(0, () -> t.press(SorceryKeys.FARNESS)).at(6, () -> t.tap(SorceryKeys.REPULSION)).at(12, () -> {
                    t.check("no spell from inside", t.health(a) == 20 && t.essence() > 80, t.essence());
                    t.check("and it stays up", t.server(FarnessField::isUp), "");
                    t.release(SorceryKeys.FARNESS);
                }).at(13, () -> t.tap(SorceryKeys.REPULSION)).at(24,
                        () -> t.check("the others are back as soon as it drops", t.health(a) < 20, t.health(a)));
    }

    private Scene farnessBlocksSword() {
        return new Scene("farness-blocks-sword").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            a = t.spawn(EntityType.HUSK, 1.9, 0, false);
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).at(6, () -> t.tap(t.mc.options.keyAttack)).shots(t, 8).at(14, () -> {
            t.check("no blows from inside", t.health(a) == 20, t.health(a));
            t.release(SorceryKeys.FARNESS);
        }).at(20, () -> t.tap(t.mc.options.keyAttack)).at(28,
                () -> t.check("the sword is back when it drops", t.health(a) < 20, t.health(a)));
    }

    /** Another player: what everybody else sees, and what a hostile player runs into. */
    private void bringOther(double left, double ahead, float yaw) {
        bringOther(left, ahead, yaw, () -> {
        });
    }

    /** @param beforeSeen what it does while nobody sees it yet */
    private void bringOther(double left, double ahead, float yaw, Runnable beforeSeen) {
        t.server(p -> {
            other = new FakePlayer(p.serverLevel(), new GameProfile(UUID.fromString("0d00f0a6-0000-4000-8000-000000000001"),
                    "Other"));
            Playtest.teachUsual(other);
            other.moveTo(t.x + left, t.y, t.z + ahead, yaw, 0);
            other.setYHeadRot(yaw);
            beforeSeen.run();
            p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(other)));
            p.serverLevel().addNewPlayer(other);
            return null;
        });
    }

    /** Nobody ticks a fake player. */
    private void tickOther() {
        t.server(p -> NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(other)));
    }

    private void askOther(SorceryAction action, Spell spell, int ticks) {
        t.server(p -> {
            request(action, spell, ticks);
            return null;
        });
    }

    /** On the server thread. */
    private void request(SorceryAction action, Spell spell, int ticks) {
        Vec3 look = other.getLookAngle();
        ServerSorcery.onRequest(other, new SorceryRequestPayload(action, spell, ticks, (float) look.x, (float) look.y,
                (float) look.z));
    }

    private void sendOtherAway() {
        t.server(p -> {
            p.serverLevel().removePlayerImmediately(other, Entity.RemovalReason.DISCARDED);
            p.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(other.getUUID())));
            return null;
        });
    }

    private Scene farnessOther() {
        return new Scene("farness-other").at(-10, () -> bringOther(0, 6, 180)).during(-6, 60, this::tickOther)
                .at(0, () -> askOther(SorceryAction.START_CHARGE, Spell.FARNESS, 0)).at(3, () -> {
                    t.check("everybody sees who holds it", t.mc.level.players().stream().anyMatch(FarnessField::isUp), "");
                    t.press(t.mc.options.keyUp);
                }).shots(t, 1, 3, 5, 8, 14, 20, 30, 44).at(50, () -> {
                    double gap = t.server(p -> FarnessField.gap(p, other));
                    t.check("a hostile player walks and does not arrive", gap > 0.95 && gap < 2.6, gap);
                    t.press(t.mc.options.keyLeft);
                    from = t.player().position();
                }).at(58, () -> {
                    double moved = t.player().position().distanceTo(from);
                    t.check("but walks aside freely", moved > 0.8, moved);
                    askOther(SorceryAction.CANCEL_CHARGE, Spell.FARNESS, 0);
                    t.release(t.mc.options.keyLeft);
                    t.release(t.mc.options.keyUp);
                }).at(61, this::sendOtherAway);
    }

    private Scene farnessSeenLate() {
        return new Scene("farness-seen-late").at(-6, () -> bringOther(0, 4, 180,
                () -> request(SorceryAction.START_CHARGE, Spell.FARNESS, 0))).during(-5, 30, this::tickOther)
                .shots(t, 1, 5, 12).at(12, () -> {
                    t.check("whoever arrives later sees it too",
                            t.mc.level.players().stream().anyMatch(FarnessField::isUp), "");
                    askOther(SorceryAction.CANCEL_CHARGE, Spell.FARNESS, 0);
                }).shots(t, 14, 16, 20).at(31, this::sendOtherAway);
    }

    private Scene farnessAgainstRepulsion() {
        return new Scene("farness-against-repulsion").at(-10, () -> bringOther(0, 3, 180)).during(-6, 20, this::tickOther)
                .at(0, () -> t.press(SorceryKeys.FARNESS)).at(6, () -> {
                    from = t.player().position();
                    askOther(SorceryAction.CAST, Spell.REPULSION, 0);
                }).shots(t, 5, 7, 9, 12).at(16, () -> {
                    double moved = t.player().position().distanceTo(from);
                    t.check("Repulsion does not push whoever holds it", moved < 0.1 && hp() == 20, moved);
                    t.check("and it stays up", t.server(FarnessField::isUp), "");
                    t.release(SorceryKeys.FARNESS);
                }).at(21, this::sendOtherAway);
    }

    private ItemStack loadedCrossbow() {
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
        return crossbow;
    }

    private Scene farnessAndCrossbow() {
        return new Scene("farness-and-crossbow").at(-10, () -> t.give(0, loadedCrossbow()))
                .at(0, () -> t.press(SorceryKeys.FARNESS)).at(5, () -> t.check("up", t.server(FarnessField::isUp), ""))
                .at(6, () -> t.tap(t.mc.options.keyUse)).at(12, () -> {
                    t.check("shooting takes it down", t.server(p -> !FarnessField.isUp(p)), "");
                    t.check("the client knows", !ClientSorcery.holdingSpell(), "");
                    t.release(SorceryKeys.FARNESS);
                });
    }

    /** Whoever comes along the ground below is slowed little by little, too. */
    private Scene farnessFromAbove() {
        return new Scene("farness-from-above").at(-10, () -> {
            step(Blocks.STONE_BRICKS);
            t.server(p -> {
                p.teleportTo(t.x, t.y + 3, t.z);
                return null;
            });
            a = t.spawn(EntityType.HUSK, 7, 0, true);
            nearest = 99;
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).during(1, 70, () -> nearest = Math.min(nearest, t.server(p -> {
            a.getNavigation().moveTo(p.getX(), t.y, p.getZ() + 1, 1);
            return a.position().subtract(p.position()).horizontalDistance();
        }))).shots(t, 20, 40, 60).at(71, () -> {
            t.check("it comes in below", nearest < 2.6, nearest);
            t.release(SorceryKeys.FARNESS);
            step(Blocks.AIR);
        });
    }

    private void step(Block block) {
        t.server(p -> {
            BlockPos foot = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(foot, foot.above(2))
                    .forEach(pos -> p.serverLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
            return null;
        });
    }

    /** An attack and the charge that cuts it reach the server together: the others see the charge. */
    private Scene convergenceOtherAfterHit() {
        return new Scene("convergence-other-after-hit").at(-10, () -> bringOther(0, 4, 180,
                () -> other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD))))
                .during(-6, -1, this::tickOther).at(0, () -> t.server(p -> {
                    ServerCombat.onPress(other, new ComboPressPayload(1, true));
                    request(SorceryAction.START_CHARGE, Spell.CONVERGENCE, 0);
                    return NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(other));
                })).during(1, 20, this::tickOther).shots(t, 2, 6, 12).at(6, () -> {
                    String seen = PlayerAnimations.gesture(other.getId()).map(PlayerAnimations.Playing::id).orElse("nothing");
                    t.check("everybody sees the charge", seen.equals(SpellClips.charge(Spell.CONVERGENCE)), seen);
                }).at(18, () -> askOther(SorceryAction.CANCEL_CHARGE, Spell.CONVERGENCE, 0)).at(21, this::sendOtherAway);
    }

    /** A client that does not follow the rules gets no charge from behind the barrier. */
    private Scene farnessHidesNoCharge() {
        return new Scene("farness-hides-no-charge").at(-10, () -> bringOther(0, 6, 90)).during(-6, 30, this::tickOther)
                .at(0, () -> askOther(SorceryAction.START_CHARGE, Spell.FARNESS, 0))
                .at(2, () -> askOther(SorceryAction.START_CHARGE, Spell.BOLT, 0)).at(24, () -> {
                    askOther(SorceryAction.CANCEL_CHARGE, Spell.FARNESS, 0);
                    before = t.server(p -> SorceryAttachments.state(other).essence());
                    askOther(SorceryAction.CAST, Spell.BOLT, 20);
                    float paid = before - t.server(p -> SorceryAttachments.state(other).essence());
                    t.check("the bolt leaves without a charge", paid > 0 && paid < 25, paid);
                }).at(31, this::sendOtherAway);
    }

    /** Held against a player who steps into it, the sphere does not strike the others inside again and again. */
    private Scene convergenceBystander() {
        return underFire("convergence-bystander").at(-8, () -> {
            a = tough(2.2, 0.6);
            t.server(p -> {
                a.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                return null;
            });
        }).at(10, () -> t.press(SorceryKeys.FARNESS)).during(38, 46, () -> t.server(p -> {
            ConvergenceSphere held = p.serverLevel().getEntitiesOfClass(ConvergenceSphere.class,
                    p.getBoundingBox().inflate(20)).stream().findFirst().orElse(null);
            if (held != null) {
                a.setPos(held.getX() + 0.3, t.y, held.getZ() + 0.5);
                p.teleportTo(held.getX(), t.y, held.getZ() - 1.0);
            }
            return null;
        })).at(50, () -> {
            t.check("one blow each", lost(a) > 0 && lost(a) < 42, lost(a));
            t.release(SorceryKeys.FARNESS);
        });
    }

    private ConvergenceSphere sphere() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(ConvergenceSphere.class, p.getBoundingBox().inflate(60))
                .stream().findFirst().orElse(null));
    }

    private Mob tough(double ahead, double left) {
        Mob mob = t.spawn(EntityType.HUSK, ahead, left, false);
        t.server(p -> {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
            mob.setHealth((float) TOUGH);
            return null;
        });
        return mob;
    }

    private double lost(Mob mob) {
        return TOUGH - t.health(mob);
    }

    private Scene convergenceTap() {
        return new Scene("convergence-tap").at(0, () -> t.press(SorceryKeys.CONVERGENCE))
                .at(12, () -> t.release(SorceryKeys.CONVERGENCE)).at(20, () -> {
                    t.check("letting go before the lights fuse is free", t.essence() == 100, t.essence());
                    int wait = t.server(p -> SorceryAttachments.state(p).cooldown(Spell.CONVERGENCE));
                    t.check("no sphere, no cooldown", sphere() == null && wait == 0, wait);
                });
    }

    private void wall(Block block) {
        t.server(p -> {
            BlockPos middle = BlockPos.containing(t.x, t.y, t.z + WALL_AHEAD);
            BlockPos.betweenClosed(middle.offset(-3, 0, 0), middle.offset(3, 4, 0))
                    .forEach(pos -> p.serverLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
            return null;
        });
    }

    private int holes() {
        return t.server(p -> {
            BlockPos middle = BlockPos.containing(t.x, t.y, t.z + WALL_AHEAD);
            return (int) BlockPos.betweenClosedStream(middle.offset(-3, 0, 0), middle.offset(3, 4, 0))
                    .filter(pos -> p.serverLevel().getBlockState(pos).isAir()).count();
        });
    }

    private Scene convergenceLine() {
        return new Scene("convergence-line").at(-10, () -> {
            t.pitch = 2;
            wall(Blocks.STONE_BRICKS);
            a = tough(4, 0);
            b = tough(7, 0.3);
            c = tough(10, -0.3);
            behind = tough(WALL_AHEAD + 1.5, 0);
            pet = wolf(5.5, 0.6, false);
        }).at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(21, () -> t.release(SorceryKeys.CONVERGENCE))
                .shots(t, 5, 15, 20, 22, 23, 24, 25, 26, 27, 28, 30, 31, 32, 33, 34, 35, 36, 38, 40, 42).at(48, () -> {
                    List<Double> lost = List.of(lost(a), lost(b), lost(c));
                    t.check("hits three in line once each", lost.stream().allMatch(x -> x > 24 && x < 32), lost);
                    t.check("spares the own wolf", t.health(pet) == pet.getMaxHealth(), t.health(pet));
                    t.check("a wall stops it", lost(behind) == 0 && sphere() == null, lost(behind));
                    t.check("and stays whole", holes() == 0, holes());
                    t.check("costs 80", t.essence() < 25, t.essence());
                    int wait = t.server(p -> SorceryAttachments.state(p).cooldown(Spell.CONVERGENCE));
                    t.check("20 seconds until the next", wait > 360, wait);
                    before = t.essence();
                    t.server(p -> {
                        SorceryAttachments.state(p).setEssence(100);
                        p.syncData(SorceryAttachments.STATE);
                        return null;
                    });
                }).at(52, () -> t.press(SorceryKeys.CONVERGENCE)).at(54, () -> {
                    t.check("refused while it cools down", !ClientSorcery.holdingSpell(), "");
                    t.release(SorceryKeys.CONVERGENCE);
                    wall(Blocks.AIR);
                });
    }

    private Scene convergenceFull() {
        return new Scene("convergence-full").at(-10, () -> {
            t.pitch = -4;
            a = tough(9, 0);
        }).at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(43, () -> t.release(SorceryKeys.CONVERGENCE))
                .shots(t, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 56, 60, 66, 72, 80).at(84, () -> t.check(
                        "a full charge hits harder", lost(a) > 33 && lost(a) < 42, lost(a)));
    }

    /** Another player casts it across the view, from the left to a wall on the right, to see it fly and burst. */
    private Scene convergenceSide() {
        return new Scene("convergence-side").at(-10, () -> {
            t.mc.options.hideGui = true;
            bringOther(7, 11, 90);
            pillar(Blocks.STONE_BRICKS);
            a = tough(11, -1);
        }).during(-6, 70, this::tickOther).at(0, () -> askOther(SorceryAction.START_CHARGE, Spell.CONVERGENCE, 0))
                .at(41, () -> askOther(SorceryAction.CAST, Spell.CONVERGENCE, 41))
                .shots(t, 40, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 58, 60, 62, 64)
                .at(71, () -> {
                    sendOtherAway();
                    pillar(Blocks.AIR);
                    t.mc.options.hideGui = false;
                });
    }

    private void pillar(Block block) {
        t.server(p -> {
            BlockPos foot = BlockPos.containing(t.x - 8, t.y, t.z + 11);
            BlockPos.betweenClosed(foot.offset(0, 0, -2), foot.offset(0, 4, 2))
                    .forEach(pos -> p.serverLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
            return null;
        });
    }

    private Scene convergenceCharge() {
        return new Scene("convergence-charge").at(-10, () -> t.orbit(150, 5, 3.4))
                .at(0, () -> t.press(SorceryKeys.CONVERGENCE))
                .shots(t, 1, 3, 6, 9, 11, 13, 15, 17, 18, 19, 20, 21, 22, 24, 28, 34, 40, 41, 44, 48)
                .at(98, () -> t.check("still held", ClientSorcery.holdingSpell(), ""))
                .at(106, () -> t.check("held too long, it gives up for free", !ClientSorcery.holdingSpell()
                        && t.essence() == 100, t.essence())).at(107, () -> t.release(SorceryKeys.CONVERGENCE));
    }

    private Scene convergenceCancelled() {
        return new Scene("convergence-cancelled").at(0, () -> t.press(SorceryKeys.CONVERGENCE))
                .at(26, () -> t.mc.setScreen(new InventoryScreen(t.player()))).at(29, () -> {
                    t.mc.setScreen(null);
                    t.release(SorceryKeys.CONVERGENCE);
                }).at(36, () -> {
                    t.check("the inventory gives it up for free", t.essence() == 100 && sphere() == null, t.essence());
                    t.check("the server forgets it too",
                            t.server(p -> SorceryAttachments.charge(p).spell() == null), "");
                });
    }

    private Scene convergenceBlocksSword() {
        return new Scene("convergence-blocks-sword").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            a = tough(2.3, 0);
        }).at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(8, () -> t.tap(t.mc.options.keyAttack)).at(16, () -> {
            boolean active = CombatAttachments.data(t.player()).combo.active();
            t.check("no sword while it charges", !active && lost(a) == 0, lost(a));
        }).at(24, () -> t.release(SorceryKeys.CONVERGENCE)).shots(t, 25, 26, 27, 28).at(27, () -> {
            double left = sphere().getX() - t.x;
            t.check("with the main hand busy it leaves the other one", left > 0.1, left);
        }).at(40, () -> t.check(
                "at arm's length it hits too, once", lost(a) > 24 && lost(a) < 34, lost(a)));
    }

    private Scene convergenceBlocksSpells() {
        return new Scene("convergence-blocks-spells").at(0, () -> t.press(SorceryKeys.CONVERGENCE))
                .at(8, () -> t.tap(SorceryKeys.AEGIS)).at(14, () -> {
                    t.check("no other spell while it charges",
                            t.server(p -> !SorceryAttachments.state(p).aegisActive()) && t.essence() == 100, t.essence());
                    t.check("and it goes on charging", ClientSorcery.holdingSpell(), "");
                    // A client that does not follow the rule loses the charge.
                    t.server(p -> ServerSorcery.cast(p, Spell.AEGIS, 0, Vec.ZERO));
                    t.check("the server lets go of it if one is cast anyway",
                            t.server(p -> SorceryAttachments.charge(p).spell() == null), "");
                }).at(20, () -> t.release(SorceryKeys.CONVERGENCE));
    }

    private Scene convergenceLeftHanded() {
        return new Scene("convergence-left-handed").at(-10, () -> t.mainHand(HumanoidArm.LEFT))
                .at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(22, () -> t.release(SorceryKeys.CONVERGENCE))
                .shots(t, 23, 24, 25).at(26, () -> {
                    double left = sphere().getX() - t.x;
                    t.check("leaves the left hand", left > 0.1, left);
                });
    }

    /** Whoever takes no harm from it, by a dodge or for being what it is, is not thrown about either. */
    private Scene convergencePassesBy() {
        return new Scene("convergence-passes-by").at(-10, () -> {
            a = t.spawn(EntityType.HUSK, 5, 0, true);
            t.server(p -> {
                a.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                a.setInvulnerable(true);
                from = a.position();
                return null;
            });
        }).at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(22, () -> t.release(SorceryKeys.CONVERGENCE)).at(36, () -> {
            double moved = t.server(p -> a.position().distanceTo(from));
            t.check("no shove without harm", moved < 0.2, moved);
        });
    }

    private void carving(boolean on) {
        ModConfigSpec.BooleanValue value = ServerConfig.SPEC.getValues().get("sorcery.convergenceBreaksBlocks");
        value.set(on);
    }

    private Scene convergenceCarves() {
        return new Scene("convergence-carves").at(-10, () -> {
            t.pitch = -3;
            carving(true);
            wall(Blocks.STONE_BRICKS);
            behind = tough(WALL_AHEAD + 4, 0);
        }).at(0, () -> t.press(SorceryKeys.CONVERGENCE)).at(41, () -> t.release(SorceryKeys.CONVERGENCE))
                .shots(t, 46, 50, 52, 54, 56, 58, 62, 70).at(72, () -> {
                    t.check("goes through the wall if the server allows it", holes() > 3 && holes() < 20, holes());
                    t.check("and hits behind it", lost(behind) > 30, lost(behind));
                    carving(false);
                    wall(Blocks.AIR);
                });
    }

    private Scene convergenceOther() {
        return new Scene("convergence-other").at(-10, () -> bringOther(0, 4, 215)).during(-6, 60, this::tickOther)
                .at(0, () -> askOther(SorceryAction.START_CHARGE, Spell.CONVERGENCE, 0))
                .shots(t, 4, 9, 14, 18, 22, 30, 40, 43, 44, 45, 47, 50)
                .at(42, () -> askOther(SorceryAction.CAST, Spell.CONVERGENCE, 42)).at(46, () -> t.check(
                        "another player's sphere flies", sphere() != null, "")).at(61, this::sendOtherAway);
    }

    /** Another player casts a half charged sphere at the local one, who would not survive it bare. */
    private Scene underFire(String name) {
        return new Scene(name).at(-10, () -> {
            bringOther(0, 9, 180);
            // Without its own particles, that would be taken for the spell's.
            t.server(p -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2, false, false)));
        }).during(-6, 60, this::tickOther)
                .at(0, () -> askOther(SorceryAction.START_CHARGE, Spell.CONVERGENCE, 0))
                .at(25, () -> askOther(SorceryAction.CAST, Spell.CONVERGENCE, 25))
                .shots(t, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 40).at(61, () -> {
                    sendOtherAway();
                    t.server(p -> p.removeAllEffects());
                });
    }

    private Scene convergenceHits() {
        return underFire("convergence-hits").at(44, () -> t.check("another player's sphere hurts",
                hp() > 0 && hp() < 20, hp()));
    }

    private Scene convergenceAgainstAegis() {
        return underFire("convergence-against-aegis").at(28, () -> t.tap(SorceryKeys.AEGIS)).at(36, () -> {
            ConvergenceSphere back = sphere();
            boolean mine = back != null && t.server(p -> back.getOwner() == p && back.getDeltaMovement().z > 0);
            t.check("the aegis sends it back like the bolt", mine, back);
            t.check("and nobody is hurt behind it", hp() == 20, hp());
        });
    }

    private Scene convergenceAgainstFarness() {
        return underFire("convergence-against-farness").at(10, () -> t.press(SorceryKeys.FARNESS)).at(44, () -> {
            ConvergenceSphere held = sphere();
            double gap = held == null ? -1 : t.server(p -> FarnessField.gap(held, p));
            t.check("Farness holds it off", gap > 0.9 && gap < 2 && hp() == 20, gap);
            t.release(SorceryKeys.FARNESS);
        }).shots(t, 43, 45, 47, 49, 52, 56).at(58, () -> t.check("and it comes undone", sphere() == null && hp() == 20, hp()));
    }
}
