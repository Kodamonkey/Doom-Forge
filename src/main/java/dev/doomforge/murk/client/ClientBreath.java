package dev.doomforge.murk.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomforge.DoomForge;
import dev.doomforge.murk.HeldBreath;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkBreath;
import dev.doomforge.murk.core.BreathKey;
import dev.doomforge.murk.core.BreathKey.Action;
import dev.doomforge.murk.core.BreathState;
import dev.doomforge.murk.net.BreathPayload;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** The key of the breath. The server decides; what this side shows at once is only its own blow. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientBreath {
    public static final KeyMapping KEY = new KeyMapping(
            "key.doomforge.breath", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.doomforge");
    /** The bar says no for this long. */
    private static final int REFUSED_TICKS = 10;

    private static final BreathKey PRESSES = new BreathKey();
    private static int sinceBlow = HeldBreath.BLOWS_EVERY;
    private static int refused;
    private static boolean holding;

    private ClientBreath() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean clicked = false;
        while (KEY.consumeClick()) {
            clicked = true;
        }
        Action action = mc.screen != null ? PRESSES.drop() : PRESSES.tick(KEY.isDown(), clicked);
        LocalPlayer player = mc.player;
        if (player == null) {
            holding = false;
            return;
        }
        if (mc.isPaused() && action != Action.LET_GO) { // The menu took the key: nobody would tell of it later.
            return;
        }
        sinceBlow++;
        refused = Math.max(0, refused - 1);
        if (action != Action.NONE && Gifts.has(player, Gift.BREATH) && player.isAlive() && !player.isSpectator()) {
            act(player, action);
        }
        boolean now = MurkAttachments.breath(player).holding();
        if (now != holding) {
            holding = now;
            player.playNotifySound(SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 0.35F, now ? 1.5F : 0.75F);
        }
    }

    private static void act(LocalPlayer player, Action action) {
        BreathState left = new BreathState(MurkAttachments.breath(player).left(), 0);
        boolean inside = MurkBreath.isLosing(player);
        if (action == Action.BLOW && sinceBlow < HeldBreath.BLOWS_EVERY) {
            return;
        }
        if (action == Action.BLOW && !left.blow(inside, Murk.breath(player.level()))
                || action == Action.HOLD && !left.hold(inside, Murk.breath(player.level()))) {
            refused = REFUSED_TICKS;
            return;
        }
        if (action == Action.BLOW) {
            sinceBlow = 0;
            HeldBreath.show(player);
        }
        PacketDistributor.sendToServer(new BreathPayload(action));
    }

    /** They have just asked for more than there is. */
    static boolean refused() {
        return refused > 0;
    }
}
