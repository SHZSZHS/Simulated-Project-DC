package dev.simulated_team.simulated.compat.computercraft.wired;

import dev.simulated_team.simulated.content.blocks.docking_connector.DockingConnectorBlockEntity;
import dev.simulated_team.simulated.service.SimPlatformService;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public interface DockingConnectorWiredElement {

    void connect(DockingConnectorWiredElement other);

    void disconnect(DockingConnectorWiredElement other);

    void remove();

    static DockingConnectorWiredElement create(final DockingConnectorBlockEntity blockEntity) {
        return NoopDockingConnectorWiredElement.INSTANCE;
    }
}
