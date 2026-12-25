package dev.doomforge.murk.net;

import dev.doomforge.DoomForge;
import dev.doomforge.murk.MurkView;
import dev.doomforge.murk.core.Blotch;
import dev.doomforge.murk.core.BreathTuning;
import dev.doomforge.murk.core.Clearings;
import dev.doomforge.murk.core.Clearings.Spot;
import dev.doomforge.murk.core.FieldShape;
import dev.doomforge.murk.core.Mist;
import dev.doomforge.murk.core.MurkField;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: everything it needs to work out by itself where the fog of the Overworld is and what it does. Sent whole
 * each time: it changes when somebody places a lantern, not every tick.
 */
public record MurkViewPayload(MurkView view) implements CustomPacketPayload {
    private enum Kind { NONE, FIELD, BLOTCH }

    public static final Type<MurkViewPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "murk_view"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MurkViewPayload> STREAM_CODEC =
            StreamCodec.of(MurkViewPayload::write, MurkViewPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, MurkViewPayload payload) {
        MurkView view = payload.view;
        buf.writeBoolean(view.golden());
        buf.writeBoolean(view.enabled());
        buf.writeVarInt(view.breath().maxTicks());
        buf.writeVarInt(view.breath().refillTicks());
        buf.writeVarInt(view.breath().hurtEvery());
        if (view.mist() instanceof MurkField f) {
            buf.writeEnum(Kind.FIELD);
            buf.writeLong(f.seed());
            buf.writeDouble(f.spawnX());
            buf.writeDouble(f.spawnZ());
            buf.writeDouble(f.shape().share());
            buf.writeVarInt(f.shape().safeRadius());
            buf.writeInt(f.shape().floor());
            buf.writeInt(f.shape().top());
        } else if (view.mist() instanceof Blotch b) {
            buf.writeEnum(Kind.BLOTCH);
            buf.writeDouble(b.x());
            buf.writeDouble(b.z());
            buf.writeDouble(b.radius());
            buf.writeDouble(b.floor());
            buf.writeDouble(b.top());
        } else {
            buf.writeEnum(Kind.NONE);
        }
        buf.writeCollection(view.clearings().spots(), (b, s) -> {
            b.writeInt(s.x());
            b.writeInt(s.y());
            b.writeInt(s.z());
            b.writeVarInt(s.radius());
            b.writeBoolean(s.lasting());
        });
    }

    private static MurkViewPayload read(RegistryFriendlyByteBuf buf) {
        boolean golden = buf.readBoolean();
        boolean enabled = buf.readBoolean();
        BreathTuning breath = new BreathTuning(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        Mist mist = switch (buf.readEnum(Kind.class)) {
            case NONE -> null;
            case FIELD -> {
                long seed = buf.readLong();
                double x = buf.readDouble();
                double z = buf.readDouble();
                FieldShape shape = new FieldShape(buf.readDouble(), buf.readVarInt(), buf.readInt(), buf.readInt());
                yield new MurkField(seed, shape, x, z);
            }
            case BLOTCH -> new Blotch(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble());
        };
        return new MurkViewPayload(new MurkView(mist, new Clearings(buf.readList(
                b -> new Spot(b.readInt(), b.readInt(), b.readInt(), b.readVarInt(), b.readBoolean()))), golden,
                enabled, breath));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
