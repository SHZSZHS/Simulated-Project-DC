package dev.simulated_team.simulated.index;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.simibubi.create.foundation.render.RenderTypes;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.util.ShaderCompat;
import foundry.veil.api.client.render.VeilRenderBridge;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Function;

public final class SimRenderTypes extends RenderType {

    private static final RenderType STAFF_OVERLAY = create(
            Simulated.MOD_ID + ":staff_overlay/staff_overlay",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLE_STRIP,
            TRANSIENT_BUFFER_SIZE,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("staff_overlay/staff_overlay")))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setCullState(CULL)
                    .createCompositeState(false)
    );
    private static final RenderType LASER = create(
            Simulated.MOD_ID + ":laser",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("laser/laser")))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );
    private static final ResourceLocation WHITE_TEXTURE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    // TODO(1.20.1 port): 1.21.1 switches to these two types while Iris has a shader pack active, because Iris
    //  replaces Veil's custom core shaders with the pack pipeline and the custom program then draws nothing.
    //  On 1.20.1 the same thing happens under Oculus packs and under Flerovium, so both are routed here.
    private static final RenderType SHADER_PACK_LASER = create(
            Simulated.MOD_ID + ":laser_shaderpack",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(WHITE_TEXTURE, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    private static final RenderType LENS = create(
            Simulated.MOD_ID + ":laser_pointer_lens",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            true,
            true,
            RenderType.CompositeState.builder()
                    .setLightmapState(LIGHTMAP)
                    .setShaderState(RENDERTYPE_CUTOUT_SHADER)
                    .setTextureState(BLOCK_SHEET_MIPPED)
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("laser_pointer/lens")))
                    .createCompositeState(true));

    // TODO(1.20.1 port): 1.20.1 没有 VertexFormat.builder()/VertexFormatElement.POSITION 等常量，
    //  用 DefaultVertexFormat.ELEMENT_* + VertexFormat(ImmutableMap) 还原 1.21 的 builder 顺序（含 padding）
    private static final VertexFormat SPRING_FORMAT = new VertexFormat(ImmutableMap.<String, com.mojang.blaze3d.vertex.VertexFormatElement>builder()
            .put("Position", DefaultVertexFormat.ELEMENT_POSITION)
            .put("Stress", DefaultVertexFormat.ELEMENT_COLOR)
            .put("UV0", DefaultVertexFormat.ELEMENT_UV0)
            .put("UV2", DefaultVertexFormat.ELEMENT_UV2)
            .put("Normal", DefaultVertexFormat.ELEMENT_NORMAL)
            .put("Padding", DefaultVertexFormat.ELEMENT_PADDING)
            .build());

    private static final RenderType LOCK = create(
            Simulated.MOD_ID + ":lock",
            DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            true,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setTextureState(new RenderStateShard.TextureStateShard(Simulated.path("textures/gui/lock.png"), false, false))
                    .createCompositeState(true));

    // TODO(1.20.1 port): the Veil 4 shader `simulated:rope/rope` compiles under Veil 1.0.0.296 but draws
    //  nothing there (quads are submitted, the program is bound, no pixels appear), so the rope uses the
    //  vanilla cutout shader instead: same BLOCK vertex layout, same texture + lightmap, real fog.
    //  The buffer must be much larger than TRANSIENT_BUFFER_SIZE: one rope segment emits 4 quads (16 vertices,
    //  ~512 bytes), so a 24 point spline needs > 12 KiB and the transient 1.5 KiB buffer silently dropped it all
    //  (which is why ropes never showed up), and culling is disabled because the sausage quads are built with an
    //  inward winding relative to their normals.
    private static final RenderType ROPE = create(
            Simulated.MOD_ID + ":rope",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            262144,
            true,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_CUTOUT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(Simulated.path("textures/block/rope_particle.png"), false, false))
                    .setLightmapState(LIGHTMAP)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    private static final Function<ResourceLocation, RenderType> SPRING = Util.memoize((ResourceLocation texture) -> {
        CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(VeilRenderBridge.shaderState(Simulated.path("spring/spring")))
                .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                .setTransparencyState(NO_TRANSPARENCY)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .createCompositeState(true);
        return create("spring", SPRING_FORMAT, VertexFormat.Mode.QUADS, TRANSIENT_BUFFER_SIZE, true, false, state);
    });

    private SimRenderTypes(final String name, final VertexFormat format, final VertexFormat.Mode mode, final int bufferSize, final boolean affectsCrumbling, final boolean sortOnUpload,
                           final Runnable setupState, final Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType staffOverlay() {
        return STAFF_OVERLAY;
    }

    public static RenderType laser() {
        return LASER;
    }

    /**
     * @return whether custom core shaders have to be replaced by vanilla shaders to stay visible
     */
    public static boolean shadersActive() {
        return ShaderCompat.requiresVanillaShaderFallback();
    }

    public static RenderType laser(final boolean shadersActive) {
        return shadersActive ? SHADER_PACK_LASER : LASER;
    }

    public static RenderType lens() {
        return LENS;
    }

    public static RenderType lock() {
        return LOCK;
    }

    public static RenderType rope() {
        return ROPE;
    }

    public static RenderType itemGlowingSolid(boolean shadersActive) {
        return shadersActive ? Sheets.solidBlockSheet() : RenderTypes.itemGlowingSolid();
    }

    public static RenderType itemGlowingTranslucent(boolean shadersActive) {
        return shadersActive ? Sheets.translucentCullBlockSheet() : RenderTypes.itemGlowingTranslucent();
    }

    public static RenderType spring(final ResourceLocation texture) {
        return SPRING.apply(texture);
    }

}
