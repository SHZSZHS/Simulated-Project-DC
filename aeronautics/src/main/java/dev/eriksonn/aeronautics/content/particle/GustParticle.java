package dev.eriksonn.aeronautics.content.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable;
import dev.ryanhcode.sable.mixinterface.particle.ParticleExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class GustParticle extends TextureSheetParticle implements ParticleSubLevelKickable {

	private static final float FPS = 16.0f;
	private static final float FRAMES = 8.0f;

	private final Quaternionf orientation;
	private final Quaternionf renderOrientation = new Quaternionf();
	private final Quaternionf subLevelOrientation = new Quaternionf();

	protected GustParticle(final ClientLevel level, final double x, final double y, final double z, final Quaternionf orientation) {
		super(level, x, y, z);
		this.orientation = orientation.normalize();
		this.quadSize = 2;
		this.lifetime = (int) (FRAMES / FPS * 20) - 1;
		this.alpha = 0.25f;
	}

	/**
	 * Draws the gust quad with its own orientation (and, on sub-levels, the sub-level pose applied).
	 *
	 * <p>1.21 exposes {@code renderRotatedQuad(buffer, camera, quaternion, partialTicks)}, which the
	 * upstream particle overrides. 1.20.1 keeps that helper private, so the vanilla quad is replicated
	 * here with the custom quaternion instead of the camera rotation.
	 */
	@Override
	public void render(final VertexConsumer buffer, final Camera renderInfo, final float partialTicks) {
		this.renderOrientation.set(this.orientation);

		final ParticleExtension extension = (ParticleExtension) this;
		if (extension.sable$getTrackingSubLevel() instanceof final ClientSubLevel subLevel) {
			final Quaterniondc orientation1 = subLevel.renderPose().orientation();
			this.renderOrientation.premul(this.subLevelOrientation.set(orientation1));
		}

		final Vec3 cameraPos = renderInfo.getPosition();
		final float x = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cameraPos.x());
		final float y = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cameraPos.y());
		final float z = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cameraPos.z());

		final float size = this.getQuadSize(partialTicks);
		final float u0 = this.getU0();
		final float u1 = this.getU1();
		final float v0 = this.getV0();
		final float v1 = this.getV1();
		final int light = this.getLightColor(partialTicks);

		this.renderVertex(buffer, this.renderOrientation, x, y, z, -1.0F, -1.0F, size, u1, v1, light);
		this.renderVertex(buffer, this.renderOrientation, x, y, z, -1.0F, 1.0F, size, u1, v0, light);
		this.renderVertex(buffer, this.renderOrientation, x, y, z, 1.0F, 1.0F, size, u0, v0, light);
		this.renderVertex(buffer, this.renderOrientation, x, y, z, 1.0F, -1.0F, size, u0, v1, light);
	}

	private void renderVertex(final VertexConsumer buffer, final Quaternionf quaternion, final float x, final float y, final float z, final float xOffset, final float yOffset, final float quadSize, final float u, final float v, final int packedLight) {
		final Vector3f vector3f = (new Vector3f(xOffset, yOffset, 0.0F)).rotate(quaternion).mul(quadSize).add(x, y, z);
		buffer.vertex(vector3f.x(), vector3f.y(), vector3f.z()).uv(u, v).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(packedLight).endVertex();
	}

	@Override
	protected float getU0() {
		float offset = getFrameOffset(this.getFrame());
		return super.getU0() + offset;
	}

	@Override
	protected float getU1() {
		float offset = getFrameOffset((this.getFrame() + 1));
		return super.getU0() + offset;
	}

	private float getFrameOffset(int frame) {
		float width = this.sprite.getU1() - this.sprite.getU0();
		float frameWidth = width / FRAMES;
		return frameWidth * frame;
	}

	private int getFrame() {
		final float age = this.age / 20f;
		return (int) (age * FPS);
	}

	@Override
	public void pickSprite(final SpriteSet sprite) {
		super.pickSprite(sprite);
	}

	@Override
	public void tick() {
		super.tick();
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	public boolean sable$shouldKickFromTracking() {
		return false;
	}

	@Override
	public boolean sable$shouldCollideWithTrackingSubLevel() {
		return false;
	}

	public static class Factory implements ParticleProvider<GustParticleData> {
		private final SpriteSet spriteSet;

		public Factory(final SpriteSet animatedSprite) {
			this.spriteSet = animatedSprite;
		}

		public Particle createParticle(final GustParticleData data, final ClientLevel worldIn, final double x, final double y, final double z,
									   final double xSpeed, final double ySpeed, final double zSpeed) {
			final GustParticle particle = new GustParticle(worldIn, x, y, z, data.orientation());
			particle.setSprite(this.spriteSet.get(worldIn.random));
			return particle;
		}

	}
}


