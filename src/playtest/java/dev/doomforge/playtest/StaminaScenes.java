package dev.doomforge.playtest;

import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** What moving costs, on the server and on the player's bar. */
final class StaminaScenes {
    private final Playtest t;
    private Vec3 from;

    StaminaScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        return Scene.tagged("core", "c0", List.of(dash(), empty(), refused(), doubleJump(), armor()));
    }

    private Scene dash() {
        return new Scene("stamina-dash").at(0, () -> t.tap(MobilityKeys.DASH))
                .at(1, () -> t.check("the bar drops at once", t.staminaShown() == 13.5F, t.staminaShown()))
                .at(15, () -> t.check("the server agrees and waits", t.stamina() == 13.5F, t.stamina()))
                .at(26, () -> t.check("then it comes back little by little", t.stamina() > 13.6 && t.stamina() < 14.9,
                        t.stamina()))
                .at(60, () -> t.check("up to the top, on both sides", t.stamina() == 15 && t.staminaShown() == 15,
                        t.stamina() + " " + t.staminaShown()))
                .shots(t, 2, 15, 26, 60);
    }

    private Scene empty() {
        return new Scene("stamina-empty").at(-10, () -> t.server(p -> Stamina.spend(p, 14))).at(0, () -> {
            t.check("the bar shows what is left", t.staminaShown() == 1, t.staminaShown());
            from = t.player().position();
            t.tap(MobilityKeys.DASH);
        }).shots(t, 3).at(8, () -> {
            double gone = t.player().position().subtract(from).horizontalDistance();
            t.check("without enough there is no dash", gone < 0.3 && playing().equals("none"), gone + " " + playing());
            t.check("and nothing is taken", t.stamina() == 1, t.stamina());
        });
    }

    /** The client believes it can pay and the server knows it cannot. */
    private Scene refused() {
        return new Scene("stamina-refused").at(0, () -> {
            // Not setData: that one tells the client, which would then refuse the dash by itself.
            t.server(p -> Stamina.state(p).spend(14, ServerConfig.stamina()));
            t.tap(MobilityKeys.DASH);
        }).at(1, () -> t.check("the client starts the dash", playing().equals(MobilityClips.DASH_FORWARD), playing()))
                .at(8, () -> t.check("the bar goes to the real value and the dash ends",
                        t.staminaShown() == 1 && playing().equals("none"), t.staminaShown() + " " + playing()));
    }

    private Scene doubleJump() {
        return new Scene("stamina-jump").at(0, () -> t.tap(t.mc.options.keyJump)).at(8, () -> t.tap(t.mc.options.keyJump))
                .at(14, () -> t.check("a double jump costs two", t.stamina() == 13, t.stamina()));
    }

    private Scene armor() {
        return new Scene("stamina-armor").at(-10, () -> t.server(p -> {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
            return null;
        })).at(0, () -> t.tap(MobilityKeys.DASH))
                .at(10, () -> t.check("armor does not make a dash dearer", t.stamina() == 13.5F, t.stamina()));
    }

    private String playing() {
        return PlayerAnimations.get(t.player().getId()).map(PlayerAnimations.Playing::id).orElse("none");
    }
}
