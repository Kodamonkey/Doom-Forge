package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.gear.GearItems;
import dev.doomforge.gear.client.SecondDagger;
import dev.doomforge.twinblades.TwinBladesClips;
import dev.doomforge.twinblades.WindCut;
import dev.doomforge.twinblades.client.TwinBladesBody;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The gestures of the twin blades branch, only drawn: nobody is hurt here. */
final class TwinBladesBodyScenes {
    private final Playtest t;

    TwinBladesBodyScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>();
        all.addAll(gesture("wind", TwinBladesClips.WIND_BLADE, IntStream.rangeClosed(1, 12).toArray()));
        all.addAll(gesture("cross", TwinBladesClips.STEEL_CROSS, IntStream.rangeClosed(1, 14).toArray()));
        all.addAll(gesture("back", TwinBladesClips.BACK_EDGE, IntStream.rangeClosed(1, 14).toArray()));
        all.addAll(gesture("storm", TwinBladesClips.BLADE_STORM, IntStream.concat(IntStream.rangeClosed(2, 14), IntStream.of(16, 17, 19, 20, 22, 23, 25, 26,
                28, 29, 30, 31, 32, 33, 34, 36, 39)).toArray()));
        all.addAll(chain());
        all.add(through());
        all.add(airCut("side", 90, 4, 6));
        all.add(airCut("behind", 12, 14, 4));
        all.add(airCut("eyes", 0, 0, 0));
        all.add(leftHanded());
        all.add(outOfTheGuard());
        return Scene.tagged("cuerpo", "c0", all);
    }

    private Scene scene(String name) {
        return new Scene("twin-body-" + name).at(-10, () -> {
            int id = t.player().getId();
            PlayerAnimations.get(id).ifPresent(left -> PlayerAnimations.stop(id, left.id()));
            t.give(0, new ItemStack(GearItems.VESPERITE_DAGGERS.get()));
        });
    }

    private void play(String clip) {
        TwinBladesBody.play(clip);
        if (clip.equals(TwinBladesClips.STEEL_CROSS)) {
            t.check("the second blade is in the other hand", SecondDagger.drawn(t.player()), "");
        }
    }

    private void armour() {
        t.server(p -> {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            return null;
        });
    }

    /** From its side, from the front, from behind as it is played, with armour and through the player's eyes. */
    private List<Scene> gesture(String name, String clip, int... ticks) {
        int end = ticks[ticks.length - 1] + 3;
        return List.of(
                scene(name + "-side").at(-9, () -> t.orbit(90, 5, 3.4)).at(0, () -> play(clip)).shots(t, ticks).at(end, () -> { }),
                scene(name + "-front").at(-9, () -> t.orbit(155, 10, 3.4)).at(0, () -> play(clip)).shots(t, ticks).at(end, () -> { }),
                scene(name + "-behind").at(-9, () -> t.orbit(0, 16, 4)).at(0, () -> play(clip)).shots(t, ticks).at(end, () -> { }),
                scene(name + "-armor").at(-9, () -> {
                    t.orbit(125, 8, 3.4);
                    armour();
                }).at(0, () -> play(clip)).shots(t, ticks).at(end, () -> { }),
                scene(name + "-eyes").at(0, () -> play(clip)).shots(t, ticks).at(end, () -> { }));
    }

    /** The three hits one after the other, as fast as a light weapon strikes. */
    private List<Scene> chain() {
        List<Scene> all = new ArrayList<>();
        for (String view : List.of("side", "front", "behind", "eyes")) {
            all.add(scene("chain-" + view).at(-9, () -> {
                if (!view.equals("eyes")) {
                    t.orbit(view.equals("side") ? 90 : view.equals("front") ? 155 : 0, view.equals("behind") ? 16 : 6, view.equals("behind") ? 4 : 3.4);
                }
            }).at(0, () -> play(TwinBladesClips.twin(0))).at(5, () -> play(TwinBladesClips.twin(1))).at(10, () -> play(TwinBladesClips.twin(2)))
                    .shots(t, IntStream.rangeClosed(1, 20).toArray()).at(22, () -> { }));
        }
        return all;
    }

    /** Through an enemy that stands still, seen by a camera that stands still too. */
    private Scene through() {
        float[] looked = new float[1];
        Vec3[] from = new Vec3[1];
        return scene("back-through").at(-9, () -> {
            Vec3 me = t.player().position();
            Vec3 way = Vec3.directionFromRotation(0, t.player().getYRot());
            Vec3 side = way.yRot(-Mth.HALF_PI);
            t.film(me.add(way.scale(2)).add(side.scale(5)).add(0, 1.8, 0), me.add(way.scale(2)).add(0, 0.9, 0));
            t.spawn(EntityType.HUSK, 2, 0, false);
        }).at(0, () -> {
            looked[0] = t.player().getYRot();
            from[0] = t.player().position();
            t.holdLook = false; // The gesture turns it.
            TwinBladesBody.backEdge(looked[0] + 180);
        }).during(0, 3, () -> t.player().setDeltaMovement(Vec3.directionFromRotation(0, looked[0]).scale(1.05)))
                .at(4, () -> t.player().setDeltaMovement(Vec3.ZERO)).shots(t, IntStream.rangeClosed(0, 15).toArray()).at(16, () -> {
                    t.check("it ends on the other side", t.player().position().distanceTo(from[0]) > 3, t.player().position().distanceTo(from[0]));
                    t.check("and looks back", Math.abs(Mth.wrapDegrees(t.player().getYRot() - looked[0] - 180)) < 2, t.player().getYRot() - looked[0]);
                });
    }

    private Scene airCut(String name, float yaw, float down, double distance) {
        return scene("aircut-" + name).at(-9, () -> {
            t.pitch = 0;
            if (distance > 0) {
                t.orbit(yaw, down, distance);
            }
        }).at(0, () -> play(TwinBladesClips.WIND_BLADE)).at(5, () -> t.server(p -> {
            WindCut.launch(p, new ServerForms.Edge(p.getMainHandItem(), 1, 0, 0, p.level().getGameTime()));
            return null;
        }))
                .shots(t, IntStream.rangeClosed(4, 15).toArray()).at(16, () -> { });
    }

    private Scene leftHanded() {
        return scene("left-handed").at(-9, () -> {
            t.mainHand(HumanoidArm.LEFT);
            t.orbit(155, 10, 3.4);
        }).at(0, () -> play(TwinBladesClips.WIND_BLADE)).shots(t, IntStream.rangeClosed(1, 12).toArray()).at(14, () -> { });
    }

    /** It is asked for with the guard up, and the guard is there again afterwards. */
    private Scene outOfTheGuard() {
        String guard = CombatClips.guard(WeaponKind.LIGHT);
        return scene("guard").at(-9, () -> t.orbit(130, 8, 3.4)).at(-6, () -> PlayerAnimations.play(t.player().getId(), guard, false))
                .at(0, () -> play(TwinBladesClips.STEEL_CROSS)).shots(t, 0, 1, 2, 3, 5, 7, 10, 13, 14, 15, 16, 18).at(19, () -> {
                    String now = PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("nothing");
                    t.check("the guard goes on", now.equals(guard), now);
                    PlayerAnimations.stop(t.player().getId(), guard);
                });
    }
}
