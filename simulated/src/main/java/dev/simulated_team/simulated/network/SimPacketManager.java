package dev.simulated_team.simulated.network;

import dev.simulated_team.simulated.network.packets.AssemblePacket;
import dev.simulated_team.simulated.network.packets.BlockEntityObservedPacket;
import dev.simulated_team.simulated.network.packets.ConfigureAltitudeSensorPacket;
import dev.simulated_team.simulated.network.packets.ConfigureModulatingLinkedRecieverPacket;
import dev.simulated_team.simulated.network.packets.PlaceMergingGluePacket;
import dev.simulated_team.simulated.network.packets.PlaceSpringPacket;
import dev.simulated_team.simulated.network.packets.PlungerLauncherShootPacket;
import dev.simulated_team.simulated.network.packets.RopeBreakPacket;
import dev.simulated_team.simulated.network.packets.RopeRidingPacket;
import dev.simulated_team.simulated.network.packets.SteeringWheelPacket;
import dev.simulated_team.simulated.network.packets.ThrottleLeverSignalPacket;
import dev.simulated_team.simulated.network.packets.UpdatePlayerUsingHandlePacket;
import dev.simulated_team.simulated.network.packets.contraption_diagram.DiagramDataPacket;
import dev.simulated_team.simulated.network.packets.contraption_diagram.DiagramOpenPacket;
import dev.simulated_team.simulated.network.packets.contraption_diagram.DiagramSaveConfigPacket;
import dev.simulated_team.simulated.network.packets.contraption_diagram.RequestDiagramDataPacket;
import dev.simulated_team.simulated.network.packets.end_sea.ClientboundEndSeaPacket;
import dev.simulated_team.simulated.network.packets.handle.ClientboundPlayersHoldingHandlePacket;
import dev.simulated_team.simulated.network.packets.honey_glue.HoneyGlueChangeBoundsPacket;
import dev.simulated_team.simulated.network.packets.honey_glue.HoneyGlueSpawnPacket;
import dev.simulated_team.simulated.network.packets.honey_glue.HoneyGlueSyncBoundsPacket;
import dev.simulated_team.simulated.network.packets.linked_typewriter.TypewriterDisconnectUser;
import dev.simulated_team.simulated.network.packets.linked_typewriter.TypewriterKeyInteractionPacket;
import dev.simulated_team.simulated.network.packets.linked_typewriter.TypewriterKeySavePacket;
import dev.simulated_team.simulated.network.packets.linked_typewriter.TypewriterMenuModifySlots;
import dev.simulated_team.simulated.network.packets.linked_typewriter.TypewriterSaveKeyToItemPacket;
import dev.simulated_team.simulated.network.packets.lodestone_compass.UpdateClientLodestonePositionPacket;
import dev.simulated_team.simulated.network.packets.name_plate.NameplateChangeNamePacket;
import dev.simulated_team.simulated.network.packets.physics_assembler.PhysicsAssemblerFailedPacket;
import dev.simulated_team.simulated.network.packets.physics_assembler.PhysicsAssemblerFlickAndHoldLeverPacket;
import dev.simulated_team.simulated.network.packets.physics_staff.PhysicsStaffActionPacket;
import dev.simulated_team.simulated.network.packets.physics_staff.PhysicsStaffBeamPacket;
import dev.simulated_team.simulated.network.packets.physics_staff.PhysicsStaffDragPacket;
import dev.simulated_team.simulated.network.packets.physics_staff.PhysicsStaffDragSessionsPacket;
import dev.simulated_team.simulated.network.packets.physics_staff.PhysicsStaffLocksPacket;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeDataPacket;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeStoppedPacket;

/**
 * Registers every Simulated payload on {@link SimNetwork}.
 *
 * <p>Each payload keeps the upstream shape (static {@code Type}, static {@code StreamCodec},
 * instance {@code handle(context)}), so adding or reordering registrations only ever touches
 * this file — the same role NeoForge's payload registrar plays on 1.21.</p>
 */
public final class SimPacketManager {
    public static final SimNetwork INSTANCE = SimNetwork.create();

    private SimPacketManager() {
    }

