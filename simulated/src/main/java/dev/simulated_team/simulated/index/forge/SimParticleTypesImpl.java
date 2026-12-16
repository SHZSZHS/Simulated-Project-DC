package dev.simulated_team.simulated.index.forge;

import com.simibubi.create.foundation.utility.CreateLang;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.index.SimParticleTypes;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.registries.DeferredRegister;

public class SimParticleTypesImpl {

    // TODO(1.20.1 port): Forge 1.20.1 的 DeferredRegister 需要 ResourceKey，不能用 BuiltInRegistries 的 Registry 对象
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Simulated.MOD_ID);

    public static void register(final IEventBus modEventBus) {
        for (final SimParticleTypes type : SimParticleTypes.values()) {
            final String name = CreateLang.asId(type.name());
            PARTICLE_TYPES.register(name, () -> {
                return type.get();
            });
        }

        PARTICLE_TYPES.register(modEventBus);
    }

    /**
     * Forge 1.20.1: {@link RegisterParticleProvidersEvent} is client-only, so this hook must only be
     * installed from client initialisation (see SimulatedForgeClient) or the dedicated server dies
     * with "Attempted to load class ... for invalid dist DEDICATED_SERVER".
     */
    public static void registerClientProviders(final IEventBus modEventBus) {
        modEventBus.addListener(SimParticleTypesImpl::registerParticleProviders);
    }

    public static void registerParticleProviders(final RegisterParticleProvidersEvent event) {
        SimParticleTypes.registerClientParticles((x) -> {
            x.getTypeFactory().get().register((ParticleType) x.getObject(), event);
        });
    }
}

