package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.network.codec.StreamCodec;
import foundry.veil.api.network.handler.ClientPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

public class PlungerLauncherShootPacket implements CustomPacketPayload {
    public static final String ID = Simulated.MOD_ID + ":plunger_launcher_shoot";

    public static final CustomPacketPayload.Type<PlungerLauncherShootPacket> TYPE =
            new CustomPacketPayload.Type<>(Simulated.path("plunger_launcher_shoot"));

    public static final StreamCodec<FriendlyByteBuf, PlungerLauncherShootPacket> CODEC =
            StreamCodec.ofMember(PlungerLauncherShootPacket::encode, PlungerLauncherShootPacket::decode);

    private final InteractionHand hand;

    public PlungerLauncherShootPacket(final InteractionHand hand) {
        this.hand = hand;
    }

    public InteractionHand hand() {
        return this.hand;
    }

    public static void encode(final PlungerLauncherShootPacket packet, final FriendlyByteBuf buf) {
        buf.writeEnum(packet.hand);
    }

    public static PlungerLauncherShootPacket decode(final FriendlyByteBuf buf) {
        return new PlungerLauncherShootPacket(buf.readEnum(InteractionHand.class));
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ClientPacketContext context) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            dev.simulated_team.simulated.client.network.SimClientPacketDispatcher.handlePlungerShoot(this);
        }
    }
}
