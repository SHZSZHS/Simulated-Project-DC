package dev.simulated_team.simulated.network.packets;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.merging_glue.MergingGlueBlock;
import dev.simulated_team.simulated.content.blocks.merging_glue.MergingGlueBlockEntity;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.index.SimTags;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.service.SimConfigService;
import dev.simulated_team.simulated.util.SimReachHelper;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record PlaceMergingGluePacket(BlockPos parentPos, BlockPos childPos, Direction parentFacing,
                                     Direction childFacing, InteractionHand hand) implements CustomPacketPayload {
    public static final String ID = Simulated.MOD_ID + ":place_merging_glue";

    public static final CustomPacketPayload.Type<PlaceMergingGluePacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("place_merging_glue"));

    public static final StreamCodec<FriendlyByteBuf, PlaceMergingGluePacket> CODEC =
            StreamCodec.ofMember(PlaceMergingGluePacket::encode, PlaceMergingGluePacket::decode);

    public static void encode(final PlaceMergingGluePacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.parentPos());
        buf.writeBlockPos(packet.childPos());
        buf.writeEnum(packet.parentFacing());
        buf.writeEnum(packet.childFacing());
        buf.writeEnum(packet.hand());
    }

    public static PlaceMergingGluePacket decode(final FriendlyByteBuf buf) {
        return new PlaceMergingGluePacket(
                buf.readBlockPos(),
                buf.readBlockPos(),
                buf.readEnum(Direction.class),
                buf.readEnum(Direction.class),
                buf.readEnum(InteractionHand.class)
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        if (player == null) {
            return;
        }

        final Level level = player.level();
        if (!SimReachHelper.canInteractWith(player, this.childPos(), 4)) {
            return;
        }

        final ItemStack glue = player.getItemInHand(this.hand());
        final double distanceSquared = Sable.HELPER.distanceSquaredWithSubLevels(
                level, this.parentPos().getCenter(), this.childPos().getCenter());
        final float mergingGlueRange = SimConfigService.INSTANCE.server().assembly.mergingGlueRange.getF();

        if (!glue.is(SimTags.Items.MERGING_GLUE) || distanceSquared > mergingGlueRange * mergingGlueRange) {
            return;
        }

        final BlockPos parentRelative = this.parentPos().relative(this.parentFacing());
        final BlockPos childRelative = this.childPos().relative(this.childFacing());

        final SubLevel parentSubLevel = Sable.HELPER.getContaining(level, parentRelative);
        final SubLevel childSubLevel = Sable.HELPER.getContaining(level, childRelative);
        if (parentSubLevel == null || childSubLevel == null) {
            return;
        }

        final MergingGlueBlockEntity controller = addMergingGlue(
                level, parentRelative, childRelative, this.parentFacing(), true, (float) distanceSquared);
        final MergingGlueBlockEntity partner = addMergingGlue(
                level, childRelative, parentRelative, this.childFacing(), false, (float) distanceSquared);

        if (controller == null || partner == null) {
            level.setBlockAndUpdate(parentRelative, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(childRelative, Blocks.AIR.defaultBlockState());
            return;
        }

        player.awardStat(Stats.ITEM_USED.get(glue.getItem()));
        controller.startControlling(partner);
    }

    private static MergingGlueBlockEntity addMergingGlue(final Level level, final BlockPos placedPos,
                                                          final BlockPos childPos, final Direction facing,
                                                          final boolean controller, final float distance) {
        final BlockState newState = SimBlocks.MERGING_GLUE.getDefaultState();
        if (level.setBlockAndUpdate(placedPos, newState.setValue(MergingGlueBlock.FACING, facing))) {
            final MergingGlueBlockEntity blockEntity = (MergingGlueBlockEntity) level.getBlockEntity(placedPos);
            if (blockEntity == null) {
                return null;
            }
            blockEntity.setPartnerPos(childPos);
            blockEntity.notifyUpdate();
            return blockEntity;
        }
        return null;
    }
}
