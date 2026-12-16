package net.minecraft.network.protocol.common.custom;

import net.minecraft.resources.ResourceLocation;

/** Minimal compatibility type for upstream 1.21 payload classes kept during the 1.20.1 port. */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
