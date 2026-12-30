package dev.doomforge.foe;

import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** What is heard of a blow: Minecraft's own sounds with another pitch. */
final class FoeSounds {
    private record Voice(SoundEvent sound, float pitch) {}

    /** A short effort in each one's own voice. */
    private static final Map<EntityType<?>, Voice> VOICES = Map.ofEntries(
            Map.entry(EntityType.ZOMBIE, new Voice(SoundEvents.ZOMBIE_AMBIENT, 1.7f)),
            Map.entry(EntityType.HUSK, new Voice(SoundEvents.HUSK_AMBIENT, 1.7f)),
            Map.entry(EntityType.ZOMBIE_VILLAGER, new Voice(SoundEvents.ZOMBIE_VILLAGER_AMBIENT, 1.7f)),
            Map.entry(EntityType.DROWNED, new Voice(SoundEvents.DROWNED_AMBIENT, 1.7f)),
            Map.entry(EntityType.ZOMBIFIED_PIGLIN, new Voice(SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, 1.3f)),
            Map.entry(EntityType.SKELETON, new Voice(SoundEvents.SKELETON_AMBIENT, 1.6f)),
            Map.entry(EntityType.STRAY, new Voice(SoundEvents.STRAY_AMBIENT, 1.6f)),
            Map.entry(EntityType.BOGGED, new Voice(SoundEvents.BOGGED_AMBIENT, 1.6f)),
            Map.entry(EntityType.WITHER_SKELETON, new Voice(SoundEvents.WITHER_SKELETON_AMBIENT, 1.3f)),
            Map.entry(EntityType.SPIDER, new Voice(SoundEvents.SPIDER_AMBIENT, 1.6f)),
            Map.entry(EntityType.CAVE_SPIDER, new Voice(SoundEvents.SPIDER_AMBIENT, 1.9f)),
            Map.entry(EntityType.CREEPER, new Voice(SoundEvents.CREEPER_HURT, 1.4f)),
            Map.entry(EntityType.WITCH, new Voice(SoundEvents.WITCH_AMBIENT, 1.4f)),
            Map.entry(EntityType.PILLAGER, new Voice(SoundEvents.PILLAGER_AMBIENT, 1.4f)),
            Map.entry(EntityType.VINDICATOR, new Voice(SoundEvents.VINDICATOR_AMBIENT, 1.4f)),
            Map.entry(EntityType.PIGLIN, new Voice(SoundEvents.PIGLIN_ANGRY, 1.2f)),
            Map.entry(EntityType.PIGLIN_BRUTE, new Voice(SoundEvents.PIGLIN_BRUTE_ANGRY, 0.9f)),
            Map.entry(EntityType.HOGLIN, new Voice(SoundEvents.HOGLIN_ANGRY, 1.2f)),
            Map.entry(EntityType.ZOGLIN, new Voice(SoundEvents.ZOGLIN_ANGRY, 1.2f)),
            Map.entry(EntityType.ENDERMAN, new Voice(SoundEvents.ENDERMAN_AMBIENT, 1.6f)),
            Map.entry(EntityType.ENDERMITE, new Voice(SoundEvents.ENDERMITE_AMBIENT, 1.5f)),
            Map.entry(EntityType.SILVERFISH, new Voice(SoundEvents.SILVERFISH_AMBIENT, 1.5f)),
            Map.entry(EntityType.RAVAGER, new Voice(SoundEvents.RAVAGER_AMBIENT, 1.3f)),
            Map.entry(EntityType.BLAZE, new Voice(SoundEvents.BLAZE_AMBIENT, 1.5f)));
    private static final float YOUNGER = 0.3f;

    private FoeSounds() {
    }

    static void warn(Mob mob, Blow blow) {
        SoundEvent own = mob instanceof MakesBlows m ? m.blowSound(blow) : null;
        Voice voice = own != null ? new Voice(own, 1) : VOICES.get(mob.getType());
        if (voice != null) {
            float pitch = voice.pitch + (mob.isBaby() ? YOUNGER : 0) + (mob.getRandom().nextFloat() - 0.5f) * 0.1f;
            play(mob, voice.sound, 0.9f, pitch);
        } else if (blow.power() == BlowPower.NORMAL) {
            play(mob, SoundEvents.PLAYER_ATTACK_WEAK, 1, 0.6f);
        }
        switch (blow.power()) {
            case STRONG -> play(mob, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.2f, 0.6f);
            case UNSTOPPABLE -> play(mob, SoundEvents.BELL_BLOCK, 1.4f, 1.9f);
            case MAGIC -> play(mob, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.1f, 1.5f);
            default -> { }
        }
    }

    /** It has just found somebody out. */
    static void breathesIn(Mob mob) {
        speak(mob, 1.2f, 0.25f);
    }

    static void shouts(Mob mob) {
        speak(mob, 2, -0.6f);
    }

    private static void speak(Mob mob, float volume, float higher) {
        Voice voice = VOICES.get(mob.getType());
        if (voice == null) {
            mob.playAmbientSound();
        } else {
            play(mob, voice.sound, volume, voice.pitch + higher + (mob.isBaby() ? YOUNGER : 0));
        }
    }

    static void swing(Mob mob) {
        play(mob, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, Math.clamp(1.5f - mob.getBbWidth() * 0.6f, 0.5f, 1.4f));
    }

    static void drawBow(Mob mob) {
        play(mob, SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.2f, 1.5f);
    }

    static void stagger(LivingEntity entity) {
        entity.level().playSound(null, entity, SoundEvents.PLAYER_ATTACK_NODAMAGE, entity.getSoundSource(), 1, 0.5f);
    }

    private static void play(Mob mob, @Nullable SoundEvent sound, float volume, float pitch) {
        if (sound != null) {
            mob.level().playSound(null, mob, sound, mob.getSoundSource(), volume, pitch);
        }
    }

    private static void play(Mob mob, Holder<SoundEvent> sound, float volume, float pitch) {
        play(mob, sound.value(), volume, pitch);
    }
}
