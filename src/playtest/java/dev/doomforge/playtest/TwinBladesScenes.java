package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.core.twinblades.SecondEdge;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.stamina.core.StaminaState;
import dev.doomforge.twinblades.WindCut;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** The forms of the twin blades branch as they are played: the guard held and a click. */
final class TwinBladesScenes {
    private static final float WHOLE = 500;
    static final Ability[] ALL = {Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS, Ability.COUNTER_EDGE,
            Ability.EDGE_STORM};

    private final Playtest t;
    private final Options keys;
    private Mob foe;
    private Mob other;
    private Vec3 began;

    TwinBladesScenes(Playtest t) {
        this.t = t;
        keys = t.mc.options;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        for (boolean core : new boolean[] {false, true}) {
            all.addAll(List.of(wind(core, "side"), wind(core, "front"), wind(core, "eyes"), cross(core, "front"), cross(core, "side"), cross(core, "eyes"),
                    counter(core, "side"), counter(core, "front"), counter(core, "eyes"), storm(core, "front"), storm(core, "side"), storm(core, "eyes"),
                    twin(core, true), twin(core, false), noStamina(core), order(core), cutByDash(core), cutByGuard(core), oneStep(core), counterMoving(core),
                    counterWide(core), withSword(core), nothingLearnt(core)));
        }
        all.addAll(List.of(windRange(), windWall(), counterWall(), counterLedge(), counterGap(), counterTwoPlayers(),
                keptClick(), swapped(), died(), away(), elsewhere(), turnedBack(), players(false), players(true)));
        return Scene.tagged("core", "c0", all);
    }

    // ---- Helpers

