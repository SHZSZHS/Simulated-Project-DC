package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.altitude_sensor.AltitudeSensorBlockEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.network.packets.helpers.SimBlockEntityConfigurationPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public class ConfigureAltitudeSensorPacket extends SimBlockEntityConfigurationPacket<AltitudeSensorBlockEntity> {
    public static final CustomPacketPayload.Type<ConfigureAltitudeSensorPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("configure_altitude_sensor"));

    public static final StreamCodec<FriendlyByteBuf, ConfigureAltitudeSensorPacket> CODEC =
            StreamCodec.ofMember(ConfigureAltitudeSensorPacket::encode, ConfigureAltitudeSensorPacket::decode);

    private final float highSignal;
    private final float lowSignal;

    public ConfigureAltitudeSensorPacket(final BlockPos pos, final float highSignal, final float lowSignal) {
        super(pos);
        this.highSignal = Mth.clamp(highSignal, 0.0f, 1.0f);
        this.lowSignal = Mth.clamp(lowSignal, 0.0f, 1.0f);
    }

    public static void encode(final ConfigureAltitudeSensorPacket packet, final FriendlyByteBuf buf) {
        packet.writeBase(buf);
        buf.writeFloat(packet.highSignal);
        buf.writeFloat(packet.lowSignal);
    }

    public static ConfigureAltitudeSensorPacket decode(final FriendlyByteBuf buf) {
        return new ConfigureAltitudeSensorPacket(
                readBase(buf),
                buf.readFloat(),
                buf.readFloat()
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    protected Class<AltitudeSensorBlockEntity> blockEntityClass() {
        return AltitudeSensorBlockEntity.class;
    }

    @Override
    protected void applySettings(final ServerPlayer serverPlayer, final AltitudeSensorBlockEntity be) {
        be.highSignal = this.highSignal;
        be.lowSignal = this.lowSignal;
        be.notifyUpdate();
    }
}
