package dev.simulated_team.simulated.mixin.end_sea;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** End Sea rendering is disabled in the 1.20.1 port until the Veil renderer is ported. */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
}
