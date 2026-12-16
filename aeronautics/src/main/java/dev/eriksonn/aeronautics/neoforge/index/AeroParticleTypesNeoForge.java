package dev.eriksonn.aeronautics.neoforge.index;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroParticleTypes;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.registries.DeferredRegister;

public class AeroParticleTypesNeoForge {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.PARTICLE_TYPE, Aeronautics.MOD_ID);

    public static void registerEventListeners(final IEventBus modEventBus) {
        for (final AeroParticleTypes type : AeroParticleTypes.values()) {
            final String name = CreateLang.asId(type.name());
            PARTICLE_TYPES.register(name, type::get);
        }

        PARTICLE_TYPES.register(modEventBus);
    }

    /**
     * Forge 1.20.1: {@link RegisterParticleProvidersEvent} lives in the client-only event package, and
     * resolving it pulls in {@code net.minecraft.client.particle.ParticleEngine}. Adding the listener
     * from the common mod constructor therefore kills the dedicated server with
     * "Attempted to load class net/minecraft/client/particle/ParticleEngine for invalid dist
     * DEDICATED_SERVER". Install it from client initialisation instead.
     */
    public static void registerClientProviders(final IEventBus modEventBus) {
        modEventBus.addListener(AeroParticleTypesNeoForge::registerParticleProviders);
    }

    public static void registerParticleProviders(final RegisterParticleProvidersEvent event) {
        AeroParticleTypes.registerClientParticles((x) -> {
            //noinspection rawtypes,unchecked
            x.getTypeFactory().get().register((ParticleType) x.getObject(), event);
        });
    }

}



