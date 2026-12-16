package dev.simulated_team.simulated.content.blocks.lasers;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public abstract class AbstractLaserBlockEntity extends SmartBlockEntity {
    /**
     * Client-side list of every loaded laser.
     *
     * <p>Laser lenses and beams are drawn from the Veil world render stage pass rather than from the
     * block entity renderer: Embeddium (with Flerovium's occlusion overrides) only submits block
     * entities of chunk sections that survive section-level culling, which ignores
     * {@code shouldRenderOffScreen()} and made the lens/beam vanish whenever the camera did not look at
     * the laser. Keeping the entities here lets that pass draw them unconditionally.
     */
    private static final Set<AbstractLaserBlockEntity> CLIENT_LASERS = new LinkedHashSet<>();

    public AbstractLaserBlockEntity(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    /** Snapshot, so the render pass never iterates a collection that changes mid-frame. */
    public static List<AbstractLaserBlockEntity> getClientLasers() {
        return new ArrayList<>(CLIENT_LASERS);
    }

    @Override
    public void onLoad() {
        super.onLoad();

        if (this.level != null && this.level.isClientSide) {
            CLIENT_LASERS.add(this);
        }
    }

    @Override
    public void setLevel(final Level level) {
        super.setLevel(level);

        if (level != null && level.isClientSide) {
            CLIENT_LASERS.add(this);
        }
    }

    @Override
    public void remove() {
        // SmartBlockEntity#setRemoved is final but delegates to remove(); this is the hook that fires when
        // the block entity leaves the level (block broken or chunk unloaded).
        CLIENT_LASERS.remove(this);
        super.remove();
    }

    /**
     * Frame token shared by all lasers.
     *
     * <p>The lens and beam are drawn either by the regular block entity pass (when the section survives
     * culling, e.g. inside Sable sub-levels) or by the world render stage pass in
     * {@code SimulatedCommonClientEvents}. Marking the frame keeps the second path from drawing a laser a
     * second time, which would stack the translucent beam and the lens twice.
     */
    private static long renderFrame;

    private long lastRenderFrame = Long.MIN_VALUE;

    public void markRenderedByBlockEntityRenderer() {
        this.lastRenderFrame = renderFrame;
    }

    public boolean wasRenderedByBlockEntityRendererThisFrame() {
        return this.lastRenderFrame == renderFrame;
    }

    /** Called once per frame by the world render stage pass, after it filled the gaps. */
    public static void advanceRenderFrame() {
        renderFrame++;
    }

    public abstract Direction getDirection();

    public Vec3i getNormal() {
        return this.getDirection().getNormal();
    }

    public abstract float getRaycastLength();

    public abstract boolean shouldCast();

    public Couple<Vec3> gatherStartAndEnd() {
        final Vec3i normal = this.getNormal();

        final Vec3 start = Vec3.atCenterOf(this.worldPosition).add(Vec3.atLowerCornerOf(normal).scale(0.5f));
        final Vec3 end = start.add(Vec3.atLowerCornerOf(normal).scale(this.getRaycastLength()));
        return Couple.create(start, end);
    }

    @Override
    public AABB getRenderBoundingBox() {
        final int range = (int) this.getRaycastLength();
        final Vec3i normal = this.getNormal();

        return new AABB(this.getBlockPos()).expandTowards(Vec3.atLowerCornerOf(normal.multiply(range)));
    }
}
