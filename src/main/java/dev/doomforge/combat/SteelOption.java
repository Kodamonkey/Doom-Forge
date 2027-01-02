package dev.doomforge.combat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import org.joml.Vector3f;

/**
 * With the new core: steel met steel in front of somebody, and the light of it goes where they go.
 *
 * @param holder who held the blade up, by entity id
 * @param at     where, from their feet and as they look: to their left, up and ahead
 */
public record SteelOption(int holder, Vector3f at, Kind kind) implements ParticleOptions {
    /** What is seen of it: a flash, or null, and the sparks that fly off. */
    public enum Kind {
        PARRY(CombatParticles.PARRY_FLASH, CombatParticles.SPARK, 10, 0.05, 0.28), PERFECT(CombatParticles.PARRY_FLASH, CombatParticles.WHITE_SPARK, 8, 0.05, 0.28),
        BLOCK(null, CombatParticles.SPARK, 7, 0.05, 0.18), BREAK(CombatParticles.BREAK_FLASH, CombatParticles.SPARK, 16, 0.1, 0.3);

        @Nullable
        private final Supplier<SimpleParticleType> flash;
        private final Supplier<SimpleParticleType> sparks;
        private final int count;
        private final double spread;
        private final double speed;

        Kind(@Nullable Supplier<SimpleParticleType> flash, Supplier<SimpleParticleType> sparks, int count, double spread, double speed) {
            this.flash = flash;
            this.sparks = sparks;
            this.count = count;
            this.spread = spread;
            this.speed = speed;
        }

        @Nullable
        public SimpleParticleType flash() { return flash == null ? null : flash.get(); }

        public SimpleParticleType sparks() { return sparks.get(); }

        public int count() { return count; }

        public double spread() { return spread; }

        public double speed() { return speed; }

        private static Kind byId(int id) { return values()[Math.floorMod(id, values().length)]; }
    }

    private static final Codec<Kind> KIND = Codec.intRange(0, Kind.values().length - 1).xmap(Kind::byId, Kind::ordinal);

    @Override
    public ParticleType<SteelOption> getType() { return CombatParticles.STEEL.get(); }

    static final class Type extends ParticleType<SteelOption> {
        private static final MapCodec<SteelOption> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("holder").forGetter(SteelOption::holder),
                ExtraCodecs.VECTOR3F.fieldOf("at").forGetter(SteelOption::at), KIND.fieldOf("kind").forGetter(SteelOption::kind)).apply(i, SteelOption::new));
        private static final StreamCodec<ByteBuf, SteelOption> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT, SteelOption::holder,
                ByteBufCodecs.VECTOR3F, SteelOption::at, ByteBufCodecs.idMapper(Kind::byId, Kind::ordinal), SteelOption::kind, SteelOption::new);

        Type() { super(true); }

        @Override
        public MapCodec<SteelOption> codec() { return CODEC; }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, SteelOption> streamCodec() { return STREAM; }
    }
}
