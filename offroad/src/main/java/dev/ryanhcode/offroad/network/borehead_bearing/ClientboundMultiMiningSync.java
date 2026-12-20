package dev.ryanhcode.offroad.network.borehead_bearing;

import dev.ryanhcode.offroad.Offroad;
import dev.ryanhcode.offroad.handlers.server.MultiMiningServerManager.BlockBreakingData;
import dev.ryanhcode.offroad.network.OffroadClientPacketDispatcher;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * A packet specialized for converting server side {@link dev.ryanhcode.offroad.handlers.server.MultiMiningServerManager.BlockBreakingData server block breaking data} into {@link InboundBlockBreakingData inbound block breaking data}
 */
public final class ClientboundMultiMiningSync implements CustomPacketPayload {

    public static final Type<ClientboundMultiMiningSync> TYPE = new Type<>(Offroad.path("borehead_sync_blocks"));

    public static final StreamCodec<FriendlyByteBuf, ClientboundMultiMiningSync> CODEC =
            StreamCodec.of(ClientboundMultiMiningSync::writeToBuf, ClientboundMultiMiningSync::readFromBuf);

    // TODO(1.20.1 port): 1.21 uses StreamCodec; Forge 1.20.1 serialises through FriendlyByteBuf.
    public static void writeToBuf(final FriendlyByteBuf buf, final ClientboundMultiMiningSync packet) {
        packet.write(buf);
    }

    public static ClientboundMultiMiningSync readFromBuf(final FriendlyByteBuf buf) {
        return read(buf);
    }

    private int breakingID;

    public final Map<BlockPos, BlockBreakingData> inData;

    private final Map<BlockPos, InboundBlockBreakingData> clientInData;

    private ClientboundMultiMiningSync(final Map<BlockPos, BlockBreakingData> inData, final Map<BlockPos, InboundBlockBreakingData> outData) {
        this.inData = inData;
        this.clientInData = outData;
    }

    /**
     * The main way to create this packet.
     *
     * @return An instance that only contains the outData collection.
     */
    public static ClientboundMultiMiningSync serverOutboundData(final int id) {
        final ClientboundMultiMiningSync syncPacket = new ClientboundMultiMiningSync(new Object2ObjectOpenHashMap<>(), null);
        syncPacket.breakingID = id;

        return syncPacket;
    }

    @ApiStatus.Internal
    private static ClientboundMultiMiningSync clientInboundData() {
        return new ClientboundMultiMiningSync(null, new Object2ObjectOpenHashMap<>());
    }

    private void write(final FriendlyByteBuf buf) {
        buf.writeInt(this.breakingID);

        buf.writeInt(this.inData.size());
        for (final Map.Entry<BlockPos, BlockBreakingData> set : this.inData.entrySet()) {
            buf.writeBlockPos(set.getKey());
            set.getValue().clientAimedSerialization(buf);
        }
    }

    private static ClientboundMultiMiningSync read(final FriendlyByteBuf buf) {
        final ClientboundMultiMiningSync clientSidePacket = clientInboundData();
        clientSidePacket.breakingID = buf.readInt();

        final int size = buf.readInt();
        for (int i = 0; i < size; i++) {
            final BlockPos pos = buf.readBlockPos();

            final boolean invalid = buf.readBoolean();
            final float destroyProgress = invalid ? 0 : buf.readByte();

            clientSidePacket.clientInData.put(pos, new InboundBlockBreakingData(invalid, destroyProgress));
        }

        return clientSidePacket;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle() {
        if (!FMLEnvironment.dist.isClient() || this.clientInData == null) {
            return;
        }

        OffroadClientPacketDispatcher.handleMultiMining(this);
    }

    @ApiStatus.Internal
    public Map<BlockPos, InboundBlockBreakingData> clientInData() {
        return this.clientInData;
    }

    public int breakingID() {
        return this.breakingID;
    }

    /**
     * Client-neutral representation of one entry in the inbound mining update.
     */
    public record InboundBlockBreakingData(boolean invalid, float destroyProgress) {
    }
}