    public static void init() {
        // Server -> client
        INSTANCE.registerClientbound(ClientboundPlayersHoldingHandlePacket.TYPE, ClientboundPlayersHoldingHandlePacket.class,
                ClientboundPlayersHoldingHandlePacket.CODEC, ClientboundPlayersHoldingHandlePacket::handle);
        INSTANCE.registerClientbound(ClientboundRopeDataPacket.TYPE, ClientboundRopeDataPacket.class,
                ClientboundRopeDataPacket.CODEC, ClientboundRopeDataPacket::handle);
        INSTANCE.registerClientbound(ClientboundRopeStoppedPacket.TYPE, ClientboundRopeStoppedPacket.class,
                ClientboundRopeStoppedPacket.CODEC, ClientboundRopeStoppedPacket::handle);
        INSTANCE.registerClientbound(PhysicsStaffBeamPacket.TYPE, PhysicsStaffBeamPacket.class,
                PhysicsStaffBeamPacket.CODEC, PhysicsStaffBeamPacket::handle);
        INSTANCE.registerClientbound(PhysicsStaffDragSessionsPacket.TYPE, PhysicsStaffDragSessionsPacket.class,
                PhysicsStaffDragSessionsPacket.CODEC, PhysicsStaffDragSessionsPacket::handle);
        INSTANCE.registerClientbound(PhysicsStaffLocksPacket.TYPE, PhysicsStaffLocksPacket.class,
                PhysicsStaffLocksPacket.CODEC, PhysicsStaffLocksPacket::handle);
        INSTANCE.registerClientbound(PlungerLauncherShootPacket.TYPE, PlungerLauncherShootPacket.class,
                PlungerLauncherShootPacket.CODEC, PlungerLauncherShootPacket::handle);
        INSTANCE.registerClientbound(UpdateClientLodestonePositionPacket.TYPE, UpdateClientLodestonePositionPacket.class,
                UpdateClientLodestonePositionPacket.CODEC, UpdateClientLodestonePositionPacket::handle);
        INSTANCE.registerClientbound(ClientboundEndSeaPacket.TYPE, ClientboundEndSeaPacket.class,
                ClientboundEndSeaPacket.CODEC, ClientboundEndSeaPacket::handle);
        INSTANCE.registerClientbound(DiagramDataPacket.TYPE, DiagramDataPacket.class,
                DiagramDataPacket.CODEC, DiagramDataPacket::handle);
        INSTANCE.registerClientbound(DiagramOpenPacket.TYPE, DiagramOpenPacket.class,
                DiagramOpenPacket.CODEC, DiagramOpenPacket::handle);
        INSTANCE.registerClientbound(HoneyGlueSyncBoundsPacket.TYPE, HoneyGlueSyncBoundsPacket.class,
                HoneyGlueSyncBoundsPacket.CODEC, HoneyGlueSyncBoundsPacket::handle);
        INSTANCE.registerClientbound(PhysicsAssemblerFailedPacket.TYPE, PhysicsAssemblerFailedPacket.class,
                PhysicsAssemblerFailedPacket.CODEC, PhysicsAssemblerFailedPacket::handle);
        INSTANCE.registerClientbound(PhysicsAssemblerFlickAndHoldLeverPacket.TYPE, PhysicsAssemblerFlickAndHoldLeverPacket.class,
                PhysicsAssemblerFlickAndHoldLeverPacket.CODEC, PhysicsAssemblerFlickAndHoldLeverPacket::handle);

        // Client -> server
        INSTANCE.registerServerbound(AssemblePacket.TYPE, AssemblePacket.class,
                AssemblePacket.CODEC, AssemblePacket::handle);
        INSTANCE.registerServerbound(RopeBreakPacket.TYPE, RopeBreakPacket.class,
                RopeBreakPacket.CODEC, RopeBreakPacket::handle);
        INSTANCE.registerServerbound(RopeRidingPacket.TYPE, RopeRidingPacket.class,
                RopeRidingPacket.CODEC, RopeRidingPacket::handle);
        INSTANCE.registerServerbound(PlaceMergingGluePacket.TYPE, PlaceMergingGluePacket.class,
                PlaceMergingGluePacket.CODEC, PlaceMergingGluePacket::handle);
        INSTANCE.registerServerbound(PlaceSpringPacket.TYPE, PlaceSpringPacket.class,
                PlaceSpringPacket.CODEC, PlaceSpringPacket::handle);
        INSTANCE.registerServerbound(ThrottleLeverSignalPacket.TYPE, ThrottleLeverSignalPacket.class,
                ThrottleLeverSignalPacket.CODEC, ThrottleLeverSignalPacket::handle);
        INSTANCE.registerServerbound(SteeringWheelPacket.TYPE, SteeringWheelPacket.class,
                SteeringWheelPacket.CODEC, SteeringWheelPacket::handle);
        INSTANCE.registerServerbound(UpdatePlayerUsingHandlePacket.TYPE, UpdatePlayerUsingHandlePacket.class,
                UpdatePlayerUsingHandlePacket.CODEC, UpdatePlayerUsingHandlePacket::handle);
        INSTANCE.registerServerbound(BlockEntityObservedPacket.TYPE, BlockEntityObservedPacket.class,
                BlockEntityObservedPacket.CODEC, BlockEntityObservedPacket::handle);
        INSTANCE.registerServerbound(ConfigureAltitudeSensorPacket.TYPE, ConfigureAltitudeSensorPacket.class,
                ConfigureAltitudeSensorPacket.CODEC, ConfigureAltitudeSensorPacket::handle);
        INSTANCE.registerServerbound(ConfigureModulatingLinkedRecieverPacket.TYPE, ConfigureModulatingLinkedRecieverPacket.class,
                ConfigureModulatingLinkedRecieverPacket.CODEC, ConfigureModulatingLinkedRecieverPacket::handle);
        INSTANCE.registerServerbound(PhysicsStaffActionPacket.TYPE, PhysicsStaffActionPacket.class,
                PhysicsStaffActionPacket.CODEC, PhysicsStaffActionPacket::handle);
        INSTANCE.registerServerbound(PhysicsStaffDragPacket.TYPE, PhysicsStaffDragPacket.class,
                PhysicsStaffDragPacket.CODEC, PhysicsStaffDragPacket::handle);
        INSTANCE.registerServerbound(HoneyGlueSpawnPacket.TYPE, HoneyGlueSpawnPacket.class,
                HoneyGlueSpawnPacket.CODEC, HoneyGlueSpawnPacket::handle);
        INSTANCE.registerServerbound(HoneyGlueChangeBoundsPacket.TYPE, HoneyGlueChangeBoundsPacket.class,
                HoneyGlueChangeBoundsPacket.CODEC, HoneyGlueChangeBoundsPacket::handle);
        INSTANCE.registerServerbound(NameplateChangeNamePacket.TYPE, NameplateChangeNamePacket.class,
                NameplateChangeNamePacket.CODEC, NameplateChangeNamePacket::handle);
        INSTANCE.registerServerbound(TypewriterDisconnectUser.TYPE, TypewriterDisconnectUser.class,
                TypewriterDisconnectUser.CODEC, TypewriterDisconnectUser::handle);
        INSTANCE.registerServerbound(TypewriterKeyInteractionPacket.TYPE, TypewriterKeyInteractionPacket.class,
                TypewriterKeyInteractionPacket.CODEC, TypewriterKeyInteractionPacket::handle);
        INSTANCE.registerServerbound(TypewriterKeySavePacket.TYPE, TypewriterKeySavePacket.class,
                TypewriterKeySavePacket.CODEC, TypewriterKeySavePacket::handle);
        INSTANCE.registerServerbound(TypewriterSaveKeyToItemPacket.TYPE, TypewriterSaveKeyToItemPacket.class,
                TypewriterSaveKeyToItemPacket.CODEC, TypewriterSaveKeyToItemPacket::handle);
        INSTANCE.registerServerbound(TypewriterMenuModifySlots.TYPE, TypewriterMenuModifySlots.class,
                TypewriterMenuModifySlots.CODEC, TypewriterMenuModifySlots::handle);
        INSTANCE.registerServerbound(RequestDiagramDataPacket.TYPE, RequestDiagramDataPacket.class,
                RequestDiagramDataPacket.CODEC, RequestDiagramDataPacket::handle);
        INSTANCE.registerServerbound(DiagramSaveConfigPacket.TYPE, DiagramSaveConfigPacket.class,
                DiagramSaveConfigPacket.CODEC, DiagramSaveConfigPacket::handle);
    }
}
