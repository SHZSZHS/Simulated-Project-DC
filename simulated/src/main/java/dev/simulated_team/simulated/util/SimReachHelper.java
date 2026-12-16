package dev.simulated_team.simulated.util;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 1.20.1 replacement for 1.21's {@code Player#canInteractWithBlock}, which Sable patches
 * ({@code interaction_distance.PlayerMixin}) so that reach checks are sub-level aware.
 *
 * <p>The 1.20.1 Sable port does not register that mixin - its target method does not exist in 1.20.1 -
 * and Forge's {@code IForgePlayer#canReach} is a plain world-space eye-to-block-centre distance. A
 * physics structure's blocks live in a plot at roughly ±20,480,000, so every reach check against them
 * computes a distance of about 4.2e14 against a range of ~8: always false, silently.
 *
 * <p>That is what made the physics assembler assemble but never disassemble (its
 * {@code AssemblePacket} handler bails out of the reach check without any log), and the same latent
 * bug sits behind every other packet that validates reach before touching a block entity.
 */
public final class SimReachHelper {

    private SimReachHelper() {
    }

    /**
     * @return whether {@code player} can reach {@code pos}, taking sub-level plot space into account
     */
    public static boolean canInteractWith(final Player player, final BlockPos pos, final double slop) {
        final SubLevel subLevel = Sable.HELPER.getContaining(player.level(), pos);
        if (subLevel == null) {
            return player.canReach(pos, slop);
        }

        final double range = player.getBlockReach() + slop;
        final Vec3 eyeInPlot = subLevel.logicalPose().transformPositionInverse(player.getEyePosition());
        return new AABB(pos).distanceToSqr(eyeInPlot) < range * range;
    }
}
