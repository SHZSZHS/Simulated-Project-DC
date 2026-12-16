package dev.simulated_team.simulated.network.packets.physics_assembler;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlockEntity;
import dev.simulated_team.simulated.index.SimSoundEvents;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record PhysicsAssemblerFailedPacket(BlockPos pos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhysicsAssemblerFailedPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("physics_assembler_failed"));

    public static final StreamCodec<FriendlyByteBuf, PhysicsAssemblerFailedPacket> CODEC =
            StreamCodec.ofMember(PhysicsAssemblerFailedPacket::encode, PhysicsAssemblerFailedPacket::decode);

    public static void encode(final PhysicsAssemblerFailedPacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
    }

    public static PhysicsAssemblerFailedPacket decode(final FriendlyByteBuf buf) {
        return new PhysicsAssemblerFailedPacket(buf.readBlockPos());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handleAssemblerFailed(this);
        }
    }

    public void handle(final Level level, final Player player) {

        assert level != null;

        if (level.getBlockEntity(this.pos) instanceof final PhysicsAssemblerBlockEntity blockEntity) {
            blockEntity.clientFlickLeverTo(Sable.HELPER.getContaining(level, this.pos) != null);
            blockEntity.setClientHoldLeverInPlace(false);
            SimSoundEvents.ASSEMBLER_FAIL.playAt(level, this.pos, 1.0f, 1.0f, false);
        }
    }
}
