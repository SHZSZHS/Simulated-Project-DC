package dev.simulated_team.simulated.forge.mixin.sable_fixes;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.extensions.IForgePlayer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1 的 {@code ServerGamePacketListenerImpl#handleInteract}（运行时字节码实测）用的是
 * {@code player.canReachRaw(entity, 3.0)} 而不是 {@code canReach(entity, 3.0)}：
 *
 * <pre>
 *   63: aload_3                                  // entity
 *   64: invokevirtual Entity.m_20191_            // getBoundingBox（结果其实没用）
 *   77: invokevirtual ServerPlayer.canReachRaw:(Lnet/minecraft/world/entity/Entity;D)Z
 *   80: ifeq 97                                  // 不通过就直接 return，连 Handler 都不派发
 * </pre>
 *
 * Sable 的 1.20.1 移植版（{@code admitted/PlayerReachMixin}）只重写了 {@code canReach(BlockPos, double)} 与
 * {@code canReach(Entity, double)}，**没有**重写 {@code canReachRaw}；而 {@code canReachRaw} 是 Forge 的默认实现，
 * 直接用世界坐标比距离（{@code isCloseEnough}），于是 plot 坐标里的实体（约 2048 万格）永远"太远"，
 * 服务端在派发交互前就 return 了 —— 右键打不开图解、左键也破坏不掉。
 *
 * <p>这里按 Sable 自己的语义补上 {@code canReachRaw(Entity, double)}：命中子世界时把玩家眼睛位置逆变换进该
 * 子世界的 plot 坐标再比距离；其余情况与 Forge 原实现等价
 * （{@code inflatedBox.distanceToSqr(eye) < reach * reach}）。</p>
 */
@Mixin(Player.class)
public abstract class PlayerReachRawMixin {

    @SuppressWarnings("deprecation")
    public boolean canReachRaw(final Entity entity, final double slop) {
        final Player self = (Player) (Object) this;
        final double reach = ((IForgePlayer) self).getEntityReach() + slop;
        final AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
        Vec3 eye = self.getEyePosition();

        try {
            if (Sable.HELPER.getContaining(self.level(), entity.blockPosition())
                    instanceof final ServerSubLevel subLevel) {
                eye = subLevel.logicalPose().transformPositionInverse(eye);
            }
        } catch (final RuntimeException exception) {
            Simulated.LOGGER.debug("Could not resolve the sub-level of {}; falling back to the vanilla reach",
                    entity, exception);
        }

        return box.distanceToSqr(eye) < reach * reach;
    }
}
