package dev.simulated_team.simulated.network.packets.honey_glue;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueEntity;
import dev.simulated_team.simulated.content.entities.honey_glue.HoneyGlueMaxSizing;
import dev.simulated_team.simulated.data.advancements.SimAdvancements;
import dev.simulated_team.simulated.index.SimEntityTypes;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.index.SimSoundEvents;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public record HoneyGlueSpawnPacket(BlockPos from, BlockPos to) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<HoneyGlueSpawnPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("honey_glue_spawn"));

    public static final StreamCodec<FriendlyByteBuf, HoneyGlueSpawnPacket> CODEC =
            StreamCodec.ofMember(HoneyGlueSpawnPacket::writeToBuf, HoneyGlueSpawnPacket::readFromBuf);

    public static void writeToBuf(final HoneyGlueSpawnPacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.from);
        buf.writeBlockPos(packet.to);
    }

    public static HoneyGlueSpawnPacket readFromBuf(final FriendlyByteBuf buf) {
        return new HoneyGlueSpawnPacket(buf.readBlockPos(), buf.readBlockPos());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private InteractionHand getHoneyGlueHand(final Player player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(SimItems.HONEY_GLUE.get()) ? InteractionHand.MAIN_HAND :
                player.getItemInHand(InteractionHand.OFF_HAND).is(SimItems.HONEY_GLUE.get()) ? InteractionHand.OFF_HAND :
                        null;
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        assert player != null;

        final InteractionHand hand = this.getHoneyGlueHand(player);

        if (hand == null)
            return;

        // TODO(1.20.1 port): AABB.encapsulatingFullBlocks is 1.21+; build the same box manually
        final AABB newBounds = new AABB(
                Math.min(this.from.getX(), this.to.getX()),
                Math.min(this.from.getY(), this.to.getY()),
                Math.min(this.from.getZ(), this.to.getZ()),
                Math.max(this.from.getX(), this.to.getX()) + 1,
                Math.max(this.from.getY(), this.to.getY()) + 1,
                Math.max(this.from.getZ(), this.to.getZ()) + 1);
        final Pair<Boolean, String> pair = HoneyGlueMaxSizing.checkBounds(newBounds);

        if (pair.getFirst()) {
            final ServerLevel level = (ServerLevel) context.level();
            assert level != null;

            level.playSound(player, this.to, SimSoundEvents.HONEY_ADDED.event(), SoundSource.BLOCKS, 0.5f, 0.95f);
            level.playSound(player, this.to, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.75f, 1.0f);

            final ItemStack honeyGlueItem = player.getItemInHand(hand);
            honeyGlueItem.hurtAndBreak(1, player, (item) -> {});

            final HoneyGlueEntity entity = SimEntityTypes.HONEY_GLUE.create(level);
            assert entity != null;

            // 1.20.1: setBounds() only mutates the server entity. Clients learn the box through
            // HoneyGlueSyncBoundsPacket, which only setBoundsAndSync() sends — without it the client kept
            // the default zero-size box and the confirmed region was invisible (and never hovered).
            entity.setBoundsAndSync(newBounds);
            level.addFreshEntity(entity);
            entity.spawnParticles();

            player.awardStat(Stats.ITEM_USED.get(honeyGlueItem.getItem()));
            SimAdvancements.NOT_GONNA_SUGARCOAT_IT.awardTo(player);
        }
    }
}
