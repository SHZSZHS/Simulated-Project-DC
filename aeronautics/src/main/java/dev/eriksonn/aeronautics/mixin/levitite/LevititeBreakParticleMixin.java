package dev.eriksonn.aeronautics.mixin.levitite;

import dev.eriksonn.aeronautics.index.AeroTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 浮空水晶（levitite）的"破坏粉尘"挂在原版破坏粒子上：{@link TerrainParticleMixin} 把 levitite 的
 * {@link TerrainParticle} 改成零重力、慢速漂浮。
 * <p>
 * 关键事实（1.20.1）：破坏粒子只有一个生成出口，而且整条链只有两环：
 * <pre>
 * ClientLevel#addDestroyBlockEffect(pos, state)  →  ParticleEngine#destroy(pos, state)  →  new TerrainParticle(...)
 * </pre>
 * 其中 {@code ParticleEngine#destroy} 被大量客户端模组在方法头 cancel 掉（Physics Mod 的
 * {@code minecraftBlockBreakParticles=false}、flerovium、chloride、particle_core 等），谁先谁后取决于
 * mixin 注入点排序，靠"抢优先级"并不可靠 —— 实测在亡者世界里我们的 {@code ParticleEngine} 注入会被
 * Physics Mod 的 cancel 抢先，粒子仍然不生成。
 * <p>
 * 因此改挂在**唯一调用方** {@code ClientLevel#addDestroyBlockEffect} 上（Physics Mod 没有碰这个方法）：
 * 对 levitite 自己复刻一遍原版 {@code destroy} 的生成网格（1:1 照抄 1.20.1 的公式）并取消原版方法体。
 * <ul>
 *     <li>没有模组干扰时，观感与原版完全一致（粒子数量、位置、初速度都一样），
 *     {@link TerrainParticleMixin} 照常把它们的物理改成漂浮；</li>
 *     <li>任何模组取消 {@code ParticleEngine#destroy} 都不再影响这两个方块，特效不再依赖别人的设置；</li>
 *     <li>只对 {@code aeronautics:levitite} 标签内的方块生效，其它方块保持整合包原状。</li>
 * </ul>
 * 刻意不用 {@code @Shadow}：本工程生成的 refmap 不收录 shadow 成员，走公开 API 更稳。
 */
@Mixin(value = ClientLevel.class, priority = 1500)
public abstract class LevititeBreakParticleMixin {

	@Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
	private void aeronautics$levititeBreakParticles(final BlockPos pos, final BlockState state, final CallbackInfo ci) {
		if (!state.is(AeroTags.BlockTags.LEVITITE) || state.isAir()) {
			return;
		}

		final ClientLevel level = (ClientLevel) (Object) this;
		final ParticleEngine particleEngine = Minecraft.getInstance().particleEngine;
		if (particleEngine == null) {
			return;
		}

		// 复刻原版 ParticleEngine#destroy 的网格算法
		final VoxelShape shape = state.getShape(level, pos);
		for (final AABB box : shape.toAabbs()) {
			final double sizeX = Math.min(1.0, box.maxX - box.minX);
			final double sizeY = Math.min(1.0, box.maxY - box.minY);
			final double sizeZ = Math.min(1.0, box.maxZ - box.minZ);
			final int stepsX = Math.max(2, Mth.ceil(sizeX / 0.25));
			final int stepsY = Math.max(2, Mth.ceil(sizeY / 0.25));
			final int stepsZ = Math.max(2, Mth.ceil(sizeZ / 0.25));

			for (int x = 0; x < stepsX; x++) {
				for (int y = 0; y < stepsY; y++) {
					for (int z = 0; z < stepsZ; z++) {
						final double fractionX = (x + 0.5) / stepsX;
						final double fractionY = (y + 0.5) / stepsY;
						final double fractionZ = (z + 0.5) / stepsZ;

						particleEngine.add(new TerrainParticle(level,
								pos.getX() + fractionX * sizeX + box.minX,
								pos.getY() + fractionY * sizeY + box.minY,
								pos.getZ() + fractionZ * sizeZ + box.minZ,
								fractionX - 0.5, fractionY - 0.5, fractionZ - 0.5,
								state, pos));
					}
				}
			}
		}

		ci.cancel();
	}
}
