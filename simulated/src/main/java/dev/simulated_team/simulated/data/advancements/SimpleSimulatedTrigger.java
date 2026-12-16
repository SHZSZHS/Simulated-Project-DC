package dev.simulated_team.simulated.data.advancements;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

public class SimpleSimulatedTrigger extends SimulatedCriterionTriggerBase<SimulatedCriterionTriggerBase.Instance> {
    public SimpleSimulatedTrigger(final ResourceLocation id) {
        super(id);
    }

    public void trigger(final ServerPlayer player) {
        super.trigger(player, null);
    }

    public Instance instance() {
        return new Instance(this.getId());
    }

    // 1.20.1: CriterionTrigger is JSON based (codecs were introduced in 1.20.2+)
    @Override
    public SimulatedCriterionTriggerBase.Instance createInstance(final JsonObject json, final DeserializationContext context) {
        return new Instance(this.getId());
    }

    public static class Instance extends SimulatedCriterionTriggerBase.Instance {

        public Instance(final ResourceLocation id) {
            super(id);
        }

        @Override
        public ResourceLocation getCriterion() {
            return this.getId();
        }

        @Override
        public JsonObject serializeToJson(final SerializationContext context) {
            return new JsonObject();
        }

        @Override
        protected boolean test(@Nullable final List<Supplier<Object>> suppliers) {
            return true;
        }

    }
}
