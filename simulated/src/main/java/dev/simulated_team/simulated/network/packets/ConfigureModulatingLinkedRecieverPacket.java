package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.modulating_receiver.ModulatingLinkedReceiverBlockEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.network.packets.helpers.SimBlockEntityConfigurationPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class ConfigureModulatingLinkedRecieverPacket extends SimBlockEntityConfigurationPacket<ModulatingLinkedReceiverBlockEntity> {
    public static final CustomPacketPayload.Type<ConfigureModulatingLinkedRecieverPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("configure_modulating_linked_reciever"));

    public static final StreamCodec<FriendlyByteBuf, ConfigureModulatingLinkedRecieverPacket> CODEC =
            StreamCodec.ofMember(ConfigureModulatingLinkedRecieverPacket::encode, ConfigureModulatingLinkedRecieverPacket::decode);

    private final int minRange;
    private final int maxRange;

    public ConfigureModulatingLinkedRecieverPacket(final BlockPos pos, final int minRange, final int maxRange) {
        super(pos);
        this.minRange = minRange;
        this.maxRange = maxRange;
    }

    public int getMinRange() {
        return this.minRange;
    }

    public int getMaxRange() {
        return this.maxRange;
    }

    public static void encode(final ConfigureModulatingLinkedRecieverPacket packet, final FriendlyByteBuf buf) {
        packet.writeBase(buf);
        buf.writeInt(packet.minRange);
        buf.writeInt(packet.maxRange);
    }

    public static ConfigureModulatingLinkedRecieverPacket decode(final FriendlyByteBuf buf) {
        return new ConfigureModulatingLinkedRecieverPacket(
                readBase(buf),
                buf.readInt(),
                buf.readInt()
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    protected Class<ModulatingLinkedReceiverBlockEntity> blockEntityClass() {
        return ModulatingLinkedReceiverBlockEntity.class;
    }

    @Override
    protected void applySettings(final ServerPlayer serverPlayer, final ModulatingLinkedReceiverBlockEntity be) {
        be.minRange = this.minRange;
        be.maxRange = this.maxRange;
        be.notifyUpdate();
    }
}