    Scene scene(String name, boolean core, Ability... known) {
        return new Scene("twin-form-" + name + (core ? "-new" : "")).tags(core ? "c1" : "c0").at(-11, () -> {
            ArenaSettings.newCore(core);
            t.knowOnly(known);
            t.give(0, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
            PlayerAnimations.get(t.player().getId()).ifPresent(left -> PlayerAnimations.stop(t.player().getId(), left.id()));
        });
    }

    void on(Consumer<ServerPlayer> job) {
        t.server(p -> {
            job.accept(p);
            return null;
        });
    }

    /** One that takes a lot and wears nothing. */
    Mob husk(double ahead, double left) {
        Mob mob = t.spawn(EntityType.HUSK, ahead, left, false);
        on(p -> stout(mob));
        return mob;
    }

    static void stout(LivingEntity one) {
        one.getAttribute(Attributes.MAX_HEALTH).setBaseValue(WHOLE);
        one.getAttribute(Attributes.ARMOR).setBaseValue(0);
        one.setHealth(WHOLE);
    }

    CombatData mine() {
        return CombatAttachments.data(t.player());
    }

    Form form() {
        return mine().form.active() ? mine().form.form() : null;
    }

    boolean serverActive() {
        return t.server(p -> CombatAttachments.data(p).form.active());
    }

    /** What it has lost, as a share of the weapon of the player. */
    private float lost(LivingEntity one) {
        return t.server(p -> (WHOLE - one.getHealth()) / (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    void lost(String what, LivingEntity one, float share) {
        float got = lost(one);
        t.check(what, Math.abs(got - share) < 0.02F, got);
    }

    void charge() {
        on(p -> {
            CombatAttachments.data(p).streak.charge(p.level().getGameTime(), CriticalTuning.defaults());
            p.setData(CombatAttachments.STREAK, CombatAttachments.data(p).streak.hits());
        });
    }

    private void blow(Mob by) {
        on(p -> {
            p.invulnerableTime = 0;
            by.doHurtTarget(p);
        });
    }

    private void look(String view, float yaw, double distance) {
        if (!view.equals("eyes")) {
            t.orbit(view.equals("side") ? 90 : yaw, 8, distance);
        }
    }

    private void letGo() {
        t.release(keys.keyUse);
    }

    private static int[] ticks(int from, int to) {
        return IntStream.rangeClosed(from, to).toArray();
    }

    private void blocks(int x1, int y1, int z1, int x2, int y2, int z2) {
        on(p -> {
            BlockPos feet = BlockPos.containing(t.x, t.y, t.z);
            BlockPos.betweenClosed(feet.offset(x1, y1, z1), feet.offset(x2, y2, z2))
                    .forEach(b -> p.level().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
        });
    }

    /** From its side, a camera that does not follow whoever goes through the enemy. */
    private void fromTheSide() {
        t.film(new Vec3(t.x + 3.9, t.y + 1.8, t.z + 2), new Vec3(t.x, t.y + 0.9, t.z + 2));
    }

    // ---- Each form

    private Scene wind(boolean core, String view) {
        return scene("wind-" + view, core, Ability.DOUBLE_EDGE, Ability.WIND_BLADE).at(-10, () -> {
            t.pitch = 0;
            foe = husk(6, 0);
            other = husk(8, 0.3);
        }).at(-9, () -> {
            if (view.equals("side")) {
                t.film(new Vec3(t.x + 6, t.y + 2, t.z + 4), new Vec3(t.x, t.y + 1, t.z + 4));
            } else if (view.equals("front")) {
                t.film(new Vec3(t.x + 1.6, t.y + 1.7, t.z + 4.4), new Vec3(t.x, t.y + 1, t.z));
            }
        }).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).shots(t, ticks(6, 19)).at(6, () -> {
            t.check("the wind blade begins", form() == Form.WIND_BLADE && serverActive(), form());
        }).at(9, () -> lost("nobody is hurt before the cut leaves", foe, 0)).at(24, () -> {
            lost("the first one takes four fifths", foe, 0.8F);
            lost("and the one behind, half of that", other, 0.4F);
            t.check("two of stamina", Math.abs(t.server(p -> Stamina.tuning(p).max()) - t.stamina()) <= 2.01F, t.stamina());
            t.check("one mark for the streak", CombatAttachments.streak(t.player()) == 1, CombatAttachments.streak(t.player()));
            t.check("nothing is left flying", t.server(p -> p.serverLevel().getEntitiesOfClass(WindCut.class,
                    p.getBoundingBox().inflate(40)).isEmpty()), "");
            t.check("the guard is up again", mine().guard.stance(), "");
            letGo();
        });
    }

    private Scene cross(boolean core, String view) {
        return scene("cross-" + view, core, Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS).at(-10, () -> foe = husk(2.2, 0))
                .at(-9, () -> look(view, 150, 4)).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).shots(t, ticks(4, 19))
                .at(6, () -> t.check("the steel cross begins", form() == Form.STEEL_CROSS && serverActive(), form()))
                .at(7, () -> lost("not before its tick", foe, 0)).at(22, () -> {
                    lost("the two blades at once", foe, 1.6F);
                    t.check("it ends on both sides", form() == null && !serverActive(), form());
                    letGo();
                });
    }

    /** Parries the husk and answers. */
    private Scene parried(Scene scene) {
        return scene.at(-2, () -> t.press(keys.keyUse)).at(0, () -> blow(foe)).at(5, () -> {
            t.check("the blow was parried", mine().defendedBy == foe.getId(), mine().defendedBy);
            t.check("and the streak is full", CombatAttachments.streak(t.player()) >= 3, CombatAttachments.streak(t.player()));
            began = t.player().position();
            t.holdLook = false; // The gesture turns it.
            t.tap(keys.keyAttack);
        }).at(7, () -> t.check("the counter begins", form() == Form.COUNTER_EDGE && serverActive(), form()));
    }

    private Scene counter(boolean core, String view) {
        List<Float> turn = new ArrayList<>();
        return parried(scene("counter-" + view, core, ALL).at(-10, () -> foe = husk(2, 0)).at(-9, () -> {
            if (view.equals("side")) {
                fromTheSide();
            } else if (view.equals("front")) {
                t.film(new Vec3(t.x + 1.8, t.y + 1.9, t.z + 6.6), new Vec3(t.x, t.y + 0.9, t.z + 2));
            }
        })).shots(t, ticks(4, 17)).during(5, 12, () -> turn.add(t.player().getYRot())).at(7, () -> blow(foe)).at(18, () -> {
            boolean even = true;
            for (int i = 1; i < turn.size(); i++) {
                float step = turn.get(i) - turn.get(i - 1);
                even &= step * Math.signum(turn.get(turn.size() - 1) - turn.get(0)) >= -0.01F;
            }
            t.check("the view turns to one side only", even, turn);
            lost("cut from behind", foe, 1.8F);
            t.check("nothing hurts whoever crosses", t.player().getHealth() == t.player().getMaxHealth(), t.player().getHealth());
            t.check("on the other side", t.player().getZ() > foe.getZ() + 0.8 && Math.abs(t.player().getX() - t.x) < 0.3, t.player().position());
            t.check("looking back at it", Math.abs(Mth.wrapDegrees(t.player().getYRot() - 180)) < 12, t.player().getYRot());
            t.check("on the floor", t.player().onGround() && Math.abs(t.player().getY() - t.y) < 0.01, t.player().getY());
            double apart = t.server(p -> p.position().distanceTo(t.player().position()));
            t.check("where the server has them", apart < 0.1, apart);
        }).at(20, () -> t.tap(keys.keyAttack)).at(22, () ->
                t.check("one defence, one counter: the streak is still full, so the storm", form() == Form.EDGE_STORM, form()))
                .at(34, this::letGo);
    }

    private Scene storm(boolean core, String view) {
        float[] at = new float[1];
        return scene("storm-" + view, core, ALL).at(-10, () -> {
            foe = husk(3, 0);
            charge();
        }).at(-9, () -> look(view, 120, 5)).at(0, () -> t.press(keys.keyUse)).at(4, () -> { // Further ahead the enemy would cover them.
            began = t.player().position();
            t.tap(keys.keyAttack);
        }).shots(t, 4, 6, 8, 9, 11, 12, 14, 15, 17, 18, 20, 23, 26, 29, 32, 34, 35, 36, 37, 38, 40, 44).at(6, () -> {
            t.check("the storm begins", form() == Form.EDGE_STORM && serverActive(), form());
            t.check("the three marks are gone", CombatAttachments.streak(t.player()) == 0, CombatAttachments.streak(t.player()));
        }).at(20, () -> {
            at[0] = lost(foe);
            t.check("cut after cut", at[0] > 1.3 && at[0] < 2.6, at[0]);
        }).during(5, 30, () -> on(p -> foe.moveTo(foe.getX(), foe.getY(), foe.getZ() + 0.06, 180, 0))).at(48, () -> {
            lost("nine small ones and a big one", foe, FormSpec.of(Form.EDGE_STORM).damage());
            t.check("after the enemy", t.player().getZ() - began.z > 1.2, t.player().getZ() - began.z);
            t.check("it ends on both sides", form() == null && !serverActive(), form());
            t.check("a storm earns no marks", CombatAttachments.streak(t.player()) == 0, CombatAttachments.streak(t.player()));
            letGo();
        });
    }

    /** The chain with the other blade, and without it as it always was. */
    private Scene twin(boolean core, boolean learnt) {
        float[] usual = new float[1];
        return scene("chain-" + (learnt ? "double" : "plain"), core, learnt ? new Ability[] {Ability.DOUBLE_EDGE} : new Ability[0])
                .at(-10, () -> {
                    foe = husk(2, 0);
                    other = husk(2, 1);
                }).at(-9, () -> t.orbit(150, 8, 4)).at(0, () -> t.tap(keys.keyAttack)).at(3, () -> t.tap(keys.keyAttack))
                .at(8, () -> t.tap(keys.keyAttack)).shots(t, ticks(1, 20)).at(30, () -> {
                    var tuning = t.server(p -> dev.doomforge.combat.CombatWeapons.tuning(p));
                    float sum = (float) tuning.hits().stream().mapToDouble(h -> h.damageFraction()).sum();
                    usual[0] = sum * (learnt ? 1 + SecondEdge.SHARE : 1);
                    lost("the three hits" + (learnt ? " and a little more" : ", no more and no less"), foe, usual[0]);
                    t.check("three marks", CombatAttachments.streak(t.player()) == 3, CombatAttachments.streak(t.player()));
                    t.check("no form", form() == null, form());
                });
    }

    // ---- When they do not come, and which one does

    private Scene noStamina(boolean core) {
        return scene("no-stamina", core, ALL).at(-10, () -> foe = husk(2, 0)).at(-1, () -> on(p -> {
            Stamina.state(p).spend(Stamina.state(p).amount() - 1, Stamina.tuning(p));
            Stamina.sync(p);
        })).at(0, () -> t.press(keys.keyUse)).at(2, () -> t.tap(keys.keyAttack)).at(3, () ->
                t.check("no form without stamina", form() == null && !serverActive(), form())).at(12, () -> {
                    lost("and nothing else comes out", foe, 0);
                    letGo();
                });
    }

    /** One situation after another: far, near, after a dodge, with the streak full. */
    private Scene order(boolean core) {
        return scene("order", core, ALL).at(-10, () -> foe = husk(5, 0)).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack))
                .at(5, () -> t.check("far, the wind blade", form() == Form.WIND_BLADE, form())).at(20, () -> {
                    on(p -> foe.moveTo(t.x, t.y, t.z + 2.2, 180, 0));
                    refill();
                }).at(28, () -> t.tap(keys.keyAttack)).at(30, () -> t.check("near, the steel cross", form() == Form.STEEL_CROSS, form()))
                .at(44, () -> {
                    refill();
                    charge();
                }).at(47, () -> t.tap(keys.keyAttack))
                .at(49, () -> t.check("with the streak full, the storm", form() == Form.EDGE_STORM, form())).at(92, () -> {
                    refill();
                    t.press(keys.keyLeft);
                    t.tap(MobilityKeys.DASH);
                }).at(94, () -> blow(foe)).at(95, () -> {
                    t.release(keys.keyLeft);
                }).at(98, () -> on(p -> foe.moveTo(p.getX(), t.y, p.getZ() + 2.2, 180, 0))).at(102, () -> { // It goes after them.
                    t.check("the dodge is known here", mine().defendedBy == foe.getId(), mine().defendedBy);
                    t.holdLook = false;
                    t.tap(keys.keyAttack);
                }).at(104, () -> t.check("after a dodge, the counter", mine().form.form() == Form.COUNTER_EDGE, mine().form.form()))
                .at(116, this::letGo);
    }

    void refill() {
        on(p -> {
            p.setData(Stamina.STATE, StaminaState.full(Stamina.tuning(p)));
            Stamina.sync(p);
        });
    }

    private Scene withSword(boolean core) {
        return scene("sword", core, ALL).at(-10, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            foe = husk(2, 0);
        }).at(0, () -> t.press(keys.keyUse)).at(4, () -> t.tap(keys.keyAttack)).at(6, () -> {
            t.check("a sword knows no forms", form() == null, form());
            t.check("the click is a hit of the combo", mine().combo.active(), "");
        }).at(16, this::letGo);
    }

