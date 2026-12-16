package dev.eriksonn.aeronautics.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.particle.ICustomParticleDataWithSprite;
import dev.eriksonn.aeronautics.index.AeroParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

public class AirPoofParticleData implements ParticleOptions, ICustomParticleDataWithSprite<AirPoofParticleData> {
    public static final AirPoofParticleData INSTANCE = new AirPoofParticleData();
    private static final MapCodec<AirPoofParticleData> CODEC = MapCodec.unit(INSTANCE);

    // TODO(1.20.1 port): 1.20.1 ParticleOptions still needs a command/network deserializer
    // (1.21 replaced it with StreamCodec).
    public static final ParticleOptions.Deserializer<AirPoofParticleData> DESERIALIZER =
            new ParticleOptions.Deserializer<>() {
                @Override
                public AirPoofParticleData fromCommand(final ParticleType<AirPoofParticleData> type,
                                                       final StringReader reader) throws CommandSyntaxException {
                    return INSTANCE;
                }

                @Override
                public AirPoofParticleData fromNetwork(final ParticleType<AirPoofParticleData> type,
                                                       final FriendlyByteBuf buffer) {
                    return INSTANCE;
                }
            };

    private AirPoofParticleData() {
    }

    @Override
    public ParticleEngine.SpriteParticleRegistration<AirPoofParticleData> getMetaFactory() {
        return AirPoofParticle.Factory::new;
    }

    @Override
    public com.mojang.serialization.Codec<AirPoofParticleData> getCodec(final ParticleType<AirPoofParticleData> type) {
        return CODEC.codec();
    }

    @Override
    public ParticleType<?> getType() {
        return AeroParticleTypes.AIR_POOF.get();
    }

    @Override
    public void writeToNetwork(final FriendlyByteBuf buffer) {
    }

    @Override
    public String writeToString() {
        return "aeronautics:air_poof";
    }

    @Override
    public ParticleOptions.Deserializer<AirPoofParticleData> getDeserializer() {
        return DESERIALIZER;
    }
}

