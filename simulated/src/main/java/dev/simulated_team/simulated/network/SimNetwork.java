package dev.simulated_team.simulated.network;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Forge 47 transport for the payload contracts retained from the 1.21 source.
 *
 * <p>The 1.21 mod declares every packet as a {@link CustomPacketPayload} with a static
 * {@code Type} and a {@link StreamCodec}; NeoForge's payload registrar wires them up. Forge
 * 1.20.1 only offers {@link SimpleChannel}, which registers by class, so this class keeps the
 * upstream shape on the packet side and only translates at the transport boundary. Packets are
 * therefore diffable against upstream even though they travel over a different wire registry.</p>
 */
public final class SimNetwork {
    private static final String DEFAULT_PROTOCOL_VERSION = "0.1";
    private static final Map<CustomPacketPayload.Type<?>, SimNetwork> CHANNELS_BY_TYPE = new ConcurrentHashMap<>();

    private final SimpleChannel channel;
    private int nextDiscriminator;

    private SimNetwork(final SimpleChannel channel) {
        this.channel = channel;
    }

    public static SimNetwork create(final String modId, final String protocolVersion) {
        // Every module owns exactly one channel: "<modid>:payloads". Forge keys channels by name,
        // so the mod id has to be part of the name or the second module to load (aeronautics,
        // offroad) would crash the game with "Channel already registered".
        final SimpleChannel channel = NetworkRegistry.newSimpleChannel(
                ResourceLocation.fromNamespaceAndPath(modId, "payloads"),
                () -> protocolVersion,
                protocolVersion::equals,
                protocolVersion::equals);
        return new SimNetwork(channel);
    }

    public static SimNetwork create() {
        return create(Simulated.MOD_ID, DEFAULT_PROTOCOL_VERSION);
    }

    public SimpleChannel channel() {
        return this.channel;
    }

    public <P extends CustomPacketPayload> void registerServerbound(
            final CustomPacketPayload.Type<P> type,
            final Class<P> packetClass,
            final StreamCodec<? super FriendlyByteBuf, P> codec,
            final BiConsumer<P, ServerPacketContext> handler) {
        this.register(type, packetClass, codec, handler, NetworkDirection.PLAY_TO_SERVER, true);
    }

    public <P extends CustomPacketPayload> void registerClientbound(
            final CustomPacketPayload.Type<P> type,
            final Class<P> packetClass,
            final StreamCodec<? super FriendlyByteBuf, P> codec,
            final BiConsumer<P, ClientPacketContext> handler) {
        this.register(type, packetClass, codec, handler, NetworkDirection.PLAY_TO_CLIENT, false);
    }

    private <P extends CustomPacketPayload, C> void register(
            final CustomPacketPayload.Type<P> type,
            final Class<P> packetClass,
            final StreamCodec<? super FriendlyByteBuf, P> codec,
            final BiConsumer<P, C> handler,
            final NetworkDirection direction,
            final boolean serverbound) {
        final SimNetwork previous = CHANNELS_BY_TYPE.putIfAbsent(type, this);
        if (previous != null) {
            throw new IllegalStateException("Duplicate packet registration: " + type.id());
        }

        final int discriminator = this.nextDiscriminator++;
        this.channel.registerMessage(discriminator, packetClass,
                (packet, buffer) -> codec.encode(buffer, packet),
                codec::decode,
                (packet, contextSupplier) -> {
                    final NetworkEvent.Context context = contextSupplier.get();
                    context.enqueueWork(() -> {
                        if (serverbound) {
                            final ServerPlayer sender = context.getSender();
                            if (sender == null) {
                                throw new IllegalStateException("Serverbound packet without a sender: " + type.id());
                            }
                            @SuppressWarnings("unchecked")
                            final BiConsumer<P, ServerPacketContext> serverHandler = (BiConsumer<P, ServerPacketContext>) handler;
                            serverHandler.accept(packet, new ServerPacketContext(sender, sender.serverLevel()));
                        } else {
                            @SuppressWarnings("unchecked")
                            final BiConsumer<P, ClientPacketContext> clientHandler = (BiConsumer<P, ClientPacketContext>) handler;
                            clientHandler.accept(packet, dev.simulated_team.simulated.client.network.ClientPacketContextFactory.create());
                        }
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(direction));
    }

    /**
     * @return the channel a payload was registered on, so shared helpers never have to know
     * whether a payload still travels over the legacy channel.
     */
    public static SimpleChannel channelFor(final CustomPacketPayload payload) {
        final SimNetwork network = CHANNELS_BY_TYPE.get(payload.type());
        if (network == null) {
            throw new IllegalStateException("Packet type is not registered: " + payload.type().id());
        }
        return network.channel;
    }

    public static boolean isRegistered(final CustomPacketPayload payload) {
        return CHANNELS_BY_TYPE.containsKey(payload.type());
    }

    public static void sendToServer(final CustomPacketPayload payload) {
        channelFor(payload).sendToServer(payload);
    }

    public static void sendToPlayer(final ServerPlayer player, final CustomPacketPayload payload) {
        channelFor(payload).send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    public static void sendToTrackingEntity(final Entity entity, final CustomPacketPayload payload) {
        channelFor(payload).send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), payload);
    }

    public static void sendToTrackingEntityAndSelf(final Entity entity, final CustomPacketPayload payload) {
        channelFor(payload).send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), payload);
    }

    public static void sendToTrackingBlockEntity(final BlockEntity blockEntity, final CustomPacketPayload payload) {
        if (blockEntity.getLevel() instanceof final ServerLevel level) {
            sendToTrackingChunk(level, blockEntity.getBlockPos(), payload);
        }
    }

    public static void sendToTrackingChunk(final ServerLevel level, final net.minecraft.core.BlockPos pos,
                                           final CustomPacketPayload payload) {
        channelFor(payload).send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), payload);
    }

    public static void sendToAll(final MinecraftServer server, final CustomPacketPayload payload) {
        channelFor(payload).send(PacketDistributor.ALL.noArg(), payload);
    }

    /**
     * Vanilla packet form of a payload, used when several payloads have to travel as one bundle.
     */
    @SuppressWarnings("unchecked")
    public static Packet<ClientGamePacketListener> toClientboundPacket(final CustomPacketPayload payload) {
        return (Packet<ClientGamePacketListener>) channelFor(payload)
                .toVanillaPacket(payload, NetworkDirection.PLAY_TO_CLIENT);
    }

    public static void sendBundle(final net.minecraft.server.level.ServerPlayer player,
                                  final CustomPacketPayload... payloads) {
        if (payloads.length == 0) {
            return;
        }
        if (payloads.length == 1) {
            sendToPlayer(player, payloads[0]);
            return;
        }

        final List<Packet<ClientGamePacketListener>> packets = new ArrayList<>(payloads.length);
        for (final CustomPacketPayload payload : payloads) {
            packets.add(toClientboundPacket(payload));
        }
        player.connection.send(new ClientboundBundlePacket(packets));
    }
}
