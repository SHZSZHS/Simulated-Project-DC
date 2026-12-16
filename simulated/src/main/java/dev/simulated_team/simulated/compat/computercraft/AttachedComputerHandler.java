package dev.simulated_team.simulated.compat.computercraft;

/**
 * Core-side no-op ComputerCraft attachment handler.
 * The real ComputerCraft implementation is compiled only when the optional
 * ComputerCraft compatibility sources are enabled.
 */
public class AttachedComputerHandler {
    public void attach(final Object computer) {
    }

    public void detach(final Object computer) {
    }

    public void queueEvent(final String event, final Object... args) {
    }
}
