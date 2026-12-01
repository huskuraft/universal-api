package dev.huskuraft.universal.visualtest.scene;

import java.util.HashMap;
import java.util.Map;

import dev.huskuraft.universal.api.core.ResourceLocation;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderLayers;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.RenderState;

/**
 * The render layers the scenes draw with.
 *
 * <p>Apart from {@link #BACKDROP}, these copy effortless's layer definitions
 * ({@code BlockRenderLayers}, {@code OutlineRenderLayers}) state for state: they are the layers a
 * real consumer ships, and the ones whose ports have broken before (tint, lightmap sampler).
 */
public abstract class VisualTestLayers extends RenderLayers {

    public static final ResourceLocation BLANK_TEXTURE = ResourceLocation.universal("textures/visual_test/blank.png");
    public static final ResourceLocation CHECKERBOARD_TEXTURE = ResourceLocation.universal("textures/visual_test/checkerboard.png");

    /** Opaque, depth-writing quads that hide everything vanilla drew behind the scene. */
    public static final RenderLayer BACKDROP = RenderLayer.createComposite("visual_test_backdrop",
            VertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            RenderState.builder()
                    .setShaderState(RenderLayers.POSITION_COLOR_SHADER_STATE)
                    .setTransparencyState(RenderLayers.NO_TRANSPARENCY)
                    .setWriteMaskState(RenderLayers.COLOR_DEPTH_WRITE)
                    .setCullState(RenderLayers.NO_CULL)
                    .create(false));

    /** effortless {@code BlockRenderLayers.EF_PLANES}. */
    public static final RenderLayer PLANES = RenderLayer.createComposite("visual_test_planes",
            VertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            RenderState.builder()
                    .setLineState(RenderLayers.NO_WIDTH)
                    .setShaderState(RenderLayers.POSITION_COLOR_SHADER_STATE)
                    .setLayeringState(RenderLayers.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderLayers.COLOR_WRITE)
                    .setCullState(RenderLayers.NO_CULL)
                    .create(false));

    /** effortless {@code OutlineRenderLayers.OUTLINE_SOLID}: the thin cuboids outlines are made of. */
    public static final RenderLayer OUTLINE_SOLID = RenderLayer.createComposite("visual_test_outline_solid",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_SOLID_SHADER_STATE)
                    .setTextureState(RenderState.TextureState.create("visual_test_blank", BLANK_TEXTURE, false, false))
                    .setCullState(RenderLayers.CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .create(true));

    /** effortless {@code OutlineRenderLayers.outlineTranslucent(texture, false)}: textured box faces. */
    public static final RenderLayer OUTLINE_TRANSLUCENT = RenderLayer.createComposite("visual_test_outline_translucent",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_TRANSLUCENT_SHADER_STATE)
                    .setTextureState(RenderState.TextureState.create("visual_test_checkerboard", CHECKERBOARD_TEXTURE, false, false))
                    .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderLayers.NO_CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .setWriteMaskState(RenderLayers.COLOR_WRITE)
                    .create(false));

    private static final RenderState.ShaderState TINTED_SHADER = RenderState.ShaderState.create("visual_test_tinted", Shaders.TINTED_OUTLINE);
    private static final Map<Integer, RenderLayer> TINTED = new HashMap<>();

    /**
     * effortless {@code BlockRenderLayers.block(color)}: block previews tinted through the
     * {@code TintColor} uniform, set from the texturing state.
     */
    public static RenderLayer tinted(int color) {
        return TINTED.computeIfAbsent(color, key -> {
            var texturing = RenderState.TexturingState.create("visual_test_tint_" + Integer.toHexString(color), () -> {
                var uniform = Shaders.TINTED_OUTLINE.getUniform("TintColor");
                if (uniform != null) {
                    uniform.set((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
                }
            }, () -> {
            });
            return RenderLayer.createComposite("visual_test_tinted_" + Integer.toHexString(color),
                    VertexFormat.BLOCK,
                    VertexFormat.Mode.QUADS,
                    2097152,
                    true,
                    false,
                    RenderState.builder()
                            .setShaderState(TINTED_SHADER)
                            .setTexturingState(texturing)
                            .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                            .setTextureState(RenderLayers.BLOCK_SHEET_MIPPED_TEXTURE)
                            .setLightmapState(RenderLayers.LIGHTMAP)
                            .setCullState(RenderLayers.NO_CULL)
                            .create(false));
        });
    }

}
