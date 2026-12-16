package dev.ryanhcode.offroad.network;

import dev.ryanhcode.offroad.network.borehead_bearing.ClientboundMultiMiningSync;
import dev.simulated_team.simulated.network.SimNetwork;

/**
 * Offroad payload registration.
 *
 * <p>Offroad owns its own {@link SimNetwork} channel ({@code offroad:payloads}); payloads are
 * registered exactly like NeoForge's payload registrar does on 1.21.</p>
 */
public final class OffroadPacketManager {
	public static final String PROTOCOL_VERSION = "0.1";

	public static final SimNetwork INSTANCE = SimNetwork.create("offroad", PROTOCOL_VERSION);

	private OffroadPacketManager() {
	}

	public static void init() {
		INSTANCE.registerClientbound(ClientboundMultiMiningSync.TYPE, ClientboundMultiMiningSync.class,
				ClientboundMultiMiningSync.CODEC,
				(packet, context) -> OffroadClientPacketDispatcher.handleMultiMining(packet));
	}
}
