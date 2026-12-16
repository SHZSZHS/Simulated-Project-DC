package dev.simulated_team.simulated.network.packets.helpers;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public abstract class SimBlockEntityConfigurationPacket<T extends SmartBlockEntity> implements CustomPacketPayload {
    private final BlockPos pos;

    protected SimBlockEntityConfigurationPacket(final BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    protected final void writeBase(final FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
    }

    protected static BlockPos readBase(final FriendlyByteBuf buf) {
        return buf.readBlockPos();
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null) {
            return;
        }

        final Level world = player.level();
        if (!world.isLoaded(this.pos)) {
            return;
        }

        if (player.distanceToSqr(Vec3.atBottomCenterOf(this.pos)) > this.maxRangeSqr()) {
            return;
        }

        final BlockEntity checkedBlockEntity = world.getBlockEntity(this.pos);
        if (!this.blockEntityClass().isInstance(checkedBlockEntity)) {
            return;
        }

        final T blockEntity = this.blockEntityClass().cast(checkedBlockEntity);
        this.applySettings(player, blockEntity);

        if (!this.causeUpdate()) {
            return;
        }

        blockEntity.sendData();
        blockEntity.setChanged();
    }

    protected abstract Class<T> blockEntityClass();

    protected int maxRangeSqr() {
        return 20;
    }

    protected boolean causeUpdate() {
        return true;
    }

    protected abstract void applySettings(ServerPlayer player, T blockEntity);
}
