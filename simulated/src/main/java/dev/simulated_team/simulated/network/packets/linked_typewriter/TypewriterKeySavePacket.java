package dev.simulated_team.simulated.network.packets.linked_typewriter;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterEntries;
import dev.simulated_team.simulated.data.advancements.SimAdvancements;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import dev.simulated_team.simulated.util.SimReachHelper;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public record TypewriterKeySavePacket(Map<Integer, LinkedTypewriterEntries.KeyboardEntry> changedKeys, BlockPos pos,
                                      boolean clearAll) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TypewriterKeySavePacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("linked_typewriter_save"));

    public static final StreamCodec<FriendlyByteBuf, TypewriterKeySavePacket> CODEC =
            StreamCodec.ofMember(TypewriterKeySavePacket::encode, TypewriterKeySavePacket::decode);

    public TypewriterKeySavePacket(final LinkedTypewriterEntries keys, final BlockPos pos, final boolean clearAll) {
        this(keys.getKeyMap(), pos, clearAll);
    }

    // Linked typewriter (entries are KeyboardEntry = two link frequencies + a GLFW key code).
    public static void encode(final TypewriterKeySavePacket packet, final FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos());
        buf.writeBoolean(packet.clearAll());
        buf.writeVarInt(packet.changedKeys().size());
        for (final Map.Entry<Integer, LinkedTypewriterEntries.KeyboardEntry> entry : packet.changedKeys().entrySet()) {
            buf.writeVarInt(entry.getKey());
            buf.writeItem(entry.getValue().getFirstFrequency().getStack());
            buf.writeItem(entry.getValue().getSecondFrequency().getStack());
            buf.writeVarInt(entry.getValue().glfwKeyCode);
        }
    }

    public static TypewriterKeySavePacket decode(final FriendlyByteBuf buf) {
        final BlockPos pos = buf.readBlockPos();
        final boolean clearAll = buf.readBoolean();
        final int size = buf.readVarInt();
        final Map<Integer, LinkedTypewriterEntries.KeyboardEntry> keys = new HashMap<>();
        for (int i = 0; i < size; i++) {
            final int index = buf.readVarInt();
            final ItemStack first = buf.readItem();
            final ItemStack second = buf.readItem();
            final int key = buf.readVarInt();
            keys.put(index, LinkedTypewriterEntries.KeyboardEntry.createFromCodec(first, second, key));
        }
        return new TypewriterKeySavePacket(keys, pos, clearAll);
    }

    public void handle(final ServerPacketContext context) {
        final Level level = context.level();

        if (SimReachHelper.canInteractWith(context.player(), this.pos, 4) &&
                level.getBlockEntity(this.pos) instanceof final LinkedTypewriterBlockEntity lbe) {
            // make sure all entries have a valid pos
            for (final LinkedTypewriterEntries.KeyboardEntry entry : this.changedKeys.values()) {
                entry.setLocation(this.pos);
            }

            lbe.getTypewriterEntries().clearAll();
            if (!this.clearAll) {
                lbe.getTypewriterEntries().addAll(this.changedKeys);
            }

            if (lbe.getTypewriterEntries().getSize() >= 26) {
                SimAdvancements.I_PAID_FOR_THE_WHOLE_TYPEWRITER.awardTo(context.player());
            }

            lbe.setChanged();
            lbe.sendData();
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
