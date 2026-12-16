package dev.eriksonn.aeronautics.neoforge.events;

import dev.eriksonn.aeronautics.events.AeronauticsClientEvents;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client-side game-bus listeners, registered explicitly from
 * {@link dev.eriksonn.aeronautics.neoforge.AeronauticsNeoForgeClient#register}.
 *
 * <p>1.21.1 relied on {@code @EventBusSubscriber} (NeoForge's automatic discovery). Here the class
 * is also discoverable through that annotation, so keeping the annotation *and* the explicit
 * registration made every listener run twice; the explicit registration is kept because it does not
 * depend on the annotation scanner.
 */
public class AeroNeoForgeClientEvents {

    // TODO(1.20.1 port): NeoForge has ClientTickEvent.Pre/Post; Forge 1.20.1 exposes a single
    // ClientTickEvent with a Phase.
    @SubscribeEvent
    public static void clientTick(final TickEvent.ClientTickEvent event) {
        AeronauticsClientEvents.clientLevelTick(event.phase == TickEvent.Phase.END);
    }
}
