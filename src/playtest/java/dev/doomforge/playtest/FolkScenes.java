package dev.doomforge.playtest;

import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.client.SorceryKeys;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** The neighbours: their body goes for nothing in a fight. */
final class FolkScenes {
    private static final float FULL = 60;
    private static final int CORRIDOR = 16;

    private final Playtest t;
    private final Options keys;
    private Passerby folk;
    private Mob foe;
    private Vec3 stood;
    private double empty;
    private double nearest;

    FolkScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return Scene.tagged("gente", "c1", List.of(sword(false), sword(true), fist(), plunge(), spells(), farness(), corridor(), nothing()));
    }

    /** Somebody who does not move, this far ahead. */
    private void meet(double ahead) {
        folk = t.spawn(Passerby.TYPE.get(), ahead, 0, false);
        stood = t.server(p -> folk.position());
    }

    private void foe(double ahead) {
        foe = t.spawn(EntityType.HUSK, ahead, 0, false);
        t.server(p -> {
            foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(FULL);
            foe.setHealth(FULL);
            return null;
        });
    }

    private void through(String what) {
        t.check(what + " reaches whoever is behind", t.health(foe) < FULL, t.health(foe));
        untouched(what);
    }

    private void untouched(String what) {
        t.check(what + " leaves the neighbour as they were", t.server(p -> folk.isAlive() && folk.getHealth() == folk.getMaxHealth()
                && folk.position().distanceTo(stood) < 0.01 && folk.getDeltaMovement().horizontalDistance() < 0.01),
                t.server(p -> folk.position().subtract(stood) + " " + folk.getHealth()));
    }

    private Scene sword(boolean newCore) {
        return new Scene(newCore ? "folk-through-sword-new" : "folk-through-sword").at(-10, () -> {
            ArenaSettings.newCore(newCore);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            meet(1.2);
            foe(2.3);
        }).at(0, () -> t.tap(keys.keyAttack)).shots(t, 3).at(14, () -> through("the sword"));
    }

    /** Minecraft's own blow goes to whatever is under the crosshair. */
    private Scene fist() {
        return new Scene("folk-through-fist").at(-10, () -> meet(1.2)).at(0, () -> t.check("in peace the crosshair finds them",
                t.mc.crosshairPickEntity == t.mc.level.getEntity(folk.getId()), t.mc.crosshairPickEntity))
                .at(1, () -> foe(2.1)).at(12, () -> {
                    t.check("with an enemy near it goes by them", t.mc.crosshairPickEntity == t.mc.level.getEntity(foe.getId()),
                            t.mc.crosshairPickEntity);
                    t.tap(keys.keyAttack);
                }).at(20, () -> through("a fist"));
    }

    private Scene plunge() {
        return new Scene("folk-through-plunge").at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.pitch = 80;
            meet(0.3);
            foe(1.6);
        }).at(-2, () -> t.server(p -> {
            p.teleportTo(p.serverLevel(), t.x, t.y + 8, t.z, 0, t.pitch);
            return null;
        })).at(4, () -> t.tap(keys.keyAttack)).at(34, () -> {
            through("the plunge");
            t.check("and the player lands on the ground, not on them", Math.abs(t.player().getY() - t.y) < 0.01, t.player().getY() - t.y);
        });
    }

    private Scene spells() {
        return new Scene("folk-through-spells").at(-10, () -> {
            t.pitch = 2;
            meet(1.5);
            foe(7);
        }).at(0, () -> t.tap(SorceryKeys.BOLT)).shots(t, 3).at(24, () -> {
            through("the bolt");
            t.server(p -> {
                foe.setHealth(FULL);
                foe.moveTo(t.x + 0.8, t.y, t.z + 2, 180, 0);
                return null;
            });
        }).at(49, () -> t.server(p -> {
            foe.setDeltaMovement(Vec3.ZERO); // What is left of the push of the bolt.
            foe.setNoAi(false); // Without it Minecraft moves nobody.
            return null;
        })).at(50, () -> t.tap(SorceryKeys.REPULSION)).shots(t, 53).at(62, () -> {
            through("the repulsion");
            t.check("and throws the enemy", t.server(foe::distanceTo) > 3, t.server(foe::distanceTo));
        });
    }

    /** They walk into it as if it were not there. */
    private Scene farness() {
        return new Scene("folk-through-farness").at(-10, () -> {
            folk = t.spawn(Passerby.TYPE.get(), 6, 0, true);
            nearest = 99;
        }).at(0, () -> t.press(SorceryKeys.FARNESS)).at(4, () -> t.server(p ->
                folk.getNavigation().moveTo(p.getX(), p.getY(), p.getZ() - 3, 1))).during(5, 60, () ->
                nearest = Math.min(nearest, t.server(p -> FarnessField.gap(folk, p)))).shots(t, 6, 9, 12, 15).at(60, () -> {
                    t.check("it is up", FarnessField.isUp(t.player()), "");
                    t.check("a neighbour walks through the barrier", nearest < 0.4, nearest);
                    t.release(SorceryKeys.FARNESS);
                });
    }

    private void walls(boolean there) {
        t.server(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            for (int side = -1; side <= 1; side += 2) {
                BlockPos.betweenClosed(feet.offset(side, 0, -1), feet.offset(side, 1, CORRIDOR)).forEach(b ->
                        p.serverLevel().setBlockAndUpdate(b, (there ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState()));
            }
            return null;
        });
    }

    private Scene corridor() {
        List<Passerby> five = new ArrayList<>();
        Scene scene = new Scene("folk-through-corridor").at(-10, () -> walls(true));
        return run(run(scene, 0), 110).at(30, () -> {
            empty = t.player().getZ() - t.z;
            t.check("the way is long enough", empty > 5 && empty < CORRIDOR - 1, empty);
            t.release(keys.keyUp);
        }).at(34, () -> {
            for (int i = 0; i < 5; i++) {
                five.add(t.spawn(Passerby.TYPE.get(), 1.5 + i * 1.6, 0, false));
            }
            t.server(p -> {
                p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0);
                return null;
            });
        }).shots(t, 113, 118).at(140, () -> {
            double full = t.player().getZ() - t.z;
            t.check("five people do not slow a dash down", Math.abs(full - empty) < 0.05, full + " and empty " + empty);
            t.check("nor are they moved", t.server(p -> five.stream().allMatch(f -> Math.abs(f.getX() - t.x) < 0.01)), "");
            t.release(keys.keyUp);
            walls(false);
        });
    }

    /** Thirty ticks of running, with a dash. */
    private Scene run(Scene scene, int from) {
        return scene.at(from, () -> t.press(keys.keyUp)).at(from + 4, () -> t.tap(MobilityKeys.DASH));
    }

    private Scene nothing() {
        return new Scene("folk-unharmed").at(-10, () -> {
            meet(0.4); // They stand in one another.
        }).at(10, () -> {
            untouched("whoever stands inside them");
            t.check("nor is the player pushed", t.player().position().distanceTo(new Vec3(t.x, t.y, t.z)) < 0.01, t.player().position());
            t.server(p -> {
                LivingEntity who = folk;
                boolean hurt = who.hurt(p.damageSources().playerAttack(p), 5) | who.hurt(p.damageSources().fellOutOfWorld(), 5)
                        | who.hurt(p.damageSources().genericKill(), 5) | who.hurt(p.damageSources().lava(), 5);
                t.check("nothing hurts them", !hurt, hurt);
                t.check("nor stays on them", !who.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), who.getActiveEffects());
                who.igniteForSeconds(5);
                who.knockback(2, 1, 0);
                p.serverLevel().explode(null, who.getX() + 1, who.getY() + 0.5, who.getZ() + 1, 2, Level.ExplosionInteraction.NONE);
                p.setHealth(p.getMaxHealth());
                return null;
            });
        }).at(14, () -> {
            untouched("fire, a push and an explosion");
            t.check("they do not burn", !t.mc.level.getEntity(folk.getId()).isOnFire(), "");
            t.shot("whole");
            t.server(p -> {
                foe = EntityType.HUSK.create(p.serverLevel());
                t.check("no monster goes for them", !foe.canAttack(folk), "");
                folk.setPos(t.x + 3, t.y, t.z);
                t.check("a block can be put where they stand", p.serverLevel().isUnobstructed(Blocks.STONE.defaultBlockState(),
                        folk.blockPosition(), CollisionContext.empty()), "");
                folk.kill();
                return null;
            });
        }).at(18, () -> t.check("/kill takes only the body away, without a death", t.server(p -> folk.isRemoved() && !folk.isDeadOrDying()),
                ""));
    }
}
