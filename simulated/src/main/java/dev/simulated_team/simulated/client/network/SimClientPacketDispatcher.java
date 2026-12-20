package dev.simulated_team.simulated.client.network;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.content.blocks.handle.PlayerHoldingHandleRenderer;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysicsData;
import dev.simulated_team.simulated.content.entities.diagram.DiagramEntity;
import dev.simulated_team.simulated.content.entities.diagram.screen.DiagramScreen;
import dev.simulated_team.simulated.content.items.plunger_launcher.PlungerLauncherItemRenderer;
import dev.simulated_team.simulated.content.navigation_targets.lodestone_compass_compatability.ClientLodestonePositions;
import dev.simulated_team.simulated.network.packets.PlungerLauncherShootPacket;
import dev.simulated_team.simulated.network.packets.contraption_diagram.DiagramDataPacket;
import dev.simulated_team.simulated.network.packets.contraption_diagram.DiagramOpenPacket;
import dev.simulated_team.simulated.network.packets.end_sea.ClientboundEndSeaPacket;
import dev.simulated_team.simulated.network.packets.lodestone_compass.UpdateClientLodestonePositionPacket;
import dev.simulated_team.simulated.network.packets.physics_staff.PhysicsStaffBeamPacket;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.createmod.catnip.data.Pair;
import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

/**
 * Client-only bodies for server-to-client packets.
 *
 * <p>Forge 1.20.1's {@code RuntimeDistCleaner} refuses to load client classes on a dedicated
 * server, and it does so while the packet class itself is verified. Packet classes therefore must
 * not reference client types at all; they delegate here through
 * {@code FMLEnvironment.dist.isClient()} so this class is only ever loaded on the physical client.</p>
 */
public final class SimClientPacketDispatcher {

    private SimClientPacketDispatcher() {
    }

    public static void handlePlayersHoldingHandle(final dev.simulated_team.simulated.network.packets.handle.ClientboundPlayersHoldingHandlePacket packet) {
        PlayerHoldingHandleRenderer.updatePlayerList(packet.uuids());
    }

    public static void handleRopeData(final dev.simulated_team.simulated.network.packets.rope.ClientboundRopeDataPacket packet) {
        SimulatedClientNetworkHandler.handleRopeData(packet);
    }

    public static void handleRopeStopped(final dev.simulated_team.simulated.network.packets.rope.ClientboundRopeStoppedPacket packet) {
        SimulatedClientNetworkHandler.handleRopeStopped(packet);
    }

    public static void handleDiagramData(final DiagramDataPacket packet) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof final DiagramScreen diagramScreen) {
            diagramScreen.updateData(packet);
        }
    }

    public static void handleDiagramOpen(final DiagramOpenPacket packet) {
        final Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        final Entity entity = level.getEntity(packet.entityID());
        if (entity instanceof final DiagramEntity diagram) {
            final SubLevel subLevel = Sable.HELPER.getContaining(diagram);
            if (subLevel != null) {
                DiagramScreen.open(diagram, packet.config(), subLevel);
            }
        }
    }

    public static void handleEndSea(final ClientboundEndSeaPacket packet) {
        Minecraft.getInstance().execute(() -> EndSeaPhysicsData.handleDataPacket(packet));
    }

    public static void handleLodestonePosition(final UpdateClientLodestonePositionPacket packet) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        ClientLodestonePositions.clientPositions.get(level).CLIENT_LODESTONE_MAP.put(packet.id(), packet.sentPosition());
    }

    public static void handlePhysicsStaffBeam(final PhysicsStaffBeamPacket packet) {
        final Entity player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        final Level level = player.level();
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.updateBeam(
                level,
                packet.uuid(),
                Sable.HELPER.projectOutOfSubLevel(level, JOMLConversion.toMojang(packet.start())),
                JOMLConversion.toMojang(packet.end())
        );
    }

    public static void handlePhysicsStaffDragSessions(final ResourceKey<Level> dimension,
                                                       final List<Pair<UUID, Vector3d>> sessions) {
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.setServerDragSessions(dimension, sessions);
    }

    public static void handlePhysicsStaffLocks(final ResourceKey<Level> dimension, final List<UUID> locks) {
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.setLocks(dimension, locks);
    }

    public static void handlePlungerShoot(final PlungerLauncherShootPacket packet) {
        final Entity renderViewEntity = Minecraft.getInstance().getCameraEntity();
        if (renderViewEntity == null) {
            return;
        }
        final Entity player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        final PlungerLauncherItemRenderer.RenderHandler handler = SimulatedClient.PLUNGER_LAUNCHER_RENDER_HANDLER;
        handler.basicShoot(packet.hand());
        handler.playSound(packet.hand(), player.position());
    }
    public static void handleHoneyGlueSync(final dev.simulated_team.simulated.network.packets.honey_glue.HoneyGlueSyncBoundsPacket packet) {
        final net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        final net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (level != null && player != null) {
            packet.handle(level, player);
        }
    }

    public static void handleAssemblerFailed(final dev.simulated_team.simulated.network.packets.physics_assembler.PhysicsAssemblerFailedPacket packet) {
        final net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        final net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (level != null && player != null) {
            packet.handle(level, player);
        }
    }

    public static void handleAssemblerFlick(final dev.simulated_team.simulated.network.packets.physics_assembler.PhysicsAssemblerFlickAndHoldLeverPacket packet) {
        final net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        final net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (level != null && player != null) {
            packet.handle(level, player);
        }
    }
}
