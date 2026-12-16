package dev.eriksonn.aeronautics.network.packets;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.api.levitite_blend_crystallization.CrystalPropagationContext;
import dev.eriksonn.aeronautics.api.levitite_blend_crystallization.LevititeBlendHelper;
import dev.eriksonn.aeronautics.index.AeroLevititeBlendPropagationContexts;
import dev.eriksonn.aeronautics.index.AeroTags;
import dev.eriksonn.aeronautics.util.CatalyzerHelper;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public record LevititeCatalystCrystallizationPacket(BlockPos pos, InteractionHand hand) implements CustomPacketPayload {
	public static final Type<LevititeCatalystCrystallizationPacket> TYPE = new Type<>(Aeronautics.path("levitite_blend_crystallize"));

	public static final StreamCodec<FriendlyByteBuf, LevititeCatalystCrystallizationPacket> CODEC =
			StreamCodec.of(LevititeCatalystCrystallizationPacket::writeToBuf, LevititeCatalystCrystallizationPacket::readFromBuf);

	// TODO(1.20.1 port): 1.21 uses StreamCodec; Forge 1.20.1 serialises through FriendlyByteBuf.
	public static void writeToBuf(final FriendlyByteBuf buffer, final LevititeCatalystCrystallizationPacket packet) {
		buffer.writeBlockPos(packet.pos());
		buffer.writeEnum(packet.hand());
	}

	public static LevititeCatalystCrystallizationPacket readFromBuf(final FriendlyByteBuf buffer) {
		return new LevititeCatalystCrystallizationPacket(buffer.readBlockPos(), buffer.readEnum(InteractionHand.class));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public void handle(final ServerPacketContext context) {
		final ServerPlayer player = context.player();
		final ServerLevel level = player.serverLevel();

		final ItemStack item = player.getItemInHand(this.hand);

		if (!CatalyzerHelper.isCatalyzer(item) || !level.isLoaded(this.pos)) {
			return;
		}

		if (!item.is(AeroTags.ItemTags.LEVITITE_CATALYZER_NO_CONSUME)) {
			if (item.isDamageableItem()) {
				item.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(this.hand));
			} else if (item.isStackable() && !context.player().isCreative()) {
				item.shrink(1);
			}
		}
		player.swing(this.hand);
		final CrystalPropagationContext itemContext = item.is(AeroTags.ItemTags.LEVITITE_SOUL_CATALYZER) ?
				AeroLevititeBlendPropagationContexts.SOUL_CONTEXT.get() :
				AeroLevititeBlendPropagationContexts.STANDARD_CONTEXT.get();
		LevititeBlendHelper.addLevititeBlendTicker(level, this.pos, false, false,
				itemContext.getContextForSpread(level, this.pos)
		);
	}
}



