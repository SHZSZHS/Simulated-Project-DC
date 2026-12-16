package dev.simulated_team.simulated.forge.service;

import dev.simulated_team.simulated.service.SimEntityDataSerialization;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ForgeSimEntityDataSerialization implements SimEntityDataSerialization {

    private static final DeferredRegister<EntityDataSerializer<?>> REGISTER = DeferredRegister.create(ForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, "simulated");

    public static void register(final IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }

    @Override
    public <A, T extends EntityDataSerializer<A>> void registerDataSerializer(final String name, final T serializer) {
        REGISTER.register(name, () -> serializer);
    }
}
