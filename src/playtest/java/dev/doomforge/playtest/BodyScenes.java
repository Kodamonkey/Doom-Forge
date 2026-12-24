package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** How the player's body moves. */
final class BodyScenes {
    private static final String JOINTS = "doomforge_playtest:joints";
    private final Playtest t;

    BodyScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return List.of(joints("joints", false), joints("joints-armor", true));
    }

    /** A still pose with every joint bent: no gaps, armor and sword in place. */
    private Scene joints(String name, boolean armor) {
        return new Scene(name).at(-10, () -> {
            t.orbit(150, 10, 3);
            t.give(0, new ItemStack(Items.IRON_SWORD));
            if (armor) {
                t.server(p -> {
                    p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                    p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                    p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                    p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                    return null;
                });
            }
        }).shots(t, -1).at(0, () -> PlayerAnimations.play(t.player().getId(), JOINTS, false)).shots(t, 4)
                .at(5, () -> t.orbit(60, 10, 3)).shots(t, 6).at(7, () -> t.orbit(300, 10, 3)).shots(t, 8).at(9, () -> {
                    PlayerAnimations.stop(t.player().getId(), JOINTS);
                    t.orbit(150, 10, 3);
                }).shots(t, 14);
    }
}
