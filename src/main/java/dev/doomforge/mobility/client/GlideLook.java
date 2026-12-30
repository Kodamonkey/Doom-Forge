package dev.doomforge.mobility.client;

import com.google.common.collect.MapMaker;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** What the ash glide looks like on every player in sight: the wings, the body, the ash they leave behind. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class GlideLook {
    private static final float OPENING = 0.25F;
    private static final float CLOSING = 0.34F;
    private static final float BEAT_SPEED = 0.16F;
    private static final ParticleOptions EMBER = new DustParticleOptions(new Vector3f(1, 0.46F, 0.12F), 0.5F);

    /** By player and not by id, which a player who comes back to life keeps. */
    private static final Map<Player, Wings> WINGS = new MapMaker().weakKeys().makeMap();
    private static AshWings firstPerson;

    private static final class Wings {
        private float open;
        private float openBefore;
        private int age;
    }

    private GlideLook() {
    }

    /** From 0, folded away, to 1. */
    static float open(Player player, float partialTick) {
        Wings wings = WINGS.get(player);
        if (wings == null) {
            return 0;
        }
        float t = Mth.lerp(partialTick, wings.openBefore, wings.open);
        return t * t * (3 - 2 * t);
    }

    static float beat(Player player, float partialTick) {
        Wings wings = WINGS.get(player);
        return wings == null ? 0 : Mth.sin((wings.age + partialTick) * BEAT_SPEED);
    }

    /** After {@link PlayerAnimations}, which may just have brought the glide back by itself. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            boolean gliding = MobilityAttachments.gliding(player);
            Wings wings = WINGS.get(player);
            if (wings == null) {
                if (!gliding) {
                    continue;
                }
                wings = new Wings();
                WINGS.put(player, wings);
            }
            follow(mc, player, wings, gliding);
            if (!gliding && wings.open <= 0 && wings.openBefore <= 0) {
                WINGS.remove(player);
            }
        }
    }

    private static void follow(Minecraft mc, AbstractClientPlayer player, Wings wings, boolean gliding) {
        boolean starts = gliding && wings.open <= 0;
        boolean ends = !gliding && wings.open >= 1;
        wings.openBefore = wings.open;
        wings.open = Mth.clamp(wings.open + (gliding ? OPENING : -CLOSING), 0, 1);
        wings.age++;
        if (gliding) {
            pose(player);
        } else {
            PlayerAnimations.stop(player.getId(), MobilityClips.GLIDE);
        }
        if (!player.isInvisible()) {
            shed(player, starts || ends ? 14 : gliding ? 2 : 0);
        }
        if (starts && player == mc.player) {
            mc.getSoundManager().play(new GlideWind(mc.player));
        }
    }

    /** The body hangs from the wings unless a spell or a blow needs it, and goes back to it afterwards. */
    private static void pose(Player player) {
        double now = AnimClock.ticks();
        if (!ServerConfig.newCore() && PlayerAnimations.gesture(player.getId()).filter(g -> !g.clip().ending(now)).isPresent()) {
            return; // Even one a leap cut into: starting a loop here would forget it.
        }
        PlayerAnimations.Playing playing = PlayerAnimations.feet(player.getId()).orElse(null);
        if (playing == null || playing.clip().ending(now) || MobilityClips.isLeap(playing.id())
                || MobilityClips.isDash(playing.id())) {
            PlayerAnimations.play(player.getId(), MobilityClips.GLIDE, false);
        }
    }

    /** Ash off the feathers, with an ember now and then. */
    private static void shed(Player player, int count) {
        RandomSource random = player.getRandom();
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        double rightX = -Mth.cos(yaw);
        double rightZ = -Mth.sin(yaw);
        for (int i = 0; i < count; i++) {
            double out = (random.nextBoolean() ? 1 : -1) * (0.4 + 1.2 * random.nextDouble());
            double back = 0.35 + 0.3 * random.nextDouble();
            ParticleOptions kind = random.nextInt(4) == 0 ? EMBER
                    : random.nextInt(3) == 0 ? ParticleTypes.SMOKE : ParticleTypes.ASH;
            player.level().addParticle(kind, player.getX() + rightX * out + rightZ * -back,
                    player.getY() + 1.0 + 0.6 * random.nextDouble(), player.getZ() + rightZ * out + rightX * back,
                    0, -0.02, 0);
        }
    }

    /** From inside, the tips of the wings show at both sides of the view. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND || player.isScoping() || player.isInvisible()) {
            return;
        }
        float open = open(player, event.getPartialTick());
        if (open <= 0) {
            return;
        }
        if (firstPerson == null) {
            firstPerson = new AshWings();
        }
        firstPerson.drawAround(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), open,
                beat(player, event.getPartialTick()));
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new AshWingsLayer(renderer));
            }
        }
    }
}
