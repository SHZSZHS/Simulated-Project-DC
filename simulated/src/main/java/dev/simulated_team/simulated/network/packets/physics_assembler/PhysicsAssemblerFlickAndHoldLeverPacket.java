package dev.simulated_team.simulated.network.packets.physics_assembler;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlockEntity;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record PhysicsAssemblerFlickAndHoldLeverPacket(BlockPos pos, boolean flicked) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhysicsAssemblerFlickAndHoldLeverPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_assembler_flick_and_hold_lever"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsAssemblerFlickAndHoldLeverPacket> CODEC =
            StreamCodec.ofMember(PhysicsAssemblerFlickAndHoldLeverPacket::encode, PhysicsAssemblerFlickAndHoldLeverPacket::decode);

    public static void encode(final PhysicsAssemblerFlickAndHoldLeverPacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
        buf.writeBoolean(packet.flicked());
    }

    public static PhysicsAssemblerFlickAndHoldLeverPacket decode(final FriendlyByteBuf buf) {
        return new PhysicsAssemblerFlickAndHoldLeverPacket(buf.readBlockPos(), buf.readBoolean());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handleAssemblerFlick(this);
        }
    }

    public void handle(final Level level, final Player player) {

        assert level != null;

        if (level.getBlockEntity(this.pos) instanceof final PhysicsAssemblerBlockEntity blockEntity) {
            blockEntity.clientFlickLeverTo(this.flicked);
            blockEntity.setClientHoldLeverInPlace(true);
        }
    }
}
