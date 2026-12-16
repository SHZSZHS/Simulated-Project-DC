package dev.eriksonn.aeronautics.network;

import dev.eriksonn.aeronautics.network.packets.LevititeCatalystCrystallizationPacket;
import dev.simulated_team.simulated.network.SimNetwork;

/**
 * 1.20.1 replacement for Veil's payload manager.
 *
 * <p>Aeronautics owns its own {@link SimNetwork} channel ({@code aeronautics:payloads}) and registers
 * payloads exactly like NeoForge's payload registrar does on 1.21: one {@code (Type, StreamCodec,
 * handler)} triple per packet.</p>
 */
public final class AeroPacketManager {
	public static final String PROTOCOL_VERSION = "0.1";

	public static final SimNetwork INSTANCE = SimNetwork.create("aeronautics", PROTOCOL_VERSION);

	private AeroPacketManager() {
	}

	public static void init() {
		INSTANCE.registerServerbound(LevititeCatalystCrystallizationPacket.TYPE,
				LevititeCatalystCrystallizationPacket.class,
				LevititeCatalystCrystallizationPacket.CODEC,
				LevititeCatalystCrystallizationPacket::handle);
	}
}
