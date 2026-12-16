package dev.simulated_team.simulated.network.packets.linked_typewriter;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterEntries;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public record TypewriterSaveKeyToItemPacket(InteractionHand hand, LinkedTypewriterEntries.KeyboardEntry entry) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TypewriterSaveKeyToItemPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("linked_typewriter_bind_item"));

    public static final StreamCodec<FriendlyByteBuf, TypewriterSaveKeyToItemPacket> CODEC =
            StreamCodec.ofMember(TypewriterSaveKeyToItemPacket::encode, TypewriterSaveKeyToItemPacket::decode);

    public static void encode(final TypewriterSaveKeyToItemPacket packet, final FriendlyByteBuf buf) {
        buf.writeEnum(packet.hand());
        buf.writeItem(packet.entry().getFirstFrequency().getStack());
        buf.writeItem(packet.entry().getSecondFrequency().getStack());
        buf.writeVarInt(packet.entry().glfwKeyCode);
    }

    public static TypewriterSaveKeyToItemPacket decode(final FriendlyByteBuf buf) {
        final InteractionHand hand = buf.readEnum(InteractionHand.class);
        final ItemStack first = buf.readItem();
        final ItemStack second = buf.readItem();
        final int key = buf.readVarInt();
        return new TypewriterSaveKeyToItemPacket(hand,
                LinkedTypewriterEntries.KeyboardEntry.createFromCodec(first, second, key));
    }

    public void handle(final ServerPacketContext context) {
        final ServerPlayer player = context.player();
        final ItemStack item = player.getItemInHand(this.hand);
        if (!item.is(SimBlocks.LINKED_TYPEWRITER.get().asItem())) return;

        final CompoundTag currentTag = item.getOrCreateTagElement("BlockEntityTag");
        final CompoundTag entryTag = new CompoundTag();
        entryTag.put("FirstItem", this.entry.getFirstAsItemStack().save(new CompoundTag()));
        entryTag.put("SecondItem", this.entry.getSecondAsItemStack().save(new CompoundTag()));
        entryTag.putInt("GLFWKey", this.entry.getGLFWKeyCode());
        final ListTag keys = currentTag.getList("Keys", Tag.TAG_COMPOUND);
        boolean alreadyPresent = false;
        for (int i = 0; i < keys.size(); i++) {
            final CompoundTag key = keys.getCompound(i);
            if (key.getInt("GLFWKey") == this.entry.glfwKeyCode) {
                keys.set(i, entryTag);
                alreadyPresent = true;
                break;
            }
        }
        if (!alreadyPresent) keys.add(entryTag);
        currentTag.put("Keys", keys);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
