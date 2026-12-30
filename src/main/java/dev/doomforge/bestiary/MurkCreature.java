package dev.doomforge.bestiary;

import dev.doomforge.bestiary.core.Creature;
import dev.doomforge.config.BestiaryConfig;
import dev.doomforge.foe.HasSenses;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.core.SenseKind;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;

/** What the four creatures of the fog share: their numbers and that daylight means nothing to them. */
public abstract class MurkCreature extends Monster implements MakesBlows, HasSenses {
    private final Creature creature;

    protected MurkCreature(EntityType<? extends MurkCreature> type, Level level, Creature creature) {
        super(type, level);
        this.creature = creature;
        xpReward = creature.experience();
    }

    static AttributeSupplier.Builder attributes(Creature creature) {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, creature.health())
                .add(Attributes.ARMOR, creature.armor())
                .add(Attributes.ATTACK_DAMAGE, creature.damage())
                .add(Attributes.MOVEMENT_SPEED, creature.speed())
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            @Nullable SpawnGroupData group) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, group);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BestiaryConfig.health(creature));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BestiaryConfig.damage(creature));
        setHealth(getMaxHealth());
        return out;
    }

    /** They walk in the light as they do in the dark. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0;
    }

    @Override
    public SenseKind senses() {
        return SenseKind.MURK;
    }

    protected void say(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, this, sound, getSoundSource(), volume, pitch + (random.nextFloat() - 0.5f) * 0.1f);
    }
}
