package dev.simulated_team.simulated.network.packets.linked_typewriter;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.screen.LinkedTypewriterMenuCommon;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record TypewriterMenuModifySlots(ItemStack first, ItemStack second) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TypewriterMenuModifySlots> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("entry_modify"));

    public static final StreamCodec<FriendlyByteBuf, TypewriterMenuModifySlots> CODEC =
            StreamCodec.ofMember(TypewriterMenuModifySlots::encode, TypewriterMenuModifySlots::decode);

    public static void encode(final TypewriterMenuModifySlots packet, final FriendlyByteBuf buf) {
        buf.writeItem(packet.first());
        buf.writeItem(packet.second());
    }

    public static TypewriterMenuModifySlots decode(final FriendlyByteBuf buf) {
        return new TypewriterMenuModifySlots(buf.readItem(), buf.readItem());
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();

        if (player.containerMenu instanceof final LinkedTypewriterMenuCommon menu) {
            menu.ghostInventory.setStackInSlot(0, this.first);
            menu.ghostInventory.setStackInSlot(1, this.second);
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