    private Scene nothingLearnt(boolean core) {
        return scene("nothing-learnt", core).at(-10, () -> foe = husk(2, 0)).at(0, () -> t.press(keys.keyUse))
                .at(4, () -> t.tap(keys.keyAttack)).at(6, () -> {
                    t.check("the click does what it always did", form() == null && mine().combo.active(), form());
                }).at(16, this::letGo);
    }

    /** Clicks during a form are kept for its end, as during a hit. */
    private Scene keptClick() {
        return scene("kept-click", false, Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS).at(-10, () -> foe = husk(2, 0))
                .at(0, () -> t.press(keys.keyUse)).at(2, () -> t.tap(keys.keyAttack)).at(13, () -> t.tap(keys.keyAttack)).at(19, () ->
                        t.check("another one follows", form() == Form.STEEL_CROSS && mine().form.seq() > 1 && serverActive(), form()))
                .at(30, () -> {
                    lost("both land", foe, 3.2F);
                    t.release(keys.keyUse);
                });
    }

    // ---- The cut of air

    private Scene windRange() {
        return scene("wind-range", false, Ability.DOUBLE_EDGE, Ability.WIND_BLADE).at(-10, () -> {
            t.pitch = 0;
            foe = husk(9.6, 0.5);
            other = husk(12, 0);
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(24, () -> {
            lost("ten blocks away it still cuts", foe, 0.8F);
            lost("and twelve is too far", other, 0);
            letGo();
        });
    }

    private Scene windWall() {
        return scene("wind-wall", false, Ability.DOUBLE_EDGE, Ability.WIND_BLADE).at(-10, () -> {
            t.pitch = 0;
            blocks(-3, 0, 4, 3, 3, 4);
            foe = husk(5.8, 0);
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(20, () -> {
            lost("a wall stops it", foe, 0);
            letGo();
        });
    }

    // ---- The counter and the world

    private void lands(String how) {
        lost("the cut lands all the same", foe, 1.8F);
        t.check(how, t.player().position().distanceTo(foe.position()) > 0.5, t.player().position());
        t.check("not inside a wall", t.server(p -> p.level().noCollision(p, p.getBoundingBox().deflate(0.01))), t.player().position());
        t.check("on a floor", t.player().onGround(), t.player().getY());
        letGo();
    }

    /** No room behind it nor at its sides. */
    private Scene counterWall() {
        return parried(scene("counter-wall", false, ALL).at(-10, () -> {
            blocks(-2, 0, 3, 2, 2, 3);
            blocks(-1, 0, 2, -1, 2, 2);
            blocks(1, 0, 2, 1, 2, 2);
            foe = husk(2, 0);
        }).at(-9, () -> t.orbit(70, 35, 5))).shots(t, ticks(5, 16)).at(18, () -> {
            lands("with a wall behind");
            t.check("in front of it", t.player().getZ() < foe.getZ(), t.player().getZ());
        });
    }

    /** On a ledge three blocks high: behind the enemy there is only air. */
    private Scene counterLedge() {
        return parried(scene("counter-ledge", false, ALL).at(-12, () -> blocks(-1, 0, -2, 1, 2, 2)).at(-10, () -> {
            foe = husk(2, 0);
            on(p -> {
                foe.moveTo(t.x, t.y + 3, t.z + 2.3, 180, 0);
                p.teleportTo(t.x, t.y + 3, t.z);
            });
        }).at(-9, () -> t.orbit(70, 20, 6))).shots(t, ticks(5, 16)).at(18, () -> {
            lands("over a drop");
            t.check("still on the ledge", Math.abs(t.player().getY() - t.y - 3) < 0.01, t.player().getY());
        });
    }

    private Scene counterMoving(boolean core) {
        return parried(scene("counter-moving", core, ALL).at(-10, () -> foe = husk(2, 0)).at(-9, this::fromTheSide))
                .during(5, 11, () -> on(p -> foe.moveTo(foe.getX() + 0.2, foe.getY(), foe.getZ() + 0.1, 180, 0)))
                .shots(t, ticks(5, 16)).at(18, () -> {
                    lands("after an enemy that walks");
                    t.check("behind it", t.player().getZ() > foe.getZ() + 0.3, t.player().position().subtract(foe.position()));
                });
    }

    /** A hole right behind the enemy, on a platform three blocks high: there is room to a side of it. */
    private Scene counterGap() {
        return parried(scene("counter-gap", false, ALL).at(-12, () -> {
            blocks(-2, 0, -2, 2, 2, 5);
            on(p -> BlockPos.betweenClosed(BlockPos.containing(t.x, t.y, t.z + 3), BlockPos.containing(t.x, t.y + 2, t.z + 4))
                    .forEach(b -> p.level().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState())));
        }).at(-10, () -> {
            foe = husk(2, 0);
            on(p -> {
                foe.moveTo(t.x, t.y + 3, t.z + 2, 180, 0);
                foe.setHealth(foe.getMaxHealth()); // It was inside the stone for a moment.
                p.teleportTo(t.x, t.y + 3, t.z);
            });
        }).at(-9, () -> t.film(new Vec3(t.x + 4.5, t.y + 7, t.z + 5), new Vec3(t.x, t.y + 3.5, t.z + 2.2)))).shots(t, ticks(5, 16)).at(18, () -> {
            lands("beside a hole");
            t.check("still on the platform", Math.abs(t.player().getY() - t.y - 3) < 0.01, t.player().getY());
            t.check("behind the enemy", t.player().getZ() > foe.getZ() + 0.3, t.player().position().subtract(foe.position()));
        });
    }

    /** Somebody as wide as two: the player has further to go in the same time. */
    private Scene counterWide(boolean core) {
        return parried(scene("counter-wide", core, ALL).at(-10, () -> {
            foe = t.spawn(EntityType.RAVAGER, 2.6, 0, false);
            on(p -> stout(foe));
        }).at(-9, () -> t.film(new Vec3(t.x + 7.5, t.y + 3, t.z + 2.6), new Vec3(t.x, t.y + 1, t.z + 2.6)))).shots(t, ticks(5, 16)).at(18, () -> {
            lands("through somebody wide");
            t.check("out of its body", !t.player().getBoundingBox().intersects(foe.getBoundingBox()), t.player().position().subtract(foe.position()));
            t.check("behind it", t.player().getZ() > foe.getZ() + 1.2, t.player().position().subtract(foe.position()));
        });
    }

    /** Somebody else's parry says nothing to this player. */
    private Scene counterTwoPlayers() {
        FakePlayer[] beside = new FakePlayer[1];
        return scene("counter-two-players", false, ALL).at(-10, () -> {
            foe = husk(2, 0);
            on(p -> {
                beside[0] = new FakePlayer(p.serverLevel(), new GameProfile(UUID.randomUUID(), "beside"));
                beside[0].moveTo(t.x + 1.5, t.y, t.z, 0, 0);
                CombatAttachments.data(beside[0]).defended(p.level().getGameTime(), foe.getId());
            });
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(5, () ->
                t.check("only the own defence counts", form() == Form.STEEL_CROSS, form())).at(20, this::letGo);
    }

    // ---- What cuts them

    private Scene cutByDash(boolean core) {
        double[] from = new double[1];
        return scene("cut-dash", core, ALL).at(-10, () -> {
            foe = husk(2, 0);
            charge();
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(12, () -> {
            t.check("a storm in progress", form() == Form.EDGE_STORM, form());
            from[0] = t.player().getX();
            t.press(keys.keyLeft);
            t.tap(MobilityKeys.DASH);
        }).at(15, () -> {
            t.check("the dash cuts it on both sides", form() == null && !serverActive(), form());
            t.release(keys.keyLeft);
        }).at(24, () -> {
            t.check("and takes the player away", t.player().getX() - from[0] > 2, t.player().getX() - from[0]);
            float got = lost(foe);
            t.check("what had landed stays", got > 0.5 && got < 1.3, got);
            letGo();
        });
    }

    private Scene cutByGuard(boolean core) {
        return scene("cut-guard", core, ALL).at(-10, () -> {
            foe = husk(2, 0);
            charge();
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(22, () -> {
            t.check("the guard held does not cut it", form() == Form.EDGE_STORM, form());
            letGo();
        }).at(24, () -> t.press(keys.keyUse)).at(26, () -> {
            t.check("a new press does", form() == null && !serverActive(), form());
            blow(foe);
        }).at(29, () -> {
            t.check("and it parries", mine().defendedBy == foe.getId(), mine().defendedBy);
            letGo();
        }).at(36, () -> t.check("unhurt", t.player().getHealth() == t.player().getMaxHealth(), t.player().getHealth()));
    }

    /** The other way round: what is asked for in the very tick of the start waits for the crossing. */
    private Scene oneStep(boolean core) {
        return parried(scene("dash-in-crossing", core, ALL).at(-10, () -> foe = husk(2, 0))).at(7, () -> t.tap(MobilityKeys.DASH))
                .at(18, () -> {
                    lost("the crossing is not cut", foe, 1.8F);
                    t.check("nothing is left", form() == null && !serverActive(), form());
                    letGo();
                });
    }

    private Scene inStorm(String name, Runnable happens) {
        return scene(name, false, ALL).at(-10, () -> {
            foe = husk(2, 0);
            charge();
        }).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(9, () -> {
            t.check("a storm in progress", form() == Form.EDGE_STORM && serverActive(), form());
            happens.run();
        });
    }

    private Scene swapped() {
        float[] had = new float[1];
        return inStorm("swap", () -> t.player().getInventory().selected = 3).at(12, () -> {
            t.check("without a weapon it ends on both sides", form() == null && !serverActive(), form());
            had[0] = lost(foe);
        }).at(24, () -> {
            t.check("and cuts nobody else", lost(foe) == had[0], lost(foe) - had[0]);
            t.player().getInventory().selected = 0;
            letGo();
        }).at(30, () -> t.press(keys.keyUse)).at(33, () -> t.tap(keys.keyAttack))
                .at(35, () -> t.check("with the daggers back there are forms again", form() == Form.STEEL_CROSS, form())).at(50, this::letGo);
    }

    private Scene died() {
        return inStorm("death", () -> on(p -> p.kill())).at(14, () -> {
            t.check("the dead cut nobody", !serverActive(), "");
            t.player().respawn();
        }).at(24, () -> {
            t.check("a new life begins with nothing", form() == null && !serverActive() && t.player().isAlive(), form());
            letGo();
        });
    }

    private Scene elsewhere() {
        return inStorm("dimension", () -> on(p -> {
            ServerLevel nether = p.server.getLevel(Level.NETHER);
            BlockPos at = new BlockPos(0, 100, 0);
            BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 3, 2)).forEach(b -> nether.setBlockAndUpdate(b,
                    b.getY() < 100 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState()));
            p.teleportTo(nether, 0.5, 100, 0.5, 0, 0);
        })).at(12, () -> t.check("it does not go on in another dimension", !serverActive(), ""))
                .until(13, "the other dimension opens", 400, () -> t.mc.screen == null && t.player().level().dimension() == Level.NETHER)
                .at(30, () -> {
                    t.check("nor on the client", form() == null, form());
                    letGo();
                }).at(33, () -> t.press(keys.keyUse)).at(36, () -> t.tap(keys.keyAttack))
                .at(38, () -> t.check("and another one may begin there", form() == Form.WIND_BLADE && serverActive(), form()))
                .at(54, this::letGo);
    }

    /** Played before the trip to the Nether: closing a world whose chunks are still being made hangs Minecraft. */
    private Scene away() {
        return inStorm("relog", () -> { }).at(10, t::leaveAndComeBack).at(30, () -> {
            t.check("nothing is stuck after coming back", form() == null && !serverActive(), form());
            t.check("neither the body", PlayerAnimations.get(t.player().getId()).isEmpty(), PlayerAnimations.get(t.player().getId()));
            letGo();
        }).at(33, () -> t.press(keys.keyUse)).at(36, () -> t.tap(keys.keyAttack))
                .at(38, () -> t.check("and there are forms again", form() != null && serverActive(), form())).at(54, this::letGo);
    }

    /** Somebody who answers: a guard throws the cross back, and a parry stops a storm that a guard does not. */
    private Scene turnedBack() {
        Sparring[] one = new Sparring[1];
        return scene("turned-back", false, ALL).at(-10, () -> one[0] = t.server(p -> {
            Sparring mob = new Sparring(p.serverLevel());
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.moveTo(t.x, t.y, t.z + 2, 180, 0);
            p.serverLevel().addFreshEntity(mob);
            stout(mob);
            mob.answer = BlowResult.BLOCKED;
            return mob;
        })).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(13, () -> {
            t.check("a guard throws the cross back", form() == null && !serverActive() && one[0].asked.equals(List.of("FORM LIGHT 0")), one[0].asked);
            lost("unhurt", one[0], 0);
        }).at(36, () -> {
            refill();
            charge();
            one[0].asked.clear();
        }).at(40, () -> t.tap(keys.keyAttack)).at(56, () -> {
            t.check("a storm goes on over it", form() == Form.EDGE_STORM && one[0].asked.size() >= 3, one[0].asked);
            one[0].answer = BlowResult.PARRIED;
        }).at(62, () -> t.check("until somebody parries it", form() == null && !serverActive(), form())).at(70, this::letGo);
    }

    /** A fake one never ticks, so the three seconds in which nobody can hurt who has just come in would not end. */
    private static void arrived(ServerPlayer one) {
        try {
            var left = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            left.setAccessible(true);
            left.setInt(one, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Another player, this far ahead, who can be harmed if the server lets players fight. */
    FakePlayer joins(ServerPlayer p, double ahead) {
        FakePlayer friend = new FakePlayer(p.serverLevel(), new GameProfile(UUID.randomUUID(), "friend")) {
            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                return false;
            }

            @Override
            public boolean canHarmPlayer(Player other) {
                return p.server.isPvpAllowed(); // What a real one answers.
            }
        };
        friend.moveTo(t.x, t.y, t.z + ahead, 180, 0);
        arrived(friend);
        p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(friend)));
        p.serverLevel().addNewPlayer(friend);
        return friend;
    }

    static void leaves(ServerPlayer p, FakePlayer friend) {
        friend.discard();
        p.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(friend.getUUID())));
    }

    /** Another player in the way: with no fights between players nobody is cut by any of them. */
    private Scene players(boolean fight) {
        FakePlayer[] friend = new FakePlayer[1];
        boolean[] before = new boolean[1];
        return scene(fight ? "pvp" : "no-pvp", false, ALL).at(-10, () -> on(p -> {
            before[0] = p.server.isPvpAllowed();
            p.server.setPvpAllowed(fight);
            friend[0] = joins(p, 2);
        })).at(0, () -> t.press(keys.keyUse)).at(3, () -> t.tap(keys.keyAttack)).at(6, () ->
                t.check("the form comes out all the same", form() == Form.STEEL_CROSS && serverActive(), form())).at(20, () -> {
                    float health = t.server(p -> friend[0].getHealth());
                    t.check(fight ? "and cuts a rival" : "and does not touch a friend", fight == health < 20, health);
                    on(p -> {
                        friend[0].setHealth(20);
                        friend[0].invulnerableTime = 0;
                    });
                    on(p -> friend[0].moveTo(t.x, t.y, t.z + 5, 180, 0));
                }).at(30, () -> t.tap(keys.keyAttack)).at(33, () -> t.check("so does the wind", form() == Form.WIND_BLADE, form()))
                .at(50, () -> {
                    float health = t.server(p -> friend[0].getHealth());
                    t.check(fight ? "that cuts too" : "that goes by", fight == health < 20, health);
                    on(p -> {
                        leaves(p, friend[0]);
                        p.server.setPvpAllowed(before[0]);
                    });
                    letGo();
                });
    }
}
