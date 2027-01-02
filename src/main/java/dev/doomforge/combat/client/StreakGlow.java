package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatParticles;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.GuardConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** A full streak shows on the blade, for everyone, and its owner hears it fill up. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class StreakGlow {
    private static final int GLIMMER_EVERY_TICKS = 3;
    private static boolean wasCharged;

    private StreakGlow() {
    }

    static boolean charged(AbstractClientPlayer player) {
        return CombatAttachments.streak(player) >= GuardConfig.critical(CombatWeapons.kind(player.getMainHandItem())).streakHits();
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc.player;
        if (self == null || mc.level == null || mc.isPaused()) {
            wasCharged = false;
            return;
        }
        boolean charged = charged(self);
        if (charged && !wasCharged) {
            CombatSounds.Cue cue = CombatSounds.CHARGED;
            mc.level.playLocalSound(self.getX(), self.getY(), self.getZ(), cue.sound(), SoundSource.PLAYERS, cue.volume(),
                    cue.pitch(), false);
        }
        wasCharged = charged;
        if (mc.level.getGameTime() % GLIMMER_EVERY_TICKS != 0) {
            return;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            if (!player.isInvisible() && CombatWeapons.isComboWeapon(player.getMainHandItem()) && charged(player)
                    && !(player == self && mc.options.getCameraType().isFirstPerson())) {
                Vec3 at = blade(player);
                mc.level.addParticle(CombatParticles.GLIMMER.get(), at.x, at.y, at.z, 0, 0, 0);
            }
        }
    }

    /** Somewhere along the weapon, as it is carried. */
    private static Vec3 blade(AbstractClientPlayer player) {
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        double side = player.getMainArm() == HumanoidArm.RIGHT ? 0.38 : -0.38;
        double ahead = 0.25 + player.getRandom().nextDouble() * 0.75;
        return player.position().add(-Mth.sin(yaw) * ahead - Mth.cos(yaw) * side,
                0.75 + player.getRandom().nextDouble() * 0.35, Mth.cos(yaw) * ahead - Mth.sin(yaw) * side);
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CombatParticles.PARRY_FLASH.get(), s -> new FlashParticle.Provider(s, 0.75F, 6));
        event.registerSpriteSet(CombatParticles.BREAK_FLASH.get(), s -> new FlashParticle.Provider(s, 0.6F, 8));
        event.registerSpriteSet(CombatParticles.GLIMMER.get(), s -> new FlashParticle.Provider(s, 0.09F, 7));
        event.registerSpriteSet(CombatParticles.SPARK.get(), SparkParticle.Provider::new);
        event.registerSpriteSet(CombatParticles.WHITE_SPARK.get(), SparkParticle.Provider::new);
        event.registerSpecial(CombatParticles.STEEL.get(), new SteelLight());
    }
}
