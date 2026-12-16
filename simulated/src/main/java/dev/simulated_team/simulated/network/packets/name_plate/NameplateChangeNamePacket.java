package dev.simulated_team.simulated.network.packets.name_plate;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.nameplate.NameplateBlockEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public record NameplateChangeNamePacket(BlockPos controllerPos, @Nullable String name) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<NameplateChangeNamePacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("nameplate_change_name"));

    public static final StreamCodec<FriendlyByteBuf, NameplateChangeNamePacket> CODEC =
            StreamCodec.ofMember(NameplateChangeNamePacket::encode, NameplateChangeNamePacket::decode);

    public static NameplateChangeNamePacket fromCodec(final BlockPos controllerPos, final Optional<String> name) {
        return new NameplateChangeNamePacket(controllerPos, name.orElse(null));
    }

    public static void encode(final NameplateChangeNamePacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.controllerPos());
        buf.writeBoolean(packet.name() != null);
        if (packet.name() != null) {
            buf.writeUtf(packet.name());
        }
    }

    public static NameplateChangeNamePacket decode(final FriendlyByteBuf buf) {
        return new NameplateChangeNamePacket(buf.readBlockPos(), buf.readBoolean() ? buf.readUtf() : null);
    }

    public void handle(final ServerPacketContext context) {
        final Level level = context.level();
        if (level.isLoaded(this.controllerPos()) &&
                level.getBlockEntity(this.controllerPos()) instanceof final NameplateBlockEntity nbe &&
                nbe.allowsEditing()) {
            nbe.setName(this.name, true, context.player());
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
