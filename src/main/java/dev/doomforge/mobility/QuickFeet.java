package dev.doomforge.mobility;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Players walk and run faster than in Minecraft. The server says so and each client moves by it. Never saved. */
public final class QuickFeet {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "quick_feet");

    private QuickFeet() {
    }

    /** Once per tick, so that it also reaches whoever comes back to life and follows the settings. */
    public static void tick(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        double wanted = ServerConfig.moveSpeedBonus();
        if (speed == null || of(speed) == wanted) {
            return;
        }
        if (wanted == 0) {
            speed.removeModifier(ID);
        } else {
            speed.addOrUpdateTransientModifier(new AttributeModifier(ID, wanted, Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** The share of this player's speed that comes from here. Both sides. */
    public static double of(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed == null ? 0 : of(speed);
    }

    /**
     * How many times faster than in Minecraft everybody who duels moves. The rivals keep up with the players: if not,
     * whoever backs away from their blows or shoots while running is never caught. Server only.
     */
    public static double pace() {
        return 1 + ServerConfig.moveSpeedBonus();
    }

    private static double of(AttributeInstance speed) {
        AttributeModifier here = speed.getModifier(ID);
        return here == null ? 0 : here.amount();
    }
}
