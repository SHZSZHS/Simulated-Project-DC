package dev.simulated_team.simulated.network.packets;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.spring.SpringBlock;
import dev.simulated_team.simulated.content.blocks.spring.SpringBlockEntity;
import dev.simulated_team.simulated.content.items.spring.SpringItem;
import dev.simulated_team.simulated.content.items.spring.SpringItemHandler;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.SimReachHelper;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public record PlaceSpringPacket(BlockPos parentPos, BlockPos childPos, Direction parentFacing,
                                Direction childFacing, InteractionHand hand) implements CustomPacketPayload {
    public static final String ID = Simulated.MOD_ID + ":place_spring";

    public static final CustomPacketPayload.Type<PlaceSpringPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("place_spring"));

    public static final StreamCodec<FriendlyByteBuf, PlaceSpringPacket> CODEC =
            StreamCodec.ofMember(PlaceSpringPacket::encode, PlaceSpringPacket::decode);

    public static void encode(final PlaceSpringPacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.parentPos());
        buf.writeBlockPos(packet.childPos());
        buf.writeEnum(packet.parentFacing());
        buf.writeEnum(packet.childFacing());
        buf.writeEnum(packet.hand());
    }

    public static PlaceSpringPacket decode(final FriendlyByteBuf buf) {
        return new PlaceSpringPacket(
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
        final BlockPos parentRelative = this.parentPos().relative(this.parentFacing());
        final BlockPos childRelative = this.childPos().relative(this.childFacing());

        if (!SimReachHelper.canInteractWith(player, childRelative, 4)) {
            return;
        }

        final ItemStack spring = player.getItemInHand(this.hand());
        final double distanceSquared = Sable.HELPER.distanceSquaredWithSubLevels(
                level, parentRelative.getCenter(), childRelative.getCenter());
        if (!(spring.getItem() instanceof SpringItem)
                || distanceSquared > (SpringItemHandler.MAX_LENGTH + 1) * (SpringItemHandler.MAX_LENGTH + 1)) {
            return;
        }

        if (!level.getBlockState(parentRelative).is(BlockTags.REPLACEABLE)
                || !level.getBlockState(childRelative).is(BlockTags.REPLACEABLE)) {
            return;
        }

        final SpringBlockEntity controllerSpring = addSpring(
                level, parentRelative, childRelative, this.parentFacing(), true, (float) distanceSquared);
        final SpringBlockEntity partnerSpring = addSpring(
                level, childRelative, parentRelative, this.childFacing(), false, (float) distanceSquared);

        if (controllerSpring == null || partnerSpring == null) {
            level.destroyBlock(parentRelative, true, player);
            level.destroyBlock(childRelative, true, player);
            return;
        }

        final double distance = Mth.clamp((float) (Math.sqrt(distanceSquared) + 1), 1.0F, (float) SpringItemHandler.MAX_LENGTH);
        controllerSpring.setDesiredLength(distance);
        partnerSpring.setDesiredLength(distance);

        player.awardStat(Stats.ITEM_USED.get(spring.getItem()));
        if (!player.getAbilities().instabuild) {
            spring.shrink(1);
        }
    }

    private static SpringBlockEntity addSpring(final Level level, final BlockPos placedPos, final BlockPos childPos,
                                                final Direction facing, final boolean controller, final float distance) {
        final BlockState newState = SimBlocks.SPRING.getDefaultState();
        if (level.setBlockAndUpdate(placedPos, newState.setValue(SpringBlock.FACING, facing))) {
            final SpringBlockEntity blockEntity = (SpringBlockEntity) level.getBlockEntity(placedPos);
            if (blockEntity == null) {
                return null;
            }

            blockEntity.setController(controller);
            final SubLevel subLevel = Sable.HELPER.getContaining(level, childPos);
            blockEntity.setPartnerPos(childPos, subLevel != null ? subLevel.getUniqueId() : null);
            blockEntity.notifyUpdate();
            return blockEntity;
        }
        return null;
    }
}
