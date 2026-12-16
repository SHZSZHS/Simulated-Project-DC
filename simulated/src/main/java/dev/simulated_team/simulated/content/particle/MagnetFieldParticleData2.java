package dev.simulated_team.simulated.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.foundation.particle.ICustomParticleDataWithSprite;
import dev.simulated_team.simulated.index.SimParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public class MagnetFieldParticleData2 implements ParticleOptions, ICustomParticleDataWithSprite<MagnetFieldParticleData2> {
    //public static final MapCodec<MagnetFieldParticleData2> CODEC = RecordCodecBuilder.mapCodec((i) -> {
    //    return i.group(Codec.BOOL.fieldOf("negative").forGetter((p) -> {
    //        return p.negative;
    //    })).apply(i, MagnetFieldParticleData2::new);
    //});

    public static final MapCodec<MagnetFieldParticleData2> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vec3.CODEC.fieldOf("previous_offset").forGetter(p -> p.previousOffset),
            Vec3.CODEC.fieldOf("next_offset").forGetter(p -> p.nextOffset),
            Codec.BOOL.fieldOf("negative").forGetter(p -> p.negative),
            Codec.INT.fieldOf("timeUntilEnd").forGetter(p -> p.timeUntilEnd)
    ).apply(instance, MagnetFieldParticleData2::new));
    // TODO(1.20.1 port): 1.20.1 ParticleOptions needs a network/command deserializer as well as writeToNetwork/writeToString.
    public static final ParticleOptions.Deserializer<MagnetFieldParticleData2> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public MagnetFieldParticleData2 fromCommand(final ParticleType<MagnetFieldParticleData2> type, final StringReader reader) throws CommandSyntaxException {
            final Vec3 previousOffset = new Vec3(reader.readDouble(), reader.readDouble(), reader.readDouble());
            final Vec3 nextOffset = new Vec3(reader.readDouble(), reader.readDouble(), reader.readDouble());
            return new MagnetFieldParticleData2(previousOffset, nextOffset, reader.readBoolean(), reader.readInt());
        }

        @Override
        public MagnetFieldParticleData2 fromNetwork(final ParticleType<MagnetFieldParticleData2> type, final FriendlyByteBuf buffer) {
            final Vec3 previousOffset = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
            final Vec3 nextOffset = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
            return new MagnetFieldParticleData2(previousOffset, nextOffset, buffer.readBoolean(), buffer.readInt());
        }
    };
    Vec3 previousOffset;
    Vec3 nextOffset;
    private boolean negative;
    private int timeUntilEnd;

    public MagnetFieldParticleData2(final Vec3 previousOffset, final Vec3 nextOffset, final boolean negative, final int timeUntilEnd) {
        this.negative = negative;
        this.previousOffset = previousOffset;
        this.nextOffset = nextOffset;
        this.timeUntilEnd = timeUntilEnd;
    }

    public MagnetFieldParticleData2() {
        this(Vec3.ZERO, Vec3.ZERO, false, 0);
    }

    public ParticleType<?> getType() {
        return SimParticleTypes.MAGNET_FIELD2.get();
    }

    @Override
    public void writeToNetwork(final FriendlyByteBuf buffer) {
        final Vec3 previous = this.previousOffset == null ? Vec3.ZERO : this.previousOffset;
        final Vec3 next = this.nextOffset == null ? Vec3.ZERO : this.nextOffset;
        buffer.writeDouble(previous.x);
        buffer.writeDouble(previous.y);
        buffer.writeDouble(previous.z);
        buffer.writeDouble(next.x);
        buffer.writeDouble(next.y);
        buffer.writeDouble(next.z);
        buffer.writeBoolean(this.negative);
        buffer.writeInt(this.timeUntilEnd);
    }

    @Override
    public String writeToString() {
        final Vec3 previous = this.previousOffset == null ? Vec3.ZERO : this.previousOffset;
        final Vec3 next = this.nextOffset == null ? Vec3.ZERO : this.nextOffset;
        return String.format(Locale.ROOT, "%s %f %f %f %f %f %f %b %d",
                SimParticleTypes.MAGNET_FIELD2.name().toLowerCase(Locale.ROOT),
                previous.x, previous.y, previous.z, next.x, next.y, next.z, this.negative, this.timeUntilEnd);
    }

    @Override
    public ParticleOptions.Deserializer<MagnetFieldParticleData2> getDeserializer() {
        return DESERIALIZER;
    }

    public Codec<MagnetFieldParticleData2> getCodec(final ParticleType<MagnetFieldParticleData2> type) {
        return CODEC.codec();
    }

    public ParticleEngine.SpriteParticleRegistration<MagnetFieldParticleData2> getMetaFactory() {
        return MagnetFieldParticle2.Factory::new;
    }

    public boolean isNegative() {
        return this.negative;
    }

    public int getTimeUntilEnd()
    {
        return this.timeUntilEnd;
    }

    public void setNegative(final boolean negative) {
        this.negative = negative;
    }
}
