package dev.simulated_team.simulated.content.end_sea;

import dev.simulated_team.simulated.content.blocks.void_anchor.VoidAnchorBlockEntity;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** 1.20.1 compatibility stub for the upstream Veil shadow renderer. */
public final class EndSeaShadowRenderer {
    public static final float SHADOW_VOLUME_RADIUS = 128.0f;
    private static final Vector3dc ORIGIN = new Vector3d();

    private EndSeaShadowRenderer() {
    }

    public static boolean isEnabled() {
        return false;
    }

    public static boolean renderingShadowMap() {
        return false;
    }

    public static Vector3dc getLastRenderOrigin() {
        return ORIGIN;
    }

    public static Object getShadowsFramebuffer() {
        return null;
    }

    public static void addVoidAnchor(final VoidAnchorBlockEntity blockEntity) {
    }
}
